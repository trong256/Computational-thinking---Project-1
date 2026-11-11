package com.hcmus.campusnav.ui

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hcmus.campusnav.R

/**
 * Standard VoiceNavigator primary / secondary button adhering to the refined border radius:
 * - 8–12dp corner radius (default 10dp)
 * - 60dp standard height
 * - High contrast accessibility
 */
@Composable
fun VoiceNavButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = true,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(10.dp),
    height: Dp = 60.dp,
    contentDescription: String? = null,
) {
    val palette = MaterialTheme.voicePalette

    val containerColor = when {
        !enabled -> palette.Raised
        isPrimary -> palette.Accent
        else -> palette.Surface
    }

    val contentColor = when {
        !enabled -> palette.Muted
        isPrimary -> palette.OnAccent
        else -> palette.Text
    }

    val border = if (!isPrimary && enabled) {
        BorderStroke(1.dp, palette.BorderDivider)
    } else {
        null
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
                contentDescription?.let { this.contentDescription = it }
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Prominent Voice Microphone Button:
 * - Large circular button in center of screen
 * - State 1 (Idle): Subtle outline & mic symbol
 * - State 2 (Listening): Pulsing waveform ripple effect & glowing accent
 * - State 3 (Recognized): Highlighted active
 */
@Composable
fun VoiceMicButton(
    isListening: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = stringResource(R.string.mic_button_desc),
) {
    val palette = MaterialTheme.voicePalette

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
        contentAlignment = Alignment.Center,
        modifier = modifier.size(150.dp),
    ) {
        // Outer pulsing wave when recording/listening
        if (isListening) {
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(palette.Accent.copy(alpha = haloAlpha)),
            )
        }

        // Inner circular button
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (isListening) palette.Accent else palette.Raised,
            border = BorderStroke(
                width = if (isListening) 3.dp else 2.dp,
                color = if (isListening) palette.Text else palette.Accent,
            ),
            modifier = Modifier
                .size(112.dp)
                .semantics {
                    role = Role.Button
                    this.contentDescription = if (isListening) {
                        "Đang ghi âm, chạm để dừng"
                    } else {
                        contentDescription
                    }
                },
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(112.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_mic),
                    contentDescription = null,
                    tint = if (isListening) palette.OnAccent else palette.Accent,
                    modifier = Modifier.size(44.dp),
                )
            }
        }
    }
}

/**
 * Top App Header with Accessible Back Action and Screen Title
 */
@Composable
fun VoiceNavHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val palette = MaterialTheme.voicePalette

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Quay lại"
                    },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = null,
                    tint = palette.Text,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = palette.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.Muted,
                    maxLines = 1,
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
 * 4-Segment Progress Bar used in the Step Guidance Screen
 */
@Composable
fun SegmentedProgressBar(
    currentStepIndex: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.voicePalette
    val safeTotal = totalSteps.coerceAtLeast(1)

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
) {
    val palette = MaterialTheme.voicePalette

    val iconRes = when {
        action.contains("right", ignoreCase = true) || instructionVi.contains("phải", ignoreCase = true) -> {
            R.drawable.ic_direction_right
        }
        action.contains("left", ignoreCase = true) || instructionVi.contains("trái", ignoreCase = true) -> {
            R.drawable.ic_direction_left
        }
        action.contains("arrive", ignoreCase = true) || instructionVi.contains("đích", ignoreCase = true) -> {
            R.drawable.ic_pin
        }
        else -> R.drawable.ic_direction_straight
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(160.dp)
            .clip(CircleShape)
            .background(palette.Surface),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = palette.Accent,
            modifier = Modifier.size(72.dp),
        )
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
        shape = RoundedCornerShape(14.dp),
        color = palette.Surface,
        border = BorderStroke(1.dp, palette.BorderDivider.copy(alpha = 0.5f)),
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
