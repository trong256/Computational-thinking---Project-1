package com.hcmus.campusnav.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.PoiSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class JourneyCompleteScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val destination = PoiSummary(
        id = "N02",
        nameVi = "Thư viện",
        aliases = emptyList(),
        zone = "Khu học tập",
        isPoi = true,
        arrivalCue = null,
    )

    private fun showScreen(
        onStartNewJourney: () -> Unit = {},
        onBack: () -> Unit = {},
        onExitApp: () -> Unit = {},
    ) {
        composeRule.setContent {
            JourneyCompleteScreen(
                destinationPoi = destination,
                totalSteps = 3,
                onStartNewJourney = onStartNewJourney,
                onBack = onBack,
                onExitApp = onExitApp,
            )
        }
    }

    @Test
    fun `completion screen announces completion once via pane title and focuses actions directly`() {
        showScreen()

        val paneTitle = composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
            useUnmergedTree = true,
        ).fetchSemanticsNode().config[SemanticsProperties.PaneTitle]
        assertEquals("Bạn đã hoàn thành lộ trình đến Thư viện", paneTitle)

        // Visual summary texts are excluded from TalkBack traversal so completion is
        // not repeated after paneTitle.
        assertTrue(composeRule.onAllNodesWithText("Bạn đã hoàn thành lộ trình").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Thư viện").fetchSemanticsNodes().isEmpty())
        assertTrue(
            composeRule.onAllNodesWithText("Bạn đã xem hết 3 bước hướng dẫn của hành trình.")
                .fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithText("Bắt đầu hành trình khác").assertIsDisplayed()
        composeRule.onNodeWithText("Thoát ứng dụng").assertIsDisplayed()
    }

    @Test
    fun `start another action invokes the new journey callback`() {
        var startAnotherCalled = false
        showScreen(
            onStartNewJourney = { startAnotherCalled = true },
        )


        composeRule.onNodeWithText("Bắt đầu hành trình khác").performClick()
        composeRule.waitForIdle()
        assertTrue(startAnotherCalled)
    }

    @Test
    fun `exit invokes only the exit callback`() {
        var exitCalled = false
        showScreen(
            onStartNewJourney = { error("Exit must not reset the journey") },
            onExitApp = { exitCalled = true },
        )

        composeRule.onNodeWithText("Thoát ứng dụng").performClick()
        composeRule.waitForIdle()
        assertTrue(exitCalled)
    }

    @Test
    fun `system back opens reset confirmation dialog`() {
        var backCalled = false
        showScreen(onBack = { backCalled = true })

        composeRule.activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitForIdle()

        val app = RuntimeEnvironment.getApplication()
        composeRule.onNodeWithText(app.getString(R.string.reset_route_dialog_title))
            .assertIsDisplayed()
        composeRule.onNodeWithText(app.getString(R.string.reset_route_dialog_message))
            .assertIsDisplayed()
        composeRule.onNodeWithText(app.getString(R.string.reset_route_confirm))
            .assertIsDisplayed()
        composeRule.onNodeWithText(app.getString(R.string.reset_route_cancel))
            .assertIsDisplayed()
        assertFalse("Back callback must not run until confirm", backCalled)
    }

    @Test
    fun `cancel dismisses dialog and preserves completion state`() {
        var backCalled = false
        showScreen(onBack = { backCalled = true })

        composeRule.activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(
            RuntimeEnvironment.getApplication().getString(R.string.reset_route_cancel),
        ).performClick()
        composeRule.waitForIdle()

        assertFalse("Cancel must not invoke back callback", backCalled)
        // Completion actions remain visible after cancel.
        composeRule.onNodeWithText("Bắt đầu hành trình khác").assertIsDisplayed()
        composeRule.onNodeWithText(
            RuntimeEnvironment.getApplication().getString(R.string.reset_route_dialog_title),
        ).assertDoesNotExist()
    }

    @Test
    fun `confirm resets and invokes back callback`() {
        var backCalled = false
        showScreen(onBack = { backCalled = true })

        composeRule.activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(
            RuntimeEnvironment.getApplication().getString(R.string.reset_route_confirm),
        ).performClick()
        composeRule.waitForIdle()

        assertTrue("Confirm must invoke back callback", backCalled)
    }

    @Test
    fun `dialog title message and actions are readable semantics nodes`() {
        showScreen()

        composeRule.activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitForIdle()

        val app = RuntimeEnvironment.getApplication()
        val title = app.getString(R.string.reset_route_dialog_title)
        val message = app.getString(R.string.reset_route_dialog_message)

        // Title and message each appear exactly once in the merged semantics tree.
        composeRule.onAllNodesWithText(title).assertCountEquals(1)
        composeRule.onAllNodesWithText(message).assertCountEquals(1)
        composeRule.onAllNodesWithText(app.getString(R.string.reset_route_confirm))
            .assertCountEquals(1)
        composeRule.onAllNodesWithText(app.getString(R.string.reset_route_cancel))
            .assertCountEquals(1)
    }
}
