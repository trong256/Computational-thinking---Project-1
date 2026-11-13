package com.hcmus.campusnav.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.state.RouteReadiness

/**
 * SCREEN 4 — Route Confirmation Screen ("Xác nhận hành trình")
 *
 * Deliberately minimal: the screen shows only the journey title, the two
 * endpoints, the current route readiness, and the two decisions the user can
 * make. Route metrics and the step preview belong to step guidance.
 *
 * The primary action is enabled only for a READY route. Loading, failed,
 * empty, invalid, and stale routes can never enter step guidance.
 */
@Composable
fun RouteConfirmationScreen(
    originPoi: PoiSummary?,
    destinationPoi: PoiSummary?,
    routeReadiness: RouteReadiness,
    errorMessage: String?,
    onStartGuidance: () -> Unit,
    onChooseAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.voicePalette

    val originName = originPoi?.nameVi ?: stringResource(R.string.route_origin_label)
    val destName = destinationPoi?.nameVi ?: stringResource(R.string.route_destination_label)

    val originDescription = stringResource(R.string.route_origin_description, originName)
    val destinationDescription = stringResource(R.string.route_destination_description, destName)
    val routeInstructions = stringResource(R.string.route_confirmation_instructions)
    val routeSummaryDescription = "$originDescription. $destinationDescription. $routeInstructions"
    val startDescription = stringResource(R.string.start_navigation_description, originName, destName)
    val chooseAgainDescription = stringResource(R.string.choose_again_description)
    val paneTitleText = stringResource(
        R.string.route_confirmation_pane_title,
        originName,
        destName,
    )

    val isError = routeReadiness == RouteReadiness.FAILED ||
        routeReadiness == RouteReadiness.EMPTY ||
        routeReadiness == RouteReadiness.INVALID

    val statusText = when (routeReadiness) {
        RouteReadiness.IDLE -> stringResource(R.string.route_status_idle)
        RouteReadiness.LOADING -> stringResource(R.string.route_status_loading)
        RouteReadiness.READY -> stringResource(R.string.route_status_ready)
        RouteReadiness.FAILED -> errorMessage?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.route_status_failed)
        RouteReadiness.EMPTY -> stringResource(R.string.route_status_empty)
        RouteReadiness.INVALID -> stringResource(R.string.route_status_invalid)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .semantics { paneTitle = paneTitleText }
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        VoiceNavHeader(
            title = stringResource(R.string.route_confirmation_title),
            titleSemantics = false,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            // Primary and recovery actions are composed first so they are the
            // first accessible controls in this state. They stay visually
            // anchored at the bottom.
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                VoiceNavButton(
                    text = stringResource(R.string.start_navigation_action),
                    onClick = onStartGuidance,
                    enabled = routeReadiness == RouteReadiness.READY,
                    isPrimary = true,
                    contentDescription = startDescription,
                )

                VoiceNavButton(
                    text = stringResource(R.string.choose_again_action),
                    onClick = onChooseAgain,
                    isPrimary = false,
                    contentDescription = chooseAgainDescription,
                )
            }

            // Static route information stays reachable by normal forward
            // traversal after the actions, and the status remains a live
            // region for actual readiness changes.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(bottom = 132.dp),
            ) {
                // One coherent route-summary node. Status remains a separate
                // live region; actions are outside this group and precede it.
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearAndSetSemantics {
                            contentDescription = routeSummaryDescription
                        },
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.Surface,
                        border = BorderStroke(1.dp, palette.BorderDivider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            RouteEndpointRow(
                                iconRes = R.drawable.ic_origin_marker,
                                label = stringResource(R.string.route_origin_label),
                                name = originName,
                                description = originDescription,
                            )

                            // Route connector vertical line
                            Box(
                                modifier = Modifier
                                    .padding(start = 17.dp)
                                    .width(2.dp)
                                    .height(24.dp)
                                    .background(palette.BorderDivider),
                            )

                            RouteEndpointRow(
                                iconRes = R.drawable.ic_dest_marker,
                                label = stringResource(R.string.route_destination_label),
                                name = destName,
                                description = destinationDescription,
                            )
                        }
                    }

                    Text(
                        text = routeInstructions,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = palette.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Keep the leading slot stable so the status Text node is
                    // not recreated when loading ends; its live region must
                    // announce the READY or failure message exactly once.
                    Box(modifier = Modifier.size(18.dp)) {
                        if (routeReadiness == RouteReadiness.LOADING) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = palette.Accent,
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = if (isError || routeReadiness == RouteReadiness.READY) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Normal
                            },
                        ),
                        color = if (isError) palette.Text else palette.Accent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics {
                            liveRegion = if (isError) {
                                LiveRegionMode.Assertive
                            } else {
                                LiveRegionMode.Polite
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RouteEndpointRow(
    iconRes: Int,
    label: String,
    name: String,
    description: String,
) {
    val palette = MaterialTheme.voicePalette

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(palette.Raised),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = palette.Accent,
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.Muted,
            )
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
