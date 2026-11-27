package com.hcmus.campusnav.ui

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.state.RouteReadiness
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
class RouteConfirmationAccessibilityTest {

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

    private fun showScreen(
        readiness: RouteReadiness,
        errorMessage: String? = null,
        dataLabel: String = "Bản đồ khảo sát thực địa",
        provenance: String = "surveyed",
        onStart: () -> Unit = {},
    ) {
        composeRule.setContent {
            RouteConfirmationScreen(
                originPoi = origin,
                destinationPoi = destination,
                routeReadiness = readiness,
                errorMessage = errorMessage,
                dataLabel = dataLabel,
                provenance = provenance,
                onStartGuidance = onStart,
                onChooseAgain = {},
            )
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

    @Test
    fun `context is read before actions in accessibility order`() {
        showScreen(RouteReadiness.READY)

        val app = RuntimeEnvironment.getApplication()
        val originDescription = app.getString(
            R.string.route_origin_description,
            origin.nameVi,
        )
        val destinationDescription = app.getString(
            R.string.route_destination_description,
            destination.nameVi,
        )
        val instructions = app.getString(R.string.route_confirmation_instructions)
        composeRule.onNodeWithContentDescription(
            "$originDescription. $destinationDescription. $instructions",
        ).assertExists()

        val actions = clickableLabels()
        assertEquals(2, actions.size)
        assertTrue(actions[0].contains("Bắt đầu hướng dẫn"))
        assertTrue(actions[1].contains("Chọn lại lộ trình"))
    }

    @Test
    fun `route title is not an earlier focus stop than the primary action`() {
        showScreen(RouteReadiness.READY)

        assertTrue(
            composeRule.onAllNodesWithText("Xác nhận hành trình")
                .fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `start button is disabled while the route is loading`() {
        showScreen(RouteReadiness.LOADING)

        composeRule.onNodeWithText("Đang tìm tuyến đường…").assertExists()
        composeRule.onNodeWithText("Bắt đầu hướng dẫn").assertIsNotEnabled()
    }

    @Test
    fun `start button is enabled only when the route is ready`() {
        var startClicks = 0
        showScreen(RouteReadiness.READY, onStart = { startClicks += 1 })

        composeRule.onNodeWithText("Tuyến đường đã sẵn sàng.")
            .assertExists()
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.LiveRegion,
                    LiveRegionMode.Polite,
                ),
            )
        val app = RuntimeEnvironment.getApplication()
        val originDescription = app.getString(
            R.string.route_origin_description,
            origin.nameVi,
        )
        val destinationDescription = app.getString(
            R.string.route_destination_description,
            destination.nameVi,
        )
        val instructions = app.getString(R.string.route_confirmation_instructions)
        composeRule.onNodeWithContentDescription(
            "$originDescription. $destinationDescription. $instructions",
        ).assertExists()
        composeRule.onNodeWithText("Bắt đầu hướng dẫn")
            .assertIsEnabled()
            .performClick()

        assertEquals(1, startClicks)
    }

    @Test
    fun `route summary is one accessible group while start remains independent`() {
        showScreen(RouteReadiness.READY)
        val app = RuntimeEnvironment.getApplication()
        val originDescription = app.getString(
            R.string.route_origin_description,
            origin.nameVi,
        )
        val destinationDescription = app.getString(
            R.string.route_destination_description,
            destination.nameVi,
        )
        val instructions = app.getString(R.string.route_confirmation_instructions)

        composeRule.onNodeWithContentDescription(
            "$originDescription. $destinationDescription. $instructions",
        ).assertExists()
        assertTrue(
            composeRule.onAllNodesWithText(origin.nameVi).fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText(destination.nameVi).fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithText("Bắt đầu hướng dẫn").assertIsEnabled()
    }

    @Test
    fun `route confirmation has no app-owned back and keeps in-flow recovery`() {
        showScreen(RouteReadiness.READY)

        assertTrue(
            composeRule.onAllNodesWithContentDescription("Quay lại").fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithText("Chọn lại lộ trình").assertExists()
    }

    @Test
    fun `failed route exposes its error and keeps start disabled`() {
        showScreen(
            readiness = RouteReadiness.FAILED,
            errorMessage = "Không có tuyến phù hợp.",
        )

        composeRule.onNodeWithText("Không có tuyến phù hợp.")
            .assertExists()
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.LiveRegion,
                    LiveRegionMode.Assertive,
                ),
            )
        composeRule.onNodeWithText("Bắt đầu hướng dẫn").assertIsNotEnabled()
    }

    @Test
    fun `empty route exposes its error and keeps start disabled`() {
        showScreen(RouteReadiness.EMPTY)

        composeRule.onNodeWithText("Tuyến đường không có bước hướng dẫn. Vui lòng chọn lại lộ trình.")
            .assertExists()
        composeRule.onNodeWithText("Bắt đầu hướng dẫn").assertIsNotEnabled()
    }

    @Test
    fun `invalid route exposes its error and keeps start disabled`() {
        showScreen(RouteReadiness.INVALID)

        composeRule.onNodeWithText(
            "Tuyến đường không hợp lệ hoặc không khớp điểm đi và điểm đến. Vui lòng chọn lại lộ trình.",
        ).assertExists()
        composeRule.onNodeWithText("Bắt đầu hướng dẫn").assertIsNotEnabled()
    }

    @Test
    fun `provenance and safety note are visible for surveyed data`() {
        showScreen(
            readiness = RouteReadiness.READY,
            dataLabel = "Bản đồ khảo sát thực địa",
            provenance = "surveyed",
        )

        composeRule.onNodeWithText("Bản đồ khảo sát thực địa").assertExists()
        composeRule.onNodeWithText(
            RuntimeEnvironment.getApplication().getString(R.string.surveyed_banner),
        ).assertExists()
        composeRule.onNodeWithText(
            RuntimeEnvironment.getApplication().getString(R.string.not_safe_note),
        ).assertExists()
    }

    @Test
    fun `provenance banner shows synthetic label for synthetic data`() {
        showScreen(
            readiness = RouteReadiness.READY,
            dataLabel = "Synthetic M1 fixture",
            provenance = "synthetic",
        )

        composeRule.onNodeWithText("Synthetic M1 fixture").assertExists()
        composeRule.onNodeWithText(
            RuntimeEnvironment.getApplication().getString(R.string.synthetic_banner),
        ).assertExists()
    }

    @Test
    fun `provenance banner shows unknown label for missing provenance`() {
        showScreen(
            readiness = RouteReadiness.READY,
            dataLabel = "",
            provenance = "",
        )

        composeRule.onNodeWithText(
            RuntimeEnvironment.getApplication().getString(R.string.unknown_banner),
        ).assertExists()
    }
}
