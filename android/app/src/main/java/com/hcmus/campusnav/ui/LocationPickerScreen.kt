package com.hcmus.campusnav.ui

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
        AlertDialog(
            onDismissRequest = { showMap = false },
            title = { Text(stringResource(R.string.campus_map_title)) },
            text = {
                Image(
                    painterResource(R.drawable.campus_plan),
                    stringResource(R.string.campus_map_description),
                    Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = { showMap = false }) { Text(stringResource(R.string.close_campus_map)) }
            },
            containerColor = palette.Surface,
            titleContentColor = palette.Text,
            textContentColor = palette.Muted,
            shape = MaterialTheme.shapes.large,
        )
    }
    val focusManager = LocalFocusManager.current
    var searchQuery by rememberSaveable(target) { mutableStateOf("") }
    var currentSelection by rememberSaveable(target, selectedId) { mutableStateOf(selectedId) }
    var confirmationPoiId by rememberSaveable(target, otherEndpointId) { mutableStateOf<String?>(null) }
    val confirmationPoi = remember(confirmationPoiId, pois, otherEndpointId) {
        pois.firstOrNull { it.id == confirmationPoiId && it.id != otherEndpointId }
    }
    var hasConfirmedSelection by remember(target, confirmationPoiId) { mutableStateOf(false) }

    val titleText = if (target == VoiceInputTarget.ORIGIN) {
        stringResource(R.string.select_origin_title)
    } else {
        stringResource(R.string.select_destination_title)
    }
    val pickerPaneTitle = stringResource(R.string.choose_poi)
    val confirmationPaneTitle = stringResource(R.string.poi_confirmation_pane_title)

    // From the confirmation state, system Back returns to the list instead of
    // leaving the picker. The parent BackHandler still handles the list state.
    BackHandler(enabled = isActive && confirmationPoi != null) {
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .imePadding()
            // Distinguish picker and confirmation pane titles from the heading,
            // and announce confirmation entry as a pane change.
            .then(
                if (isActive) {
                    Modifier.semantics {
                        paneTitle = if (confirmationPoi != null) {
                            confirmationPaneTitle
                        } else {
                            pickerPaneTitle
                        }
                    }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        SharedTransitionLayout(
            modifier = Modifier
                .widthIn(max = rememberResponsiveMaxWidth())
                .fillMaxWidth()
                .fillMaxHeight(),
        ) {
            val pickerSharedScope = this
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                if (confirmationPoi == null) VoiceNavBackButton(enabled = isActive)
                VoiceNavHeader(
                    title = if (confirmationPoi == null) titleText else stringResource(R.string.selected_poi_heading),
                    titleSemantics = confirmationPoi == null,
                )
                if (!isTalkBackEnabled && confirmationPoi == null && target == VoiceInputTarget.ORIGIN) {
                    TextButton(onClick = { if (isActive) showMap = true }) {
                        Icon(painterResource(R.drawable.ic_map), contentDescription = null, Modifier.size(24.dp))
                        Spacer(Modifier.size(10.dp))
                        Text(stringResource(R.string.view_campus_map), style = MaterialTheme.typography.titleMedium)
                    }
                }

                AnimatedContent(
                    targetState = confirmationPoi,
                    contentKey = { it?.id ?: "__PICKER_LIST__" },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    transitionSpec = {
                        if (reduceMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else if (targetState != null) {
                            fadeIn(tween(210, delayMillis = 45, easing = MorphDecelerateEasing)) togetherWith
                                fadeOut(tween(115, easing = FastOutLinearInEasing))
                        } else {
                            fadeIn(tween(210, delayMillis = 45, easing = MorphDecelerateEasing)) togetherWith
                                fadeOut(tween(130, easing = FastOutLinearInEasing))
                        }
                    },
                    label = "PickerConfirmationTransition",
                ) { panelPoi ->
                    val isPanelActive = isActive && (panelPoi?.id == confirmationPoi?.id)
                    Box(
                        modifier = if (isPanelActive) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier
                                .fillMaxSize()
                                .clearAndSetSemantics { }
                        },
                    ) {
                        if (panelPoi != null) {
                            val confirmationAvailability = if (target == VoiceInputTarget.DESTINATION) {
                                destinationStatuses[panelPoi.id]
                            } else {
                                null
                            }
                            val isUnavailableDestination = confirmationAvailability != null &&
                                !confirmationAvailability.reachable
                            SelectedPoiConfirmation(
                                poi = panelPoi,
                                target = target,
                                pickerSharedScope = pickerSharedScope,
                                pickerAnimatedScope = this@AnimatedContent,
                                navSharedScope = navSharedScope,
                                navAnimatedScope = navAnimatedScope,
                                reduceMotion = reduceMotion,
                                availability = confirmationAvailability,
                                canConfirm = isPanelActive && !isUnavailableDestination && !hasConfirmedSelection,
                                onConfirm = {
                                    if (!isPanelActive || hasConfirmedSelection || isUnavailableDestination) {
                                        return@SelectedPoiConfirmation
                                    }
                                    hasConfirmedSelection = true
                                    onSelect(panelPoi.id)
                                },
                                onChooseAgain = {
                                    if (!isPanelActive) return@SelectedPoiConfirmation
                                    confirmationPoiId = null
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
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
                                                onClick = { if (isPanelActive) onRetryLoadCampus() },
                                                isPrimary = false,
                                            )
                                        }
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { if (isPanelActive) searchQuery = it },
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
                                                    onClick = { if (isPanelActive) searchQuery = "" },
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
                                            state = listState,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                            contentPadding = PaddingValues(bottom = 16.dp),
                                            verticalArrangement = Arrangement.Top,
                                        ) {
                                            itemsIndexed(
                                                items = filteredPois,
                                                key = { _, poi -> poi.id },
                                            ) { index, poi ->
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
                                                val availabilityLabel = if (availability?.reachable == false) stringResource(R.string.destination_unavailable_badge) else null

                                                val otherEndpointLabel = if (target == VoiceInputTarget.ORIGIN) {
                                                    "Điểm đến hiện tại"
                                                } else {
                                                    "Điểm xuất phát hiện tại"
                                                }

                                                val accessibleName = buildString {
                                                    append(poi.nameVi)

                                                    if (!availabilityLabel.isNullOrBlank()) {
                                                        append(", $availabilityLabel")
                                                    }
                                                    when {
                                                        isOtherEndpoint -> append(". $otherEndpointLabel")
                                                        isSelected -> append(". $selectedStateLabel")
                                                    }
                                                }

                                                val containerColor = if (isSelected) palette.Raised else palette.Surface
                                                Surface(
                                                    onClick = {
                                                        if (isPanelActive && !isOtherEndpoint) {
                                                            currentSelection = poi.id
                                                            confirmationPoiId = poi.id
                                                        }
                                                    },
                                                    enabled = isPanelActive && !isOtherEndpoint,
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
                                                                    fontSize = 18.sp,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                ),
                                                                color = if (isOtherEndpoint) palette.Muted else palette.Text,
                                                                modifier = (if (!isOtherEndpoint) {
                                                                    Modifier.sharedPoiNameBounds(
                                                                        sharedScope = pickerSharedScope,
                                                                        animatedScope = this@AnimatedContent,
                                                                        key = PickerPoiMorphKey(target, poi.id),
                                                                        reduceMotion = reduceMotion,
                                                                    )
                                                                } else {
                                                                    Modifier
                                                                }).clearAndSetSemantics { },
                                                            )
                                                            if (isOtherEndpoint || availabilityLabel != null) {
                                                                Text(
                                                                    text = if (isOtherEndpoint) otherEndpointLabel else availabilityLabel.orEmpty(),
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
                                                        } else if (!isOtherEndpoint) {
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
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SelectedPoiConfirmation(
    poi: PoiSummary,
    target: VoiceInputTarget,
    pickerSharedScope: SharedTransitionScope?,
    pickerAnimatedScope: AnimatedVisibilityScope?,
    navSharedScope: SharedTransitionScope?,
    navAnimatedScope: AnimatedVisibilityScope?,
    reduceMotion: Boolean,
    onConfirm: () -> Unit,
    onChooseAgain: () -> Unit,
    modifier: Modifier = Modifier,
    availability: DestinationAvailability? = null,
    canConfirm: Boolean = true,
) {
    val palette = MaterialTheme.voicePalette
    val scrollState = rememberScrollState()
    val isUnavailable = availability != null && !availability.reachable

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(top = 8.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Spacer(Modifier.height(16.dp))
        Surface(
            shape = MaterialTheme.shapes.large,
            color = palette.Raised,
            border = BorderStroke(1.dp, palette.ControlOutline),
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
                    val baseMorphModifier = Modifier.sharedPoiNameBounds(
                        sharedScope = pickerSharedScope,
                        animatedScope = pickerAnimatedScope,
                        key = PickerPoiMorphKey(target, poi.id),
                        reduceMotion = reduceMotion,
                    )
                    val fullMorphModifier = if (target == VoiceInputTarget.DESTINATION) {
                        baseMorphModifier.sharedPoiNameBounds(
                            sharedScope = navSharedScope,
                            animatedScope = navAnimatedScope,
                            key = RoutePoiMorphKey(VoiceInputTarget.DESTINATION, poi.id),
                            reduceMotion = reduceMotion,
                        )
                    } else {
                        baseMorphModifier
                    }

                    Text(
                        text = poi.nameVi,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = palette.Text,
                        modifier = fullMorphModifier,
                    )

                }
            }
        }

        Spacer(Modifier.height(20.dp))

        if (isUnavailable) {
            Text(
                text = stringResource(R.string.destination_unavailable_confirmation_note),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = palette.Text,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            )
            Spacer(Modifier.height(16.dp))
        }

        VoiceNavButton(
            text = stringResource(R.string.confirm_point_action),
            onClick = onConfirm,
            enabled = canConfirm && !isUnavailable,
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

private fun AccessibilityManager?.hasSpokenAccessibilityService(): Boolean {
    if (this == null) return false
    return getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_SPOKEN)
        .any { service ->
            (service.feedbackType and AccessibilityServiceInfo.FEEDBACK_SPOKEN) != 0
        }
}

private fun AccessibilityManager?.isTalkBackActive(): Boolean {
    if (this == null) return false
    return isTouchExplorationEnabled || (isEnabled && hasSpokenAccessibilityService())
}
