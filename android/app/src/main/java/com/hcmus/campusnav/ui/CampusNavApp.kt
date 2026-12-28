package com.hcmus.campusnav.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.state.EngineStatus
import com.hcmus.campusnav.state.JourneyState
import com.hcmus.campusnav.state.JourneyViewModel
import com.hcmus.campusnav.state.JourneyResumeScreen

/**
 * Voice-first navigation flow. Android's system splash is the only startup
 * branding screen; this composable starts directly at the origin input.
 */
enum class VoiceNavScreen {
    ORIGIN_VOICE,       // "Bạn muốn xuất phát từ đâu?" (Voice-first input)
    DESTINATION_VOICE,  // "Bạn muốn đến đâu?" (Voice-first input)
    ROUTE_CONFIRMATION, // Route overview & confirmation
    STEP_GUIDANCE,      // Turn-by-turn guidance
    JOURNEY_COMPLETE,   // Rehearsal completion (A8 wording)
    LOCATION_LIST,      // Manual POI selection fallback
}

private data class ActiveNavTarget(
    val screen: VoiceNavScreen,
    val listPickerTarget: VoiceInputTarget = VoiceInputTarget.ORIGIN,
) {
    val stage: Int get() = when (screen) {
        VoiceNavScreen.ORIGIN_VOICE -> 0
        VoiceNavScreen.LOCATION_LIST -> if (listPickerTarget == VoiceInputTarget.ORIGIN) 1 else 3
        VoiceNavScreen.DESTINATION_VOICE -> 2
        VoiceNavScreen.ROUTE_CONFIRMATION -> 4
        VoiceNavScreen.STEP_GUIDANCE -> 5
        VoiceNavScreen.JOURNEY_COMPLETE -> 6
    }
}

private fun isDestinationSelectionTarget(target: ActiveNavTarget): Boolean =
    target.screen == VoiceNavScreen.DESTINATION_VOICE ||
        (target.screen == VoiceNavScreen.LOCATION_LIST && target.listPickerTarget == VoiceInputTarget.DESTINATION)

private fun isDestinationToRouteMorph(
    initialState: ActiveNavTarget,
    targetState: ActiveNavTarget,
): Boolean =
    (isDestinationSelectionTarget(initialState) && targetState.screen == VoiceNavScreen.ROUTE_CONFIRMATION) ||
        (initialState.screen == VoiceNavScreen.ROUTE_CONFIRMATION && isDestinationSelectionTarget(targetState))

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CampusNavApp(
    viewModel: JourneyViewModel,
    speechRecognizerFactory: ((Context) -> VoiceSpeechSession)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val reduceMotion = rememberShouldReduceMotion()
    val isTalkBackEnabled = rememberTalkBackEnabled()

    var lastOriginPoi by remember { mutableStateOf<PoiSummary?>(null) }
    var lastDestinationPoi by remember { mutableStateOf<PoiSummary?>(null) }
    SideEffect {
        state.originPoi?.let { lastOriginPoi = it }
        state.destinationPoi?.let { lastDestinationPoi = it }
    }

    var currentScreen by rememberSaveable { mutableStateOf(VoiceNavScreen.ORIGIN_VOICE) }
    var listPickerTarget by rememberSaveable { mutableStateOf(VoiceInputTarget.ORIGIN) }
    val restoredScreen = if (state.restoredJourney) when (state.resumeScreen) {
        JourneyResumeScreen.CONFIRMATION -> VoiceNavScreen.ROUTE_CONFIRMATION
        JourneyResumeScreen.GUIDANCE -> VoiceNavScreen.STEP_GUIDANCE
        JourneyResumeScreen.COMPLETED -> VoiceNavScreen.JOURNEY_COMPLETE
    } else null

    LaunchedEffect(restoredScreen) {
        if (restoredScreen != null) {
            currentScreen = restoredScreen
            viewModel.acknowledgeRestoredJourney()
        }
    }

    val effectiveScreen = reconcileVoiceNavScreen(
        requestedScreen = restoredScreen ?: currentScreen,
        listPickerTarget = listPickerTarget,
        state = state,
    )

    val activeTarget = if (effectiveScreen == VoiceNavScreen.LOCATION_LIST) {
        ActiveNavTarget(VoiceNavScreen.LOCATION_LIST, listPickerTarget)
    } else {
        ActiveNavTarget(effectiveScreen)
    }

    LaunchedEffect(effectiveScreen, state.engineStatus) {
        if (state.engineStatus != EngineStatus.STARTING && currentScreen != effectiveScreen) {
            currentScreen = effectiveScreen
        }
    }

    // Fallback route calculation when entering ROUTE_CONFIRMATION via process
    // restoration or direct state update. Never runs on ORIGIN/DESTINATION screens.
    LaunchedEffect(
        effectiveScreen,
        state.originId,
        state.destinationId,
        state.engineStatus,
        state.shouldCalculateRoute,
    ) {
        if (effectiveScreen == VoiceNavScreen.ROUTE_CONFIRMATION && state.shouldCalculateRoute) {
            viewModel.findRoute()
        }
    }

    fun confirmOrigin(id: String) {
        viewModel.selectOrigin(id)
        currentScreen = VoiceNavScreen.DESTINATION_VOICE
    }

    fun confirmDestination(id: String) {
        viewModel.selectDestination(id)
        currentScreen = VoiceNavScreen.ROUTE_CONFIRMATION
        if (viewModel.state.value.shouldCalculateRoute) {
            viewModel.findRoute()
        }
    }

    fun openListPicker(target: VoiceInputTarget) {
        listPickerTarget = target
        currentScreen = VoiceNavScreen.LOCATION_LIST
    }

    val showRestorationGate =
        state.engineStatus == EngineStatus.STARTING &&
            effectiveScreen != VoiceNavScreen.ORIGIN_VOICE &&
            !(effectiveScreen == VoiceNavScreen.LOCATION_LIST && listPickerTarget == VoiceInputTarget.ORIGIN)

    // Single screen-level BackHandler outside AnimatedContent so exiting and
    // entering screens never race during crossfades. Child BackHandlers
    // (voice dialogs, JourneyComplete reset dialog) run
    // first in Compose LIFO order when active.
    BackHandler(
        enabled = !showRestorationGate &&
            effectiveScreen != VoiceNavScreen.ORIGIN_VOICE &&
            effectiveScreen != VoiceNavScreen.JOURNEY_COMPLETE,
    ) {
        when (effectiveScreen) {
            VoiceNavScreen.LOCATION_LIST -> {
                currentScreen = if (listPickerTarget == VoiceInputTarget.ORIGIN) {
                    VoiceNavScreen.ORIGIN_VOICE
                } else {
                    VoiceNavScreen.DESTINATION_VOICE
                }
            }
            VoiceNavScreen.DESTINATION_VOICE -> {
                viewModel.cancelPendingRouteCalculation()
                currentScreen = VoiceNavScreen.ORIGIN_VOICE
            }
            VoiceNavScreen.ROUTE_CONFIRMATION -> {
                viewModel.restartRouteSelection()
                currentScreen = VoiceNavScreen.DESTINATION_VOICE
            }
            VoiceNavScreen.STEP_GUIDANCE -> {
                if (state.guidancePaused) {
                    viewModel.restartRouteSelection()
                    currentScreen = VoiceNavScreen.DESTINATION_VOICE
                } else {
                    viewModel.showRouteConfirmation()
                    currentScreen = VoiceNavScreen.ROUTE_CONFIRMATION
                }
            }
            VoiceNavScreen.ORIGIN_VOICE,
            VoiceNavScreen.JOURNEY_COMPLETE,
            -> Unit
        }
    }

    Scaffold(
        containerColor = MaterialTheme.voicePalette.Background,
        contentColor = MaterialTheme.voicePalette.Text,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            state.persistenceNotice?.let { notice ->
                Text(
                    text = notice,
                    modifier = Modifier.padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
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
                SharedTransitionLayout {
                    val navSharedScope = this
                    CompositionLocalProvider(LocalNavSharedTransitionScope provides navSharedScope) {
                        AnimatedContent(
                            targetState = activeTarget,
                            transitionSpec = {
                                // A native result dialog disappears in the same frame as selection.
                                // Show the next screen immediately instead of fading through the old mic.
                                val leavingVoice = initialState.screen == VoiceNavScreen.ORIGIN_VOICE ||
                                    initialState.screen == VoiceNavScreen.DESTINATION_VOICE
                                val acceptingPlace = targetState.screen == VoiceNavScreen.DESTINATION_VOICE ||
                                    targetState.screen == VoiceNavScreen.ROUTE_CONFIRMATION
                                if (reduceMotion || isTalkBackEnabled || (leavingVoice && acceptingPlace)) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else if (isDestinationToRouteMorph(initialState, targetState)) {
                                    fadeIn(tween(240, delayMillis = 30, easing = MorphDecelerateEasing)) togetherWith
                                        fadeOut(tween(150))
                                } else {
                                    val direction = if (targetState.stage >= initialState.stage) 1 else -1
                                    (fadeIn(tween(190)) + slideInHorizontally(tween(190)) { direction * it / 20 }) togetherWith
                                        (fadeOut(tween(140)) + slideOutHorizontally(tween(190)) { -direction * it / 20 })
                                }
                            },
                            label = "ScreenTransition",
                        ) { navTarget ->
                            val isActive = navTarget == activeTarget && currentScreen == effectiveScreen
                            CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this@AnimatedContent) {
                                Box(if (isActive) Modifier else Modifier.clearAndSetSemantics { }) {
                                    when (navTarget.screen) {
                                        VoiceNavScreen.ORIGIN_VOICE -> {
                                            VoiceLocationInputScreen(
                                                target = VoiceInputTarget.ORIGIN,
                                                pois = state.pois,
                                                currentSelectedPoi = state.originPoi,
                                                otherEndpointPoi = null,
                                                engineStatus = state.engineStatus,
                                                engineErrorMessage = state.errorMessage,
                                                onLocationConfirmed = { id ->
                                                    if (isActive) confirmOrigin(id)
                                                },
                                                onOpenListPicker = {
                                                    if (isActive) openListPicker(VoiceInputTarget.ORIGIN)
                                                },
                                                onRetryEngine = {
                                                    if (isActive) viewModel.loadCampus()
                                                },
                                                isActive = isActive,
                                                speechRecognizerFactory = speechRecognizerFactory,
                                            )
                                        }

                                        VoiceNavScreen.DESTINATION_VOICE -> {
                                            VoiceLocationInputScreen(
                                                target = VoiceInputTarget.DESTINATION,
                                                pois = state.pois,
                                                currentSelectedPoi = state.destinationPoi,
                                                otherEndpointPoi = state.originPoi,
                                                engineStatus = state.engineStatus,
                                                engineErrorMessage = state.errorMessage,
                                                onLocationConfirmed = { id ->
                                                    if (isActive) confirmDestination(id)
                                                },
                                                onOpenListPicker = {
                                                    if (isActive) openListPicker(VoiceInputTarget.DESTINATION)
                                                },
                                                onRetryEngine = {
                                                    if (isActive) viewModel.loadCampus()
                                                },
                                                destinationStatuses = state.currentOriginDestinationAvailability,
                                                isActive = isActive,
                                                speechRecognizerFactory = speechRecognizerFactory,
                                            )
                                        }

                                        VoiceNavScreen.LOCATION_LIST -> {
                                            val pickerTarget = navTarget.listPickerTarget
                                            LocationPickerScreen(
                                                target = pickerTarget,
                                                pois = state.pois,
                                                selectedId = if (pickerTarget == VoiceInputTarget.ORIGIN) state.originId else state.destinationId,
                                                otherEndpointId = if (pickerTarget == VoiceInputTarget.ORIGIN) null else state.originId,
                                                onSelect = { id ->
                                                    if (!isActive) return@LocationPickerScreen
                                                    if (pickerTarget == VoiceInputTarget.ORIGIN) {
                                                        confirmOrigin(id)
                                                    } else {
                                                        confirmDestination(id)
                                                    }
                                                },
                                                engineStatus = state.engineStatus,
                                                onRetryLoadCampus = {
                                                    if (isActive) viewModel.loadCampus()
                                                },
                                                destinationStatuses = if (pickerTarget == VoiceInputTarget.DESTINATION) {
                                                    state.currentOriginDestinationAvailability
                                                } else {
                                                    emptyMap()
                                                },
                                                isActive = isActive,
                                            )
                                        }

                                        VoiceNavScreen.ROUTE_CONFIRMATION -> {
                                            RouteConfirmationScreen(
                                                originPoi = state.originPoi ?: if (!isActive) lastOriginPoi else null,
                                                destinationPoi = state.destinationPoi ?: if (!isActive) lastDestinationPoi else null,
                                                routeReadiness = state.routeReadiness,
                                                errorMessage = state.errorMessage,
                                                dataLabel = state.dataLabel,
                                                provenance = state.provenance,
                                                onStartGuidance = {
                                                    // Re-check the ViewModel immediately before the
                                                    // transition. Repeated activation is harmless
                                                    // and never starts another route calculation.
                                                    if (isActive && viewModel.canEnterGuidance()) {
                                                        viewModel.startGuidance()
                                                        currentScreen = VoiceNavScreen.STEP_GUIDANCE
                                                    }
                                                },
                                                onChooseAgain = {
                                                    if (isActive) {
                                                        viewModel.restartRouteSelection()
                                                        currentScreen = VoiceNavScreen.DESTINATION_VOICE
                                                    }
                                                },
                                                routeOriginId = state.route?.originId,
                                                routeDestinationId = state.route?.destinationId,
                                                isActive = isActive,
                                            )
                                        }

                                        VoiceNavScreen.STEP_GUIDANCE -> {
                                            val steps = state.route?.steps.orEmpty()
                                            StepGuidanceScreen(
                                                destinationPoi = state.destinationPoi,
                                                steps = steps,
                                                isActive = isActive,
                                                currentStepIndex = state.currentStepIndex,
                                                canReport = state.activeEdgeIndex != null,
                                                blockage = state.blockage,
                                                onReportBlocked = { if (isActive) viewModel.reportBlockedSegment() },
                                                onConfirmLocation = { if (isActive) viewModel.confirmJoinLocation() },
                                                onUndoReport = { if (isActive) viewModel.undoBlockage() },
                                                onPreviousStep = { if (isActive) viewModel.previousStep() },
                                                onNextStep = { if (isActive) viewModel.nextStep() },
                                                onCompleteJourney = {
                                                    // Only enter the completion screen when the
                                                    // route's arrival cue confirms the rehearsal end.
                                                    if (isActive && viewModel.state.value.isJourneyCompleted) {
                                                        viewModel.completeJourney()
                                                        currentScreen = VoiceNavScreen.JOURNEY_COMPLETE
                                                    }
                                                },
                                                onResetRoute = {
                                                    if (isActive) {
                                                        viewModel.resetRoute()
                                                        currentScreen = VoiceNavScreen.ORIGIN_VOICE
                                                    }
                                                },
                                                onBack = {
                                                    if (isActive) {
                                                        viewModel.showRouteConfirmation()
                                                        currentScreen = VoiceNavScreen.ROUTE_CONFIRMATION
                                                    }
                                                },
                                                provenance = state.provenance,
                                            )
                                        }

                                        VoiceNavScreen.JOURNEY_COMPLETE -> {
                                            JourneyCompleteScreen(
                                                destinationPoi = state.destinationPoi ?: lastDestinationPoi,
                                                onStartNewJourney = {
                                                    if (isActive) {
                                                        viewModel.resetRoute()
                                                        currentScreen = VoiceNavScreen.ORIGIN_VOICE
                                                    }
                                                },
                                                onBack = {
                                                    if (isActive) {
                                                        viewModel.resetRoute()
                                                        currentScreen = VoiceNavScreen.ORIGIN_VOICE
                                                    }
                                                },
                                                isActive = isActive,
                                            )
                                        }
                                    }
                                }
                            }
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
                hasOrigin && hasDestination && (state.canStartGuidance || state.guidancePaused) ->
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
