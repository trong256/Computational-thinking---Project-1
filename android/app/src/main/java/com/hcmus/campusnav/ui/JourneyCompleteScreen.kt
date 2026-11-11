package com.hcmus.campusnav.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.PoiSummary

/**
 * SCREEN 6 — Journey Complete Screen ("Hoàn thành hành trình")
 *
 * Requirements:
 * - Triggers device vibration once on entering this screen.
 * - Does not re-vibrate on recompositions.
 * - Displays 128dp circular Success Seal.
 * - Clear destination name and completion summary.
 * - Action buttons: "Hoàn tất" and "Bắt đầu hành trình khác".
 */
@Composable
fun JourneyCompleteScreen(
    destinationPoi: PoiSummary?,
    totalSteps: Int,
    journeyId: String? = null,
    onFinish: () -> Unit,
    onStartNewJourney: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = MaterialTheme.voicePalette
    val destName = destinationPoi?.nameVi ?: "Điểm đến"

    // Active unique key for this journey: prefers explicit journeyId, falls back to destinationPoi?.id
    val activeJourneyKey = journeyId ?: destinationPoi?.id

    // Guard to ensure vibration executes strictly once per unique journey identity across recompositions and config changes
    var vibratedJourneyKey by rememberSaveable { mutableStateOf<String?>(null) }

    // Vibrate device exactly once upon entering completion screen for this unique journey
    LaunchedEffect(activeJourneyKey) {
        if (!activeJourneyKey.isNullOrBlank() && vibratedJourneyKey != activeJourneyKey) {
            vibratedJourneyKey = activeJourneyKey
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
                        vibrator.vibrate(VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(180)
                    }
                }
            } catch (_: Exception) {
                // Gracefully ignore if vibrator is not present or permission restricted
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Overline Badge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "HOÀN THÀNH HÀNH TRÌNH",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                ),
                color = palette.Accent,
                textAlign = TextAlign.Center,
            )
        }

        // Center Celebration Card & Visual
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // 128dp Circular Success Seal
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(128.dp)
                    .clip(CircleShape)
                    .background(palette.Surface),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = palette.Accent,
                    modifier = Modifier.size(64.dp),
                )
            }

            Spacer(Modifier.height(32.dp))

            // Main Title (With LiveRegion announcement for TalkBack)
            Text(
                text = stringResource(R.string.journey_completed_title),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.Text,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
            )

            Spacer(Modifier.height(8.dp))

            // Destination Name Highlight
            Text(
                text = destName,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = palette.Accent,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(16.dp))

            // Summary description
            Text(
                text = "Bạn đã xem hết $totalSteps bước hướng dẫn của hành trình.",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                ),
                color = palette.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        // Bottom Actions
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            VoiceNavButton(
                text = stringResource(R.string.finish_journey_action),
                onClick = onFinish,
                isPrimary = true,
            )

            VoiceNavButton(
                text = stringResource(R.string.start_another_journey_action),
                onClick = onStartNewJourney,
                isPrimary = false,
            )
        }
    }
}
