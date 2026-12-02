package com.hcmus.campusnav.ui

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.DestinationAvailability
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.state.EngineStatus
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LocationPickerAccessibilityTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun resetAccessibilityState() {
        setAccessibilityState(
            touchExplorationEnabled = false,
            serviceEnabled = false,
            spokenFeedbackServiceEnabled = false,
        )
    }

    @After
    fun cleanupAccessibilityState() {
        setAccessibilityState(
            touchExplorationEnabled = false,
            serviceEnabled = false,
            spokenFeedbackServiceEnabled = false,
        )
    }

    private fun setAccessibilityState(
        touchExplorationEnabled: Boolean,
        serviceEnabled: Boolean,
        spokenFeedbackServiceEnabled: Boolean = false,
        nonSpokenServiceEnabled: Boolean = false,
    ) {
        val context = RuntimeEnvironment.getApplication()
        val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val services = buildList {
            if (spokenFeedbackServiceEnabled) {
                add(
                    AccessibilityServiceInfo().apply {
                        feedbackType = AccessibilityServiceInfo.FEEDBACK_SPOKEN
                    },
                )
            }
            if (nonSpokenServiceEnabled) {
                add(
                    AccessibilityServiceInfo().apply {
                        feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
                    },
                )
            }
        }
        val shadow = shadowOf(manager)
        shadow.setEnabledAccessibilityServiceList(services)
        shadow.setTouchExplorationEnabled(touchExplorationEnabled)
        shadow.setEnabled(serviceEnabled)
    }

    private val origin = PoiSummary(
        id = "N01",
        nameVi = "Cổng chính",
        aliases = emptyList(),
        zone = "Khu A",
        isPoi = true,
        arrivalCue = null,
    )

    private val destination = PoiSummary(
        id = "N02",
        nameVi = "Thư viện",
        aliases = emptyList(),
        zone = "Khu học tập",
        isPoi = true,
        arrivalCue = null,
    )

    private fun showPicker(onSelect: (String) -> Unit = {}) {
        composeRule.setContent {
            VoiceNavigatorTheme {
                LocationPickerScreen(
                    target = VoiceInputTarget.DESTINATION,
                    pois = listOf(origin, destination),
                    selectedId = null,
                    otherEndpointId = null,
                    onSelect = onSelect,
                )
            }
        }
    }

    private fun clickableLabels(): List<String> =
        composeRule.onAllNodes(hasClickAction())
            .fetchSemanticsNodes()
            .map { node ->
                val description = node.config
                    .getOrElse(SemanticsProperties.ContentDescription) { emptyList() }
                    .joinToString(" ")
                description.ifBlank {
                    node.config
                        .getOrElse(SemanticsProperties.Text) { emptyList() }
                        .joinToString(" ") { it.text }
                }
            }

    private fun confirmDescription(poi: PoiSummary): String =
        RuntimeEnvironment.getApplication().getString(
            R.string.confirm_point_description,
            poi.nameVi,
        )

    @Test
    fun `every POI exposes its concise name`() {
        showPicker()

        composeRule.onNodeWithContentDescription("Cổng chính").assertExists()
        composeRule.onNodeWithContentDescription("Thư viện").assertExists()
    }

    @Test
    fun `POI rows do not duplicate text alongside contentDescription for TalkBack`() {
        val unavailablePoi = PoiSummary(
            id = "N03",
            nameVi = "Giảng đường 1",
            aliases = emptyList(),
            zone = "Khu vực Giảng đường 1",
            isPoi = true,
            arrivalCue = null,
        )
        composeRule.setContent {
            VoiceNavigatorTheme {
                LocationPickerScreen(
                    target = VoiceInputTarget.DESTINATION,
                    pois = listOf(origin, destination, unavailablePoi),
                    selectedId = "N02",
                    otherEndpointId = "N01",
                    onSelect = {},
                    destinationStatuses = mapOf(
                        "N02" to DestinationAvailability("N02", reachable = true, stepCount = 3, status = "OK"),
                        "N03" to DestinationAvailability("N03", reachable = false, stepCount = 0, status = "NO_ROUTE"),
                    ),
                )
            }
        }

        val app = RuntimeEnvironment.getApplication()
        val expectedDescriptions = listOf(
            "Thư viện. Đã chọn",
            "Giảng đường 1, ${app.getString(R.string.destination_unavailable_badge)}",
            "Cổng chính. Điểm xuất phát hiện tại",
        )
        for (desc in expectedDescriptions) {
            val node = composeRule.onNodeWithContentDescription(desc).fetchSemanticsNode()
            val mergedTexts = node.config.getOrElse(SemanticsProperties.Text) { emptyList() }
            assertTrue(
                "Expected no duplicate merged Text on POI row '$desc', but found: ${mergedTexts.map { it.text }}",
                mergedTexts.isEmpty(),
            )
        }
    }

    @Test
    fun `selecting a POI makes confirm the first action and reselect the second`() {
        var selectedId: String? = null
        showPicker { selectedId = it }
        val description = confirmDescription(destination)

        composeRule.onNodeWithContentDescription("Thư viện").performClick()
        composeRule.waitForIdle()

        val actions = clickableLabels()
        assertEquals(2, actions.size)
        assertTrue(actions[0].contains(description))
        assertTrue(actions[1].contains("Chọn lại địa điểm"))

        composeRule.onNodeWithContentDescription(description).performClick()
        assertEquals("N02", selectedId)
    }

    @Test
    fun `confirmation has one selected-place representation and no live region`() {
        showPicker()

        composeRule.onNodeWithContentDescription("Thư viện").performClick()
        composeRule.waitForIdle()

        composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
            useUnmergedTree = true,
        ).assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.PaneTitle,
                "Xác nhận địa điểm",
            ),
        )

        composeRule.onNodeWithText(RuntimeEnvironment.getApplication().getString(R.string.select_destination_title)).assertDoesNotExist()
        val selectedPlaceNodes = composeRule.onAllNodes(
            SemanticsMatcher("mentions the selected place") { node ->
                val descriptions = node.config
                    .getOrElse(SemanticsProperties.ContentDescription) { emptyList() }
                val texts = node.config
                    .getOrElse(SemanticsProperties.Text) { emptyList() }
                    .map { it.text }
                (descriptions + texts).any { it.contains(destination.nameVi) }
            },
        ).fetchSemanticsNodes()

        assertEquals(1, selectedPlaceNodes.size)
        assertTrue(
            composeRule.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion),
            ).fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `reselection returns to the list and allows choosing another POI`() {
        var selectedId: String? = null
        showPicker { selectedId = it }

        composeRule.onNodeWithContentDescription("Thư viện").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Chọn lại địa điểm").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Cổng chính").assertExists()
        composeRule.onNodeWithContentDescription("Thư viện. Đã chọn").assertExists()

        composeRule.onNodeWithContentDescription("Cổng chính").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(confirmDescription(origin)).assertExists()
        composeRule.onNodeWithContentDescription(confirmDescription(origin)).performClick()

        assertEquals("N01", selectedId)
    }

    @Test
    fun `selected POI confirmation announces place name without mentioning zone`() {
        showPicker()
        val description = confirmDescription(destination)

        composeRule.onNodeWithContentDescription("Thư viện").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(description)
            .assertExists()
            .assert(SemanticsMatcher("omits zone from confirmation readout") { node ->
                val descriptions = node.config
                    .getOrElse(SemanticsProperties.ContentDescription) { emptyList() }
                descriptions.any { it.contains(destination.nameVi) } &&
                    descriptions.none { it.contains(destination.zone) }
            })
    }

    @Test
    fun `empty picker from campus error hides search and offers retry`() {
        var retryCount = 0
        composeRule.setContent {
            VoiceNavigatorTheme {
                LocationPickerScreen(
                    target = VoiceInputTarget.DESTINATION,
                    pois = emptyList(),
                    selectedId = null,
                    otherEndpointId = null,
                    onSelect = {},
                    engineStatus = EngineStatus.ERROR,
                    onRetryLoadCampus = { retryCount++ },
                )
            }
        }

        val app = RuntimeEnvironment.getApplication()
        composeRule.onNodeWithText(app.getString(R.string.voice_engine_unavailable))
            .assertExists()
        composeRule.onNodeWithText(app.getString(R.string.retry))
            .assertExists()
            .performClick()
        assertEquals(1, retryCount)
        // Search field should not be offered when there are no POIs.
        assertTrue(
            composeRule.onAllNodesWithText(app.getString(R.string.search_poi_hint))
                .fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `loading picker does not show retry`() {
        composeRule.setContent {
            VoiceNavigatorTheme {
                LocationPickerScreen(
                    target = VoiceInputTarget.DESTINATION,
                    pois = emptyList(),
                    selectedId = null,
                    otherEndpointId = null,
                    onSelect = {},
                    engineStatus = EngineStatus.STARTING,
                    onRetryLoadCampus = {},
                )
            }
        }

        val app = RuntimeEnvironment.getApplication()
        composeRule.onNodeWithText(app.getString(R.string.voice_engine_loading))
            .assertExists()
        assertTrue(
            composeRule.onAllNodesWithText(app.getString(R.string.retry))
                .fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `list suppresses radio role and collection count and places back button at the bottom`() {
        composeRule.setContent {
            VoiceNavigatorTheme {
                LocationPickerScreen(
                    target = VoiceInputTarget.DESTINATION,
                    pois = listOf(origin, destination),
                    selectedId = "N02",
                    otherEndpointId = null,
                    onSelect = {},
                )
            }
        }

        val app = RuntimeEnvironment.getApplication()
        composeRule.onNodeWithText(app.getString(R.string.search_poi_label)).assertExists()

        // POI rows must not expose RadioButton role or Selected checkable state.
        for (desc in listOf("Cổng chính", "Thư viện. Đã chọn")) {
            composeRule.onNodeWithContentDescription(desc)
                .assertExists()
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
                .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
        }

        // LazyColumn overrides CollectionInfo to (0, 0) so TalkBack does not announce
        // an unnecessary item count (e.g. "trong danh sách, 7 mục").
        val collectionNode = composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.CollectionInfo),
            useUnmergedTree = true,
        ).fetchSemanticsNode()
        val info = collectionNode.config[SemanticsProperties.CollectionInfo]
        assertEquals(CollectionInfo(rowCount = 0, columnCount = 0).rowCount, info.rowCount)
        assertEquals(CollectionInfo(rowCount = 0, columnCount = 0).columnCount, info.columnCount)

        // Back button sits at the bottom of the screen and last in clickable order.
        val lastPoiBounds = composeRule.onNodeWithContentDescription("Thư viện. Đã chọn")
            .fetchSemanticsNode().boundsInRoot
        val backBounds = composeRule.onNodeWithContentDescription(app.getString(R.string.navigate_back))
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Back button must be visually positioned below the POI list",
            backBounds.top >= lastPoiBounds.bottom,
        )
        assertEquals(app.getString(R.string.navigate_back), clickableLabels().last())
    }

    @Test
    fun `all nine finalized surveyed POIs are selectable while N17 waypoint is absent`() {
        val surveyedPois = listOf(
            PoiSummary("N01", "Cổng phụ trái", listOf("cổng phụ trái"), "Khu vực cổng phụ", true, null),
            PoiSummary("N02", "Cổng phụ phải", listOf("cổng phụ phải"), "Khu vực cổng phụ", true, null),
            PoiSummary("N10", "Bồn cây trước Tòa B", listOf("lối vào tòa b"), "Khu vực Tòa B", true, null),
            PoiSummary("N11", "Lối vào Tòa I gần Tòa C", listOf("sảnh tòa i"), "Khu vực Tòa I", true, null),
            PoiSummary("N12", "Lối vào Tòa C", listOf("sảnh tòa c"), "Khu vực Tòa C", true, null),
            PoiSummary("N13", "Lối vào hành lang Tòa A", listOf("tòa a"), "Khu vực Tòa A", true, null),
            PoiSummary("N14", "Giao Tòa B và Tòa F", listOf("ngã ba b f"), "Khu vực Tòa B-F", true, null),
            PoiSummary("N16", "Giao Tòa C và Tòa F", listOf("ngã ba c f"), "Khu vực Tòa C-F", true, null),
            PoiSummary("N18", "Lối vào Giảng đường 1", listOf("gd1"), "Khu vực Giảng đường 1", true, null),
        )
        var chosenId: String? = null
        composeRule.setContent {
            VoiceNavigatorTheme {
                LocationPickerScreen(
                    target = VoiceInputTarget.DESTINATION,
                    pois = surveyedPois,
                    selectedId = null,
                    otherEndpointId = "N02",
                    onSelect = { chosenId = it },
                )
            }
        }

        composeRule.onNodeWithText(
            RuntimeEnvironment.getApplication().getString(R.string.search_poi_label),
        ).performTextInput("Giảng đường 1")
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Lối vào Giảng đường 1")
            .assertExists()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(
            confirmDescription(surveyedPois.last()),
        ).performClick()

        assertEquals("N18", chosenId)
    }

    @Test
    fun `destination picker summarizes and labels reachable versus unavailable destinations`() {
        val surveyedPois = listOf(
            PoiSummary("N01", "Cổng phụ trái", listOf("cổng phụ trái"), "Khu vực cổng phụ", true, null),
            PoiSummary("N18", "Lối vào Giảng đường 1", listOf("gd1"), "Khu vực Giảng đường 1", true, null),
            PoiSummary("N11", "Lối vào Tòa I gần Tòa C", listOf("sảnh tòa i"), "Khu vực Tòa I", true, null),
        )
        val availability = mapOf(
            "N11" to DestinationAvailability("N11", reachable = true, stepCount = 6, status = "OK"),
            "N18" to DestinationAvailability("N18", reachable = false, stepCount = 0, status = "NO_ROUTE"),
        )
        composeRule.setContent {
            VoiceNavigatorTheme {
                LocationPickerScreen(
                    target = VoiceInputTarget.DESTINATION,
                    pois = surveyedPois,
                    selectedId = null,
                    otherEndpointId = "N01",
                    onSelect = {},
                    destinationStatuses = availability,
                )
            }
        }

        val app = RuntimeEnvironment.getApplication()
        composeRule.onNodeWithText("Xem sơ đồ").assertDoesNotExist()
        composeRule.onNodeWithText(
            app.getString(R.string.destination_availability_summary, 1, 1),
        ).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(
            "Lối vào Tòa I gần Tòa C",
        ).assertExists()
        composeRule.onNodeWithContentDescription(
            "Lối vào Giảng đường 1, " +
                app.getString(R.string.destination_unavailable_badge),
        ).assertExists()
    }

    @Test
    fun `picker mode exposes distinct pane title from heading`() {
        showPicker()
        val app = RuntimeEnvironment.getApplication()
        composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
            useUnmergedTree = true,
        ).assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.PaneTitle,
                app.getString(R.string.choose_poi),
            ),
        )
    }

    private fun showOriginPicker(onSelect: (String) -> Unit = {}) {
        composeRule.setContent {
            VoiceNavigatorTheme {
                LocationPickerScreen(
                    target = VoiceInputTarget.ORIGIN,
                    pois = listOf(origin, destination),
                    selectedId = null,
                    otherEndpointId = null,
                    onSelect = onSelect,
                )
            }
        }
    }

    @Test
    fun `origin picker shows map button and opens map dialog when TalkBack is off`() {
        setAccessibilityState(touchExplorationEnabled = false, serviceEnabled = false)
        showOriginPicker()

        composeRule.onNodeWithText("Xem sơ đồ")
            .assertExists()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Sơ đồ khuôn viên").assertExists()
    }

    @Test
    fun `origin picker hides map button when TalkBack touch exploration is enabled`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)
        showOriginPicker()

        composeRule.onNodeWithText("Xem sơ đồ").assertDoesNotExist()
        assertTrue(
            "Map button must not remain in clickable semantics when TalkBack is enabled",
            clickableLabels().none { it.contains("Xem sơ đồ") },
        )
    }

    @Test
    fun `origin picker hides map button when spoken accessibility service is enabled`() {
        setAccessibilityState(
            touchExplorationEnabled = false,
            serviceEnabled = true,
            spokenFeedbackServiceEnabled = true,
        )
        showOriginPicker()

        composeRule.onNodeWithText("Xem sơ đồ").assertDoesNotExist()
    }

    @Test
    fun `origin picker keeps map button visible when only non-spoken accessibility service is enabled`() {
        setAccessibilityState(
            touchExplorationEnabled = false,
            serviceEnabled = true,
            spokenFeedbackServiceEnabled = false,
            nonSpokenServiceEnabled = true,
        )
        showOriginPicker()

        composeRule.onNodeWithText("Xem sơ đồ").assertExists()
    }

    @Test
    fun `origin picker hides map button and closes open map dialog when TalkBack turns on dynamically`() {
        setAccessibilityState(touchExplorationEnabled = false, serviceEnabled = false)
        showOriginPicker()

        composeRule.onNodeWithText("Xem sơ đồ")
            .assertExists()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sơ đồ khuôn viên").assertExists()

        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Sơ đồ khuôn viên").assertDoesNotExist()
        composeRule.onNodeWithText("Xem sơ đồ").assertDoesNotExist()

        setAccessibilityState(touchExplorationEnabled = false, serviceEnabled = false)
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Xem sơ đồ").assertExists()
        composeRule.onNodeWithText("Sơ đồ khuôn viên").assertDoesNotExist()
    }
}
