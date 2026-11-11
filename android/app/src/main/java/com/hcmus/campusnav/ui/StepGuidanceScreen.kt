package com.hcmus.campusnav.ui

import android.content.Context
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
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
 * Major UX Refinements:
 * 1. Completely removes displayed buttons: "Bước trước", "Bước tiếp", "Đặt lại tuyến".
 * 2. Gestures:
 *    - Swipe right: Next step (or complete journey at final step).
 *    - Swipe left: Previous step.
 *    - State lock debouncing prevents accidental duplicate gesture triggers.
 * 3. TalkBack Protection:
 *    - Does NOT intercept horizontal swipes when TalkBack / touch exploration is active.
 *    - Exposes Accessibility Custom Actions: "Bước tiếp theo", "Bước trước", "Đặt lại hành trình".
 *    - Politely announces instruction on step change via liveRegion on the instruction text node.
 * 4. Route Reset Capability:
 *    - Compact, unobtrusive reset action in the header and TalkBack custom actions.
 *    - Requires explicit confirmation via AlertDialog before resetting state.
 * 5. High visual hierarchy: 36sp guidance, 160dp direction circle, landmark card, 4-segment bar.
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
    val context = LocalContext.current
    val palette = MaterialTheme.voicePalette
    val scrollState = rememberScrollState()

    var showResetConfirmDialog by remember { mutableStateOf(false) }

    // Detect if TalkBack / Touch Exploration is active
    val accessibilityManager = remember {
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    }
    val isTalkBackActive = accessibilityManager?.isTouchExplorationEnabled == true

    val totalSteps = steps.size.coerceAtLeast(1)
    val safeIndex = currentStepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
    val currentStep = steps.getOrNull(safeIndex)

    val destTitle = destinationPoi?.nameVi ?: "Điểm đến"
    val isLastStep = safeIndex >= steps.lastIndex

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

    // Horizontal Swipe Gesture Modifier (Only active when TalkBack is OFF)
    val gestureModifier = if (!isTalkBackActive) {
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
                    val threshold = 70f
                    if (!isDragHandled) {
                        if (totalDragX > threshold) {
                            // Swiped right -> Next step / complete
                            isDragHandled = true
                            handleForwardAction()
                        } else if (totalDragX < -threshold) {
                            // Swiped left -> Previous step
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

    // Accessibility Semantics Modifier (Custom actions when TalkBack is ON)
    val accessibilityModifier = Modifier.semantics {
        customActions = buildList {
            if (!isLastStep) {
                add(CustomAccessibilityAction("Bước tiếp theo") { handleForwardAction() })
            } else {
                add(CustomAccessibilityAction("Hoàn tất hành trình") { handleForwardAction() })
            }
            if (safeIndex > 0) {
                add(CustomAccessibilityAction("Bước trước") { handleBackwardAction() })
            }
            add(CustomAccessibilityAction("Đặt lại hành trình") {
                showResetConfirmDialog = true
                true
            })
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .then(gestureModifier)
            .then(accessibilityModifier)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top Header with Back action, Destination Title and unobtrusive Reset action
        VoiceNavHeader(
            title = "Đến $destTitle",
            onBack = onBack,
            trailingContent = {
                IconButton(
                    onClick = { showResetConfirmDialog = true },
                    modifier = Modifier
                        .size(48.dp)
                        .semantics {
                            role = Role.Button
                            contentDescription = "Đặt lại hành trình"
                        },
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
                    modifier = Modifier.semantics { heading() },
                )
            }

            Spacer(Modifier.height(10.dp))

            // 4-Segment Progress Bar
            SegmentedProgressBar(
                currentStepIndex = safeIndex,
                totalSteps = totalSteps,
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
                val step = steps.getOrNull(stepIdx)
                val instruction = step?.instructionVi ?: "Đi thẳng"
                val distanceText = if ((step?.distanceM ?: 0.0) > 0) "${step?.distanceM?.toInt()} mét" else ""
                val landmarkText = step?.landmarkTexts?.firstOrNull() ?: step?.landmarkTexts?.joinToString(", ") ?: ""

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // 160dp Circular Direction Symbol
                    DirectionSymbolView(
                        action = step?.action ?: "straight",
                        instructionVi = instruction,
                    )

                    Spacer(Modifier.height(28.dp))

                    // Primary Hero Instruction Text (36sp Bold Centered)
                    // Attaches polite LiveRegion specifically to instruction text to avoid repeated whole-screen announcements
                    Text(
                        text = instruction,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 36.sp,
                            lineHeight = 44.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = palette.Text,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics {
                            liveRegion = LiveRegionMode.Polite
                        },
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
                        )
                    }

                    Spacer(Modifier.height(24.dp))

                    // Landmark Card ("Mốc nhận diện")
                    if (landmarkText.isNotBlank()) {
                        LandmarkCard(
                            landmarkText = landmarkText,
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Surrounding Context Breadcrumbs
                    val prevStep = steps.getOrNull(stepIdx - 1)
                    val nextStep = steps.getOrNull(stepIdx + 1)
                    val prevText = prevStep?.instructionVi ?: "Điểm xuất phát"
                    val nextText = if (isLastStep) "Hoàn thành hành trình" else nextStep?.instructionVi ?: "Đến nơi"

                    Text(
                        text = "Trước: $prevText",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.Muted,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tiếp: $nextText",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.Muted,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }

        // Swipe Interaction Hint Footer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.swipe_navigation_hint),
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
