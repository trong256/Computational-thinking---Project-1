package com.hcmus.campusnav.ui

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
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
 * - Reports journey completion; final-step haptics happen when guidance enters
 *   the final step, not here.
 * - Displays 128dp circular Success Seal.
 * - Clear destination name and completion summary.
 * - Action buttons: "Hoàn tất" and "Bắt đầu hành trình khác".
 */
@Composable
fun JourneyCompleteScreen(
    destinationPoi: PoiSummary?,
    totalSteps: Int,
    onFinish: () -> Unit,
    onStartNewJourney: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.voicePalette
    val destName = destinationPoi?.nameVi ?: "Điểm đến"
    val arrivalPaneTitle = stringResource(R.string.journey_arrival_message, destName)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .semantics { paneTitle = arrivalPaneTitle }
            .padding(horizontal = 24.dp, vertical = 24.dp),
    ) {
        // Bottom actions are composed first so "Hoàn tất" is the first
        // accessible control in the completion state, while remaining visually
        // anchored at the bottom.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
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

        // Overline Badge
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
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
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(bottom = 132.dp),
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

            // Main Title. Completion is announced through the screen's pane
            // title; this remains a normal heading for deliberate traversal.
            Text(
                text = stringResource(R.string.journey_completed_title),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.Text,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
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
    }
}
