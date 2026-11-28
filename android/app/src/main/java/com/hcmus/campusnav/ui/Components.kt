package com.hcmus.campusnav.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.navigation.RouteResultDto
import com.hcmus.campusnav.navigation.RouteStepDto
import com.hcmus.campusnav.state.EngineStatus
import com.hcmus.campusnav.state.JourneyState
import java.util.Locale

@Composable
fun ProvenanceBanner(provenance: String) {
    val backgroundColor = when (provenance) {
        "synthetic" -> MaterialTheme.colorScheme.errorContainer
        "surveyed" -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = when (provenance) {
        "synthetic" -> MaterialTheme.colorScheme.onErrorContainer
        "surveyed" -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val text = when (provenance) {
        "synthetic" -> stringResource(R.string.synthetic_banner)
        "surveyed" -> stringResource(R.string.surveyed_banner)
        else -> stringResource(R.string.unknown_banner)
    }

    Surface(
        color = backgroundColor,
        contentColor = contentColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
fun SectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
fun EngineStatusCard(
    state: JourneyState,
    onRetry: () -> Unit,
) {
    val statusText = when (state.engineStatus) {
        EngineStatus.STARTING -> stringResource(R.string.engine_status_loading)
        EngineStatus.READY -> stringResource(R.string.engine_status_ready)
        EngineStatus.UNAVAILABLE -> stringResource(R.string.engine_status_unavailable)
        EngineStatus.ERROR -> stringResource(R.string.engine_status_error)
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.isLoading || state.engineStatus == EngineStatus.STARTING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.semantics {
                        liveRegion = LiveRegionMode.Polite
                    },
                )
            }

            if (state.engineStatus == EngineStatus.READY) {
                Text(
                    text = "${stringResource(R.string.data_source_label)}: ${state.dataLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "${stringResource(R.string.data_provenance_label)}: ${state.provenance}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "${stringResource(R.string.cost_policy_label)}: ${state.costPolicy}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            if (state.engineStatus == EngineStatus.ERROR ||
                state.engineStatus == EngineStatus.UNAVAILABLE
            ) {
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.retry))
                }
            }
        }
    }
}

@Composable
fun PoiSelectionSection(
    state: JourneyState,
    onSelectOrigin: (String) -> Unit,
    onSelectDestination: (String) -> Unit,
    onSwapEndpoints: () -> Unit = {},
) {
    if (state.pois.isEmpty()) {
        Text(
            text = stringResource(R.string.no_pois),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
        )
        return
    }

    var activePickerTarget by remember { mutableStateOf<PoiSelectionTarget?>(null) }
    val isEnabled = state.engineStatus == EngineStatus.READY && !state.isLoading
    val canSwap = isEnabled &&
        state.originId != null &&
        state.destinationId != null &&
        state.originId != state.destinationId

    val selectedOrigin = state.pois.firstOrNull { it.id == state.originId }
    val selectedDest = state.pois.firstOrNull { it.id == state.destinationId }

    val swapDescription = if (canSwap) {
        stringResource(R.string.swap_endpoints)
    } else {
        "${stringResource(R.string.swap_endpoints)}. ${stringResource(R.string.swap_disabled_hint)}"
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Origin Selector
        PoiSelectorButton(
            label = stringResource(R.string.origin_label),
            poi = selectedOrigin,
            target = PoiSelectionTarget.ORIGIN,
            enabled = isEnabled,
            onClick = { activePickerTarget = PoiSelectionTarget.ORIGIN },
        )

        // Swap Action Button (Centered)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            FilledTonalIconButton(
                onClick = onSwapEndpoints,
                enabled = canSwap,
                modifier = Modifier
                    .size(48.dp)
                    .semantics {
                        contentDescription = swapDescription
                    },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_swap_vert),
                    contentDescription = null,
                    tint = if (canSwap) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                    },
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        // Destination Selector
        PoiSelectorButton(
            label = stringResource(R.string.destination_label),
            poi = selectedDest,
            target = PoiSelectionTarget.DESTINATION,
            enabled = isEnabled,
            onClick = { activePickerTarget = PoiSelectionTarget.DESTINATION },
        )
    }

    // Modal Bottom Sheet for Accessible POI Selection
    activePickerTarget?.let { target ->
        PoiPickerBottomSheet(
            target = target,
            pois = state.pois,
            selectedId = if (target == PoiSelectionTarget.ORIGIN) state.originId else state.destinationId,
            onSelect = { id ->
                if (target == PoiSelectionTarget.ORIGIN) {
                    onSelectOrigin(id)
                } else {
                    onSelectDestination(id)
                }
            },
            onDismiss = { activePickerTarget = null },
        )
    }
}

@Composable
private fun PoiSelectorButton(
    label: String,
    poi: PoiSummary?,
    target: PoiSelectionTarget,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val poiName = poi?.nameVi ?: stringResource(R.string.choose_poi)
    val accessibleDescription = "$label: $poiName"

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(
                width = 1.dp,
                color = if (poi != null) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .semantics {
                    contentDescription = accessibleDescription
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    painter = painterResource(
                        if (target == PoiSelectionTarget.ORIGIN) {
                            R.drawable.ic_origin_marker
                        } else {
                            R.drawable.ic_dest_marker
                        },
                    ),
                    contentDescription = null,
                    tint = if (target == PoiSelectionTarget.ORIGIN) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.tertiary
                    },
                    modifier = Modifier.size(24.dp),
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clearAndSetSemantics { },
                ) {
                    Text(
                        text = poiName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (poi != null) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (poi != null) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    if (poi != null && poi.zone.isNotBlank()) {
                        Text(
                            text = poi.zone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FindRouteButton(
    state: JourneyState,
    onFindRoute: () -> Unit,
) {
    val buttonDescription = when {
        state.isLoading -> stringResource(R.string.loading)
        state.canFindRoute -> stringResource(R.string.find_route)
        state.originId == null || state.destinationId == null -> "${stringResource(R.string.find_route)}. ${stringResource(R.string.find_route_disabled_hint)}"
        state.originId == state.destinationId -> "${stringResource(R.string.find_route)}. ${stringResource(R.string.swap_disabled_hint)}"
        else -> stringResource(R.string.find_route)
    }

    Button(
        onClick = onFindRoute,
        enabled = state.canFindRoute,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics {
                contentDescription = buttonDescription
            },
    ) {
        if (state.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(Modifier.size(8.dp))
        }
        Text(
            text = if (state.isLoading) stringResource(R.string.loading) else stringResource(R.string.find_route),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
fun ErrorCard(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                liveRegion = LiveRegionMode.Assertive
            },
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.error_heading),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
fun SafetyNoteCard() {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.not_safe_note),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
        )
    }
}

/**
 * Provenance and safety information for the active route-rehearsal flow.
 *
 * Provenance is static text; it is not a live region and it is not an error.
 * The safety limitation is shown separately with caution treatment.
 */
@Composable
fun ProvenanceInfo(
    dataLabel: String,
    provenance: String,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.voicePalette
    val containerColor: Color
    val contentColor: Color
    val borderColor: Color
    val bannerText: String
    when (provenance) {
        "surveyed" -> {
            containerColor = palette.CautionContainer
            contentColor = palette.OnCautionContainer
            borderColor = palette.CautionBorder
            bannerText = stringResource(R.string.surveyed_banner)
        }
        "synthetic" -> {
            containerColor = palette.InfoContainer
            contentColor = palette.OnInfoContainer
            borderColor = palette.InfoBorder
            bannerText = stringResource(R.string.synthetic_banner)
        }
        else -> {
            containerColor = palette.Raised
            contentColor = palette.Muted
            borderColor = palette.ControlOutline
            bannerText = stringResource(R.string.unknown_banner)
        }
    }
    val label = dataLabel.ifBlank { bannerText }

    Surface(
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                ),
            )
            if (label != bannerText) {
                Text(
                    text = bannerText,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
fun SafetyNote(modifier: Modifier = Modifier) {
    val palette = MaterialTheme.voicePalette
    Surface(
        color = palette.Surface,
        contentColor = palette.Muted,
        border = BorderStroke(1.dp, palette.CautionBorder),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.not_safe_note),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

@Composable
fun RouteSummaryCard(
    route: RouteResultDto,
    state: JourneyState? = null,
    largeText: Boolean,
) {
    val originName = state?.originPoi?.nameVi
    val destName = state?.destinationPoi?.nameVi
    val endpointsLabel = if (originName != null && destName != null) {
        "$originName → $destName (${route.originId} → ${route.destinationId})"
    } else {
        "${route.originId} → ${route.destinationId}"
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.route_heading),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = route.messageVi,
                style = if (largeText) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.bodyLarge
                },
                modifier = Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                },
            )
            Text(
                text = endpointsLabel,
                style = if (largeText) {
                    MaterialTheme.typography.titleLarge
                } else {
                    MaterialTheme.typography.bodyLarge
                },
                fontWeight = FontWeight.SemiBold,
            )
            if (route.ok) {
                Text(
                    text = stringResource(R.string.route_step_count, route.steps.size),
                    style = if (largeText) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = stringResource(
                        R.string.route_distance,
                        formatNumber(route.totalDistanceM),
                    ),
                    style = if (largeText) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                )
                Text(
                    text = stringResource(
                        R.string.route_cost,
                        formatNumber(route.totalCost),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "${stringResource(R.string.cost_policy_label)}: ${route.costPolicy}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "${stringResource(R.string.data_provenance_label)}: ${route.dataProvenance}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
fun StepControls(
    state: JourneyState,
    onPreviousStep: () -> Unit,
    onNextStep: () -> Unit,
    onResetRoute: () -> Unit,
) {
    val steps = state.route?.steps.orEmpty()
    if (steps.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Arrival / Completion Banner when at final step
        if (state.isJourneyCompleted) {
            val destinationName = state.destinationPoi?.nameVi ?: state.destinationId.orEmpty()
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                    },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.journey_arrival_heading),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.journey_arrival_message, destinationName),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(
                R.string.step_progress,
                (state.currentStepIndex + 1).coerceAtMost(steps.size),
                steps.size,
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onPreviousStep,
                enabled = state.currentStepIndex > 0,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.previous_step))
            }
            OutlinedButton(
                onClick = onNextStep,
                enabled = state.currentStepIndex < steps.lastIndex,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.next_step))
            }
        }
        OutlinedButton(
            onClick = onResetRoute,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.reset_route))
        }
    }
}

@Composable
fun StepCard(
    step: RouteStepDto,
    selected: Boolean,
    largeText: Boolean,
) {
    val currentLabel = stringResource(R.string.current_step)
    val arrivalCueLabel = if (step.isArrivalCue) stringResource(R.string.arrival_cue_badge) else ""
    val stepText = buildString {
        append("Bước ${step.stepNumber}. ${step.instructionVi}.")
        if (step.distanceM > 0.0) {
            append(" ${formatNumber(step.distanceM)} mét.")
        }
        if (step.isArrivalCue) {
            append(" $arrivalCueLabel.")
        }
        if (step.landmarkTexts.isNotEmpty()) {
            append(" ${step.landmarkTexts.joinToString(", ")}.")
        }
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
        ),
        border = if (selected) {
            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {
                contentDescription = if (selected) "$stepText $currentLabel" else stepText
            },
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Bước ${step.stepNumber}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                if (step.isArrivalCue) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.arrival_cue_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Text(
                text = step.instructionVi,
                style = if (largeText) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.bodyLarge
                },
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            if (step.distanceM > 0.0) {
                Text(
                    text = "${formatNumber(step.distanceM)} m",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            if (step.landmarkTexts.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.landmarks_label, step.landmarkTexts.joinToString(", ")),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
fun ProvisionalNotesCard(notes: List<String>) {
    if (notes.isEmpty()) return

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.provisional_notes_heading),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            notes.forEach { note ->
                Text(
                    text = "• $note",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
fun TechnicalDetailsCard(
    state: JourneyState,
    route: RouteResultDto?,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.details_heading),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text("Engine: Python Navigation Core", style = MaterialTheme.typography.bodySmall)
            Text("Data: ${state.dataLabel}", style = MaterialTheme.typography.bodySmall)
            Text("Provenance: ${state.provenance}", style = MaterialTheme.typography.bodySmall)
            Text("Cost policy: ${state.costPolicy}", style = MaterialTheme.typography.bodySmall)
            if (route != null) {
                Text("Route status: ${route.status}", style = MaterialTheme.typography.bodySmall)
                Text("Route cost policy: ${route.costPolicy}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

private fun formatNumber(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
}
