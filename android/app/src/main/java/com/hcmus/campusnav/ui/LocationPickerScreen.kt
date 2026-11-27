package com.hcmus.campusnav.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.DestinationAvailability
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.state.EngineStatus

/**
 * Full-screen accessible POI Location Picker.
 *
 * Activating a POI replaces the long list with a dedicated confirmation state.
 * The confirmation action is the first accessible node in that state, so a
 * TalkBack user reaches it without traversing the remaining POIs. The selected
 * name and zone are carried by the confirmation action itself, which avoids a
 * separate live announcement followed by the same information on focus.
 */
@Composable
fun LocationPickerScreen(
    target: VoiceInputTarget,
    pois: List<PoiSummary>,
    selectedId: String?,
    otherEndpointId: String?,
    onSelect: (String) -> Unit,
    engineStatus: EngineStatus = EngineStatus.READY,
    onRetryLoadCampus: () -> Unit = {},
    modifier: Modifier = Modifier,
    destinationStatuses: Map<String, DestinationAvailability> = emptyMap(),
) {
    val palette = MaterialTheme.voicePalette
    var showMap by rememberSaveable { mutableStateOf(false) }
    if (showMap) {
        AlertDialog(
            onDismissRequest = { showMap = false },
            title = { Text("Sơ đồ khuôn viên") },
            text = { Image(painterResource(R.drawable.campus_plan), "Sơ đồ các tòa nhà và hai cổng phụ", Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = { showMap = false }) { Text("Đóng") } },
        )
    }
    val focusManager = LocalFocusManager.current
    var searchQuery by rememberSaveable(target) { mutableStateOf("") }
    var currentSelection by rememberSaveable(target, selectedId) { mutableStateOf(selectedId) }
    var confirmationPoiId by rememberSaveable(target) { mutableStateOf<String?>(null) }
    val confirmationPoi = remember(confirmationPoiId, pois) {
        pois.firstOrNull { it.id == confirmationPoiId }
    }

    val titleText = if (target == VoiceInputTarget.ORIGIN) {
        stringResource(R.string.select_origin_title)
    } else {
        stringResource(R.string.select_destination_title)
    }
    val pickerPaneTitle = stringResource(R.string.choose_poi)
    val confirmationPaneTitle = stringResource(R.string.poi_confirmation_pane_title)

    // From the confirmation state, system Back returns to the list instead of
    // leaving the picker. The parent BackHandler still handles the list state.
    BackHandler(enabled = confirmationPoi != null) {
        confirmationPoiId = null
    }

    val filteredPois = remember(searchQuery, pois, target, destinationStatuses, otherEndpointId) {
        val matches = if (searchQuery.isBlank()) {
            pois
        } else {
            pois.filter { poi -> VietnameseTextMatcher.matches(searchQuery, poi) }
        }
        if (target == VoiceInputTarget.DESTINATION && destinationStatuses.isNotEmpty()) {
            matches.sortedWith(
                compareBy { poi ->
                    when {
                        poi.id == otherEndpointId -> 2
                        destinationStatuses[poi.id]?.reachable == true -> 0
                        else -> 1
                    }
                },
            )
        } else {
            matches
        }
    }

    val groupedPois = remember(filteredPois) {
        filteredPois.groupBy { poi ->
            if (poi.zone.isNotBlank()) poi.zone else "ĐỊA ĐIỂM TRONG KHUÔN VIÊN"
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .imePadding()
            // Distinguish picker and confirmation pane titles from the heading,
            // and announce confirmation entry as a pane change.
            .semantics {
                paneTitle = if (confirmationPoi != null) {
                    confirmationPaneTitle
                } else {
                    pickerPaneTitle
                }
            },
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
                title = titleText,
                titleSemantics = confirmationPoi == null,
            )
            if (confirmationPoi == null) {
                TextButton(onClick = { showMap = true }) { Text("Xem sơ đồ") }
            }

            val selectedPoi = confirmationPoi
            if (selectedPoi != null) {
                SelectedPoiConfirmation(
                    poi = selectedPoi,
                    onConfirm = { onSelect(selectedPoi.id) },
                    onChooseAgain = {
                        confirmationPoiId = null
                    },
                    modifier = Modifier.weight(1f),
                )
            } else {
            Spacer(Modifier.height(8.dp))

            if (pois.isEmpty()) {
                // Distinguish loading, error, and empty campus data; never show
                // an empty search field or list that could be mistaken for a
                // valid alternative.
                val statusText = when {
                    engineStatus == EngineStatus.STARTING -> stringResource(R.string.voice_engine_loading)
                    engineStatus == EngineStatus.ERROR || engineStatus == EngineStatus.UNAVAILABLE ->
                        stringResource(R.string.voice_engine_unavailable)
                    else -> stringResource(R.string.no_pois)
                }
                val showRetry = engineStatus != EngineStatus.STARTING

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.Text,
                        textAlign = TextAlign.Center,
                    )
                    if (showRetry) {
                        VoiceNavButton(
                            text = stringResource(R.string.retry),
                            onClick = onRetryLoadCampus,
                            isPrimary = false,
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = {
                        Text(
                            text = stringResource(R.string.search_poi_label),
                            color = palette.Muted,
                        )
                    },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_poi_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.Muted,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_search),
                            contentDescription = null,
                            tint = palette.Muted,
                            modifier = Modifier.size(24.dp),
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_close),
                                    contentDescription = stringResource(R.string.clear_search),
                                    tint = palette.Muted,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = palette.Text,
                        unfocusedTextColor = palette.Text,
                        focusedBorderColor = palette.Accent,
                        unfocusedBorderColor = palette.ControlOutline,
                        focusedContainerColor = palette.Surface,
                        unfocusedContainerColor = palette.Surface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                )

                if (target == VoiceInputTarget.DESTINATION && destinationStatuses.isNotEmpty()) {
                    val candidatePois = pois.filter { it.id != otherEndpointId }
                    val reachableCount = candidatePois.count {
                        destinationStatuses[it.id]?.reachable == true
                    }
                    val unavailableCount = (candidatePois.size - reachableCount).coerceAtLeast(0)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (reachableCount > 0) {
                            stringResource(
                                R.string.destination_availability_summary,
                                reachableCount,
                                unavailableCount,
                            )
                        } else {
                            stringResource(
                                R.string.destination_availability_none,
                                unavailableCount,
                            )
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = if (reachableCount > 0) palette.Accent else palette.Muted,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(Modifier.height(16.dp))

                if (filteredPois.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.no_matching_pois, searchQuery),
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.Muted,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        groupedPois.forEach { (zoneName, zonePois) ->
                            item(key = "header_$zoneName") {
                                Text(
                                    text = zoneName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = palette.Muted,
                                    modifier = Modifier
                                        .padding(top = 8.dp, bottom = 4.dp)
                                        .semantics { heading() },
                                )
                            }

                            items(
                                items = zonePois,
                                key = { it.id },
                            ) { poi ->
                                val isSelected = poi.id == currentSelection
                                val isOtherEndpoint = poi.id == otherEndpointId
                                val selectedStateLabel = stringResource(R.string.poi_selected_state)
                                val availability = if (
                                    target == VoiceInputTarget.DESTINATION && !isOtherEndpoint
                                ) {
                                    destinationStatuses[poi.id]
                                } else {
                                    null
                                }
                                val availabilityLabel = availability?.let { status ->
                                    if (status.reachable) {
                                        stringResource(
                                            R.string.destination_available_badge,
                                            status.stepCount,
                                        )
                                    } else {
                                        stringResource(R.string.destination_unavailable_badge)
                                    }
                                }

                                val otherEndpointLabel = if (target == VoiceInputTarget.ORIGIN) {
                                    "Điểm đến hiện tại"
                                } else {
                                    "Điểm xuất phát hiện tại"
                                }

                                val accessibleName = buildString {
                                    append(poi.nameVi)
                                    if (poi.zone.isNotBlank()) {
                                        append(", ${poi.zone}")
                                    }
                                    if (!availabilityLabel.isNullOrBlank()) {
                                        append(", $availabilityLabel")
                                    }
                                    when {
                                        isOtherEndpoint -> append(". $otherEndpointLabel")
                                        isSelected -> append(". $selectedStateLabel")
                                    }
                                }

                                val containerColor = if (isSelected) palette.Raised else palette.Surface
                                val border = if (isSelected) {
                                    BorderStroke(2.dp, palette.Accent)
                                } else {
                                    BorderStroke(1.dp, palette.ControlOutline.copy(alpha = 0.75f))
                                }

                                Surface(
                                    onClick = {
                                        if (!isOtherEndpoint) {
                                            currentSelection = poi.id
                                            confirmationPoiId = poi.id
                                        }
                                    },
                                    enabled = !isOtherEndpoint,
                                    shape = RoundedCornerShape(14.dp),
                                    color = containerColor,
                                    border = border,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 72.dp)
                                        .semantics {
                                            role = Role.RadioButton
                                            selected = isSelected
                                            contentDescription = accessibleName
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        Icon(
                                            painter = painterResource(
                                                if (target == VoiceInputTarget.ORIGIN) {
                                                    R.drawable.ic_origin_marker
                                                } else {
                                                    R.drawable.ic_dest_marker
                                                }
                                            ),
                                            contentDescription = null,
                                            tint = if (isSelected) palette.Accent else palette.Muted,
                                            modifier = Modifier.size(24.dp),
                                        )

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = poi.nameVi,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontSize = 17.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = if (isOtherEndpoint) palette.Muted else palette.Text,
                                            )
                                            Text(
                                                text = when {
                                                    isOtherEndpoint -> otherEndpointLabel
                                                    isSelected && !availabilityLabel.isNullOrBlank() ->
                                                        "$selectedStateLabel · $availabilityLabel"
                                                    isSelected -> selectedStateLabel
                                                    poi.zone.isNotBlank() && !availabilityLabel.isNullOrBlank() ->
                                                        "${poi.zone} · $availabilityLabel"
                                                    !availabilityLabel.isNullOrBlank() -> availabilityLabel
                                                    poi.zone.isNotBlank() -> poi.zone
                                                    else -> "Khuôn viên"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = when {
                                                    isSelected -> palette.Accent
                                                    availability?.reachable == true -> palette.Accent
                                                    else -> palette.Muted
                                                },
                                            )
                                        }

                                        if (isSelected) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_check),
                                                contentDescription = null,
                                                tint = palette.Accent,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun SelectedPoiConfirmation(
    poi: PoiSummary,
    onConfirm: () -> Unit,
    onChooseAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.voicePalette
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(top = 8.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.Raised,
            border = BorderStroke(2.dp, palette.Accent),
            modifier = Modifier
                .fillMaxWidth()
                // The live status above is the accessible selected-place
                // announcement; this card is the visual counterpart.
                .clearAndSetSemantics { },
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = palette.Accent,
                    modifier = Modifier.size(28.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.selected_poi_heading),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.Muted,
                    )
                    Text(
                        text = poi.nameVi,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = palette.Text,
                    )
                    if (poi.zone.isNotBlank()) {
                        Text(
                            text = poi.zone,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.Muted,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        VoiceNavButton(
            text = stringResource(R.string.confirm_point_action),
            onClick = onConfirm,
            isPrimary = true,
            contentDescription = if (poi.zone.isNotBlank()) {
                stringResource(
                    R.string.confirm_point_zone_description,
                    poi.nameVi,
                    poi.zone,
                )
            } else {
                stringResource(R.string.confirm_point_description, poi.nameVi)
            },
        )

        Spacer(Modifier.height(12.dp))

        VoiceNavButton(
            text = stringResource(R.string.select_another_poi_action),
            onClick = onChooseAgain,
            isPrimary = false,
        )
    }
}
