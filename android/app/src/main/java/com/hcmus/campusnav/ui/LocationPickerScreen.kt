package com.hcmus.campusnav.ui

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.ExperimentalSharedTransitionApi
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.semantics.paneTitle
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

/** A deliberate row selection commits the endpoint immediately. */
@OptIn(ExperimentalSharedTransitionApi::class)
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
    isActive: Boolean = true,
    initialListState: LazyListState? = null,
) {
    val context = LocalContext.current
    val accessibilityManager = remember(context) {
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    }
    var isTalkBackEnabled by remember(accessibilityManager) {
        mutableStateOf(accessibilityManager.isTalkBackActive())
    }
    DisposableEffect(accessibilityManager) {
        isTalkBackEnabled = accessibilityManager.isTalkBackActive()
        val touchExplorationListener = AccessibilityManager.TouchExplorationStateChangeListener { enabled ->
            isTalkBackEnabled = enabled ||
                (accessibilityManager?.isEnabled == true && accessibilityManager.hasSpokenAccessibilityService())
        }
        val accessibilityStateListener = AccessibilityManager.AccessibilityStateChangeListener { enabled ->
            isTalkBackEnabled = accessibilityManager?.isTouchExplorationEnabled == true ||
                (enabled && accessibilityManager.hasSpokenAccessibilityService())
        }
        accessibilityManager?.addTouchExplorationStateChangeListener(touchExplorationListener)
        accessibilityManager?.addAccessibilityStateChangeListener(accessibilityStateListener)
        onDispose {
            accessibilityManager?.removeTouchExplorationStateChangeListener(touchExplorationListener)
            accessibilityManager?.removeAccessibilityStateChangeListener(accessibilityStateListener)
        }
    }
    val palette = MaterialTheme.voicePalette
    val reduceMotion = rememberShouldReduceMotion()
    val navSharedScope = LocalNavSharedTransitionScope.current
    val navAnimatedScope = LocalNavAnimatedVisibilityScope.current
    val listState = initialListState ?: rememberSaveable(target, saver = LazyListState.Saver) { LazyListState() }
    var showMap by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isTalkBackEnabled) {
        if (isTalkBackEnabled) {
            showMap = false
        }
    }
    if (showMap && !isTalkBackEnabled) {
        CampusMapDialog(onDismiss = { showMap = false })
    }
    val focusManager = LocalFocusManager.current
    var searchQuery by rememberSaveable(target) { mutableStateOf("") }
    var selectionSent by remember(target, otherEndpointId, isActive) { mutableStateOf(false) }
    val choices = remember(pois, otherEndpointId) { pois.filterNot { it.id == otherEndpointId } }

    val titleText = if (target == VoiceInputTarget.ORIGIN) {
        stringResource(R.string.select_origin_title)
    } else {
        stringResource(R.string.select_destination_title)
    }
    val pickerTitle = if (choices.isEmpty()) titleText else stringResource(
        if (target == VoiceInputTarget.ORIGIN) R.string.picker_origins else R.string.picker_destinations,
        choices.size,
    )
    val filteredPois = remember(searchQuery, choices, target, destinationStatuses) {
        val matches = if (searchQuery.isBlank()) choices else choices.filter {
            VietnameseTextMatcher.matches(searchQuery, it)
        }
        if (target == VoiceInputTarget.DESTINATION) {
            matches.sortedBy { destinationStatuses[it.id]?.reachable == false }
        } else matches
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .imePadding()
            .then(if (isActive) Modifier.semantics { paneTitle = pickerTitle } else Modifier),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = rememberResponsiveMaxWidth())
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            VoiceNavHeader(title = titleText, titleSemantics = false)
            if (!isTalkBackEnabled && target == VoiceInputTarget.ORIGIN) {
                OutlinedButton(
                    onClick = { if (isActive) showMap = true },
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = palette.OutlinedAction,
                        contentColor = palette.Accent,
                    ),
                    border = BorderStroke(1.dp, palette.ControlOutline),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_map), contentDescription = null, Modifier.size(24.dp))
                    Spacer(Modifier.size(10.dp))
                    Text(stringResource(R.string.view_campus_map), style = MaterialTheme.typography.titleMedium)
                }
            }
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
                            onClick = { if (isActive) onRetryLoadCampus() },
                            isPrimary = false,
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { if (isActive) searchQuery = it },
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
                                onClick = { if (isActive) searchQuery = "" },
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
                    shape = MaterialTheme.shapes.medium,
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
                        .heightIn(min = 56.dp)
                        .semantics { traversalIndex = -1f },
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
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .semantics {
                                collectionInfo = CollectionInfo(rowCount = 0, columnCount = 0)
                            },
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.Top,
                    ) {
                        itemsIndexed(
                            items = filteredPois,
                            key = { _, poi -> poi.id },
                        ) { index, poi ->
                            val isSelected = poi.id == selectedId
                            val unavailable = target == VoiceInputTarget.DESTINATION &&
                                destinationStatuses[poi.id]?.reachable == false
                            val availabilityLabel = if (unavailable) {
                                stringResource(R.string.destination_unavailable_badge)
                            } else null
                            val accessibleName = when {
                                unavailable -> "${poi.nameVi}, $availabilityLabel"
                                isSelected -> "${poi.nameVi}. ${stringResource(R.string.poi_selected_state)}"
                                else -> poi.nameVi
                            }
                            val containerColor = if (isSelected) palette.Raised else palette.Surface
                            Surface(
                                onClick = {
                                    if (isActive && !selectionSent && !unavailable) {
                                        selectionSent = true
                                        focusManager.clearFocus()
                                        onSelect(poi.id)
                                    }
                                },
                                enabled = isActive && !unavailable,
                                shape = RoundedCornerShape(
                                    topStart = if (index == 0) 16.dp else 0.dp,
                                    topEnd = if (index == 0) 16.dp else 0.dp,
                                    bottomStart = if (index == filteredPois.lastIndex) 16.dp else 0.dp,
                                    bottomEnd = if (index == filteredPois.lastIndex) 16.dp else 0.dp,
                                ),
                                color = containerColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .semantics {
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
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = if (unavailable) palette.Muted else palette.Text,
                                            modifier = (if (target == VoiceInputTarget.DESTINATION) {
                                                Modifier.sharedPoiNameBounds(
                                                    sharedScope = navSharedScope,
                                                    animatedScope = navAnimatedScope,
                                                    key = RoutePoiMorphKey(target, poi.id),
                                                    reduceMotion = reduceMotion,
                                                )
                                            } else Modifier).clearAndSetSemantics { },
                                        )
                                        if (availabilityLabel != null) {
                                            Text(
                                                text = availabilityLabel,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.Muted,
                                                modifier = Modifier.clearAndSetSemantics { },
                                            )
                                        }
                                    }

                                    if (isSelected) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_check),
                                            contentDescription = null,
                                            tint = palette.Accent,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    } else if (!unavailable) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_chevron_right),
                                            contentDescription = null,
                                            tint = palette.Muted,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                            if (index < filteredPois.lastIndex) {
                                HorizontalDivider(
                                    color = palette.BorderDivider,
                                    modifier = Modifier
                                        .background(palette.Surface)
                                        .padding(start = 54.dp, end = 16.dp),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            VoiceNavBackButton(enabled = isActive)
        }
    }
}

internal fun AccessibilityManager?.hasSpokenAccessibilityService(): Boolean {
    if (this == null) return false
    return getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_SPOKEN)
        .any { service ->
            (service.feedbackType and AccessibilityServiceInfo.FEEDBACK_SPOKEN) != 0
        }
}

internal fun AccessibilityManager?.isTalkBackActive(): Boolean {
    if (this == null) return false
    return isTouchExplorationEnabled || (isEnabled && hasSpokenAccessibilityService())
}
