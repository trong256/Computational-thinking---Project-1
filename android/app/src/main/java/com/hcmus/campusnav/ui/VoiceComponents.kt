package com.hcmus.campusnav.ui

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.semantics.onClick
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.text
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hcmus.campusnav.R
import java.util.Locale

/** Keep the preferred action first in TalkBack traversal and give it input
 * focus once on entry. Never move focus on subsequent step changes. */
@Composable
internal fun Modifier.initialAction(active: Boolean): Modifier {
    val requester = remember { FocusRequester() }
    LaunchedEffect(active) {
        if (active) {
            withFrameNanos { }
            requester.requestFocus()
        }
    }
    return focusRequester(requester).semantics { traversalIndex = -1f }
}

/**
 * Returns the responsive max content width for medium (600–840dp) and expanded (>840dp)
 * windows, or Dp.Unspecified on compact phone viewports (<600dp).
 */
@Composable
fun rememberResponsiveMaxWidth(): Dp {
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    return when {
        screenWidthDp > 840 -> 640.dp
        screenWidthDp >= 600 -> 560.dp
        else -> Dp.Unspecified
    }
}

/**
 * Shared primary and secondary actions.
 * - Fully rounded ends with a thin outline for secondary actions
 * - 60dp minimum height, growing vertically at large font scales
 * - High contrast accessibility (>=3:1 non-text outline on secondary buttons)
 */
@Composable
fun VoiceNavButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = true,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    height: Dp = 60.dp,
    leadingIcon: Int? = null,
    maxLines: Int = Int.MAX_VALUE,
) {
    val palette = MaterialTheme.voicePalette

    val containerColor = when {
        !enabled -> palette.Surface.copy(alpha = 0.45f)
        isPrimary -> palette.PrimaryAction
        else -> palette.OutlinedAction
    }

    val contentColor = when {
        !enabled -> palette.Muted.copy(alpha = 0.5f)
        isPrimary -> palette.OnPrimaryAction
        else -> palette.Accent
    }

    val border = when {
        !enabled -> BorderStroke(1.dp, palette.BorderDivider.copy(alpha = 0.5f))
        !isPrimary -> BorderStroke(1.dp, palette.ControlOutline)
        else -> null
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = height)
            .semantics {
                role = Role.Button
                // Keep the traversal links and the spoken label on the same node.
                this.text = vietnameseSpokenText(text)
            },
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    painter = painterResource(leadingIcon),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(12.dp))
            }
            Text(
                text = text,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = contentColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false).clearAndSetSemantics { },
            )
        }
    }
}

/**
 * Prominent Voice Microphone Button:
 * - Large circular button in center of screen
 * - State 1 (Idle): Solid action fill with a contrasting microphone
 * - State 2 (Listening): Pulsing waveform ripple effect & active fill
 * - State 3 (Processing): Disabled/busy ring with progress indicator
 */
@Composable
fun VoiceMicButton(
    isListening: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isProcessing: Boolean = false,
    contentDescription: String = stringResource(R.string.mic_button_desc),
    initialFocus: Boolean = false,
) {
    val palette = MaterialTheme.voicePalette
    val reduceMotion = rememberShouldReduceMotion()
    val listeningDescription = stringResource(R.string.mic_listening_desc)
    val cancelLabel = stringResource(R.string.cancel_recording)
    val processingDescription = stringResource(R.string.mic_processing_desc)

    val isBusy = isProcessing || !enabled

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(150.dp),
    ) {
        // Outer pulsing wave when recording/listening — composed only while listening
        // so idle/recognized/error states do not tick 60/120fps recompositions.
        if (isListening) {
            MicListeningHalo(accentColor = palette.Accent, reduceMotion = reduceMotion)
        } else if (isProcessing) {
            CircularProgressIndicator(
                modifier = Modifier.size(128.dp),
                strokeWidth = 3.dp,
                color = palette.Accent,
            )
        }

        // Inner circular button
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            color = when {
                isBusy -> palette.Raised
                isListening -> palette.Accent
                else -> palette.PrimaryAction
            },
            border = if (isListening) BorderStroke(2.dp, palette.Text) else null,
            modifier = Modifier
                .size(128.dp)
                .initialAction(initialFocus)
                .semantics {
                    if (isListening) onClick(label = cancelLabel, action = null)
                    role = Role.Button
                    this.contentDescription = when {
                        isListening -> listeningDescription
                        isBusy -> processingDescription
                        else -> contentDescription
                    }
                },
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(128.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_mic),
                    contentDescription = null,
                    tint = when {
                        isBusy -> palette.Muted
                        isListening -> palette.OnAccent
                        else -> palette.OnPrimaryAction
                    },
                    // Large 60dp glyph inside a 128dp circular touch target.
                    modifier = Modifier.size(60.dp),
                )
            }
        }
    }
}

/** Uses the same dispatcher as Android Back, including nested confirmation states. */
@Composable
fun VoiceNavBackButton(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val backLabel = stringResource(R.string.navigate_back)
    VoiceNavButton(
        text = backLabel,
        onClick = { dispatcher?.onBackPressed() },
        modifier = modifier,
        isPrimary = false,
        enabled = enabled && dispatcher != null,
        height = 56.dp,
        leadingIcon = R.drawable.ic_arrow_back,
    )
}

@Composable
private fun MicListeningHalo(
    accentColor: Color,
    reduceMotion: Boolean = false,
) {
    if (reduceMotion) {
        Box(
            modifier = Modifier
                .size(140.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.30f)),
        )
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "MicPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "PulseScale",
    )

    val haloAlpha by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "HaloAlpha",
    )

    Box(
        modifier = Modifier
            .size(140.dp)
            .scale(pulseScale)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = haloAlpha)),
    )
}

/**
 * Top App Header with Screen Title and optional trailing action.
 */
@Composable
fun VoiceNavHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    titleSemantics: Boolean = true,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val palette = MaterialTheme.voicePalette

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 26.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = palette.Text,
                modifier = if (titleSemantics) {
                    Modifier.semantics { heading() }
                } else {
                    // Visual duplicate of the prominent hero title on voice
                    // screens; keep the visual hierarchy without a second
                    // accessible title stop.
                    Modifier.clearAndSetSemantics { }
                },
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (trailingContent != null) {
            Spacer(Modifier.width(8.dp))
            trailingContent()
        }
    }
}

/**
 * Step Progress Bar used in the Step Guidance Screen.
 * Renders discrete segments up to 7 steps, and a continuous track for longer routes.
 */
@Composable
fun SegmentedProgressBar(
    currentStepIndex: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.voicePalette
    val safeTotal = totalSteps.coerceAtLeast(1)

    if (safeTotal > 7) {
        val progress = ((currentStepIndex + 1).coerceIn(1, safeTotal)).toFloat() / safeTotal.toFloat()
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(palette.BorderDivider),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.Accent),
            )
        }
        return
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until safeTotal) {
            val isActive = i <= currentStepIndex
            val isCurrent = i == currentStepIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        when {
                            isCurrent -> palette.Accent
                            isActive -> palette.Accent.copy(alpha = 0.7f)
                            else -> palette.BorderDivider
                        },
                    ),
            )
        }
    }
}

/**
 * 160dp Circular Direction Indicator visual with direction symbol
 */
@Composable
fun DirectionSymbolView(
    action: String,
    instructionVi: String,
    modifier: Modifier = Modifier,
    size: Dp = 160.dp,
) {
    val palette = MaterialTheme.voicePalette

    val iconRes = directionIconRes(action, instructionVi)
    val iconSize = size * 0.45f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(palette.Surface),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = palette.Accent,
            modifier = Modifier.size(iconSize),
        )
    }
}

internal fun directionIconRes(
    action: String,
    instructionVi: String,
): Int {
    val normalizedAction = action.trim().lowercase(Locale.ROOT)
    return when {
        normalizedAction.contains("right") -> R.drawable.ic_direction_right
        normalizedAction.contains("left") -> R.drawable.ic_direction_left
        normalizedAction.contains("arrive") || normalizedAction == "arrival" -> R.drawable.ic_pin
        normalizedAction == "follow_path" || normalizedAction == "confirm_direction" ||
            normalizedAction == "accessibility_note" -> R.drawable.ic_pin
        normalizedAction.contains("straight") ||
            normalizedAction == "orientation" ||
            normalizedAction == "enter_door" -> R.drawable.ic_direction_straight
        instructionVi.contains("rẽ phải", ignoreCase = true) ||
            instructionVi.contains("sang phải", ignoreCase = true) -> R.drawable.ic_direction_right
        instructionVi.contains("rẽ trái", ignoreCase = true) ||
            instructionVi.contains("sang trái", ignoreCase = true) -> R.drawable.ic_direction_left
        instructionVi.contains("đích", ignoreCase = true) -> R.drawable.ic_pin
        else -> R.drawable.ic_direction_straight
    }
}

/**
 * Landmark ("Mốc nhận diện") Card: 12-16dp radius, Surface background
 */
@Composable
fun LandmarkCard(
    landmarkText: String,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.voicePalette

    Surface(
        shape = MaterialTheme.shapes.large,
        color = palette.Surface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.Raised),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_pin),
                    contentDescription = null,
                    tint = palette.Accent,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.landmarks_badge),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = palette.Muted,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = landmarkText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.Text,
                )
            }
        }
    }
}
