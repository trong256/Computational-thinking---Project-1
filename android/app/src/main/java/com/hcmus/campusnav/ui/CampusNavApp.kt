package com.hcmus.campusnav.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hcmus.campusnav.R
import com.hcmus.campusnav.state.EngineStatus
import com.hcmus.campusnav.state.JourneyState
import com.hcmus.campusnav.state.JourneyViewModel

/**
 * Voice-first navigation flow. Android's system splash is the only startup
 * branding screen; this composable starts directly at the origin input.
 */
enum class VoiceNavScreen {
    ORIGIN_VOICE,       // "Bạn đang ở đâu?" (Voice-first input)
    DESTINATION_VOICE,  // "Bạn muốn đến đâu?" (Voice-first input)
    ROUTE_CONFIRMATION, // Route overview & confirmation
    STEP_GUIDANCE,      // Turn-by-turn guidance
    JOURNEY_COMPLETE,   // Rehearsal completion (A8 wording)
    LOCATION_LIST,      // Manual POI selection fallback
}

@Composable
fun CampusNavApp(viewModel: JourneyViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var currentScreen by rememberSaveable { mutableStateOf(VoiceNavScreen.ORIGIN_VOICE) }
    var listPickerTarget by rememberSaveable { mutableStateOf(VoiceInputTarget.ORIGIN) }

    val effectiveScreen = reconcileVoiceNavScreen(
        requestedScreen = currentScreen,
        listPickerTarget = listPickerTarget,
        state = state,
    )

    LaunchedEffect(effectiveScreen, state.engineStatus) {
        if (state.engineStatus != EngineStatus.STARTING && currentScreen != effectiveScreen) {
            currentScreen = effectiveScreen
        }
    }

    // Calculate exactly once for a fresh, valid endpoint pair. A failed,
    // loading, empty, invalid, or already-ready route must not be recalculated
    // here, and a cleared destination prevents routing to a stale endpoint.
    LaunchedEffect(state.originId, state.destinationId) {
        if (state.shouldCalculateRoute) {
            viewModel.findRoute()
        }
    }

    val showRestorationGate =
        state.engineStatus == EngineStatus.STARTING &&
            effectiveScreen != VoiceNavScreen.ORIGIN_VOICE &&
            !(effectiveScreen == VoiceNavScreen.LOCATION_LIST && listPickerTarget == VoiceInputTarget.ORIGIN)

    Scaffold(
        containerColor = MaterialTheme.voicePalette.Background,
        contentColor = MaterialTheme.voicePalette.Text,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (showRestorationGate) {
                BackHandler {
                    currentScreen = VoiceNavScreen.ORIGIN_VOICE
                }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.voicePalette.Accent,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.loading),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.voicePalette.Muted,
                            modifier = Modifier.semantics {
                                liveRegion = LiveRegionMode.Polite
                            },
                        )
                    }
                }
            } else {
                AnimatedContent(
                    targetState = effectiveScreen,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(180))
                    },
                    label = "ScreenTransition",
                ) { screen ->
                when (screen) {
                    VoiceNavScreen.ORIGIN_VOICE -> {
                        val originDatasetSummary = if (
                            state.engineStatus == EngineStatus.READY && state.pois.isNotEmpty()
                        ) {
                            if (state.provenance == "surveyed") {
                                stringResource(R.string.dataset_summary_surveyed, state.pois.size)
                            } else {
                                stringResource(R.string.dataset_summary_synthetic, state.pois.size)
                            }
                        } else {
                            null
                        }

                        VoiceLocationInputScreen(
                            target = VoiceInputTarget.ORIGIN,
                            pois = state.pois,
                            currentSelectedPoi = state.originPoi,
                            otherEndpointPoi = state.destinationPoi,
                            engineStatus = state.engineStatus,
                            engineErrorMessage = state.errorMessage,
                            onLocationConfirmed = { id ->
                                viewModel.selectOrigin(id)
                                currentScreen = VoiceNavScreen.DESTINATION_VOICE
                            },
                            onOpenListPicker = {
                                listPickerTarget = VoiceInputTarget.ORIGIN
                                currentScreen = VoiceNavScreen.LOCATION_LIST
                            },
                            onRetryEngine = viewModel::loadCampus,
                            datasetSummary = originDatasetSummary,
                        )
                    }

                    VoiceNavScreen.DESTINATION_VOICE -> {
                        BackHandler {
                            currentScreen = VoiceNavScreen.ORIGIN_VOICE
                        }

                        VoiceLocationInputScreen(
                            target = VoiceInputTarget.DESTINATION,
                            pois = state.pois,
                            currentSelectedPoi = state.destinationPoi,
                            otherEndpointPoi = state.originPoi,
                            engineStatus = state.engineStatus,
                            engineErrorMessage = state.errorMessage,
                            onLocationConfirmed = { id ->
                                viewModel.selectDestination(id)
                                currentScreen = VoiceNavScreen.ROUTE_CONFIRMATION
                            },
                            onOpenListPicker = {
                                listPickerTarget = VoiceInputTarget.DESTINATION
                                currentScreen = VoiceNavScreen.LOCATION_LIST
                            },
                            onRetryEngine = viewModel::loadCampus,
                        )
                    }

                    VoiceNavScreen.LOCATION_LIST -> {
                        BackHandler {
                            currentScreen = if (listPickerTarget == VoiceInputTarget.ORIGIN) {
                                VoiceNavScreen.ORIGIN_VOICE
                            } else {
                                VoiceNavScreen.DESTINATION_VOICE
                            }
                        }

                        LocationPickerScreen(
                            target = listPickerTarget,
                            pois = state.pois,
                            selectedId = if (listPickerTarget == VoiceInputTarget.ORIGIN) state.originId else state.destinationId,
                            otherEndpointId = if (listPickerTarget == VoiceInputTarget.ORIGIN) state.destinationId else state.originId,
                            onSelect = { id ->
                                if (listPickerTarget == VoiceInputTarget.ORIGIN) {
                                    viewModel.selectOrigin(id)
                                    currentScreen = VoiceNavScreen.DESTINATION_VOICE
                                } else {
                                    viewModel.selectDestination(id)
                                    currentScreen = VoiceNavScreen.ROUTE_CONFIRMATION
                                }
                            },
                            engineStatus = state.engineStatus,
                            onRetryLoadCampus = viewModel::loadCampus,
                            destinationStatuses = if (listPickerTarget == VoiceInputTarget.DESTINATION) {
                                state.destinationAvailability
                            } else {
                                emptyMap()
                            },
                        )
                    }

                    VoiceNavScreen.ROUTE_CONFIRMATION -> {
                        BackHandler {
                            currentScreen = VoiceNavScreen.DESTINATION_VOICE
                        }

                        RouteConfirmationScreen(
                            originPoi = state.originPoi,
                            destinationPoi = state.destinationPoi,
                            routeReadiness = state.routeReadiness,
                            errorMessage = state.errorMessage,
                            dataLabel = state.dataLabel,
                            provenance = state.provenance,
                            onStartGuidance = {
                                // Re-check the ViewModel immediately before the
                                // transition. Repeated activation is harmless
                                // and never starts another route calculation.
                                if (viewModel.canEnterGuidance()) {
                                    currentScreen = VoiceNavScreen.STEP_GUIDANCE
                                }
                            },
                            onChooseAgain = {
                                viewModel.restartRouteSelection()
                                currentScreen = VoiceNavScreen.DESTINATION_VOICE
                            },
                        )
                    }

                    VoiceNavScreen.STEP_GUIDANCE -> {
                        BackHandler {
                            currentScreen = VoiceNavScreen.ROUTE_CONFIRMATION
                        }

                        val steps = state.route?.steps.orEmpty()
                        StepGuidanceScreen(
                            destinationPoi = state.destinationPoi,
                            steps = steps,
                            currentStepIndex = state.currentStepIndex,
                            onPreviousStep = viewModel::previousStep,
                            onNextStep = viewModel::nextStep,
                            onCompleteJourney = {
                                // Only enter the completion screen when the
                                // route's arrival cue confirms the rehearsal end.
                                if (state.isJourneyCompleted) {
                                    currentScreen = VoiceNavScreen.JOURNEY_COMPLETE
                                }
                            },
                            onResetRoute = {
                                viewModel.resetRoute()
                                currentScreen = VoiceNavScreen.ORIGIN_VOICE
                            },
                            onBack = {
                                currentScreen = VoiceNavScreen.ROUTE_CONFIRMATION
                            },
                            dataLabel = state.dataLabel,
                            provenance = state.provenance,
                        )
                    }

                    VoiceNavScreen.JOURNEY_COMPLETE -> {
                        JourneyCompleteScreen(
                            destinationPoi = state.destinationPoi,
                            totalSteps = state.route?.steps?.size ?: 0,
                            onFinish = {
                                viewModel.resetRoute()
                                currentScreen = VoiceNavScreen.ORIGIN_VOICE
                            },
                            onStartNewJourney = {
                                viewModel.resetRoute()
                                currentScreen = VoiceNavScreen.ORIGIN_VOICE
                            },
                            onBack = {
                                viewModel.resetRoute()
                                currentScreen = VoiceNavScreen.ORIGIN_VOICE
                            },
                        )
                    }
                }
                }
            }
        }
    }
}

/**
 * Reconciles a restored screen identifier with the actual loaded JourneyState
 * (N2 / v1.3.1 §6.5). Prevents placeholder or zero-step screens after process
 * death while preserving valid forward/back transitions and configuration changes.
 */
internal fun reconcileVoiceNavScreen(
    requestedScreen: VoiceNavScreen,
    listPickerTarget: VoiceInputTarget,
    state: JourneyState,
): VoiceNavScreen {
    if (requestedScreen == VoiceNavScreen.ORIGIN_VOICE) {
        return VoiceNavScreen.ORIGIN_VOICE
    }
    if (
        requestedScreen == VoiceNavScreen.LOCATION_LIST &&
        listPickerTarget == VoiceInputTarget.ORIGIN
    ) {
        return VoiceNavScreen.LOCATION_LIST
    }
    if (state.engineStatus == EngineStatus.STARTING) {
        return requestedScreen
    }
    if (
        state.pois.isEmpty() ||
        state.engineStatus == EngineStatus.ERROR ||
        state.engineStatus == EngineStatus.UNAVAILABLE
    ) {
        return VoiceNavScreen.ORIGIN_VOICE
    }

    val hasOrigin = state.originPoi != null
    val hasDestination = state.destinationPoi != null

    return when (requestedScreen) {
        VoiceNavScreen.ORIGIN_VOICE -> VoiceNavScreen.ORIGIN_VOICE
        VoiceNavScreen.LOCATION_LIST ->
            if (listPickerTarget == VoiceInputTarget.ORIGIN || hasOrigin) {
                VoiceNavScreen.LOCATION_LIST
            } else {
                VoiceNavScreen.ORIGIN_VOICE
            }
        VoiceNavScreen.DESTINATION_VOICE ->
            if (hasOrigin) VoiceNavScreen.DESTINATION_VOICE else VoiceNavScreen.ORIGIN_VOICE
        VoiceNavScreen.ROUTE_CONFIRMATION ->
            when {
                hasOrigin && hasDestination -> VoiceNavScreen.ROUTE_CONFIRMATION
                hasOrigin -> VoiceNavScreen.DESTINATION_VOICE
                else -> VoiceNavScreen.ORIGIN_VOICE
            }
        VoiceNavScreen.STEP_GUIDANCE ->
            when {
                hasOrigin && hasDestination && state.canStartGuidance ->
                    VoiceNavScreen.STEP_GUIDANCE
                hasOrigin && hasDestination -> VoiceNavScreen.ROUTE_CONFIRMATION
                hasOrigin -> VoiceNavScreen.DESTINATION_VOICE
                else -> VoiceNavScreen.ORIGIN_VOICE
            }
        VoiceNavScreen.JOURNEY_COMPLETE ->
            when {
                hasOrigin && hasDestination && state.canStartGuidance && state.isJourneyCompleted ->
                    VoiceNavScreen.JOURNEY_COMPLETE
                hasOrigin && hasDestination -> VoiceNavScreen.ROUTE_CONFIRMATION
                hasOrigin -> VoiceNavScreen.DESTINATION_VOICE
                else -> VoiceNavScreen.ORIGIN_VOICE
            }
    }
}
