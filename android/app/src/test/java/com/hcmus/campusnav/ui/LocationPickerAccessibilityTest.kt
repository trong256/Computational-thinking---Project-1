package com.hcmus.campusnav.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.PoiSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LocationPickerAccessibilityTest {

    @get:Rule
    val composeRule = createComposeRule()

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
            R.string.confirm_point_zone_description,
            poi.nameVi,
            poi.zone,
        )

    @Test
    fun `every POI exposes its specific name and zone`() {
        showPicker()

        composeRule.onNodeWithContentDescription("Cổng chính, Khu A").assertExists()
        composeRule.onNodeWithContentDescription("Thư viện, Khu học tập").assertExists()
    }

    @Test
    fun `selecting a POI makes confirm the first action and reselect the second`() {
        var selectedId: String? = null
        showPicker { selectedId = it }
        val description = confirmDescription(destination)

        composeRule.onNodeWithContentDescription("Thư viện, Khu học tập").performClick()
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

        composeRule.onNodeWithContentDescription("Thư viện, Khu học tập").performClick()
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

        composeRule.onNodeWithContentDescription("Thư viện, Khu học tập").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Chọn lại địa điểm").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Cổng chính, Khu A").assertExists()
        composeRule.onNodeWithContentDescription("Thư viện, Khu học tập. Đã chọn").assertExists()

        composeRule.onNodeWithContentDescription("Cổng chính, Khu A").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(confirmDescription(origin)).assertExists()
        composeRule.onNodeWithContentDescription(confirmDescription(origin)).performClick()

        assertEquals("N01", selectedId)
    }

    @Test
    fun `selected POI zone is preserved in the confirmation action`() {
        showPicker()
        val description = confirmDescription(destination)

        composeRule.onNodeWithContentDescription("Thư viện, Khu học tập").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(description)
            .assertExists()
            .assert(SemanticsMatcher("keeps the zone") { node ->
                node.config
                    .getOrElse(SemanticsProperties.ContentDescription) { emptyList() }
                    .any { it.contains(destination.zone) }
            })
    }
}
