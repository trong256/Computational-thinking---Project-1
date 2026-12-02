package com.hcmus.campusnav.ui

import androidx.activity.ComponentActivity
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.CampusSnapshot
import com.hcmus.campusnav.navigation.DestinationAvailability
import com.hcmus.campusnav.navigation.EngineDataException
import com.hcmus.campusnav.navigation.NavigationEngine
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.navigation.RouteResultDto
import com.hcmus.campusnav.navigation.RouteStepDto
import com.hcmus.campusnav.state.JourneyViewModel
import com.hcmus.campusnav.state.RouteReadiness
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CampusNavFlowRegressionTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val testScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    @After
    fun tearDown() {
        testScope.cancel()
    }

    private val testPois = listOf(
        PoiSummary("N01", "Cổng phụ trái", listOf("cổng phụ trái"), "Khu vực cổng phụ", true, "Cổng phụ trái"),
        PoiSummary("N02", "Cổng phụ phải", listOf("cổng phụ phải"), "Khu vực cổng phụ", true, "Cổng phụ phải"),
        PoiSummary("N11", "Lối vào Tòa I gần Tòa C", listOf("sảnh tòa i", "tòa i"), "Khu vực Tòa I", true, "Cửa Tòa I"),
        PoiSummary("N18", "Lối vào Giảng đường 1", listOf("gd1", "giảng đường 1"), "Khu vực Giảng đường 1", true, "Cửa GD1"),
    )

    private class FakeVoiceSpeechSession : VoiceSpeechSession {
        private var onReady: (() -> Unit)? = null
        private var onEnd: (() -> Unit)? = null
        private var onResults: ((List<String>) -> Unit)? = null
        private var onError: ((Int) -> Unit)? = null
        var cancelled: Boolean = false
        var destroyed: Boolean = false

        override fun startListening(
            biasingStrings: List<String>,
            onReady: () -> Unit,
            onEndOfSpeech: () -> Unit,
            onResults: (List<String>) -> Unit,
            onError: (Int) -> Unit,
        ) {
            this.onReady = onReady
            this.onEnd = onEndOfSpeech
            this.onResults = onResults
            this.onError = onError
            onReady()
        }

        fun emitResult(spoken: String) {
            emitResults(listOf(spoken))
        }

        fun emitResults(spoken: List<String>) {
            onEnd?.invoke()
            onResults?.invoke(spoken)
        }

        override fun cancel() {
            cancelled = true
        }

        override fun destroy() {
            destroyed = true
        }
    }

    private class ControllableFlowEngine(
        private val pois: List<PoiSummary>,
        var availabilityByOrigin: Map<String, Map<String, DestinationAvailability>> = emptyMap(),
        var manualRouteMode: Boolean = false,
        var failRouteWithException: Boolean = false,
        var unavailablePairs: Set<Pair<String, String>> = emptySet(),
    ) : NavigationEngine {

        data class RouteCall(
            val originId: String,
            val destinationId: String,
            val deferred: CompletableDeferred<RouteResultDto> = CompletableDeferred(),
        )

        val routeCalls = mutableListOf<RouteCall>()

        override suspend fun loadCampus(): CampusSnapshot = CampusSnapshot(
            dataLabel = "Bản đồ khảo sát thực địa",
            provenance = "surveyed",
            costPolicy = "topological_unit_step_count",
            pois = pois,
        )

        override suspend fun probeReachableDestinations(
            originId: String,
            destinationIds: List<String>,
        ): Map<String, DestinationAvailability> {
            return availabilityByOrigin[originId].orEmpty()
        }

        override suspend fun findRoute(originId: String, destinationId: String): RouteResultDto {
            val call = RouteCall(originId, destinationId)
            routeCalls.add(call)
            if (manualRouteMode) {
                return call.deferred.await()
            }
            if (failRouteWithException) {
                throw EngineDataException("Lỗi tạm thời khi tính tuyến.")
            }
            if ((originId to destinationId) in unavailablePairs) {
                return RouteResultDto(
                    status = "NO_ROUTE",
                    ok = false,
                    originId = originId,
                    destinationId = destinationId,
                    messageVi = "Hiện chưa có tuyến khảo sát giữa hai địa điểm này.",
                    nodeIds = emptyList(),
                    edgeIds = emptyList(),
                    totalDistanceM = 0.0,
                    totalCost = 0.0,
                    costPolicy = "topological_unit_step_count",
                    steps = emptyList(),
                    provisional = emptyList(),
                    dataProvenance = "surveyed",
                )
            }
            return sampleValidRoute(originId, destinationId)
        }
    }

    private fun validRoute(originId: String, destinationId: String): RouteResultDto =
        sampleValidRoute(originId, destinationId)

    companion object {
        private fun sampleValidRoute(originId: String, destinationId: String): RouteResultDto = RouteResultDto(
            status = "OK",
            ok = true,
            originId = originId,
            destinationId = destinationId,
            messageVi = "Tìm thấy tuyến.",
            nodeIds = listOf(originId, destinationId),
            edgeIds = listOf("E01"),
            totalDistanceM = 0.0,
            totalCost = 1.0,
            costPolicy = "topological_unit_step_count",
            steps = listOf(
                RouteStepDto(
                    stepNumber = 1,
                    instructionVi = "Đi thẳng từ $originId.",
                    action = "go_straight",
                    distanceM = 0.0,
                    edgeId = "E01",
                    fromId = originId,
                    toId = destinationId,
                    landmarkTexts = listOf("Mốc 1"),
                    isOrientationAnchor = true,
                    isArrivalCue = false,
                    provisionalSemantics = emptyList(),
                ),
                RouteStepDto(
                    stepNumber = 2,
                    instructionVi = "Đã đến $destinationId.",
                    action = "arrival",
                    distanceM = 0.0,
                    edgeId = null,
                    fromId = destinationId,
                    toId = destinationId,
                    landmarkTexts = emptyList(),
                    isOrientationAnchor = false,
                    isArrivalCue = true,
                    provisionalSemantics = emptyList(),
                ),
            ),
            provisional = emptyList(),
            dataProvenance = "surveyed",
        )
    }

    private fun scrollToPoi(contentDescription: String) {
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasContentDescription(contentDescription))
        composeRule.waitForIdle()
    }

    private fun assertVoicePromptPane(titleRes: Int, hintRes: Int) {
        val app = RuntimeEnvironment.getApplication()
        val expected = "${app.getString(titleRes)} ${app.getString(hintRes)}"
        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, expected),
            useUnmergedTree = true,
        ).assertExists()
    }

    @Test
    fun `rehearsal screen and ViewModel progress survive saved state restoration`() {
        val app = RuntimeEnvironment.getApplication()
        val viewModel = JourneyViewModel(
            ControllableFlowEngine(
                pois = testPois,
                availabilityByOrigin = defaultAvailability(),
            ),
            testScope,
        )
        val restorationTester = StateRestorationTester(composeRule)
        restorationTester.setContent {
            VoiceNavigatorTheme {
                CampusNavApp(viewModel)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Cổng phụ trái").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        scrollToPoi("Lối vào Tòa I gần Tòa C")
        composeRule.onNodeWithContentDescription("Lối vào Tòa I gần Tòa C").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.start_navigation_action)).performClick()
        composeRule.waitForIdle()

        viewModel.nextStep()
        assertEquals(1, viewModel.state.value.currentStepIndex)
        val guidancePane = app.getString(
            R.string.guidance_pane_title,
            "Lối vào Tòa I gần Tòa C",
        )
        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, guidancePane),
            useUnmergedTree = true,
        ).assertExists()

        // StateRestorationTester exercises the rememberSaveable Activity state
        // contract; the same ViewModel models configuration-change retention.
        restorationTester.emulateSavedInstanceStateRestore()
        composeRule.waitForIdle()

        assertEquals(1, viewModel.state.value.currentStepIndex)
        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, guidancePane),
            useUnmergedTree = true,
        ).assertExists()
    }

    private fun defaultAvailability(): Map<String, Map<String, DestinationAvailability>> = mapOf(
        "N01" to mapOf(
            "N02" to DestinationAvailability("N02", reachable = true, stepCount = 5, status = "OK"),
            "N11" to DestinationAvailability("N11", reachable = true, stepCount = 6, status = "OK"),
            "N18" to DestinationAvailability("N18", reachable = false, stepCount = 0, status = "NO_ROUTE"),
        ),
        "N11" to mapOf(
            "N01" to DestinationAvailability("N01", reachable = true, stepCount = 6, status = "OK"),
            "N02" to DestinationAvailability("N02", reachable = true, stepCount = 5, status = "OK"),
            "N18" to DestinationAvailability("N18", reachable = false, stepCount = 0, status = "NO_ROUTE"),
        ),
    )

    @Test
    @Config(sdk = [34], qualifiers = "w320dp-h640dp-hdpi")
    fun `compact display with doubled text keeps journey buttons reachable`() {
        val app = RuntimeEnvironment.getApplication()
        val viewModel = JourneyViewModel(ControllableFlowEngine(testPois), testScope)
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                VoiceNavigatorTheme { CampusNavApp(viewModel) }
            }
        }
        composeRule.waitForIdle()
        fun openListAndConfirm(name: String) {
            composeRule.onNodeWithText(app.getString(R.string.choose_from_list))
                .assertIsDisplayed().performClick()
            composeRule.waitForIdle()
            scrollToPoi(name)
            composeRule.onNodeWithContentDescription(name).performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
                .performScrollTo().assertIsDisplayed().performClick()
            composeRule.waitForIdle()
        }
        openListAndConfirm("Cổng phụ trái")
        openListAndConfirm("Cổng phụ phải")
        composeRule.onNodeWithText(app.getString(R.string.start_navigation_action))
            .assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        for (label in listOf(R.string.guidance_next_action, R.string.guidance_previous_action,
            R.string.guidance_repeat_button, R.string.guidance_block_button)) {
            val button = composeRule.onNodeWithText(app.getString(label)).assertIsDisplayed()
            val bounds = button.fetchSemanticsNode().boundsInRoot
            val viewport = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
            assertTrue("Button must fit in the viewport: $label", viewport.contains(bounds.topLeft) &&
                bounds.right <= viewport.right && bounds.bottom <= viewport.bottom)
        }
        composeRule.onNodeWithText(app.getString(R.string.guidance_next_action)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.guidance_complete_action)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.start_another_journey_action))
            .assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertVoicePromptPane(R.string.where_are_you, R.string.tap_to_speak_origin)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
    fun `navy redesign visible back and journey actions work through app entry point`() {
        val app = RuntimeEnvironment.getApplication()
        val places = listOf("Cổng phụ trái", "Cổng phụ phải", "Tòa B", "Tòa I", "Tòa C", "Tòa A", "Giảng đường 1")
            .mapIndexed { index, name ->
                PoiSummary("P$index", name, emptyList(), "", true, name)
            }
        val engine = ControllableFlowEngine(places)
        val viewModel = JourneyViewModel(engine, testScope)
        composeRule.setContent { VoiceNavigatorTheme { CampusNavApp(viewModel) } }
        composeRule.waitForIdle()

        fun capture(name: String) {
            composeRule.waitForIdle()
            val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
            val file = File("build/outputs/ui-review/$name.png")
            file.parentFile?.mkdirs()
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        fun openList() {
            composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
            composeRule.waitForIdle()
        }
        fun back() {
            composeRule.onNodeWithContentDescription(app.getString(R.string.navigate_back))
                .assertIsDisplayed().performClick()
            composeRule.waitForIdle()
        }
        fun select(name: String) {
            composeRule.onNodeWithContentDescription(name, substring = true).performClick()
            composeRule.waitForIdle()
        }
        fun confirm() {
            composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
                .performScrollTo().performClick()
            composeRule.waitForIdle()
        }

        capture("01-origin")
        openList()
        capture("02-origin-list")
        composeRule.onNodeWithText(app.getString(R.string.view_campus_map)).performClick()
        composeRule.onNodeWithText(app.getString(R.string.campus_map_title)).assertIsDisplayed()
        composeRule.onNodeWithText(app.getString(R.string.close_campus_map)).performClick()
        back()
        assertVoicePromptPane(R.string.where_are_you, R.string.tap_to_speak_origin)
        openList()
        select("Cổng phụ trái")
        capture("03-place-confirmation")
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.select_origin_title)).assertExists()
        select("Cổng phụ trái")
        confirm()
        capture("04-destination")
        back()
        assertEquals("P0", viewModel.state.value.originId)
        openList()
        select("Cổng phụ trái. " + app.getString(R.string.poi_selected_state))
        confirm()
        openList()
        capture("05-destination-list")
        select("Cổng phụ phải")
        confirm()
        capture("06-route-confirmation")
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        assertVoicePromptPane(R.string.where_do_you_want_to_go, R.string.tap_to_speak_dest)
        openList()
        select("Cổng phụ phải")
        confirm()
        composeRule.onNodeWithText(app.getString(R.string.start_navigation_action))
            .assertIsEnabled().performClick()
        composeRule.waitForIdle()
        capture("07-guidance")
        composeRule.onNodeWithText(app.getString(R.string.guidance_repeat_button)).performClick()
        composeRule.onNodeWithText(app.getString(R.string.guidance_next_action)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.guidance_previous_action)).performClick()
        composeRule.waitForIdle()
        assertEquals(0, viewModel.state.value.currentStepIndex)
        composeRule.onNodeWithText(app.getString(R.string.guidance_next_action)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.guidance_complete_action)).performClick()
        composeRule.waitForIdle()
        capture("08-complete")
        composeRule.onNodeWithText(app.getString(R.string.start_another_journey_action)).performClick()
        composeRule.waitForIdle()
        assertVoicePromptPane(R.string.where_are_you, R.string.tap_to_speak_origin)
    }

    @Test
    fun `list selection confirms origin and destination, reselects within same role, and blocks unavailable destination`() {
        val app = RuntimeEnvironment.getApplication()
        val engine = ControllableFlowEngine(
            pois = testPois,
            availabilityByOrigin = defaultAvailability(),
        )
        val viewModel = JourneyViewModel(engine, testScope)

        composeRule.setContent {
            VoiceNavigatorTheme {
                CampusNavApp(viewModel)
            }
        }
        composeRule.waitForIdle()

        // 1. Open origin list, pick N02, then choose again -> stays in origin role.
        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.select_origin_title)).assertExists()

        composeRule.onNodeWithContentDescription("Cổng phụ phải").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.select_another_poi_action)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.select_origin_title)).assertExists()

        // 2. Search and confirm N01 as origin.
        composeRule.onNodeWithText(app.getString(R.string.search_poi_label)).performTextInput("phụ trái")
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Cổng phụ trái").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action)).performClick()
        composeRule.waitForIdle()

        assertEquals("N01", viewModel.state.value.originId)
        assertNull(viewModel.state.value.destinationId)
        assertTrue(engine.routeCalls.isEmpty())
        assertVoicePromptPane(R.string.where_do_you_want_to_go, R.string.tap_to_speak_dest)

        // 3. Open destination list: unavailable destination N18 explains and blocks confirmation.
        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        val unavailableN18Desc = "Lối vào Giảng đường 1, " +
            app.getString(R.string.destination_unavailable_badge)
        scrollToPoi(unavailableN18Desc)
        composeRule.onNodeWithContentDescription(unavailableN18Desc).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(app.getString(R.string.destination_unavailable_confirmation_note))
            .assertExists()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
            .assertIsNotEnabled()

        // Choose again stays in destination role and preserves origin N01.
        composeRule.onNodeWithText(app.getString(R.string.select_another_poi_action))
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertEquals("N01", viewModel.state.value.originId)
        composeRule.onNodeWithText(app.getString(R.string.select_destination_title)).assertExists()

        // 4. Confirm reachable destination N11 -> shows ready status and enables start.
        val reachableN11Desc = "Lối vào Tòa I gần Tòa C"
        scrollToPoi(reachableN11Desc)
        composeRule.onNodeWithContentDescription(reachableN11Desc).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        assertEquals("N01", viewModel.state.value.originId)
        assertEquals("N11", viewModel.state.value.destinationId)
        assertEquals(1, engine.routeCalls.size)
        assertEquals(RouteReadiness.READY, viewModel.state.value.routeReadiness)
        composeRule.onNodeWithText(app.getString(R.string.start_navigation_action)).assertExists()
        composeRule.onNodeWithText(app.getString(R.string.start_navigation_action))
            .assertIsEnabled()
    }

    @Test
    fun `voice confirmation respects role, blocks unavailable destination, and ignores late callbacks after leaving`() {
        val app = RuntimeEnvironment.getApplication()
        val engine = ControllableFlowEngine(
            pois = testPois,
            availabilityByOrigin = defaultAvailability(),
        )
        val viewModel = JourneyViewModel(engine, testScope)
        val createdSessions = mutableListOf<FakeVoiceSpeechSession>()

        composeRule.setContent {
            VoiceNavigatorTheme {
                CampusNavApp(
                    viewModel = viewModel,
                    speechRecognizerFactory = {
                        FakeVoiceSpeechSession().also { createdSessions.add(it) }
                    },
                )
            }
        }
        composeRule.waitForIdle()

        // 1. Speak origin N01 and confirm.
        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        assertEquals(1, createdSessions.size)
        composeRule.runOnIdle { createdSessions.last().emitResult("Cổng phụ trái") }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        assertEquals("N01", viewModel.state.value.originId)
        assertVoicePromptPane(R.string.where_do_you_want_to_go, R.string.tap_to_speak_dest)

        // 2. Start listening on destination, then open list picker -> late speech result must be ignored.
        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        val staleListSwitchSession = createdSessions.last()

        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        assertTrue(staleListSwitchSession.cancelled)

        composeRule.runOnIdle { staleListSwitchSession.emitResult("Lối vào Tòa I gần Tòa C") }
        composeRule.waitForIdle()
        assertNull(viewModel.state.value.destinationId)
        composeRule.onNodeWithText(app.getString(R.string.select_destination_title)).assertExists()

        // 3. Go back to destination voice, start listening, press Back to origin -> late speech result ignored.
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        val staleBackSession = createdSessions.last()

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.runOnIdle { staleBackSession.emitResult("Cổng phụ phải") }
        composeRule.waitForIdle()

        assertEquals("N01", viewModel.state.value.originId)
        assertNull(viewModel.state.value.destinationId)
        assertVoicePromptPane(R.string.where_are_you, R.string.tap_to_speak_origin)

        // 4. Re-confirm origin N01 via voice -> on destination, speak unavailable N18 -> blocked; then speak N11 -> confirmed.
        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { createdSessions.last().emitResult("Cổng phụ trái") }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { createdSessions.last().emitResult("Giảng đường 1") }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
            .performScrollTo()
            .assertIsNotEnabled()

        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc))
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { createdSessions.last().emitResult("sảnh tòa i") }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        assertEquals("N01", viewModel.state.value.originId)
        assertEquals("N11", viewModel.state.value.destinationId)
        assertEquals(RouteReadiness.READY, viewModel.state.value.routeReadiness)
        composeRule.onNodeWithText(app.getString(R.string.start_navigation_action)).assertIsEnabled()
    }

    @Test
    fun `changing destination preserves origin and discards late route result after back`() {
        val app = RuntimeEnvironment.getApplication()
        val engine = ControllableFlowEngine(
            pois = testPois,
            availabilityByOrigin = defaultAvailability(),
            manualRouteMode = true,
        )
        val viewModel = JourneyViewModel(engine, testScope)

        composeRule.setContent {
            VoiceNavigatorTheme {
                CampusNavApp(viewModel)
            }
        }
        composeRule.waitForIdle()

        // Pick N01 -> N11 via list; route stays LOADING.
        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Cổng phụ trái").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        val destN11Desc = "Lối vào Tòa I gần Tòa C"
        scrollToPoi(destN11Desc)
        composeRule.onNodeWithContentDescription(destN11Desc).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action)).performClick()
        composeRule.waitForIdle()

        assertEquals(1, engine.routeCalls.size)
        assertEquals(RouteReadiness.LOADING, viewModel.state.value.routeReadiness)
        composeRule.onNodeWithText(app.getString(R.string.route_status_loading)).assertExists()
        composeRule.onNodeWithText(app.getString(R.string.start_navigation_action)).assertIsNotEnabled()
        assertFalse(viewModel.canEnterGuidance())

        // Press Back before route finishes -> returns to destination voice, keeps origin N01, clears destination.
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        assertEquals("N01", viewModel.state.value.originId)
        assertNull(viewModel.state.value.destinationId)
        assertFalse(viewModel.state.value.isLoading)

        // Complete the stale N01 -> N11 request late -> must NOT overwrite state!
        composeRule.runOnIdle { engine.routeCalls[0].deferred.complete(validRoute("N01", "N11")) }
        composeRule.waitForIdle()
        assertNull(viewModel.state.value.route)
        assertNull(viewModel.state.value.destinationId)

        // Choose new destination N02 -> calculates N01 -> N02.
        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(
            "Cổng phụ phải",
        ).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action)).performClick()
        composeRule.waitForIdle()

        assertEquals(2, engine.routeCalls.size)
        assertEquals("N01", engine.routeCalls[1].originId)
        assertEquals("N02", engine.routeCalls[1].destinationId)

        composeRule.runOnIdle { engine.routeCalls[1].deferred.complete(validRoute("N01", "N02")) }
        composeRule.waitForIdle()
        assertEquals(RouteReadiness.READY, viewModel.state.value.routeReadiness)
        assertEquals("N02", viewModel.state.value.route?.destinationId)
        composeRule.onNodeWithText(app.getString(R.string.start_navigation_action)).assertIsEnabled()

        // Choose again button returns to destination voice and keeps origin N01.
        composeRule.onNodeWithText(app.getString(R.string.choose_again_action)).performClick()
        composeRule.waitForIdle()
        assertEquals("N01", viewModel.state.value.originId)
        assertNull(viewModel.state.value.destinationId)
        assertNull(viewModel.state.value.route)
        assertVoicePromptPane(R.string.where_do_you_want_to_go, R.string.tap_to_speak_dest)
    }

    @Test
    fun `changing origin after an existing route clears old destination and allows picking previous destination as new origin`() {
        val app = RuntimeEnvironment.getApplication()
        val engine = ControllableFlowEngine(
            pois = testPois,
            availabilityByOrigin = defaultAvailability(),
        )
        val viewModel = JourneyViewModel(engine, testScope)

        composeRule.setContent {
            VoiceNavigatorTheme {
                CampusNavApp(viewModel)
            }
        }
        composeRule.waitForIdle()

        // Build initial route N01 -> N11.
        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Cổng phụ trái").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        val destN11Desc = "Lối vào Tòa I gần Tòa C"
        scrollToPoi(destN11Desc)
        composeRule.onNodeWithContentDescription(destN11Desc).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action)).performClick()
        composeRule.waitForIdle()

        assertEquals(RouteReadiness.READY, viewModel.state.value.routeReadiness)
        assertEquals(1, engine.routeCalls.size)

        // Back to destination, then Back to origin.
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        assertVoicePromptPane(R.string.where_are_you, R.string.tap_to_speak_origin)

        // Open origin list and pick previous destination N11 as the NEW origin!
        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        scrollToPoi("Lối vào Tòa I gần Tòa C")
        composeRule.onNodeWithContentDescription("Lối vào Tòa I gần Tòa C")
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action)).performClick()
        composeRule.waitForIdle()

        // Origin updated to N11, old destination cleared, no premature route calculation!
        assertEquals("N11", viewModel.state.value.originId)
        assertNull(viewModel.state.value.destinationId)
        assertNull(viewModel.state.value.route)
        assertEquals("N11", viewModel.state.value.destinationAvailabilityOriginId)
        assertEquals(1, engine.routeCalls.size)

        // Pick N02 as new destination -> calculates N11 -> N02.
        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(
            "Cổng phụ phải",
        ).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action)).performClick()
        composeRule.waitForIdle()

        assertEquals(2, engine.routeCalls.size)
        assertEquals("N11", engine.routeCalls[1].originId)
        assertEquals("N02", engine.routeCalls[1].destinationId)
        assertEquals(RouteReadiness.READY, viewModel.state.value.routeReadiness)
    }

    @Test
    fun `rapid double tap on confirm point and start guidance fires only once`() {
        val app = RuntimeEnvironment.getApplication()

        // A. List picker "Dùng điểm này" double-tap fires onSelect once.
        var listSelectCount = 0
        composeRule.setContent {
            VoiceNavigatorTheme {
                LocationPickerScreen(
                    target = VoiceInputTarget.ORIGIN,
                    pois = testPois,
                    selectedId = null,
                    otherEndpointId = null,
                    onSelect = { listSelectCount++ },
                )
            }
        }
        composeRule.onNodeWithContentDescription("Cổng phụ trái").performClick()
        composeRule.waitForIdle()
        val confirmNode = composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
        confirmNode.performClick()
        confirmNode.performClick()
        composeRule.waitForIdle()
        assertEquals(1, listSelectCount)
    }

    @Test
    fun `rapid double tap on voice confirm and route start fires only once`() {
        val app = RuntimeEnvironment.getApplication()

        // Voice "Dùng điểm này" double-tap fires onLocationConfirmed once.
        var voiceConfirmCount = 0
        val session = FakeVoiceSpeechSession()
        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.ORIGIN,
                    pois = testPois,
                    currentSelectedPoi = null,
                    otherEndpointPoi = null,
                    onLocationConfirmed = { voiceConfirmCount++ },
                    onOpenListPicker = {},
                    speechRecognizerFactory = { session },
                )
            }
        }
        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { session.emitResult("Cổng phụ trái") }
        composeRule.waitForIdle()
        val voiceConfirmButton = composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
        voiceConfirmButton.performScrollTo()
        voiceConfirmButton.performClick()
        voiceConfirmButton.performClick()
        composeRule.waitForIdle()
        assertEquals(1, voiceConfirmCount)
    }

    @Test
    fun `rapid double tap on start guidance fires only once`() {
        val app = RuntimeEnvironment.getApplication()
        var startCount = 0
        composeRule.setContent {
            VoiceNavigatorTheme {
                RouteConfirmationScreen(
                    originPoi = testPois[0],
                    destinationPoi = testPois[2],
                    routeReadiness = RouteReadiness.READY,
                    errorMessage = null,
                    routeOriginId = "N01",
                    routeDestinationId = "N11",
                    onStartGuidance = { startCount++ },
                    onChooseAgain = {},
                )
            }
        }

        composeRule.onNodeWithText(app.getString(R.string.start_navigation_action)).assertExists()
        val startButton = composeRule.onNodeWithText(app.getString(R.string.start_navigation_action))
        startButton.performClick()
        startButton.performClick()
        composeRule.waitForIdle()
        assertEquals(1, startCount)
    }

    @Test
    fun `mismatched route endpoints block start even when readiness claims READY`() {
        val app = RuntimeEnvironment.getApplication()
        composeRule.setContent {
            VoiceNavigatorTheme {
                RouteConfirmationScreen(
                    originPoi = testPois[0], // N01
                    destinationPoi = testPois[2], // N11
                    routeReadiness = RouteReadiness.READY,
                    errorMessage = null,
                    routeOriginId = "N02", // Stale mismatch!
                    routeDestinationId = "N11",
                    onStartGuidance = {},
                    onChooseAgain = {},
                )
            }
        }

        composeRule.onNodeWithText(app.getString(R.string.route_status_invalid)).assertExists()
        composeRule.onNodeWithText(app.getString(R.string.start_navigation_action))
            .assertIsNotEnabled()
    }

    @Test
    fun `route error requires destination reselection while NO_ROUTE stays blocked`() {
        val app = RuntimeEnvironment.getApplication()
        val engine = ControllableFlowEngine(
            pois = testPois,
            availabilityByOrigin = emptyMap(), // Let route lookup be authoritative
            failRouteWithException = true,
            unavailablePairs = setOf("N01" to "N18"),
        )
        val viewModel = JourneyViewModel(engine, testScope)

        composeRule.setContent {
            VoiceNavigatorTheme {
                CampusNavApp(viewModel)
            }
        }
        composeRule.waitForIdle()

        // 1. Pick N01 -> N11 when engine throws transient error.
        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Cổng phụ trái").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        scrollToPoi("Lối vào Tòa I gần Tòa C")
        composeRule.onNodeWithContentDescription("Lối vào Tòa I gần Tòa C").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action)).performClick()
        composeRule.waitForIdle()

        assertEquals(RouteReadiness.FAILED, viewModel.state.value.routeReadiness)
        assertFalse(viewModel.canEnterGuidance())
        composeRule.onNodeWithText("Lỗi tạm thời khi tính tuyến.").assertExists()
        composeRule.onNodeWithText(app.getString(R.string.start_navigation_action)).assertIsNotEnabled()
        assertTrue(
            composeRule.onAllNodesWithText(app.getString(R.string.retry))
                .fetchSemanticsNodes().isEmpty(),
        )

        // 2. Route recovery goes through choosing a destination again.
        engine.failRouteWithException = false
        composeRule.onNodeWithText(app.getString(R.string.choose_again_action)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        scrollToPoi("Lối vào Tòa I gần Tòa C")
        composeRule.onNodeWithContentDescription("Lối vào Tòa I gần Tòa C").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action)).performClick()
        composeRule.waitForIdle()

        assertEquals(RouteReadiness.READY, viewModel.state.value.routeReadiness)
        assertTrue(viewModel.canEnterGuidance())
        composeRule.onNodeWithText(app.getString(R.string.start_navigation_action))
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        // Entered StepGuidanceScreen for N11 (header title clears semantics; paneTitle carries destination).
        composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
            useUnmergedTree = true,
        ).assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.PaneTitle,
                app.getString(R.string.guidance_pane_title, "Lối vào Tòa I gần Tòa C"),
            ),
        )

        // 3. Back -> choose again -> select N18 (NO_ROUTE): start disabled, no Retry button, choose-again available.
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.choose_again_action)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        scrollToPoi("Lối vào Giảng đường 1")
        composeRule.onNodeWithContentDescription("Lối vào Giảng đường 1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action)).performClick()
        composeRule.waitForIdle()

        assertEquals(RouteReadiness.FAILED, viewModel.state.value.routeReadiness)
        assertTrue(viewModel.state.value.isNoRouteAvailable)
        assertFalse(viewModel.canEnterGuidance())
        composeRule.onNodeWithText("Hiện chưa có tuyến khảo sát giữa hai địa điểm này.").assertExists()
        composeRule.onNodeWithText(app.getString(R.string.start_navigation_action)).assertIsNotEnabled()
        assertTrue(
            composeRule.onAllNodesWithText(app.getString(R.string.retry))
                .fetchSemanticsNodes().isEmpty(),
        )
    }
}
