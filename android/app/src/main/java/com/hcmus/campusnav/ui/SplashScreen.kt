package com.hcmus.campusnav.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hcmus.campusnav.R
import com.hcmus.campusnav.state.EngineStatus
import kotlinx.coroutines.delay

/**
 * SCREEN 1 — Splash / Loading Screen
 *
 * Requirements:
 * - Centered VoiceNavigator logo on OLED dark background (#071120).
 * - Smooth fade-in and subtle loading animation.
 * - Transitions smoothly to main screen when engine is ready without trapping the user.
 * - Respects Reduced Motion.
 */
@Composable
fun SplashScreen(
    engineStatus: EngineStatus,
    onReady: () -> Unit,
    modifier: Modifier = Modifier,
    reducedMotion: Boolean = false,
    onOpenDeveloperZone: (() -> Unit)? = null,
) {
    val palette = MaterialTheme.voicePalette
    val alphaAnim = remember { Animatable(if (reducedMotion) 1f else 0f) }

    // Fade in animation
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
            )
        }
    }

    // Auto-advance when engine is ready (minimum splash time of 800ms)
    LaunchedEffect(engineStatus) {
        delay(800)
        if (engineStatus == EngineStatus.READY) {
            onReady()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "SplashGlow")
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "GlowScale",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onReady,
            )
            .semantics {
                if (onOpenDeveloperZone != null) {
                    customActions = listOf(
                        CustomAccessibilityAction("Mở vùng chẩn đoán kỹ thuật") {
                            onOpenDeveloperZone()
                            true
                        },
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(24.dp)
                .alpha(alphaAnim.value),
        ) {
            // Halo & Brand Symbol
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(160.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .scale(if (reducedMotion) 1f else glowScale)
                        .clip(CircleShape)
                        .background(palette.Surface.copy(alpha = 0.8f)),
                )
                Image(
                    painter = painterResource(R.drawable.ic_brand_symbol_dark),
                    contentDescription = null,
                    modifier = Modifier.size(80.dp),
                )
            }

            Spacer(Modifier.height(32.dp))

            // App Brand Name
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.Text,
                modifier = Modifier.semantics { heading() },
            )

            Spacer(Modifier.height(8.dp))

            // Slogan
            Text(
                text = "Từng bước, rõ ràng hơn.",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = palette.Muted,
            )

            Spacer(Modifier.height(48.dp))

            // Loading Progress Bar
            if (engineStatus == EngineStatus.STARTING) {
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(palette.Raised),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(2.dp))
                            .background(palette.Accent),
                    )
                }
            }
        }
    }
}
