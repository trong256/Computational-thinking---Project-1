package com.hcmus.campusnav.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.PoiSummary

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
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.voicePalette
    val focusManager = LocalFocusManager.current
    var searchQuery by remember { mutableStateOf("") }
    var currentSelection by remember { mutableStateOf(selectedId) }
    var confirmationPoi by remember { mutableStateOf<PoiSummary?>(null) }

    val titleText = if (target == VoiceInputTarget.ORIGIN) {
        stringResource(R.string.select_origin_title)
    } else {
        stringResource(R.string.select_destination_title)
    }
    val confirmationPaneTitle = stringResource(R.string.poi_confirmation_pane_title)

    // From the confirmation state, system Back returns to the list instead of
    // leaving the picker. The parent BackHandler still handles the list state.
    BackHandler(enabled = confirmationPoi != null) {
        confirmationPoi = null
    }

    val filteredPois = remember(searchQuery, pois) {
        if (searchQuery.isBlank()) {
            pois
        } else {
            pois.filter { poi -> VietnameseTextMatcher.matches(searchQuery, poi) }
        }
    }

    val groupedPois = remember(filteredPois) {
        filteredPois.groupBy { poi ->
            if (poi.zone.isNotBlank()) poi.zone else "ĐỊA ĐIỂM TRONG KHUÔN VIÊN"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            // Mark the confirmation state as a pane change so TalkBack can
            // start at the first control instead of treating it as an
            // in-place list update.
            .semantics {
                if (confirmationPoi != null) {
                    paneTitle = confirmationPaneTitle
                }
            }
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        VoiceNavHeader(
            title = titleText,
            titleSemantics = confirmationPoi == null,
        )

        val selectedPoi = confirmationPoi
        if (selectedPoi != null) {
            SelectedPoiConfirmation(
                poi = selectedPoi,
                onConfirm = { onSelect(selectedPoi.id) },
                onChooseAgain = {
                    confirmationPoi = null
                },
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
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
                    unfocusedBorderColor = palette.BorderDivider,
                    focusedContainerColor = palette.Surface,
                    unfocusedContainerColor = palette.Surface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            )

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
                                when {
                                    isOtherEndpoint -> append(". $otherEndpointLabel")
                                    isSelected -> append(". $selectedStateLabel")
                                }
                            }

                            val containerColor = if (isSelected) palette.Raised else palette.Surface
                            val border = if (isSelected) {
                                BorderStroke(2.dp, palette.Accent)
                            } else {
                                BorderStroke(1.dp, palette.BorderDivider.copy(alpha = 0.5f))
                            }

                            Surface(
                                onClick = {
                                    if (!isOtherEndpoint) {
                                        currentSelection = poi.id
                                        confirmationPoi = poi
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
                                            },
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
                                                isSelected -> selectedStateLabel
                                                poi.zone.isNotBlank() -> poi.zone
                                                else -> "Khuôn viên"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isSelected) palette.Accent else palette.Muted,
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

@Composable
private fun SelectedPoiConfirmation(
    poi: PoiSummary,
    onConfirm: () -> Unit,
    onChooseAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.voicePalette

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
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
