package com.hcmus.campusnav.ui

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
 * Deliberately minimal: the screen shows the journey title, the two
 * endpoints, dataset provenance and safety context, the current route
 * readiness, and the two decisions the user can make.
 *
 * The primary action is enabled only for a READY route. Loading, failed,
 * empty, invalid, and stale routes can never enter step guidance.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun RouteConfirmationScreen(
    originPoi: PoiSummary?,
    destinationPoi: PoiSummary?,
    routeReadiness: RouteReadiness,
    errorMessage: String?,
    dataLabel: String = "",
    provenance: String = "",
    onStartGuidance: () -> Unit,
    onChooseAgain: () -> Unit,
    modifier: Modifier = Modifier,
    routeOriginId: String? = null,
    routeDestinationId: String? = null,
    canRetryRoute: Boolean = false,
    onRetryRoute: (() -> Unit)? = null,
    showReadyStatus: Boolean = false,
    isActive: Boolean = true,
) {
    val palette = MaterialTheme.voicePalette
    val reduceMotion = rememberShouldReduceMotion()
    val navSharedScope = LocalNavSharedTransitionScope.current
    val navAnimatedScope = LocalNavAnimatedVisibilityScope.current
    val scrollState = rememberScrollState()

    val originName = originPoi?.nameVi ?: stringResource(R.string.route_origin_label)
    val destName = destinationPoi?.nameVi ?: stringResource(R.string.route_destination_label)

    val originDescription = stringResource(R.string.route_origin_description, originName)
    val destinationDescription = stringResource(R.string.route_destination_description, destName)
    val routeSummaryDescription = "$originDescription. $destinationDescription"
    val startDescription = stringResource(R.string.start_navigation_description, originName, destName)
    val chooseAgainDescription = stringResource(R.string.choose_again_description)
    val paneTitleText = stringResource(
        R.string.route_confirmation_pane_title,
        originName,
        destName,
    )

    val hasValidEndpoints = originPoi != null &&
        destinationPoi != null &&
        originPoi.id != destinationPoi.id
    val routeMatchesEndpoints = (routeOriginId == null || routeOriginId == originPoi?.id) &&
        (routeDestinationId == null || routeDestinationId == destinationPoi?.id)
    val effectiveReadiness = if (
        routeReadiness == RouteReadiness.READY &&
        (!hasValidEndpoints || !routeMatchesEndpoints)
    ) {
        RouteReadiness.INVALID
    } else {
        routeReadiness
    }
    val canStart = hasValidEndpoints &&
        routeMatchesEndpoints &&
        effectiveReadiness == RouteReadiness.READY
    var hasTriggeredStart by remember(isActive, originPoi?.id, destinationPoi?.id, effectiveReadiness) {
        mutableStateOf(false)
    }

    val isError = effectiveReadiness == RouteReadiness.FAILED ||
        effectiveReadiness == RouteReadiness.EMPTY ||
        effectiveReadiness == RouteReadiness.INVALID

    val statusText = when (effectiveReadiness) {
        RouteReadiness.IDLE -> stringResource(R.string.route_status_idle)
        RouteReadiness.LOADING -> stringResource(R.string.route_status_loading)
        RouteReadiness.READY -> stringResource(R.string.route_status_ready)
        RouteReadiness.FAILED -> errorMessage?.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.route_status_failed)
        RouteReadiness.EMPTY -> stringResource(R.string.route_status_empty)
        RouteReadiness.INVALID -> stringResource(R.string.route_status_invalid)
    }
    val showStatusRow = effectiveReadiness != RouteReadiness.READY || showReadyStatus
    val showRetryAction = canRetryRoute &&
        onRetryRoute != null &&
        effectiveReadiness != RouteReadiness.READY &&
        effectiveReadiness != RouteReadiness.LOADING

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .then(if (isActive) Modifier.semantics { paneTitle = paneTitleText } else Modifier),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = rememberResponsiveMaxWidth())
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            VoiceNavHeader(
                title = stringResource(R.string.route_confirmation_title),
                titleSemantics = false,
            )

            // Scrollable context area is composed before the bottom actions so
            // TalkBack traverses endpoints, provenance, safety, and status first.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(top = 20.dp),
            ) {
                // One coherent route-summary node.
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
                        shape = MaterialTheme.shapes.large,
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
                                    .background(palette.ControlOutline),
                            )

                            RouteEndpointRow(
                                iconRes = R.drawable.ic_dest_marker,
                                label = stringResource(R.string.route_destination_label),
                                name = destName,
                                description = destinationDescription,
                                nameModifier = if (destinationPoi != null) {
                                    Modifier.sharedPoiNameBounds(
                                        sharedScope = navSharedScope,
                                        animatedScope = navAnimatedScope,
                                        key = RoutePoiMorphKey(VoiceInputTarget.DESTINATION, destinationPoi.id),
                                        reduceMotion = reduceMotion,
                                    )
                                } else {
                                    Modifier
                                },
                            )
                        }
                    }

                }

                // Dataset provenance and safety limitation must be visible and
                // accessible before the user starts guidance.
                if (provenance == "surveyed") {
                    if (!isError && effectiveReadiness != RouteReadiness.READY) SafetyNote()
                } else {
                    ProvenanceInfo(dataLabel = dataLabel, provenance = provenance)
                }

                // Status row with a stable leading spinner slot.
                if (showStatusRow) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(18.dp)) {
                            if (effectiveReadiness == RouteReadiness.LOADING) {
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
                                fontWeight = if (isError || effectiveReadiness == RouteReadiness.READY) {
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

            // Bottom actions remain visually anchored below the content.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                VoiceNavButton(
                    text = stringResource(R.string.start_navigation_action),
                    onClick = {
                        if (!isActive || !canStart || hasTriggeredStart) return@VoiceNavButton
                        hasTriggeredStart = true
                        onStartGuidance()
                    },
                    enabled = canStart && !hasTriggeredStart,
                    isPrimary = true,
                    contentDescription = startDescription,
                    leadingIcon = R.drawable.ic_direction_straight,
                )

                if (showRetryAction) {
                    VoiceNavButton(
                        text = stringResource(R.string.retry),
                        onClick = {
                            if (isActive) onRetryRoute?.invoke()
                        },
                        isPrimary = false,
                    )
                }

                VoiceNavButton(
                    text = stringResource(R.string.choose_again_action),
                    onClick = {
                        if (isActive) onChooseAgain()
                    },
                    isPrimary = false,
                    contentDescription = chooseAgainDescription,
                )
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
    nameModifier: Modifier = Modifier,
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
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.Text,
                modifier = nameModifier,
            )
        }
    }
}
