package com.hcmus.campusnav.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
 * SCREEN 6 — Journey Complete Screen ("Hoàn thành lộ trình")
 *
 * Reports the end of the rehearsal sequence, not physical arrival.
 * The app has no live-position verification.
 */
@Composable
fun JourneyCompleteScreen(
    destinationPoi: PoiSummary?,
    totalSteps: Int,
    onFinish: () -> Unit,
    onStartNewJourney: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
) {
    val palette = MaterialTheme.voicePalette
    val destName = destinationPoi?.nameVi ?: stringResource(R.string.route_destination_label)
    val completionPaneTitle = stringResource(R.string.journey_arrival_message, destName)
    val scrollState = rememberScrollState()
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    // N5: System Back on the completion screen must not reset immediately.
    // Show a confirmation dialog so the user can review the summary first.
    BackHandler(enabled = isActive) {
        showResetDialog = true
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .semantics { paneTitle = completionPaneTitle },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = rememberResponsiveMaxWidth())
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Context-first composition: heading, destination, and summary are
            // composed before the actions so TalkBack traverses context first,
            // while the actions sit cleanly below without overlapping at 200% font.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
            ) {
                // Overline Badge
                Text(
                    text = stringResource(R.string.journey_completed_overline),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    ),
                    color = palette.Accent,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(24.dp))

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

                // Main Title uses approved rehearsal-completion wording.
                Text(
                    text = stringResource(R.string.journey_completed_title),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 32.sp,
                        lineHeight = 40.sp,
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
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = palette.Accent,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(16.dp))

                // Summary description
                Text(
                    text = stringResource(R.string.journey_completed_summary, totalSteps),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                    ),
                    color = palette.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            // Bottom actions are visually anchored below the scrollable context.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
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

        // N5 completion reset confirmation dialog.
        if (showResetDialog) {
            AlertDialog(
                onDismissRequest = { showResetDialog = false },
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
                            showResetDialog = false
                            onBack()
                        },
                        isPrimary = true,
                        height = 48.dp,
                    )
                },
                dismissButton = {
                    VoiceNavButton(
                        text = stringResource(R.string.reset_route_cancel),
                        onClick = { showResetDialog = false },
                        isPrimary = false,
                        height = 48.dp,
                    )
                },
                containerColor = palette.Surface,
                shape = RoundedCornerShape(14.dp),
            )
        }
    }
}
