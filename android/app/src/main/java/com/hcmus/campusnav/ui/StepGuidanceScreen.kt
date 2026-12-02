package com.hcmus.campusnav.ui

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.text
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.key
import com.hcmus.campusnav.state.BlockagePhase
import com.hcmus.campusnav.state.BlockageReport
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.navigation.RouteStepDto

/**
 * SCREEN 5 — Step Guidance Screen ("Hướng dẫn điều hướng từng bước")
 *
 * 1. Next and Previous are visible during normal guidance in every mode.
 * 2. Horizontal swipe is available during normal guidance without accessibility
 *    services, touch exploration, or a hardware keyboard.
 * 3. Next and Previous precede Reset in accessibility traversal. The
 *    instruction, progress, and landmark are announced in the live region.
 * 4. The pane title is static destination context, announced once on entry.
 *    A single polite live-region node owns the changing step summary, distance,
 *    landmark, and final-step notice. A repeat action is available from Next.
 * 5. One haptic event when entering the final step; completion remains separate.
 * 6. An empty or invalid step list is never rendered as guidance.
 * 7. Dataset provenance and the safety limitation are shown on route
 *    confirmation before guidance can start.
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
    onReportBlocked: () -> Unit = {},
    canReport: Boolean = steps.getOrNull(currentStepIndex)?.isArrivalCue == false,
    blockage: BlockageReport? = null,
    onConfirmLocation: () -> Unit = {},
    onUndoReport: () -> Unit = {},
    provenance: String = "",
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
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val palette = MaterialTheme.voicePalette
    val reduceMotion = rememberShouldReduceMotion()
    val scrollState = rememberScrollState()

    var showResetConfirmDialog by rememberSaveable { mutableStateOf(false) }

    // Detect TalkBack / Touch Exploration, other accessibility services, and
    // external hardware keyboards (N1 / VN-05) so keyboard-only and Switch Access
    // users always receive focusable step controls without gesture conflicts.
    val accessibilityManager = remember {
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    }
    var isTouchExplorationEnabled by remember {
        mutableStateOf(accessibilityManager?.isTouchExplorationEnabled == true)
    }
    var isAccessibilityServiceEnabled by remember {
        mutableStateOf(accessibilityManager?.isEnabled == true)
    }
    val hasHardwareKeyboard =
        configuration.keyboard == Configuration.KEYBOARD_QWERTY &&
            configuration.hardKeyboardHidden != Configuration.HARDKEYBOARDHIDDEN_YES
    val showStepControls =
        isTouchExplorationEnabled || isAccessibilityServiceEnabled || hasHardwareKeyboard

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

    val destTitle = destinationPoi?.nameVi ?: stringResource(R.string.route_destination_label)
    val isLastStep = safeIndex == steps.lastIndex

    val changed = stringResource(R.string.guidance_block_changed, destTitle)
    val pausedMessage = when (blockage?.phase) {
        BlockagePhase.SEARCHING -> stringResource(R.string.guidance_block_searching)
        BlockagePhase.NO_ROUTE -> stringResource(R.string.guidance_block_unavailable, destTitle)
        BlockagePhase.ERROR -> stringResource(R.string.guidance_block_error, destTitle)
        BlockagePhase.CONFIRM_LOCATION -> "$changed " + stringResource(R.string.guidance_block_location, blockage.landmarkName)
        else -> null
    }
    val currentStep = steps[safeIndex]
    val currentInstruction = currentStep.instructionVi
    val showCurrentDistance = shouldShowStepDistance(currentStep.distanceM, provenance)
    val currentDistanceMeters = if (showCurrentDistance) currentStep.distanceM.toInt() else 0
    val currentLandmarkText = currentStep.landmarkTexts
        .filter { it.isNotBlank() }
        .joinToString(", ")
    val currentStepSummary = buildString {
        append(formatVietnameseStepAnnouncement(safeIndex + 1, totalSteps))
        append(' ')
        append(currentInstruction.trimEnd())
        if (showCurrentDistance && currentDistanceMeters > 0) {
            if (!endsWith('.')) append('.')
            append(' ')
            append(stringResource(R.string.step_distance_announcement, currentDistanceMeters))
        }
        val landmarkAlreadyInInstruction = currentLandmarkText.isNotBlank() &&
            currentInstruction.contains(currentLandmarkText, ignoreCase = true)
        if (currentLandmarkText.isNotBlank() && !landmarkAlreadyInInstruction) {
            if (!endsWith('.')) append('.')
            append(' ')
            append(stringResource(R.string.landmarks_label, currentLandmarkText))
        }
        if (isLastStep) {
            if (!endsWith('.')) append('.')
            append(' ')
            append(stringResource(R.string.final_step_message))
        }
    }

    // The pane title is kept static so the destination context is announced
    // once on entry. The changing step summary is owned by a single polite
    // live-region node below, which is the only announcement owner for steps.
    val paneTitleText = stringResource(R.string.guidance_pane_title, destTitle)

    // Repeating the instruction toggles a short prefix so the live-region value
    // changes and is announced again.
    var repeatAnnouncement by remember(safeIndex) { mutableStateOf(false) }
    var includeChangeNotice by rememberSaveable(blockage?.requestId) { mutableStateOf(true) }
    val stepAnnouncementText = pausedMessage ?: buildString {
        if (blockage?.phase == BlockagePhase.GUIDING && includeChangeNotice && !blockage.locationConfirmed) {
            append(changed)
            append(' ')
        }
        if (repeatAnnouncement) {
            append(stringResource(R.string.guidance_repeat_prefix))
            append(' ')
        }
        append(currentStepSummary)
    }

    // Completion is only possible from the final step when it carries an
    // arrival cue. A route ending without an arrival cue must not claim arrival.
    val canCompleteJourney = isLastStep && currentStep.isArrivalCue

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

    // Handle next step or complete journey. Completion is gated on the arrival
    // cue so a route that merely ends without one cannot claim physical arrival.
    fun handleForwardAction(): Boolean {
        return if (canCompleteJourney) {
            onCompleteJourney()
            true
        } else if (safeIndex < steps.lastIndex) {
            onNextStep()
            true
        } else {
            false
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
        includeChangeNotice = false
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
        if (canReport) {
            add(CustomAccessibilityAction(stringResource(R.string.guidance_block_button)) {
                onReportBlocked()
                true
            })
        }
    }

    // Density-aware horizontal swipe gesture (56dp minimum travel), active only
    // when neither accessibility services nor an external keyboard own navigation.
    val swipeThresholdPx = with(density) { 56.dp.toPx() }
    val gestureModifier = if (!showStepControls && pausedMessage == null) {
        var totalDragX by remember { mutableFloatStateOf(0f) }
        var isDragHandled by remember { mutableStateOf(false) }
        Modifier.pointerInput(safeIndex, isLastStep, swipeThresholdPx) {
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
                    if (!isDragHandled) {
                        if (totalDragX <= -swipeThresholdPx) {
                            // Swiped left -> Next step / complete
                            isDragHandled = true
                            handleForwardAction()
                        } else if (totalDragX >= swipeThresholdPx) {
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

    val keyboardStepModifier = if (!isTouchExplorationEnabled && pausedMessage == null) {
        Modifier.onKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
            when (event.key) {
                Key.DirectionRight -> handleForwardAction()
                Key.DirectionLeft -> handleBackwardAction()
                else -> false
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .then(gestureModifier)
            .then(keyboardStepModifier)
            .semantics {
                paneTitle = paneTitleText
                isTraversalGroup = true
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = rememberResponsiveMaxWidth())
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Keep the same reset control available even while rerouting pauses guidance.
            VoiceNavHeader(
                title = stringResource(R.string.guidance_destination_header, destTitle),
                titleSemantics = false,
                trailingContent = {
                    IconButton(
                        onClick = { showResetConfirmDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { traversalIndex = 1f },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.reset_route_action_desc),
                            tint = palette.Muted,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                },
            )

            Spacer(Modifier.height(8.dp))

            // Pinned visual progress indicator (always visible above scroll area).
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "BƯỚC ${safeIndex + 1} / $totalSteps",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = palette.Accent,
                    modifier = Modifier.clearAndSetSemantics { },
                )
            }

            Spacer(Modifier.height(10.dp))

            SegmentedProgressBar(
                currentStepIndex = safeIndex,
                totalSteps = totalSteps,
                modifier = Modifier.clearAndSetSemantics { },
            )

            Spacer(Modifier.height(12.dp))

        // Main Guidance Area (scrollable on small screens or large font scale)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState),
        ) {
            Spacer(Modifier.height(16.dp))

            if (pausedMessage != null) {
                Text(
                    text = pausedMessage, style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center, modifier = Modifier.clearAndSetSemantics { },
                )
            } else key(steps) {
            AnimatedContent(
                targetState = safeIndex,
                transitionSpec = {
                    if (reduceMotion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(180))
                    }
                },
                label = "StepGuidanceContent",
            ) { stepIdx ->
                val step = steps[stepIdx]
                val instruction = step.instructionVi
                val showDistance = shouldShowStepDistance(step.distanceM, provenance)
                val distanceMeters = if (showDistance) step.distanceM.toInt() else 0
                val distanceText = if (showDistance && distanceMeters > 0) "$distanceMeters mét" else ""
                val landmarkText = step.landmarkTexts
                    .filter { it.isNotBlank() }
                    .joinToString(", ")

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // Keep the direction symbol compact in accessibility and keyboard modes.
                    DirectionSymbolView(
                        action = step.action,
                        instructionVi = instruction,
                        size = if (showStepControls) 124.dp else 160.dp,
                    )

                    Spacer(Modifier.height(if (showStepControls) 18.dp else 28.dp))

                    // Primary Hero Instruction Text (Bold Centered).
                    // The instruction is announced once per step change through
                    // the live-region node below. Keeping it out of the
                    // traversal tree prevents TalkBack from reading the same
                    // text again when focus moves.
                    Text(
                        text = instruction,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = if (showStepControls) 26.sp else 30.sp,
                            lineHeight = if (showStepControls) 34.sp else 40.sp,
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
            // Explain why completion is unavailable when the final step lacks
            // an arrival cue. This is a static node, not a live region, so it
            // is only read when the user reaches it and is not repeated on
            // recomposition.
            if (isLastStep && !currentStep.isArrivalCue) {
                Text(
                    text = stringResource(R.string.guidance_missing_arrival_cue),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.Accent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            if (pausedMessage != null) {
                if (blockage?.phase == BlockagePhase.CONFIRM_LOCATION) {
                    VoiceNavButton(text = stringResource(R.string.guidance_block_confirm), onClick = onConfirmLocation)
                }
                VoiceNavButton(text = stringResource(R.string.guidance_block_undo), onClick = onUndoReport, isPrimary = false)
            } else {
                // Next is composed first and aligned to the visual end, so it
                // is the first accessibility control while Previous remains on
                // the left visually.
                Box(modifier = Modifier.fillMaxWidth()) {
                    VoiceNavButton(
                        text = if (canCompleteJourney) {
                            stringResource(R.string.guidance_complete_action)
                        } else {
                            stringResource(R.string.guidance_next_action)
                        },
                        onClick = { handleForwardAction() },
                        enabled = canCompleteJourney || safeIndex < steps.lastIndex,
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VoiceNavButton(
                        text = stringResource(R.string.guidance_repeat_button),
                        onClick = { repeatCurrentStepAnnouncement() },
                        isPrimary = false,
                        height = 52.dp,
                        modifier = Modifier.weight(1f),
                    )
                    if (canReport) VoiceNavButton(
                        text = stringResource(R.string.guidance_block_button),
                        onClick = onReportBlocked,
                        isPrimary = false,
                        height = 52.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (blockage != null) VoiceNavButton(
                    text = stringResource(R.string.guidance_block_undo), onClick = onUndoReport, isPrimary = false,
                )
            }

            // Single always-visible polite live-region node placed outside the
            // scrollable container and strictly AFTER the action buttons in the
            // semantics tree. Dispatching after the Next/Complete button update
            // prevents TalkBack from cutting off the final-step announcement
            // when the focused button label changes to "Hoàn tất hành trình".
            Text(
                text = stringResource(R.string.step_progress, safeIndex + 1, totalSteps),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = palette.Accent,
                textAlign = TextAlign.Center,
                modifier = Modifier.clearAndSetSemantics {
                    liveRegion = LiveRegionMode.Polite
                    text = vietnameseSpokenText(stepAnnouncementText)
                },
            )

            if (pausedMessage == null) Text(
                text = stringResource(
                    when {
                        !canReport -> R.string.guidance_review_hint
                        isTouchExplorationEnabled -> R.string.talkback_navigation_hint
                        showStepControls -> R.string.accessibility_navigation_hint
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
            shape = MaterialTheme.shapes.large,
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
            .semantics {
                paneTitle = paneTitleText
                isTraversalGroup = true
            }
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
 * The screen has no build-controlled test-mode flag; production call sites use
 * the safe defaults and therefore hide all distances, including synthetic ones.
 * A controlled test can only pass when both step and total distances are valid.
 */
internal fun shouldShowStepDistance(distanceM: Double, provenance: String): Boolean {
    return shouldShowStepDistance(
        distanceM = distanceM,
        provenance = provenance,
        totalDistanceM = 0.0,
        controlledTestMode = false,
    )
}

/**
 * N4 policy for an explicitly controlled test harness. No application/build
 * configuration currently enables this path, so production and release screens
 * always omit distance, including when synthetic data is accidentally loaded.
 */
internal fun shouldShowStepDistance(
    distanceM: Double,
    provenance: String,
    totalDistanceM: Double,
    controlledTestMode: Boolean,
): Boolean {
    if (!controlledTestMode || !provenance.equals("synthetic", ignoreCase = true)) return false
    return distanceM.isFinite() &&
        distanceM >= 1.0 &&
        totalDistanceM.isFinite() &&
        totalDistanceM > 0.0
}

/**
 * Formats step progress into natural Vietnamese words (e.g. "Bước thứ ba trên bảy bước.")
 * so Google TTS / TalkBack never mispronounces bare digits like "Bước 3" as English "BA" ("bi ây").
 */
internal fun formatVietnameseStepAnnouncement(stepNumber: Int, totalSteps: Int): String {
    val safeStep = stepNumber.coerceAtLeast(1)
    val safeTotal = totalSteps.coerceAtLeast(safeStep)
    return "Bước ${vietnameseStepOrdinal(safeStep)} trên ${vietnameseCardinal(safeTotal)} bước."
}

internal fun vietnameseStepOrdinal(number: Int): String = when (number) {
    1 -> "thứ nhất"
    2 -> "thứ hai"
    3 -> "thứ ba"
    4 -> "thứ tư"
    else -> "thứ ${vietnameseCardinal(number)}"
}

internal fun vietnameseCardinal(number: Int): String {
    if (number <= 0) return number.toString()
    val units = arrayOf("", "một", "hai", "ba", "bốn", "năm", "sáu", "bảy", "tám", "chín")
    if (number < 10) return units[number]
    if (number == 10) return "mười"
    if (number < 20) {
        val ones = number % 10
        return if (ones == 5) "mười lăm" else "mười ${units[ones]}"
    }
    if (number < 100) {
        val tens = number / 10
        val ones = number % 10
        return when (ones) {
            0 -> "${units[tens]} mươi"
            1 -> "${units[tens]} mươi mốt"
            4 -> "${units[tens]} mươi tư"
            5 -> "${units[tens]} mươi lăm"
            else -> "${units[tens]} mươi ${units[ones]}"
        }
    }
    return number.toString()
}

/**
 * Wraps spoken accessibility text with an explicit vi-VN LocaleSpan so TalkBack
 * locks the TTS voice to Vietnamese instead of auto-switching to English.
 */
internal fun vietnameseSpokenText(text: String): AnnotatedString = buildAnnotatedString {
    withStyle(SpanStyle(localeList = VietnameseLocaleList)) {
        append(text)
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
