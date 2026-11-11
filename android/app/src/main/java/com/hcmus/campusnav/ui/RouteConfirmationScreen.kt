package com.hcmus.campusnav.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.navigation.RouteResultDto

/**
 * SCREEN 4 — Route Confirmation Screen ("Xác nhận hành trình")
 *
 * Requirements:
 * - Shows origin and destination clearly with "Thay đổi" actions.
 * - Displays total distance (m) and total steps.
 * - Shows route stops / landmark preview.
 * - Primary action button: "Bắt đầu hướng dẫn".
 */
@Composable
fun RouteConfirmationScreen(
    originPoi: PoiSummary?,
    destinationPoi: PoiSummary?,
    route: RouteResultDto?,
    isLoading: Boolean,
    onChangeOrigin: () -> Unit,
    onChangeDestination: () -> Unit,
    onStartGuidance: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.voicePalette
    val scrollState = rememberScrollState()

    val totalDistanceM = route?.totalDistanceM ?: 0.0
    val totalSteps = route?.steps?.size ?: 0
    val originName = originPoi?.nameVi ?: "Điểm xuất phát"
    val destName = destinationPoi?.nameVi ?: "Điểm đến"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState),
        ) {
            VoiceNavHeader(
                title = stringResource(R.string.route_confirmation_title),
                onBack = onBack,
            )

            Spacer(Modifier.height(16.dp))

            // Origin & Destination Card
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
                    // Origin Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                                painter = painterResource(R.drawable.ic_origin_marker),
                                contentDescription = null,
                                tint = palette.Accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Điểm xuất phát",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.Muted,
                            )
                            Text(
                                text = originName,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = palette.Text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Text(
                            text = "Thay đổi",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = palette.Accent,
                            modifier = Modifier
                                .clickable(onClick = onChangeOrigin)
                                .padding(8.dp)
                                .semantics {
                                    role = Role.Button
                                    this.heading()
                                },
                        )
                    }

                    // Route connector vertical line
                    Box(
                        modifier = Modifier
                            .padding(start = 17.dp)
                            .width(2.dp)
                            .height(24.dp)
                            .background(palette.BorderDivider),
                    )

                    // Destination Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                                painter = painterResource(R.drawable.ic_dest_marker),
                                contentDescription = null,
                                tint = palette.Accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Điểm đến",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.Muted,
                            )
                            Text(
                                text = destName,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = palette.Text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Text(
                            text = "Thay đổi",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = palette.Accent,
                            modifier = Modifier
                                .clickable(onClick = onChangeDestination)
                                .padding(8.dp)
                                .semantics {
                                    role = Role.Button
                                    this.heading()
                                },
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Key Route Metrics Banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.Surface,
                border = BorderStroke(1.dp, palette.BorderDivider),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (route != null) "${totalDistanceM.toInt()} m" else if (isLoading) "…" else "--",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = palette.Text,
                        )
                        Text(
                            text = "Quãng đường",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.Muted,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(44.dp)
                            .background(palette.BorderDivider),
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (route != null) "$totalSteps" else if (isLoading) "…" else "--",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = palette.Text,
                        )
                        Text(
                            text = "Bước chỉ dẫn",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.Muted,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Route Timeline / Stops Preview
            if (route != null && route.steps.isNotEmpty()) {
                Text(
                    text = "Tuyến đi qua",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = palette.Text,
                    modifier = Modifier.semantics { heading() },
                )

                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    route.steps.forEachIndexed { index, step ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (index == 0 || index == route.steps.lastIndex) palette.Accent else palette.Raised),
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = if (index == 0 || index == route.steps.lastIndex) palette.OnAccent else palette.Text,
                                )
                            }

                            Text(
                                text = step.instructionVi,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.Text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )

                            if (step.distanceM > 0) {
                                Text(
                                    text = "${step.distanceM.toInt()}m",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.Muted,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Action Button
        Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.height(16.dp))
            VoiceNavButton(
                text = if (isLoading) "Đang tìm tuyến…" else stringResource(R.string.start_navigation_action),
                onClick = onStartGuidance,
                enabled = !isLoading,
                isPrimary = true,
            )
        }
    }
}
