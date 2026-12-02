@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.hcmus.campusnav.ui

import androidx.activity.ComponentActivity
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.TweenSpec
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.CampusSnapshot
import com.hcmus.campusnav.navigation.DestinationAvailability
import com.hcmus.campusnav.navigation.NavigationEngine
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.navigation.RouteResultDto
import com.hcmus.campusnav.navigation.RouteStepDto
import com.hcmus.campusnav.state.JourneyViewModel
import com.hcmus.campusnav.state.RouteReadiness
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
class MotionTransitionRegressionTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val testScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

    @After
    fun tearDown() {
        composeRule.mainClock.autoAdvance = true
        testScope.cancel()
    }

    private val longPoiList = listOf(
        PoiSummary("N01", "Cổng phụ trái", listOf("cổng phụ trái"), "Khu vực cổng phụ", true, "Cổng phụ trái"),
        PoiSummary("N02", "Khu giảng đường Tòa A1", listOf("tòa a1"), "Khu Tòa A", true, "Cửa Tòa A1"),
        PoiSummary("N03", "Khu giảng đường Tòa A2", listOf("tòa a2"), "Khu Tòa A", true, "Cửa Tòa A2"),
        PoiSummary("N04", "Khu giảng đường Tòa A3", listOf("tòa a3"), "Khu Tòa A", true, "Cửa Tòa A3"),
        PoiSummary("N05", "Khu giảng đường Tòa A4", listOf("tòa a4"), "Khu Tòa A", true, "Cửa Tòa A4"),
        PoiSummary("N06", "Khu giảng đường Tòa A5", listOf("tòa a5"), "Khu Tòa A", true, "Cửa Tòa A5"),
        PoiSummary("N07", "Khu giảng đường Tòa A6", listOf("tòa a6"), "Khu Tòa A", true, "Cửa Tòa A6"),
        PoiSummary("N08", "Khu giảng đường Tòa A7", listOf("tòa a7"), "Khu Tòa A", true, "Cửa Tòa A7"),
        PoiSummary("N09", "Khu giảng đường Tòa A8", listOf("tòa a8"), "Khu Tòa A", true, "Cửa Tòa A8"),
        PoiSummary("N12", "Khu giảng đường Tòa A9", listOf("tòa a9"), "Khu Tòa A", true, "Cửa Tòa A9"),
        PoiSummary("N13", "Khu giảng đường Tòa A10", listOf("tòa a10"), "Khu Tòa A", true, "Cửa Tòa A10"),
        PoiSummary("N10", "Bồn cây trước Tòa B", listOf("tòa b", "lối vào tòa b"), "Khu vực Tòa B", true, "Cửa Tòa B"),
        PoiSummary("N11", "Lối vào Tòa I gần Tòa C", listOf("tòa i", "sảnh tòa i"), "Khu vực Tòa I", true, "Cửa Tòa I"),
        PoiSummary("N18", "Lối vào Giảng đường 1", listOf("giảng đường 1", "gd1"), "Khu vực Giảng đường 1", true, "Cửa GD1"),
    )

    private fun availabilityForLongList(): Map<String, Map<String, DestinationAvailability>> {
        val map = mutableMapOf<String, DestinationAvailability>()
        for (poi in longPoiList) {
            if (poi.id == "N01") continue
            map[poi.id] = if (poi.id == "N18") {
                DestinationAvailability(poi.id, reachable = false, stepCount = 0, status = "NO_ROUTE")
            } else {
                DestinationAvailability(poi.id, reachable = true, stepCount = 4, status = "OK")
            }
        }
        return mapOf("N01" to map)
    }

    private class FakeVoiceSpeechSession : VoiceSpeechSession {
        private var onReady: (() -> Unit)? = null
        private var onEnd: (() -> Unit)? = null
        private var onResults: ((List<String>) -> Unit)? = null
        private var onError: ((Int) -> Unit)? = null
        var cancelled: Boolean = false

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
            onEnd?.invoke()
            onResults?.invoke(listOf(spoken))
        }

        override fun cancel() {
            cancelled = true
        }

        override fun destroy() = Unit
    }

    private class MotionFlowEngine(
        private val pois: List<PoiSummary>,
        private val availabilityByOrigin: Map<String, Map<String, DestinationAvailability>>,
    ) : NavigationEngine {
        val routeCalls = mutableListOf<Pair<String, String>>()

        override suspend fun loadCampus(): CampusSnapshot = CampusSnapshot(
            dataLabel = "Bản đồ khảo sát thực địa",
            provenance = "surveyed",
            costPolicy = "topological_unit_step_count",
            pois = pois,
        )

        override suspend fun probeReachableDestinations(
            originId: String,
            destinationIds: List<String>,
        ): Map<String, DestinationAvailability> = availabilityByOrigin[originId].orEmpty()

        override suspend fun findRoute(originId: String, destinationId: String): RouteResultDto {
            routeCalls.add(originId to destinationId)
            return RouteResultDto(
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
                        action = "straight",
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
    }

    private fun mentionsTextMatcher(text: String) = SemanticsMatcher("mentions $text") { node ->
        val descriptions = node.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }
        val texts = node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.map { it.text }
        (descriptions + texts).any { it.contains(text) }
    }

    @Test
    fun `bounds transform scales duration between 280 and 350ms based on distance`() {
        val transform = poiMorphBoundsTransform()
        val closeSpec = transform.createAnimationSpec(
            Rect(0f, 0f, 100f, 40f),
            Rect(0f, 0f, 120f, 48f),
        ) as TweenSpec<Rect>
        val farSpec = transform.createAnimationSpec(
            Rect(0f, 0f, 100f, 40f),
            Rect(0f, 1200f, 120f, 1248f),
        ) as TweenSpec<Rect>

        assertTrue(closeSpec.durationMillis in 280..295)
        assertEquals(350, farSpec.durationMillis)
        assertEquals(MorphDecelerateEasing, farSpec.easing)
    }

    @Test
    fun `scrolled list morphs Toa B with single mid-transition semantics and preserves scroll and query`() {
        val app = RuntimeEnvironment.getApplication()
        val listState = LazyListState()
        var confirmedId: String? = null
        val availability = availabilityForLongList()["N01"].orEmpty()

        composeRule.setContent {
            VoiceNavigatorTheme {
                LocationPickerScreen(
                    target = VoiceInputTarget.DESTINATION,
                    pois = longPoiList,
                    selectedId = null,
                    otherEndpointId = "N01",
                    onSelect = { confirmedId = it },
                    destinationStatuses = availability,
                    initialListState = listState,
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(app.getString(R.string.search_poi_label))
            .performTextInput("Tòa")
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasContentDescription("Bồn cây trước Tòa B"))
        composeRule.waitForIdle()

        val savedIndex = listState.firstVisibleItemIndex
        val savedOffset = listState.firstVisibleItemScrollOffset
        assertTrue("Expected scrolled LazyColumn index > 0, got $savedIndex", savedIndex > 0)

        // Trigger forward transition and inspect mid-transition semantics tree.
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription("Bồn cây trước Tòa B").performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(80L)
        composeRule.waitForIdle()

        assertEquals(
            1,
            composeRule.onAllNodesWithText(app.getString(R.string.confirm_point_action))
                .fetchSemanticsNodes().size,
        )
        assertEquals(
            1,
            composeRule.onAllNodesWithText(app.getString(R.string.select_another_poi_action))
                .fetchSemanticsNodes().size,
        )
        assertEquals(
            1,
            composeRule.onAllNodes(mentionsTextMatcher("Bồn cây trước Tòa B"))
                .fetchSemanticsNodes().size,
        )
        assertTrue(
            composeRule.onAllNodesWithContentDescription("Khu giảng đường Tòa A1")
                .fetchSemanticsNodes().isEmpty(),
        )

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        // Reselect via "Chọn lại địa điểm" preserves scroll position and searchQuery.
        composeRule.onNodeWithText(app.getString(R.string.select_another_poi_action)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Tòa").assertExists()
        assertEquals(savedIndex, listState.firstVisibleItemIndex)
        assertEquals(savedOffset, listState.firstVisibleItemScrollOffset)
        composeRule.onNodeWithContentDescription("Bồn cây trước Tòa B. Đã chọn")
            .assertExists()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))

        // Tap again and use system Back -> still preserves scroll position and searchQuery.
        composeRule.onNodeWithContentDescription("Bồn cây trước Tòa B. Đã chọn").performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Tòa").assertExists()
        assertEquals(savedIndex, listState.firstVisibleItemIndex)
        assertEquals(savedOffset, listState.firstVisibleItemScrollOffset)

        // Confirm "Dùng điểm này" fires onSelect("N10").
        composeRule.onNodeWithContentDescription("Bồn cây trước Tòa B. Đã chọn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action)).performClick()
        composeRule.waitForIdle()
        assertEquals("N10", confirmedId)
    }

    @Test
    fun `list destination Toa B confirms into RouteConfirmationScreen with origin anchored`() {
        val app = RuntimeEnvironment.getApplication()
        val engine = MotionFlowEngine(longPoiList, availabilityForLongList())
        val viewModel = JourneyViewModel(engine, testScope)

        composeRule.setContent {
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
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasContentDescription("Bồn cây trước Tòa B"))
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Bồn cây trước Tòa B").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action)).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(
            app.getString(R.string.start_navigation_description, "Cổng phụ trái", "Bồn cây trước Tòa B"),
        ).assertExists().assertIsEnabled()
    }

    @Test
    fun `voice Toa B morphs to RouteConfirmationScreen with origin anchored and single semantics mid-transition`() {
        val app = RuntimeEnvironment.getApplication()
        val engine = MotionFlowEngine(longPoiList, availabilityForLongList())
        val viewModel = JourneyViewModel(engine, testScope)
        val sessions = mutableListOf<FakeVoiceSpeechSession>()

        composeRule.setContent {
            VoiceNavigatorTheme {
                CampusNavApp(
                    viewModel = viewModel,
                    speechRecognizerFactory = {
                        FakeVoiceSpeechSession().also { sessions.add(it) }
                    },
                )
            }
        }
        composeRule.waitForIdle()

        // Confirm origin via voice.
        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { sessions.last().emitResult("Cổng phụ trái") }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        // Speak Tòa B as destination.
        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { sessions.last().emitResult("Tòa B") }
        composeRule.waitForIdle()

        val confirmButton = composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
        confirmButton.performScrollTo()

        composeRule.mainClock.autoAdvance = false
        confirmButton.performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeBy(80L)

        // Single semantics tree mid-transition: exiting voice screen is cleared.
        assertEquals(
            1,
            composeRule.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
                useUnmergedTree = true,
            ).fetchSemanticsNodes().size,
        )
        assertEquals(
            1,
            composeRule.onAllNodesWithText(app.getString(R.string.start_navigation_action))
                .fetchSemanticsNodes().size,
        )
        assertTrue(
            composeRule.onAllNodesWithText(app.getString(R.string.choose_from_list))
                .fetchSemanticsNodes().isEmpty(),
        )

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription(
            app.getString(R.string.start_navigation_description, "Cổng phụ trái", "Bồn cây trước Tòa B"),
        ).assertExists()
        assertEquals(RouteReadiness.READY, viewModel.state.value.routeReadiness)

        // Exiting ROUTE_CONFIRMATION via "Chọn lại lộ trình" keeps destination snapshot during exit fade.
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithText(app.getString(R.string.choose_again_action)).performClick()
        composeRule.mainClock.advanceTimeBy(40L)

        assertTrue(
            composeRule.onAllNodesWithText(app.getString(R.string.route_destination_label))
                .fetchSemanticsNodes().isEmpty(),
        )

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        val destVoicePane = "${app.getString(R.string.where_do_you_want_to_go)} ${app.getString(R.string.tap_to_speak_dest)}"
        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, destVoicePane),
            useUnmergedTree = true,
        ).assertExists()
    }

    @Test
    fun `reduce motion and fontScale 2x settle immediately without clipping`() {
        val app = RuntimeEnvironment.getApplication()
        val engine = MotionFlowEngine(longPoiList, availabilityForLongList())
        val viewModel = JourneyViewModel(engine, testScope)
        val sessions = mutableListOf<FakeVoiceSpeechSession>()

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalReduceMotionOverride provides true,
                LocalDensity provides Density(baseDensity.density, fontScale = 2.0f),
            ) {
                VoiceNavigatorTheme {
                    CampusNavApp(
                        viewModel = viewModel,
                        speechRecognizerFactory = {
                            FakeVoiceSpeechSession().also { sessions.add(it) }
                        },
                    )
                }
            }
        }
        composeRule.waitForIdle()

        // Listening state with static mic halo renders without infinite animation lock or clipping.
        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_listening_desc))
            .assertIsDisplayed()

        // Emit origin and verify immediate settle in 1-2 frames (<< 250ms animation).
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnIdle { sessions.last().emitResult("Cổng phụ trái") }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()

        val originConfirm = composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
        originConfirm.assertExists()
        assertTrue(originConfirm.fetchSemanticsNode().size.height > 0)

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        originConfirm.performScrollTo()
        composeRule.waitForIdle()

        composeRule.mainClock.autoAdvance = false
        originConfirm.performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()

        val destVoicePane = "${app.getString(R.string.where_do_you_want_to_go)} ${app.getString(R.string.tap_to_speak_dest)}"
        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, destVoicePane),
            useUnmergedTree = true,
        ).assertExists()

        // List picker immediate settle with reduced motion + fontScale 2.0f.
        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.select_destination_title)).assertExists()

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasContentDescription("Bồn cây trước Tòa B"))
        composeRule.waitForIdle()

        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription("Bồn cây trước Tòa B").performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()

        val destConfirm = composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
        destConfirm.assertExists()
        assertTrue(destConfirm.fetchSemanticsNode().size.height > 0)

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        destConfirm.performScrollTo()
        composeRule.waitForIdle()

        composeRule.mainClock.autoAdvance = false
        destConfirm.performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()

        val startButton = composeRule.onNodeWithText(app.getString(R.string.start_navigation_action))
        startButton.assertExists()
        startButton.assertIsEnabled()
        assertTrue(startButton.fetchSemanticsNode().size.height > 0)

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
    }

    @Test
    fun `step guidance settles immediately when reduced motion is enabled`() {
        val steps = listOf(
            RouteStepDto(1, "Đi thẳng bước một", "straight", 0.0, "E1", "N01", "N10", emptyList(), true, false, emptyList()),
            RouteStepDto(2, "Rẽ phải bước hai", "turn_right", 0.0, "E2", "N10", "N10", emptyList(), false, true, emptyList()),
        )
        var stepIndex by mutableIntStateOf(0)

        composeRule.setContent {
            CompositionLocalProvider(LocalReduceMotionOverride provides true) {
                VoiceNavigatorTheme {
                    StepGuidanceScreen(
                        destinationPoi = longPoiList[11],
                        steps = steps,
                        currentStepIndex = stepIndex,
                        onPreviousStep = {},
                        onNextStep = {},
                        onCompleteJourney = {},
                        onResetRoute = {},
                        onBack = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.mainClock.autoAdvance = false
        composeRule.runOnIdle { stepIndex = 1 }
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.waitForIdle()

        val liveNode = composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion),
            useUnmergedTree = true,
        ).fetchSemanticsNode()
        val liveText = liveNode.config[SemanticsProperties.Text].joinToString(" ") { it.text }
        assertTrue(liveText.startsWith("Tiếp theo."))
        assertTrue(liveText.contains("Rẽ phải bước hai"))

        composeRule.mainClock.autoAdvance = true
    }

    @Test
    fun `rapid double tap late speech callback and unavailable destination are blocked`() {
        val app = RuntimeEnvironment.getApplication()
        val engine = MotionFlowEngine(longPoiList, availabilityForLongList())
        val viewModel = JourneyViewModel(engine, testScope)
        val sessions = mutableListOf<FakeVoiceSpeechSession>()

        composeRule.setContent {
            VoiceNavigatorTheme {
                CampusNavApp(
                    viewModel = viewModel,
                    speechRecognizerFactory = {
                        FakeVoiceSpeechSession().also { sessions.add(it) }
                    },
                )
            }
        }
        composeRule.waitForIdle()

        // Confirm origin.
        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { sessions.last().emitResult("Cổng phụ trái") }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        // Start destination speech, switch to list picker, emit late callback -> ignored.
        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        val staleSession = sessions.last()
        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        assertTrue(staleSession.cancelled)
        composeRule.runOnIdle { staleSession.emitResult("Tòa B") }
        composeRule.waitForIdle()
        assertNull(viewModel.state.value.destinationId)

        // Unavailable destination N18 is blocked in confirmation.
        val unavailableDesc = "Lối vào Giảng đường 1, " +
            app.getString(R.string.destination_unavailable_badge)
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasContentDescription(unavailableDesc))
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription(unavailableDesc).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
            .performScrollTo()
            .assertIsNotEnabled()

        // Choose again and rapidly double-tap confirm on Tòa B -> single route call.
        composeRule.onNodeWithText(app.getString(R.string.select_another_poi_action))
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasContentDescription("Bồn cây trước Tòa B"))
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Bồn cây trước Tòa B").performClick()
        composeRule.waitForIdle()

        val confirmBtn = composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
        confirmBtn.performScrollTo()
        composeRule.mainClock.autoAdvance = false
        confirmBtn.performClick()
        confirmBtn.performClick()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertEquals(1, engine.routeCalls.size)
        assertEquals("N01" to "N10", engine.routeCalls.single())
    }
}
