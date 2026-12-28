package com.hcmus.campusnav.ui

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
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
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.navigation.RouteResultDto
import com.hcmus.campusnav.navigation.RouteStepDto
import com.hcmus.campusnav.state.BlockagePhase
import com.hcmus.campusnav.state.BlockageReport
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
class StepGuidanceAccessibilityTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val destination = PoiSummary(
        id = "N02",
        nameVi = "Thư viện",
        aliases = emptyList(),
        zone = "Khu học tập",
        isPoi = true,
        arrivalCue = "Cửa chính thư viện",
    )

    private val steps = listOf(
        step(number = 1, instruction = "Đi thẳng đến thư viện"),
        step(number = 2, instruction = "Rẽ phải tại sảnh", isArrival = true),
    )

    private val threeSteps = listOf(
        step(number = 1, instruction = "Đi thẳng đến thư viện"),
        step(number = 2, instruction = "Rẽ phải tại sảnh"),
        step(number = 3, instruction = "Đi thẳng đến cổng", isArrival = true),
    )

    private val previousRouteFixture = RouteResultDto(
        status = "OK",
        ok = true,
        originId = "N01",
        destinationId = "N02",
        messageVi = "Tuyến cũ",
        nodeIds = listOf("N01", "N02"),
        edgeIds = listOf("E1", "E2"),
        totalDistanceM = 0.0,
        totalCost = 2.0,
        costPolicy = "standard",
        steps = threeSteps,
        provisional = emptyList(),
        dataProvenance = "synthetic",
    )

    @Before
    fun resetAccessibilityState() {
        setAccessibilityState(touchExplorationEnabled = false, serviceEnabled = false)
    }

    @After
    fun cleanupAccessibilityState() {
        setAccessibilityState(touchExplorationEnabled = false, serviceEnabled = false)
    }

    private fun setAccessibilityState(touchExplorationEnabled: Boolean, serviceEnabled: Boolean) {
        val context = RuntimeEnvironment.getApplication()
        val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        shadowOf(manager).setTouchExplorationEnabled(touchExplorationEnabled)
        shadowOf(manager).setEnabled(serviceEnabled)
    }

    private fun step(
        number: Int,
        instruction: String,
        isArrival: Boolean = false,
        landmarks: List<String> = emptyList(),
    ) = RouteStepDto(
        stepNumber = number,
        instructionVi = instruction,
        action = if (number == 1) "straight" else "turn_right",
        distanceM = 12.0,
        edgeId = "E$number",
        fromId = "N01",
        toId = "N02",
        landmarkTexts = landmarks,
        isOrientationAnchor = number == 1,
        isArrivalCue = isArrival,
        provisionalSemantics = emptyList(),
    )

    private fun actionsFor(buttonText: String) =
        composeRule.onNodeWithText(buttonText)
            .fetchSemanticsNode()
            .config.getOrElse(SemanticsActions.CustomActions) { emptyList() }

    private fun paneTitle(): String =
        composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
            useUnmergedTree = true,
        ).fetchSemanticsNode().config[SemanticsProperties.PaneTitle]

    private fun liveRegionText(): String {
        val node = composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion),
            useUnmergedTree = true,
        ).fetchSemanticsNode()
        return node.config[SemanticsProperties.Text].joinToString(" ") { it.text }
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
    fun `guidance exposes a single reset control without blockage reporting`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)
        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = steps,
                currentStepIndex = 0,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        assertTrue(
            composeRule.onAllNodesWithContentDescription("Quay lại").fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithContentDescription("Hủy hành trình").assert(hasClickAction())
        val nextActions = actionsFor("Bước tiếp theo").map { it.label }
        assertFalse(nextActions.any { it == "Hủy hành trình" })
        assertFalse(
            "Báo đoạn bị chặn must not be exposed as a custom action",
            nextActions.any { it == "Báo đoạn bị chặn" },
        )
    }

    @Test
    fun `reset stays available through all reroute pauses without touch exploration`() {
        setAccessibilityState(touchExplorationEnabled = false, serviceEnabled = true)
        val phase = androidx.compose.runtime.mutableStateOf(BlockagePhase.SEARCHING)
        var resets = 0
        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = 1,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = { resets++ },
                onBack = {},
                blockage = BlockageReport(
                    phase = phase.value,
                    landmarkName = "Đầu bồn cây trái",
                    reportedEdgeId = "E05",
                    previousRoute = previousRouteFixture,
                    previousProgress = 1,
                    requestId = 1,
                ),
            )
        }

        for (paused in listOf(BlockagePhase.SEARCHING, BlockagePhase.CONFIRM_LOCATION,
            BlockagePhase.NO_ROUTE, BlockagePhase.ERROR)) {
            composeRule.runOnIdle { phase.value = paused }
            composeRule.onNodeWithContentDescription("Hủy hành trình")
                .assert(hasClickAction()).performClick()
            composeRule.onNodeWithText("Đặt lại hành trình?").assertExists()
            composeRule.onNodeWithText(
                RuntimeEnvironment.getApplication().getString(R.string.reset_route_cancel),
            ).performClick()
            composeRule.onNodeWithText("Đặt lại hành trình?").assertDoesNotExist()
        }
        composeRule.onNodeWithContentDescription("Hủy hành trình").performClick()
        composeRule.onNodeWithText(
            RuntimeEnvironment.getApplication().getString(R.string.reset_route_confirm),
        ).performClick()
        composeRule.runOnIdle { assertEquals(1, resets) }
    }

    @Test
    fun `first control has no redundant TalkBack actions`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)
        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = steps,
                currentStepIndex = 0,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        assertTrue(actionsFor("Bước tiếp theo").isEmpty())
        assertEquals("Hướng dẫn đến Thư viện. Đi thẳng đến thư viện", paneTitle())
        assertEquals("", liveRegionText())
        assertTrue(
            composeRule.onAllNodesWithText("Đi thẳng đến thư viện", substring = true)
                .fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `accessible reset control opens the existing confirmation dialog`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)
        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = steps,
                currentStepIndex = 0,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        composeRule.onNodeWithContentDescription("Hủy hành trình").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Đặt lại hành trình?").assertExists()
    }

    @Test
    fun `next previous and complete actions execute and availability changes per step`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)
        var stepIndex by mutableIntStateOf(0)
        var completed = false

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = stepIndex,
                onPreviousStep = { if (stepIndex > 0) stepIndex -= 1 },
                onNextStep = { if (stepIndex < threeSteps.lastIndex) stepIndex += 1 },
                onCompleteJourney = { completed = true },
                onResetRoute = {},
                onBack = {},
            )
        }

        composeRule.onNodeWithText("Bước tiếp theo")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()
        assertEquals(1, stepIndex)

        assertTrue(actionsFor("Bước tiếp theo").isEmpty())
        composeRule.onNodeWithText("Bước trước").performClick()
        composeRule.waitForIdle()
        assertEquals(0, stepIndex)

        composeRule.onNodeWithText("Bước tiếp theo").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Bước tiếp theo").performClick()
        composeRule.waitForIdle()
        assertEquals(2, stepIndex)

        assertTrue(actionsFor("Hoàn tất").isEmpty())

        composeRule.onNodeWithText("Hoàn tất")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()
        assertTrue(completed)
    }

    @Test
    fun `visual close control opens the reset confirmation dialog without TalkBack`() {
        setAccessibilityState(touchExplorationEnabled = false, serviceEnabled = false)
        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = steps,
                currentStepIndex = 0,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        composeRule.onNodeWithContentDescription("Hủy hành trình")
            .performTouchInput {
                down(center)
                up()
            }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Đặt lại hành trình?").assertExists()
    }

    @Test
    fun `guidance announces entry via pane title and reserves assertive live region for updates`() {
        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = steps,
                currentStepIndex = 0,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        val entryTitle = paneTitle()
        assertEquals("Hướng dẫn đến Thư viện. Đi thẳng đến thư viện", entryTitle)
        assertFalse(entryTitle.contains("Bước thứ"))
        assertFalse(entryTitle.startsWith("Tiếp theo."))
        assertFalse(entryTitle.contains("Khoảng 12 mét"))
        assertEquals("", liveRegionText())
        assertEquals(
            1,
            composeRule.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
                useUnmergedTree = true,
            ).fetchSemanticsNodes().size,
        )
        composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion),
            useUnmergedTree = true,
        ).assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.LiveRegion,
                LiveRegionMode.Assertive,
            ),
        )
    }

    @Test
    fun `empty steps render an accessible error and never a fake step counter`() {
        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = emptyList(),
                currentStepIndex = 0,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        composeRule.onNodeWithText("Không thể bắt đầu hướng dẫn").assertExists()
        assertTrue(
            composeRule.onAllNodesWithText("BƯỚC 1 / 1").fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("Đi thẳng").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `blank step instructions render the invalid-route state`() {
        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = listOf(step(1, "   ")),
                currentStepIndex = 0,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        composeRule.onNodeWithText("Không thể bắt đầu hướng dẫn").assertExists()
        assertTrue(
            composeRule.onAllNodesWithText("BƯỚC 1 / 1").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `guidance shows only the current step in its entry announcement`() {
        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = 1,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        val announcement = paneTitle()
        assertEquals("Hướng dẫn đến Thư viện. Rẽ phải tại sảnh", announcement)
        assertFalse(announcement.contains("Bước thứ"))
        assertTrue(announcement.contains("Rẽ phải tại sảnh"))
        assertFalse(announcement.contains("Đi thẳng đến thư viện"))
        assertFalse(announcement.contains("Đi thẳng đến cổng"))
        // Entry instruction is owned by paneTitle alone so TalkBack does not read it twice.
        assertEquals("", liveRegionText())
        assertTrue(
            composeRule.onAllNodesWithText("Trước:", substring = true).fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("Tiếp:", substring = true).fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `final step instruction summary omits distance until controlled test mode exists`() {
        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = 2,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        val announcement = paneTitle()
        assertEquals("Hướng dẫn đến Thư viện. Đi thẳng đến cổng", announcement)
        assertFalse(announcement.contains("Bước thứ"))
        assertFalse(announcement.contains("Khoảng 12 mét"))
        assertFalse(announcement.contains("Đây là bước cuối cùng."))
        assertFalse(announcement.contains("Bạn đã đến đích"))
    }

    @Test
    fun `completion announcement is distinct from final-step notice`() {
        composeRule.setContent {
            JourneyCompleteScreen(
                destinationPoi = destination,
                onStartNewJourney = {},
                onBack = {},
            )
        }

        val title = composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
            useUnmergedTree = true,
        ).fetchSemanticsNode().config[SemanticsProperties.PaneTitle]
        assertEquals("Chúc mừng, bạn đã hoàn thành lộ trình đến Thư viện.", title)
        assertTrue(
            composeRule.onAllNodesWithText("Bạn đã hoàn thành lộ trình").fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("Đây là bước cuối cùng.").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `completion exposes only new journey`() {
        composeRule.setContent {
            JourneyCompleteScreen(
                destinationPoi = destination,
                onStartNewJourney = {},
                onBack = {},
            )
        }

        val title = composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
            useUnmergedTree = true,
        ).fetchSemanticsNode().config[SemanticsProperties.PaneTitle]
        assertEquals("Chúc mừng, bạn đã hoàn thành lộ trình đến Thư viện.", title)

        val actions = clickableLabels()
        assertEquals(1, actions.size)
        assertTrue(actions[0].contains("Bắt đầu hành trình khác"))
        assertFalse(actions.any { it.contains("Thoát ứng dụng") })
    }

    @Test
    fun `step buttons prioritize next before previous via traversalIndex and reset traverses later`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = 0,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        composeRule.onNodeWithText("Bước tiếp theo")
            .assertIsEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.TraversalIndex, -1f))
        composeRule.onNodeWithText("Bước trước")
            .assertIsNotEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.TraversalIndex, 0f))
        composeRule.onNodeWithContentDescription("Hủy hành trình")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.TraversalIndex, 1f))

        val actions = clickableLabels().filterNot { it == "Hủy hành trình" }
        assertEquals(3, actions.size)
        assertTrue(actions[0].contains("Bước tiếp theo"))
        assertTrue(actions[1].contains("Bước trước"))
        assertTrue(actions[2].contains("Nghe lại"))
    }

    @Test
    fun `visible repeat button replays current step`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = 2,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        assertEquals("Hướng dẫn đến Thư viện. Đi thẳng đến cổng", paneTitle())
        assertEquals("", liveRegionText())

        composeRule.onNodeWithText("Nghe lại").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(250)
        composeRule.waitForIdle()
        assertEquals("Đi thẳng đến cổng", liveRegionText())
        assertFalse(liveRegionText().contains(".."))

        // Tapping Repeat again clears and re-publishes so TalkBack announces it again.
        composeRule.onNodeWithText("Nghe lại").performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
        assertEquals("", liveRegionText())
        composeRule.mainClock.advanceTimeBy(200)
        assertEquals("Đi thẳng đến cổng", liveRegionText())
        composeRule.mainClock.autoAdvance = true
    }

    @Test
    fun `guidance omits block button, bottom step counter, and navigation hint text`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)
        val app = RuntimeEnvironment.getApplication()

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = 1,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        composeRule.onNodeWithText("Báo đoạn bị chặn").assertDoesNotExist()
        composeRule.onNodeWithText(app.getString(R.string.step_progress, 2, 3)).assertDoesNotExist()
        composeRule.onNodeWithText(app.getString(R.string.talkback_navigation_hint)).assertDoesNotExist()
        composeRule.onNodeWithText(app.getString(R.string.swipe_navigation_hint)).assertDoesNotExist()
        composeRule.onNodeWithText(app.getString(R.string.accessibility_navigation_hint)).assertDoesNotExist()
    }

    @Test
    fun `landmark already present in instruction is not duplicated in live region summary`() {
        val embeddedStep = step(
            number = 1,
            instruction = "Đi thẳng, dọc theo bồn cây và vỉa hè bên trái.",
            landmarks = listOf("bồn cây và vỉa hè bên trái"),
        )

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = listOf(embeddedStep),
                currentStepIndex = 0,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
                provenance = "surveyed",
            )
        }

        val announcement = paneTitle()
        assertTrue(announcement.contains("bồn cây và vỉa hè bên trái"))
        assertFalse(announcement.contains("Mốc nhận biết:"))
        assertFalse(announcement.contains(".."))
    }

    @Test
    fun `instruction progress and landmark are not traversal stops but entry pane carries them`() {
        val stepWithLandmark = step(
            number = 1,
            instruction = "Đi thẳng đến thư viện",
            landmarks = listOf("Cửa chính thư viện"),
        )

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = listOf(stepWithLandmark),
                currentStepIndex = 0,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        assertTrue(
            composeRule.onAllNodesWithText("Đi thẳng đến thư viện")
                .fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("BƯỚC 1 / 1").fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("MỐC NHẬN DIỆN").fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(paneTitle().contains("Mốc nhận biết: Cửa chính thư viện"))
    }

    @Test
    fun `changing steps updates the assertive live region while pane title stays static`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)
        var stepIndex by mutableIntStateOf(0)

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = stepIndex,
                onPreviousStep = { if (stepIndex > 0) stepIndex -= 1 },
                onNextStep = { if (stepIndex < threeSteps.lastIndex) stepIndex += 1 },
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        val initialPane = "Hướng dẫn đến Thư viện. Đi thẳng đến thư viện"
        assertEquals(initialPane, paneTitle())
        assertEquals("", liveRegionText())

        composeRule.onNodeWithText("Bước tiếp theo").performClick()
        composeRule.mainClock.advanceTimeBy(200)
        composeRule.waitForIdle()

        assertEquals(initialPane, paneTitle())
        val announcement = liveRegionText()
        assertEquals("Rẽ phải tại sảnh", announcement)
        assertFalse(announcement.contains("Bước thứ"))
        assertFalse(announcement.contains("Đi thẳng đến thư viện"))
        composeRule.onNodeWithText("Bước tiếp theo").performClick()
        composeRule.mainClock.advanceTimeBy(200)
        composeRule.waitForIdle()
        assertEquals("Đi thẳng đến cổng", liveRegionText())
        assertEquals(initialPane, paneTitle())
        composeRule.onNodeWithText("Bước trước").performClick()
        composeRule.mainClock.advanceTimeBy(200)
        composeRule.waitForIdle()
        assertEquals(announcement, liveRegionText())
        assertEquals(initialPane, paneTitle())
        assertEquals(
            1,
            composeRule.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
                useUnmergedTree = true,
            ).fetchSemanticsNodes().size,
        )
        assertEquals(
            1,
            composeRule.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion),
                useUnmergedTree = true,
            ).fetchSemanticsNodes().size,
        )
        val spoken = composeRule.onAllNodesWithText("Rẽ phải tại sảnh").fetchSemanticsNodes()
        assertEquals(1, spoken.size)
        assertTrue(spoken.single().config.contains(SemanticsProperties.LiveRegion))
    }

    @Test
    fun `rapid navigation coalesces pending speech and dismissing reset dialog refreshes pane title`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)
        var index by mutableIntStateOf(0)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = index,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }
        composeRule.mainClock.advanceTimeBy(200)
        assertEquals("Hướng dẫn đến Thư viện. Đi thẳng đến thư viện", paneTitle())
        assertEquals("", liveRegionText())

        // Rapid step 0 -> 1 -> 2 within debounce window skips step 1 and publishes only step 2.
        composeRule.runOnIdle { index = 1 }
        composeRule.mainClock.advanceTimeBy(50)
        assertEquals("", liveRegionText())
        composeRule.runOnIdle { index = 2 }
        composeRule.mainClock.advanceTimeBy(150)
        assertEquals("Đi thẳng đến cổng", liveRegionText())

        // Opening and dismissing reset dialog refreshes paneTitle to the current step
        // without leaving stale Step 1 text or duplicating via the live region.
        composeRule.mainClock.autoAdvance = true
        composeRule.onNodeWithContentDescription("Hủy hành trình").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(
            RuntimeEnvironment.getApplication().getString(R.string.reset_route_cancel),
        ).performClick()
        composeRule.waitForIdle()
        assertEquals("Hướng dẫn đến Thư viện. Đi thẳng đến cổng", paneTitle())
        assertEquals("", liveRegionText())
    }

    @Test
    fun `swipe left advances and swipe right goes back when TalkBack is off`() {
        setAccessibilityState(touchExplorationEnabled = false, serviceEnabled = false)
        var stepIndex by mutableIntStateOf(0)

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = stepIndex,
                onPreviousStep = { if (stepIndex > 0) stepIndex -= 1 },
                onNextStep = { if (stepIndex < threeSteps.lastIndex) stepIndex += 1 },
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        assertEquals(1, stepIndex)

        composeRule.onRoot().performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        assertEquals(0, stepIndex)
    }

    @Test
    fun `swipes do not navigate while touch exploration is on`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)
        var stepIndex by mutableIntStateOf(1)

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = stepIndex,
                onPreviousStep = { if (stepIndex > 0) stepIndex -= 1 },
                onNextStep = { if (stepIndex < threeSteps.lastIndex) stepIndex += 1 },
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        assertTrue(actionsFor("Bước tiếp theo").isEmpty())

        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        assertEquals(1, stepIndex)

        composeRule.onRoot().performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        assertEquals(1, stepIndex)
    }

    @Test
    fun `first step swipe right does nothing and last step swipe left completes`() {
        setAccessibilityState(touchExplorationEnabled = false, serviceEnabled = false)
        var stepIndex by mutableIntStateOf(0)
        var completed = false

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = stepIndex,
                onPreviousStep = { if (stepIndex > 0) stepIndex -= 1 },
                onNextStep = { if (stepIndex < threeSteps.lastIndex) stepIndex += 1 },
                onCompleteJourney = { completed = true },
                onResetRoute = {},
                onBack = {},
            )
        }

        composeRule.onRoot().performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        assertEquals(0, stepIndex)
        assertFalse(completed)

        composeRule.runOnIdle { stepIndex = threeSteps.lastIndex }
        composeRule.waitForIdle()
        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertEquals(threeSteps.lastIndex, stepIndex)
        assertTrue(completed)
    }

    @Test
    fun `TalkBack displays previous next and complete controls with boundaries`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)
        var stepIndex by mutableIntStateOf(0)
        var completed = false

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = stepIndex,
                onPreviousStep = { if (stepIndex > 0) stepIndex -= 1 },
                onNextStep = { if (stepIndex < threeSteps.lastIndex) stepIndex += 1 },
                onCompleteJourney = { completed = true },
                onResetRoute = {},
                onBack = {},
            )
        }

        composeRule.onNodeWithText("Bước trước").assertIsNotEnabled()
        composeRule.onNodeWithText("Bước tiếp theo")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()
        assertEquals(1, stepIndex)

        composeRule.onNodeWithText("Bước trước").assertIsEnabled()
        composeRule.onNodeWithText("Bước tiếp theo")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()
        assertEquals(2, stepIndex)

        composeRule.onNodeWithText("Bước trước").assertIsEnabled()
        composeRule.onNodeWithText("Hoàn tất")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(2, stepIndex)
        assertTrue(completed)
        assertTrue(actionsFor("Hoàn tất").isEmpty())
    }

    @Test
    fun `step progress is not a separate traversal stop and spoken announcement omits step ordinals`() {
        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = 1,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        val announcement = paneTitle()
        assertEquals("Hướng dẫn đến Thư viện. Rẽ phải tại sảnh", announcement)
        assertFalse(announcement.contains("Bước thứ"))
        assertTrue(
            composeRule.onAllNodesWithContentDescription("Bước 2 trên 3")
                .fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("BƯỚC 2 / 3").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `spoken step announcement omits final step ordinal and attaches vi-VN locale span`() {
        assertEquals("bảy", vietnameseCardinal(7))
        assertEquals("mười lăm", vietnameseCardinal(15))
        assertEquals("hai mươi mốt", vietnameseCardinal(21))

        var stepIndex by mutableIntStateOf(1)
        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = stepIndex,
                onPreviousStep = {},
                onNextStep = { stepIndex = 2 },
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        composeRule.onNodeWithText("Bước tiếp theo").performClick()
        composeRule.mainClock.advanceTimeBy(200)
        composeRule.waitForIdle()

        val liveNode = composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion),
            useUnmergedTree = true,
        ).fetchSemanticsNode()
        val annotated = liveNode.config[SemanticsProperties.Text].single()
        assertEquals("Đi thẳng đến cổng", annotated.text)
        assertFalse(annotated.text.contains("Bước thứ"))
        assertTrue(
            annotated.spanStyles.any { span ->
                span.item.localeList?.localeList?.any { it.toLanguageTag() == "vi-VN" } == true
            },
        )
    }

    @Test
    fun `accessibility service without touch exploration shows controls and suppresses app swipes`() {
        setAccessibilityState(touchExplorationEnabled = false, serviceEnabled = true)
        var stepIndex by mutableIntStateOf(0)

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = stepIndex,
                onPreviousStep = { if (stepIndex > 0) stepIndex -= 1 },
                onNextStep = { if (stepIndex < threeSteps.lastIndex) stepIndex += 1 },
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        composeRule.onNodeWithText("Bước tiếp theo").assertExists()
        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        assertEquals(0, stepIndex)
    }

    @Test
    fun `step controls stay visible when touch exploration is off`() {
        setAccessibilityState(touchExplorationEnabled = false, serviceEnabled = false)
        var stepIndex by mutableIntStateOf(1)

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = stepIndex,
                onPreviousStep = { if (stepIndex > 0) stepIndex -= 1 },
                onNextStep = { if (stepIndex < threeSteps.lastIndex) stepIndex += 1 },
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        // The explicit controls remain visible without TalkBack so visual users
        // can also report a blocked segment.
        composeRule.onNodeWithText("Bước trước").assertExists()
        composeRule.onNodeWithText("Bước tiếp theo").assertExists()
        composeRule.onNodeWithText("Bước tiếp theo").performClick()
        composeRule.waitForIdle()
        assertEquals(2, stepIndex)
    }

    @Test
    fun `blockage pause replaces walking controls with confirm and undo prompts`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)
        var confirmed = false
        var undone = false

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = 1,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
                blockage = BlockageReport(
                    phase = BlockagePhase.CONFIRM_LOCATION,
                    landmarkName = "Đầu bồn cây trái",
                    reportedEdgeId = "E05",
                    previousRoute = previousRouteFixture,
                    previousProgress = 1,
                    requestId = 1,
                ),
                onConfirmLocation = { confirmed = true },
                onUndoReport = { undone = true },
            )
        }

        // Walking controls yield to the confirmation prompt while paused.
        assertTrue(
            composeRule.onAllNodesWithText("Bước tiếp theo").fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("Bước trước").fetchSemanticsNodes().isEmpty(),
        )
        val announcement = paneTitle()
        assertTrue(announcement.contains("Đã đổi đường đến Thư viện."))
        assertTrue(announcement.contains("Đầu bồn cây trái"))

        composeRule.onNodeWithText("Tôi đang ở mốc này").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertTrue(confirmed)

        composeRule.onNodeWithText("Hoàn tác báo chặn").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertTrue(undone)
    }

    @Test
    fun `final step without arrival cue does not complete and disables forward action`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)
        val nonArrivalSteps = listOf(
            step(number = 1, instruction = "Đi thẳng đến thư viện"),
            step(number = 2, instruction = "Rẽ phải tại sảnh", isArrival = false),
        )
        var completed = false

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = nonArrivalSteps,
                currentStepIndex = nonArrivalSteps.lastIndex,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = { completed = true },
                onResetRoute = {},
                onBack = {},
            )
        }

        composeRule.onNodeWithText("Bước tiếp theo").assertIsNotEnabled()
        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        assertFalse(completed)
    }

    @Test
    fun `final step with arrival cue completes when forward action activated`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)
        var completed = false

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = threeSteps.lastIndex,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = { completed = true },
                onResetRoute = {},
                onBack = {},
            )
        }

        composeRule.onNodeWithText("Hoàn tất")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()
        assertTrue(completed)
    }

    @Test
    fun `final step without arrival cue exposes an explanatory message`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)
        val nonArrivalSteps = listOf(
            step(number = 1, instruction = "Đi thẳng đến thư viện"),
            step(number = 2, instruction = "Rẽ phải tại sảnh", isArrival = false),
        )

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = nonArrivalSteps,
                currentStepIndex = nonArrivalSteps.lastIndex,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        val app = RuntimeEnvironment.getApplication()
        composeRule.onNodeWithText(app.getString(R.string.guidance_missing_arrival_cue))
            .assertExists()
    }

    @Test
    fun `final step with arrival cue does not expose unavailable completion warning`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = threeSteps.lastIndex,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        val app = RuntimeEnvironment.getApplication()
        assertTrue(
            composeRule.onAllNodesWithText(app.getString(R.string.guidance_missing_arrival_cue))
                .fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `direction icon respects structured action over left or right landmark text`() {
        assertEquals(
            R.drawable.ic_direction_straight,
            directionIconRes(
                action = "go_straight",
                instructionVi = "Đi thẳng, dọc theo Dọc bồn cây và vỉa hè bên trái.",
            ),
        )
        assertEquals(
            R.drawable.ic_direction_straight,
            directionIconRes(
                action = "go_straight",
                instructionVi = "Đi thẳng, dọc theo Đường phải Giảng đường 1, sát tường Giảng đường 1 bên phải, bồn cây bên trái.",
            ),
        )
        assertEquals(
            R.drawable.ic_direction_straight,
            directionIconRes(
                action = "orientation",
                instructionVi = "Bạn đang đứng tại Cổng phụ phải, quay mặt vào khuôn viên trường theo hướng nam.",
            ),
        )
        assertEquals(
            R.drawable.ic_direction_left,
            directionIconRes(action = "turn_left_90", instructionVi = "Rẽ trái."),
        )
        assertEquals(
            R.drawable.ic_direction_right,
            directionIconRes(action = "bear_right", instructionVi = "Đi chếch sang phải."),
        )
        assertEquals(
            R.drawable.ic_pin,
            directionIconRes(action = "arrival", instructionVi = "Cửa vào Tòa I."),
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "qwerty")
    fun `external hardware keyboard without accessibility service shows controls and suppresses app swipes`() {
        setAccessibilityState(touchExplorationEnabled = false, serviceEnabled = false)
        var stepIndex by mutableIntStateOf(0)

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = threeSteps,
                currentStepIndex = stepIndex,
                onPreviousStep = { if (stepIndex > 0) stepIndex -= 1 },
                onNextStep = { if (stepIndex < threeSteps.lastIndex) stepIndex += 1 },
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
            )
        }

        composeRule.onNodeWithText("Bước tiếp theo").assertIsEnabled()
        composeRule.onNodeWithContentDescription("Hủy hành trình")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.RequestFocus))
        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        assertEquals(0, stepIndex)
    }

    @Test
    fun `distance requires explicit controlled synthetic test mode and finite positive totals`() {
        assertFalse(shouldShowStepDistance(distanceM = 12.0, provenance = "surveyed"))
        assertFalse(shouldShowStepDistance(distanceM = 0.0, provenance = "synthetic"))
        assertFalse(shouldShowStepDistance(distanceM = Double.NaN, provenance = "synthetic"))
        assertFalse(shouldShowStepDistance(distanceM = 12.0, provenance = "synthetic"))
        assertTrue(
            shouldShowStepDistance(
                distanceM = 12.0,
                provenance = "synthetic",
                totalDistanceM = 30.0,
                controlledTestMode = true,
            ),
        )
        assertFalse(
            shouldShowStepDistance(
                distanceM = 12.0,
                provenance = "surveyed",
                totalDistanceM = 30.0,
                controlledTestMode = true,
            ),
        )
        assertFalse(
            shouldShowStepDistance(
                distanceM = 12.0,
                provenance = "synthetic",
                totalDistanceM = 0.0,
                controlledTestMode = true,
            ),
        )
        assertFalse(
            shouldShowStepDistance(
                distanceM = Double.POSITIVE_INFINITY,
                provenance = "synthetic",
                totalDistanceM = 30.0,
                controlledTestMode = true,
            ),
        )

        composeRule.setContent {
            StepGuidanceScreen(
                destinationPoi = destination,
                steps = steps,
                currentStepIndex = 0,
                onPreviousStep = {},
                onNextStep = {},
                onCompleteJourney = {},
                onResetRoute = {},
                onBack = {},
                provenance = "surveyed",
            )
        }

        assertFalse(paneTitle().contains("Khoảng 12 mét"))
        assertFalse(liveRegionText().contains("Khoảng 12 mét"))
        assertTrue(
            composeRule.onAllNodesWithText("12 mét").fetchSemanticsNodes().isEmpty(),
        )
    }
}
