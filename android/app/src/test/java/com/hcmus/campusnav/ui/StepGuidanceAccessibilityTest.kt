package com.hcmus.campusnav.ui

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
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
import com.hcmus.campusnav.navigation.RouteStepDto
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
            .config[SemanticsActions.CustomActions]

    private fun paneTitle(): String =
        composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
            useUnmergedTree = true,
        ).fetchSemanticsNode().config[SemanticsProperties.PaneTitle]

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
    fun `guidance exposes no app-owned back or reset control as a traversal stop`() {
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
        assertTrue(
            composeRule.onAllNodesWithContentDescription("Đặt lại hành trình")
                .fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            actionsFor("Bước tiếp theo").any { it.label == "Đặt lại hành trình" },
        )
    }

    @Test
    fun `custom actions are exposed on the first control`() {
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

        val actions = actionsFor("Bước tiếp theo")
        assertEquals(
            listOf("Đọc lại bước hiện tại", "Đặt lại hành trình"),
            actions.map { it.label },
        )
        assertTrue(
            composeRule.onAllNodesWithText("Đi thẳng đến thư viện")
                .fetchSemanticsNodes().isEmpty(),
        )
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

        val middleActions = actionsFor("Bước tiếp theo")
        assertTrue(middleActions.any { it.label == "Bước trước" })
        assertFalse(middleActions.any { it.label == "Hoàn tất hành trình" })
        assertTrue(middleActions.first { it.label == "Bước trước" }.action())
        composeRule.waitForIdle()
        assertEquals(0, stepIndex)

        composeRule.onNodeWithText("Bước tiếp theo").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Bước tiếp theo").performClick()
        composeRule.waitForIdle()
        assertEquals(2, stepIndex)

        val lastActions = actionsFor("Hoàn tất hành trình")
        assertTrue(lastActions.any { it.label == "Bước trước" })
        assertFalse(lastActions.any { it.label == "Bước tiếp theo" })

        composeRule.onNodeWithText("Hoàn tất hành trình")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()
        assertTrue(completed)
    }

    @Test
    fun `reset journey action is executable and opens the confirmation dialog`() {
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

        val actions = actionsFor("Bước tiếp theo")
        assertTrue(actions.first { it.label == "Đặt lại hành trình" }.action())
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Đặt lại hành trình?").assertExists()
    }

    @Test
    fun `guidance pane title carries destination and first step summary`() {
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

        val title = paneTitle()
        assertTrue(title.contains("Hướng dẫn đến Thư viện"))
        assertTrue(title.contains("Bước 1 trên 2"))
        assertTrue(title.contains("Đi thẳng đến thư viện"))
        assertTrue(title.contains("Khoảng 12 mét"))
        assertEquals(
            1,
            composeRule.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
                useUnmergedTree = true,
            ).fetchSemanticsNodes().size,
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
    fun `guidance shows only the current step in its single announcement`() {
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

        val title = paneTitle()
        assertTrue(title.contains("Bước 2 trên 3"))
        assertTrue(title.contains("Rẽ phải tại sảnh"))
        assertFalse(title.contains("Đi thẳng đến thư viện"))
        assertFalse(title.contains("Đi thẳng đến cổng"))
        assertTrue(
            composeRule.onAllNodesWithText("Rẽ phải tại sảnh").fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("Trước:", substring = true).fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("Tiếp:", substring = true).fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `final step instruction summary includes step number distance and final notice`() {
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

        val title = paneTitle()
        assertTrue(title.contains("Bước 3 trên 3"))
        assertTrue(title.contains("Khoảng 12 mét"))
        assertTrue(title.contains("Đây là bước cuối cùng."))
        assertFalse(title.contains("Bạn đã đến đích"))
    }

    @Test
    fun `completion announcement is distinct from final-step notice`() {
        composeRule.setContent {
            JourneyCompleteScreen(
                destinationPoi = destination,
                totalSteps = threeSteps.size,
                onFinish = {},
                onStartNewJourney = {},
            )
        }

        composeRule.onNodeWithText("Bạn đã đến đích").assertExists()
        assertTrue(
            composeRule.onAllNodesWithText("Đây là bước cuối cùng.").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `completion exposes finish as first action and start another as second`() {
        composeRule.setContent {
            JourneyCompleteScreen(
                destinationPoi = destination,
                totalSteps = threeSteps.size,
                onFinish = {},
                onStartNewJourney = {},
            )
        }

        val title = composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
            useUnmergedTree = true,
        ).fetchSemanticsNode().config[SemanticsProperties.PaneTitle]
        assertEquals("Bạn đã đến đích: Thư viện", title)

        val actions = clickableLabels()
        assertEquals(2, actions.size)
        assertTrue(actions[0].contains("Hoàn tất"))
        assertTrue(actions[1].contains("Bắt đầu hành trình khác"))
    }

    @Test
    fun `next is first and previous second in accessibility order`() {
        setAccessibilityState(touchExplorationEnabled = true, serviceEnabled = true)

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

        val actions = clickableLabels()
        assertEquals(2, actions.size)
        assertTrue(actions[0].contains("Bước tiếp theo"))
        assertTrue(actions[1].contains("Bước trước"))
    }

    @Test
    fun `instruction progress and landmark are not traversal stops`() {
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
    fun `changing steps changes one pane title and no duplicate instruction node`() {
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

        assertTrue(paneTitle().contains("Bước 1 trên 3"))

        composeRule.onNodeWithText("Bước tiếp theo").performClick()
        composeRule.waitForIdle()

        val title = paneTitle()
        assertTrue(title.contains("Bước 2 trên 3"))
        assertTrue(title.contains("Rẽ phải tại sảnh"))
        assertFalse(title.contains("Bước 1 trên 3"))
        assertEquals(
            1,
            composeRule.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
                useUnmergedTree = true,
            ).fetchSemanticsNodes().size,
        )
        assertTrue(
            composeRule.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion),
            ).fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("Rẽ phải tại sảnh").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `repeat action changes the pane title again`() {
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

        val baseTitle = paneTitle()
        assertTrue(
            actionsFor("Bước tiếp theo")
                .first { it.label == "Đọc lại bước hiện tại" }
                .action(),
        )
        composeRule.waitForIdle()

        val repeatedTitle = paneTitle()
        assertTrue(repeatedTitle.startsWith("Đọc lại."))
        assertTrue(repeatedTitle.contains(baseTitle))

        assertTrue(
            actionsFor("Bước tiếp theo")
                .first { it.label == "Đọc lại bước hiện tại" }
                .action(),
        )
        composeRule.waitForIdle()
        assertEquals(baseTitle, paneTitle())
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

        val swipeHint = RuntimeEnvironment.getApplication()
            .getString(R.string.swipe_navigation_hint)
        composeRule.onNodeWithText(swipeHint).assertExists()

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
        val talkbackHint = RuntimeEnvironment.getApplication()
            .getString(R.string.talkback_navigation_hint)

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

        composeRule.onNodeWithText(talkbackHint).assertExists()
        assertTrue(
            actionsFor("Bước tiếp theo").any { it.label == "Bước trước" },
        )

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
        composeRule.onNodeWithText("Hoàn tất hành trình")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(2, stepIndex)
        assertTrue(completed)
        assertTrue(
            actionsFor("Hoàn tất hành trình").any { it.label == "Bước trước" },
        )
    }

    @Test
    fun `step progress is carried by the pane title and not a separate traversal stop`() {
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

        assertTrue(paneTitle().contains("Bước 2 trên 3"))
        assertTrue(
            composeRule.onAllNodesWithContentDescription("Bước 2 trên 3")
                .fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("BƯỚC 2 / 3").fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `accessibility service without touch exploration shows controls and suppresses app swipes`() {
        setAccessibilityState(touchExplorationEnabled = false, serviceEnabled = true)
        var stepIndex by mutableIntStateOf(0)
        val accessibilityHint = RuntimeEnvironment.getApplication()
            .getString(R.string.accessibility_navigation_hint)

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

        composeRule.onNodeWithText(accessibilityHint).assertExists()
        composeRule.onNodeWithText("Bước tiếp theo").assertExists()
        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        assertEquals(0, stepIndex)
    }

    @Test
    fun `TalkBack controls are absent when touch exploration is off`() {
        setAccessibilityState(touchExplorationEnabled = false, serviceEnabled = false)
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

        assertTrue(
            composeRule.onAllNodesWithText("Bước trước").fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("Bước tiếp theo").fetchSemanticsNodes().isEmpty(),
        )
    }
}
