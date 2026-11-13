package com.hcmus.campusnav.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
    JOURNEY_COMPLETE,   // "Bạn đã đến đích"
    LOCATION_LIST,      // Manual POI selection fallback
}

@Composable
fun CampusNavApp(viewModel: JourneyViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var currentScreen by remember { mutableStateOf(VoiceNavScreen.ORIGIN_VOICE) }
    var listPickerTarget by remember { mutableStateOf(VoiceInputTarget.ORIGIN) }

    // Calculate exactly once for a fresh, valid endpoint pair. A failed,
    // loading, empty, invalid, or already-ready route must not be recalculated
    // here, and a cleared destination prevents routing to a stale endpoint.
    LaunchedEffect(state.originId, state.destinationId) {
        if (state.shouldCalculateRoute) {
            viewModel.findRoute()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.voicePalette.Background,
        contentColor = MaterialTheme.voicePalette.Text,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = {
                    fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(180))
                },
                label = "ScreenTransition",
            ) { screen ->
                when (screen) {
                    VoiceNavScreen.ORIGIN_VOICE -> {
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
                                currentScreen = VoiceNavScreen.JOURNEY_COMPLETE
                            },
                            onResetRoute = {
                                viewModel.resetRoute()
                                currentScreen = VoiceNavScreen.ORIGIN_VOICE
                            },
                            onBack = {
                                currentScreen = VoiceNavScreen.ROUTE_CONFIRMATION
                            },
                        )
                    }

                    VoiceNavScreen.JOURNEY_COMPLETE -> {
                        BackHandler {
                            viewModel.resetRoute()
                            currentScreen = VoiceNavScreen.ORIGIN_VOICE
                        }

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
                        )
                    }
                }
            }
        }
    }
}
