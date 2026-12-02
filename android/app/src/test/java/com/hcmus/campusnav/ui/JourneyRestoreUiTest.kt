package com.hcmus.campusnav.ui

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.hcmus.campusnav.navigation.*
import com.hcmus.campusnav.state.*
import kotlinx.coroutines.*
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class JourneyRestoreUiTest {
    @get:Rule val compose = createComposeRule()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    @After fun cleanup() { scope.cancel() }

    @Test fun `cold launch opens saved guidance after asynchronous campus load without resetting to origin`() {
        val campus = CompletableDeferred<CampusSnapshot>()
        val route = RouteResultDto("OK", true, "A", "B", "", listOf("A", "B"), listOf("E01"),
            0.0, 1.0, "unit", listOf(
                RouteStepDto(1, "Quay mặt về lối đi.", "orientation", 0.0, null, "A", "A", emptyList(), true, false, emptyList()),
                RouteStepDto(2, "Đi men theo bồn cây bên trái.", "go_straight", 0.0, "E01", "A", "B", emptyList(), false, false, emptyList()),
                RouteStepDto(3, "Bạn đã đến Tòa B.", "arrival", 0.0, null, "B", "B", emptyList(), false, true, emptyList())),
            emptyList(), "surveyed")
        val saved = JourneyCheckpoint("survey-v1", route, 1, 1, emptySet(), null, "journey-test",
            JourneyMode.ACCESSIBILITY, JourneyResumeScreen.GUIDANCE)
        val engine = object : NavigationEngine {
            override suspend fun loadCampus() = campus.await()
            override suspend fun findRoute(originId: String, destinationId: String): RouteResultDto =
                error("Restoration must use the saved route, not recalculate it")
        }
        val store = object : JourneyStore {
            override fun read() = saved
            override fun write(checkpoint: JourneyCheckpoint?) = Unit
        }
        val vm = JourneyViewModel(engine, scope, store)
        compose.setContent { VoiceNavigatorTheme { CampusNavApp(vm) } }
        compose.runOnIdle {
            campus.complete(CampusSnapshot("Survey", "surveyed", "unit", listOf(
                PoiSummary("A", "Tòa A", emptyList(), "", true, null),
                PoiSummary("B", "Tòa B", emptyList(), "", true, null)), "survey-v1"))
        }
        compose.waitForIdle()
        // The hero text is intentionally removed from accessibility traversal;
        // the single step announcement contains the instruction and step number.
        compose.onNodeWithText("Đi men theo bồn cây bên trái.", substring = true).assertExists()
        compose.onNodeWithText("Bạn muốn xuất phát từ đâu?").assertDoesNotExist()
        compose.runOnIdle { vm.nextStep() }
        compose.onNodeWithText("Bạn đã đến Tòa B.", substring = true).assertExists()
    }
}
