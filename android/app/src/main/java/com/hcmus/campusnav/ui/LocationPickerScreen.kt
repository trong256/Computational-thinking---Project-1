package com.hcmus.campusnav.ui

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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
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
 * Full-screen accessible POI Location Picker
 *
 * Replaces the modal bottom sheet with a dedicated full-screen layout:
 * - Search bar with instant VietnameseTextMatcher filtering
 * - Clear grouping by campus zones / categories
 * - Visual selection highlight with 2dp accent border and checkmark
 * - Persistent "Dùng điểm này" bottom action button
 */
@Composable
fun LocationPickerScreen(
    target: VoiceInputTarget,
    pois: List<PoiSummary>,
    selectedId: String?,
    otherEndpointId: String?,
    onSelect: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.voicePalette
    val focusManager = LocalFocusManager.current
    var searchQuery by remember { mutableStateOf("") }
    var currentSelection by remember { mutableStateOf(selectedId) }

    val titleText = if (target == VoiceInputTarget.ORIGIN) {
        stringResource(R.string.select_origin_title)
    } else {
        stringResource(R.string.select_destination_title)
    }

    val filteredPois = remember(searchQuery, pois) {
        if (searchQuery.isBlank()) {
            pois
        } else {
            pois.filter { poi -> VietnameseTextMatcher.matches(searchQuery, poi) }
        }
    }

    // Group POIs by zone
    val groupedPois = remember(filteredPois) {
        filteredPois.groupBy { poi ->
            if (poi.zone.isNotBlank()) poi.zone else "ĐỊA ĐIỂM TRONG KHUÔN VIÊN"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        // Top Header
        VoiceNavHeader(
            title = titleText,
            onBack = onBack,
        )

        Spacer(Modifier.height(8.dp))

        // Search Input Field (8–12dp rounded corner)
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

        // Results List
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

                        val otherEndpointLabel = if (target == VoiceInputTarget.ORIGIN) {
                            "Điểm đến hiện tại"
                        } else {
                            "Điểm xuất phát hiện tại"
                        }

                        val containerColor = when {
                            isSelected -> palette.Raised
                            else -> palette.Surface
                        }

                        val border = when {
                            isSelected -> BorderStroke(2.dp, palette.Accent)
                            else -> BorderStroke(1.dp, palette.BorderDivider.copy(alpha = 0.5f))
                        }

                        Surface(
                            onClick = {
                                if (!isOtherEndpoint) {
                                    currentSelection = poi.id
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
                                    contentDescription = "${poi.nameVi}. ${if (isSelected) "Đã chọn" else ""}"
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
                                        if (target == VoiceInputTarget.ORIGIN) R.drawable.ic_origin_marker else R.drawable.ic_dest_marker,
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
                                            isSelected -> stringResource(R.string.poi_selected_state)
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

        Spacer(Modifier.height(8.dp))

        // Bottom "Dùng điểm này" Button
        VoiceNavButton(
            text = stringResource(R.string.confirm_point_action),
            onClick = {
                currentSelection?.let { onSelect(it) }
            },
            enabled = currentSelection != null && currentSelection != otherEndpointId,
            isPrimary = true,
        )
    }
}
