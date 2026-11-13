package com.hcmus.campusnav.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.navigation.RouteStepDto

/**
 * SCREEN 5 — Step Guidance Screen ("Hướng dẫn điều hướng từng bước")
 *
 * 1. TalkBack OFF: swipe left for next/complete; swipe right for previous.
 * 2. Accessibility ON: explicit Next and Previous controls are displayed.
 *    Application horizontal gestures are not attached at all.
 * 3. Next is the first accessible control and Previous is the second; the
 *    instruction, progress, and landmark are not traversal stops.
 * 4. The pane title carries progress, instruction, distance, landmark, and
 *    final-step notice. Changing it once per step is the single deliberate
 *    announcement mechanism. A repeat action is available from Next.
 * 5. One haptic event when entering the final step; completion remains separate.
 * 6. An empty or invalid step list is never rendered as guidance.
 */
@Composable
fun StepGuidanceScreen(
    destinationPoi: PoiSummary?,
    steps: List<RouteStepDto>,
    currentStepIndex: Int,
    onPreviousStep: () -> Unit,
    onNextStep: () -> Unit,
    onCompleteJourney: () -> Unit,
    onResetRoute: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasUsableSteps = steps.isNotEmpty() && steps.all { it.instructionVi.isNotBlank() }
    if (!hasUsableSteps) {
        GuidanceUnavailableScreen(
            onBack = onBack,
            modifier = modifier,
        )
        return
    }

    val context = LocalContext.current
    val palette = MaterialTheme.voicePalette
    val scrollState = rememberScrollState()

    var showResetConfirmDialog by remember { mutableStateOf(false) }

    // Detect TalkBack / Touch Exploration and keep the gesture guard current
    // if the user enables or disables it while guidance is open.
    val accessibilityManager = remember {
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    }
    var isTouchExplorationEnabled by remember {
        mutableStateOf(accessibilityManager?.isTouchExplorationEnabled == true)
    }
    var isAccessibilityServiceEnabled by remember {
        mutableStateOf(accessibilityManager?.isEnabled == true)
    }
    val isAccessibilityActive = isTouchExplorationEnabled || isAccessibilityServiceEnabled

    DisposableEffect(accessibilityManager) {
        val touchExplorationListener = AccessibilityManager.TouchExplorationStateChangeListener { enabled ->
            isTouchExplorationEnabled = enabled
        }
        val accessibilityStateListener = AccessibilityManager.AccessibilityStateChangeListener { enabled ->
            isAccessibilityServiceEnabled = enabled
        }
        accessibilityManager?.addTouchExplorationStateChangeListener(touchExplorationListener)
        accessibilityManager?.addAccessibilityStateChangeListener(accessibilityStateListener)
        onDispose {
            accessibilityManager?.removeTouchExplorationStateChangeListener(touchExplorationListener)
            accessibilityManager?.removeAccessibilityStateChangeListener(accessibilityStateListener)
        }
    }

    val totalSteps = steps.size
    val safeIndex = currentStepIndex.coerceIn(0, steps.lastIndex)

    val destTitle = destinationPoi?.nameVi ?: "Điểm đến"
    val isLastStep = safeIndex == steps.lastIndex

    val currentStep = steps[safeIndex]
    val currentInstruction = currentStep.instructionVi
    val currentDistanceMeters = currentStep.distanceM.toInt()
    val currentLandmarkText = currentStep.landmarkTexts.firstOrNull()
        ?: currentStep.landmarkTexts.joinToString(", ")
    val currentStepSummary = buildString {
        append(stringResource(R.string.step_announcement, safeIndex + 1, totalSteps))
        append(' ')
        append(currentInstruction)
        if (currentDistanceMeters > 0) {
            append(". ")
            append(stringResource(R.string.step_distance_announcement, currentDistanceMeters))
        }
        if (currentLandmarkText.isNotBlank()) {
            append(". ")
            append(stringResource(R.string.landmarks_label, currentLandmarkText))
        }
        if (isLastStep) {
            append(". ")
            append(stringResource(R.string.final_step_message))
        }
    }

    // The pane title carries the current step summary. A pane-title change is
    // the supported way to announce a significant UI change without adding a
    // traversal stop or using the deprecated announcement API. Repeating the
    // instruction toggles a short prefix so the title value changes again.
    var repeatAnnouncement by remember(safeIndex) { mutableStateOf(false) }
    val paneTitleText = buildString {
        if (repeatAnnouncement) {
            append(stringResource(R.string.guidance_repeat_prefix))
            append(' ')
        }
        append(stringResource(R.string.guidance_step_pane_title, destTitle, currentStepSummary))
    }

    // One haptic event when the user intentionally enters the final step.
    // The gate also makes initial composition on the final step silent, so
    // recomposition, TalkBack rereading, and returning to the screen cannot
    // repeat the vibration.
    val finalStepHapticGate = remember { FinalStepHapticGate(safeIndex) }
    LaunchedEffect(safeIndex, steps.lastIndex) {
        if (finalStepHapticGate.onStepChanged(safeIndex, steps.lastIndex)) {
            vibrateFinalStep(context)
        }
    }

    // Handle next step or complete journey
    fun handleForwardAction(): Boolean {
        return if (isLastStep) {
            onCompleteJourney()
            true
        } else {
            onNextStep()
            true
        }
    }

    // Handle previous step
    fun handleBackwardAction(): Boolean {
        return if (safeIndex > 0) {
            onPreviousStep()
            true
        } else {
            false
        }
    }

    fun repeatCurrentStepAnnouncement(): Boolean {
        repeatAnnouncement = !repeatAnnouncement
        return true
    }

    // Supplementary actions live on the first accessible control (Next).
    // Forward navigation itself is the button, so it is not duplicated as a
    // custom action.
    val nextActionCustomActions = buildList {
        add(
            CustomAccessibilityAction(
                stringResource(R.string.guidance_repeat_action),
            ) { repeatCurrentStepAnnouncement() },
        )
        if (safeIndex > 0) {
            add(CustomAccessibilityAction("Bước trước") { handleBackwardAction() })
        }
        add(CustomAccessibilityAction("Đặt lại hành trình") {
            showResetConfirmDialog = true
            true
        })
    }

    // Horizontal Swipe Gesture Modifier (Only active when no accessibility
    // service is interacting with the screen).
    val gestureModifier = if (!isAccessibilityActive) {
        var totalDragX by remember { mutableFloatStateOf(0f) }
        var isDragHandled by remember { mutableStateOf(false) }
        Modifier.pointerInput(safeIndex, isLastStep) {
            detectHorizontalDragGestures(
                onDragStart = {
                    totalDragX = 0f
                    isDragHandled = false
                },
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    totalDragX += dragAmount
                },
                onDragEnd = {
                    val threshold = 96f
                    if (!isDragHandled) {
                        if (totalDragX < -threshold) {
                            // Swiped left -> Next step / complete
                            isDragHandled = true
                            handleForwardAction()
                        } else if (totalDragX > threshold) {
                            // Swiped right -> Previous step
                            isDragHandled = true
                            handleBackwardAction()
                        }
                    }
                    totalDragX = 0f
                },
            )
        }
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .then(gestureModifier)
            .semantics { paneTitle = paneTitleText }
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top Header with destination title and an unobtrusive visual reset
        // action. Reset is exposed to accessibility through the custom action
        // on the first control, not as an earlier focus stop.
        VoiceNavHeader(
            title = "Đến $destTitle",
            titleSemantics = false,
            trailingContent = {
                IconButton(
                    onClick = { showResetConfirmDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .clearAndSetSemantics { },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_refresh),
                        contentDescription = null,
                        tint = palette.Muted,
                        modifier = Modifier.size(24.dp),
                    )
                }
            },
        )

        // Main Guidance Area (scrollable on small screens or large font scale)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState),
        ) {
            Spacer(Modifier.height(12.dp))

            // Step Progress Headline ("BƯỚC 1 / 4")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "BƯỚC ${safeIndex + 1} / $totalSteps",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = palette.Accent,
                    // Progress is carried by the step announcement instead of
                    // being a separate traversal stop.
                    modifier = Modifier.clearAndSetSemantics { },
                )
            }

            Spacer(Modifier.height(10.dp))

            // 4-Segment Progress Bar
            SegmentedProgressBar(
                currentStepIndex = safeIndex,
                totalSteps = totalSteps,
                modifier = Modifier.clearAndSetSemantics { },
            )

            Spacer(Modifier.height(28.dp))

            // Animated step content transition
            AnimatedContent(
                targetState = safeIndex,
                transitionSpec = {
                    fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(180))
                },
                label = "StepGuidanceContent",
            ) { stepIdx ->
                val step = steps[stepIdx]
                val instruction = step.instructionVi
                val distanceMeters = step.distanceM.toInt()
                val distanceText = if (distanceMeters > 0) "$distanceMeters mét" else ""
                val landmarkText = step.landmarkTexts.firstOrNull()
                    ?: step.landmarkTexts.joinToString(", ")

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // 160dp Circular Direction Symbol
                    DirectionSymbolView(
                        action = step.action,
                        instructionVi = instruction,
                    )

                    Spacer(Modifier.height(28.dp))

                    // Primary Hero Instruction Text (36sp Bold Centered).
                    // The instruction is announced once per step change through
                    // the system accessibility announcement above. Keeping it
                    // out of the traversal tree prevents TalkBack from reading
                    // the same text again when focus moves.
                    Text(
                        text = instruction,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 36.sp,
                            lineHeight = 44.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = palette.Text,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.clearAndSetSemantics { },
                    )

                    if (distanceText.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = distanceText,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = palette.Accent,
                            textAlign = TextAlign.Center,
                            // Already included in the instruction summary.
                            modifier = Modifier.clearAndSetSemantics { },
                        )
                    }

                    if (stepIdx == steps.lastIndex) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.final_step_message),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = palette.Accent,
                            textAlign = TextAlign.Center,
                            // Already included in the instruction summary.
                            modifier = Modifier.clearAndSetSemantics { },
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    // Landmark Card ("Mốc nhận diện")
                    if (landmarkText.isNotBlank()) {
                        LandmarkCard(
                            landmarkText = landmarkText,
                            // Included in the step announcement instead.
                            modifier = Modifier.clearAndSetSemantics { },
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }

        // TalkBack-only explicit controls plus mode-specific navigation hint.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (isAccessibilityActive) {
                // Next is composed first and aligned to the visual end, so it
                // is the first accessibility control while Previous remains on
                // the left visually.
                Box(modifier = Modifier.fillMaxWidth()) {
                    VoiceNavButton(
                        text = if (isLastStep) {
                            stringResource(R.string.guidance_complete_action)
                        } else {
                            stringResource(R.string.guidance_next_action)
                        },
                        onClick = { handleForwardAction() },
                        isPrimary = true,
                        height = 60.dp,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxWidth(0.5f)
                            .padding(start = 6.dp)
                            .semantics {
                                customActions = nextActionCustomActions
                            },
                    )
                    VoiceNavButton(
                        text = stringResource(R.string.guidance_previous_action),
                        onClick = { handleBackwardAction() },
                        enabled = safeIndex > 0,
                        isPrimary = false,
                        height = 60.dp,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxWidth(0.5f)
                            .padding(end = 6.dp),
                    )
                }
            }

            Text(
                text = stringResource(
                    when {
                        isTouchExplorationEnabled -> R.string.talkback_navigation_hint
                        isAccessibilityActive -> R.string.accessibility_navigation_hint
                        else -> R.string.swipe_navigation_hint
                    },
                ),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                ),
                color = palette.Muted,
                textAlign = TextAlign.Center,
            )
        }
    }

    // Confirmation Dialog before resetting route
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.reset_route_dialog_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = palette.Text,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.reset_route_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.Muted,
                )
            },
            confirmButton = {
                VoiceNavButton(
                    text = stringResource(R.string.reset_route_confirm),
                    onClick = {
                        showResetConfirmDialog = false
                        onResetRoute()
                    },
                    isPrimary = true,
                    height = 48.dp,
                )
            },
            dismissButton = {
                VoiceNavButton(
                    text = stringResource(R.string.reset_route_cancel),
                    onClick = { showResetConfirmDialog = false },
                    isPrimary = false,
                    height = 48.dp,
                )
            },
            containerColor = palette.Surface,
            shape = RoundedCornerShape(14.dp),
        )
    }
}

/**
 * Defensive invalid-route state. It deliberately contains no step counter,
 * instruction text, or navigation actions, so an empty route can never look
 * like a valid 1/1 journey.
 */
@Composable
private fun GuidanceUnavailableScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.voicePalette
    val paneTitleText = stringResource(R.string.guidance_unavailable_pane_title)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .semantics { paneTitle = paneTitleText }
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VoiceNavHeader(
            title = stringResource(R.string.guidance_title),
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.guidance_unavailable_title),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = palette.Text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.guidance_unavailable_message),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                    color = palette.Text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics {
                        liveRegion = LiveRegionMode.Assertive
                    },
                )
            }
        }

        VoiceNavButton(
            text = stringResource(R.string.guidance_unavailable_back),
            onClick = onBack,
            isPrimary = true,
        )
    }
}

/**
 * Prevents duplicate final-step haptics. A vibration is allowed only when the
 * observed step changes from the penultimate index to the final index. Initial
 * composition on the final step (returning to the screen, restoration, or a
 * single-step route) is silent.
 */
internal class FinalStepHapticGate(initialStepIndex: Int) {
    private var previousStepIndex: Int = initialStepIndex

    fun onStepChanged(stepIndex: Int, lastStepIndex: Int): Boolean {
        val enteringFinalStep = lastStepIndex > 0 &&
            stepIndex == lastStepIndex &&
            previousStepIndex == lastStepIndex - 1
        previousStepIndex = stepIndex
        return enteringFinalStep
    }
}

private fun vibrateFinalStep(context: Context) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE),
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(180)
            }
        }
    } catch (_: Exception) {
        // Haptics are optional; never block guidance if unavailable.
    }
}
