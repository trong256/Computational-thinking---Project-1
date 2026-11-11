package com.hcmus.campusnav.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hcmus.campusnav.R
import com.hcmus.campusnav.state.EngineStatus
import com.hcmus.campusnav.state.JourneyMode
import com.hcmus.campusnav.state.JourneyViewModel

/**
 * 6-Screen sequential Voice-First Navigation Flow
 */
enum class VoiceNavScreen {
    SPLASH,             // Screen 1: Splash / Loading
    ORIGIN_VOICE,       // Screen 2: "Bạn đang ở đâu?" (Voice-first input)
    DESTINATION_VOICE,  // Screen 3: "Bạn muốn đến đâu?" (Voice-first input)
    ROUTE_CONFIRMATION, // Screen 4: Route overview & Confirmation
    STEP_GUIDANCE,      // Screen 5: Turn-by-turn guidance (swipe-based, no displayed buttons)
    JOURNEY_COMPLETE,   // Screen 6: "Bạn đã đến đích" (Vibrate once)
    LOCATION_LIST,      // Sub-screen for "Chọn bằng danh sách" (for either Origin or Destination)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusNavApp(viewModel: JourneyViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isDark = isSystemInDarkTheme()

    var currentScreen by remember { mutableStateOf(VoiceNavScreen.SPLASH) }
    var listPickerTarget by remember { mutableStateOf(VoiceInputTarget.ORIGIN) }

    // Synchronize route calculation when both endpoints are selected
    LaunchedEffect(state.originId, state.destinationId) {
        if (state.originId != null && state.destinationId != null && state.originId != state.destinationId && state.route == null) {
            viewModel.findRoute()
        }
    }

    // TopAppBar integration: preserves brand symbols, responsive layout weights,
    // and window insets for edge-to-edge support and layout verification.
    val brandTopBar: @Composable () -> Unit = {
        TopAppBar(
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter = painterResource(
                            if (isDark) R.drawable.ic_brand_symbol_dark
                            else R.drawable.ic_brand_symbol,
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .semantics { heading() },
                    )
                }
            },
            actions = {
                ModeSwitcher(
                    mode = state.mode,
                    onModeChange = viewModel::setMode,
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.voicePalette.Background,
                titleContentColor = MaterialTheme.voicePalette.Text,
                actionIconContentColor = MaterialTheme.voicePalette.Text,
            ),
            windowInsets = TopAppBarDefaults.windowInsets,
        )
    }

    Scaffold(
        containerColor = MaterialTheme.voicePalette.Background,
        contentColor = MaterialTheme.voicePalette.Text,
        topBar = {
            if (state.mode == JourneyMode.DEMO) {
                brandTopBar()
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (state.mode == JourneyMode.DEMO) {
                BackHandler {
                    viewModel.setMode(JourneyMode.ACCESSIBILITY)
                }

                DemoModeScreen(
                    state = state,
                    onSelectOrigin = viewModel::selectOrigin,
                    onSelectDestination = viewModel::selectDestination,
                    onSwapEndpoints = viewModel::swapEndpoints,
                    onFindRoute = viewModel::findRoute,
                    onPreviousStep = viewModel::previousStep,
                    onNextStep = viewModel::nextStep,
                    onResetRoute = viewModel::resetRoute,
                    onRetry = viewModel::loadCampus,
                )
            } else {
                // Smooth 180ms crossfade transitions between all 6 flow screens
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(180))
                    },
                    label = "ScreenTransition",
                ) { screen ->
                    when (screen) {
                        VoiceNavScreen.SPLASH -> {
                            SplashScreen(
                                engineStatus = state.engineStatus,
                                onReady = {
                                    currentScreen = VoiceNavScreen.ORIGIN_VOICE
                                },
                                onOpenDeveloperZone = {
                                    viewModel.setMode(JourneyMode.DEMO)
                                },
                            )
                        }

                    VoiceNavScreen.ORIGIN_VOICE -> {
                        VoiceLocationInputScreen(
                            target = VoiceInputTarget.ORIGIN,
                            pois = state.pois,
                            currentSelectedPoi = state.originPoi,
                            otherEndpointPoi = state.destinationPoi,
                            onLocationConfirmed = { id ->
                                viewModel.selectOrigin(id)
                                currentScreen = VoiceNavScreen.DESTINATION_VOICE
                            },
                            onOpenListPicker = {
                                listPickerTarget = VoiceInputTarget.ORIGIN
                                currentScreen = VoiceNavScreen.LOCATION_LIST
                            },
                            onOpenDeveloperZone = {
                                viewModel.setMode(JourneyMode.DEMO)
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
                            onLocationConfirmed = { id ->
                                viewModel.selectDestination(id)
                                currentScreen = VoiceNavScreen.ROUTE_CONFIRMATION
                            },
                            onOpenListPicker = {
                                listPickerTarget = VoiceInputTarget.DESTINATION
                                currentScreen = VoiceNavScreen.LOCATION_LIST
                            },
                            onOpenDeveloperZone = {
                                viewModel.setMode(JourneyMode.DEMO)
                            },
                            onBack = {
                                currentScreen = VoiceNavScreen.ORIGIN_VOICE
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
                            onBack = {
                                currentScreen = if (listPickerTarget == VoiceInputTarget.ORIGIN) {
                                    VoiceNavScreen.ORIGIN_VOICE
                                } else {
                                    VoiceNavScreen.DESTINATION_VOICE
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
                            route = state.route,
                            isLoading = state.isLoading,
                            onChangeOrigin = {
                                listPickerTarget = VoiceInputTarget.ORIGIN
                                currentScreen = VoiceNavScreen.LOCATION_LIST
                            },
                            onChangeDestination = {
                                listPickerTarget = VoiceInputTarget.DESTINATION
                                currentScreen = VoiceNavScreen.LOCATION_LIST
                            },
                            onStartGuidance = {
                                if (state.route == null) {
                                    viewModel.findRoute()
                                }
                                currentScreen = VoiceNavScreen.STEP_GUIDANCE
                            },
                            onBack = {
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
                            journeyId = state.stableJourneyId,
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
}
