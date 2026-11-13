package com.hcmus.campusnav.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.CampusSnapshot
import com.hcmus.campusnav.navigation.NavigationEngine
import com.hcmus.campusnav.navigation.RouteResultDto
import com.hcmus.campusnav.state.JourneyViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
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
class CampusNavAppStartupTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    private class StartupEngine : NavigationEngine {
        override suspend fun loadCampus(): CampusSnapshot {
            return CampusSnapshot(
                dataLabel = "test",
                provenance = "synthetic",
                costPolicy = "standard",
                pois = emptyList(),
            )
        }

        override suspend fun findRoute(originId: String, destinationId: String): RouteResultDto {
            error("Route calculation is not expected before both endpoints are selected.")
        }
    }

    @After
    fun tearDown() {
        testScope.cancel()
    }

    @Test
    fun `app starts directly at origin without a second logo-only splash or demo shell`() {
        val app = RuntimeEnvironment.getApplication()
        val originTitle = app.getString(R.string.where_are_you)
        val viewModel = JourneyViewModel(StartupEngine(), testScope)

        composeRule.setContent {
            VoiceNavigatorTheme {
                CampusNavApp(viewModel)
            }
        }

        composeRule.onNodeWithText(originTitle).assertExists()
        assertTrue(
            composeRule.onAllNodesWithText("VoiceNavigator").fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText("Demo").fetchSemanticsNodes().isEmpty(),
        )
    }
}
