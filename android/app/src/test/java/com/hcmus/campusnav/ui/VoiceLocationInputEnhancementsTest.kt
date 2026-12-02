package com.hcmus.campusnav.ui

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.state.EngineStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
class VoiceLocationInputEnhancementsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val surveyedPois = listOf(
        PoiSummary("N01", "Cổng phụ trái", listOf("cổng phụ trái", "cổng phụ 1", "cổng bên trái"), "Khu vực cổng phụ", true, null),
        PoiSummary("N02", "Cổng phụ phải", listOf("cổng phụ phải", "cổng phụ 2", "cổng bên phải"), "Khu vực cổng phụ", true, null),
        PoiSummary("N10", "Tòa B", listOf("bồn cây trước tòa b", "lối vào tòa b"), "Khu vực Tòa B", true, null),
        PoiSummary("N11", "Tòa I", listOf("lối vào tòa i gần tòa c", "sảnh tòa i", "tòa i"), "Khu vực Tòa I", true, null),
        PoiSummary("N12", "Tòa C", listOf("lối vào tòa c", "sảnh tòa c", "tòa c"), "Khu vực Tòa C", true, null),
        PoiSummary("N13", "Tòa A", listOf("lối vào tòa a", "hành lang tòa a", "sảnh tòa a", "tòa a"), "Khu vực Tòa A", true, null),
        PoiSummary("N18", "Giảng đường 1", listOf("giảng đường một", "lối vào giảng đường 1", "gd1"), "Khu vực Giảng đường 1", true, null),
    )

    private class ControllableSpeechSession(
        private val autoReady: Boolean = false,
    ) : VoiceSpeechSession {
        var lastBiasingStrings: List<String> = emptyList()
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
            this.lastBiasingStrings = biasingStrings
            this.onReady = onReady
            this.onEnd = onEndOfSpeech
            this.onResults = onResults
            this.onError = onError
            if (autoReady) {
                onReady()
            }
        }

        fun triggerReady() {
            onReady?.invoke()
        }

        fun emitResults(candidates: List<String>) {
            onEnd?.invoke()
            onResults?.invoke(candidates)
        }

        fun emitError(errorCode: Int) {
            onError?.invoke(errorCode)
        }

        override fun cancel() {
            cancelled = true
        }

        override fun destroy() {
            destroyed = true
        }
    }

    private fun currentVibrator(): Vibrator {
        val context = RuntimeEnvironment.getApplication()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    @Before
    fun resetVibrator() {
        val vibrator = currentVibrator()
        shadowOf(vibrator).setHasVibrator(true)
        vibrator.cancel()
    }

    @Test
    fun `devmode displays actual alternatives without selecting a location`() {
        val session = ControllableSpeechSession(autoReady = true)
        var selected: String? = null
        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.ORIGIN,
                    pois = surveyedPois,
                    engineStatus = EngineStatus.READY,
                    engineErrorMessage = null,
                    currentSelectedPoi = null,
                    otherEndpointPoi = null,
                    onLocationConfirmed = { selected = it },
                    onOpenListPicker = {},
                    speechRecognizerFactory = { session },
                )
            }
        }
        composeRule.onNodeWithText("Devmode").performClick()
        composeRule.onNodeWithContentDescription(RuntimeEnvironment.getApplication().getString(R.string.mic_button_desc)).performScrollTo().performClick()
        composeRule.runOnIdle { session.emitResults(listOf("tòa bê", "Tòa B")) }
        composeRule.onNodeWithText("1. tòa bê").assertExists()
        composeRule.onNodeWithText("2. Tòa B").assertExists()
        composeRule.onNodeWithText("Kết quả xét chung: Tòa B").assertExists()
        assertNull(selected)
        val manager = RuntimeEnvironment.getApplication().getSystemService(Context.ACCESSIBILITY_SERVICE)
            as android.view.accessibility.AccessibilityManager
        composeRule.runOnIdle {
            shadowOf(manager).setEnabled(true)
            shadowOf(manager).setTouchExplorationEnabled(true)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Devmode").assertDoesNotExist()
        composeRule.onNodeWithText("1. tòa bê").assertDoesNotExist()
    }

    @Test
    fun `speech intent requests 5 max results and attaches biasing strings only on Android 13 plus`() {
        val biasing = buildVoiceBiasingStrings(surveyedPois, excludedPoiId = "N01")

        val api33Intent = buildSpeechRecognizerIntent(
            biasingStrings = biasing,
            sdkInt = Build.VERSION_CODES.TIRAMISU,
        )
        assertEquals(VOICE_MAX_RESULTS, api33Intent.getIntExtra(RecognizerIntent.EXTRA_MAX_RESULTS, -1))
        val passedBiasing = api33Intent.getStringArrayListExtra(RecognizerIntent.EXTRA_BIASING_STRINGS)
        assertEquals(biasing, passedBiasing)

        val api31Intent = buildSpeechRecognizerIntent(
            biasingStrings = biasing,
            sdkInt = Build.VERSION_CODES.S,
        )
        assertEquals(VOICE_MAX_RESULTS, api31Intent.getIntExtra(RecognizerIntent.EXTRA_MAX_RESULTS, -1))
        assertNull(api31Intent.getStringArrayListExtra(RecognizerIntent.EXTRA_BIASING_STRINGS))

        val resultsBundle = Bundle().apply {
            putStringArrayList(
                SpeechRecognizer.RESULTS_RECOGNITION,
                arrayListOf("  ", "tòa bê", "Tòa B", "Tòa C", "Tòa A", "Tòa I", "Giảng đường 1"),
            )
        }
        assertEquals(
            listOf("tòa bê", "Tòa B", "Tòa C", "Tòa A", "Tòa I"),
            extractSpokenCandidates(resultsBundle),
        )
        assertEquals(emptyList<String>(), extractSpokenCandidates(null))
    }

    @Test
    fun `second hypothesis matches Toa B on origin and destination and waits for explicit confirmation`() {
        val app = RuntimeEnvironment.getApplication()
        val sessions = mutableListOf<ControllableSpeechSession>()
        var confirmedOrigin: String? = null

        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.ORIGIN,
                    pois = surveyedPois,
                    currentSelectedPoi = null,
                    otherEndpointPoi = null,
                    engineStatus = EngineStatus.READY,
                    onLocationConfirmed = { confirmedOrigin = it },
                    onOpenListPicker = {},
                    speechRecognizerFactory = {
                        ControllableSpeechSession(autoReady = true).also { sessions.add(it) }
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        assertTrue(sessions.last().lastBiasingStrings.contains("Tòa B"))

        composeRule.runOnIdle { sessions.last().emitResults(listOf("tòa bê", "Tòa B")) }
        composeRule.waitForIdle()

        assertNull("Location must not update before explicit confirmation", confirmedOrigin)
        composeRule.onNodeWithText(
            recognizedPlaceStatusMessage(app, surveyedPois.first { it.id == "N10" }),
        ).assertExists().assert(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
        )
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        assertEquals("N10", confirmedOrigin)
    }

    @Test
    fun `natural Vietnamese phrase matches Toa B on destination step and excludes origin from biasing`() {
        val app = RuntimeEnvironment.getApplication()
        val sessions = mutableListOf<ControllableSpeechSession>()
        var confirmedDestination: String? = null
        val origin = surveyedPois.first { it.id == "N01" }

        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.DESTINATION,
                    pois = surveyedPois,
                    currentSelectedPoi = null,
                    otherEndpointPoi = origin,
                    engineStatus = EngineStatus.READY,
                    onLocationConfirmed = { confirmedDestination = it },
                    onOpenListPicker = {},
                    speechRecognizerFactory = {
                        ControllableSpeechSession(autoReady = true).also { sessions.add(it) }
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        assertFalse(sessions.last().lastBiasingStrings.contains("Cổng phụ trái"))

        composeRule.runOnIdle { sessions.last().emitResults(listOf("tòa bê", "cho tôi đến Tòa B")) }
        composeRule.waitForIdle()

        assertNull(confirmedDestination)
        composeRule.onNodeWithText(app.getString(R.string.confirm_point_action))
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        composeRule.waitForIdle()

        assertEquals("N10", confirmedDestination)
    }

    @Test
    fun `hearing cong phu on destination step opens menu with both side gates and confirms choice`() {
        val app = RuntimeEnvironment.getApplication()
        val sessions = mutableListOf<ControllableSpeechSession>()
        var confirmedDestination: String? = null
        val originToaB = surveyedPois.first { it.id == "N10" }

        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.DESTINATION,
                    pois = surveyedPois,
                    currentSelectedPoi = null,
                    otherEndpointPoi = originToaB,
                    engineStatus = EngineStatus.READY,
                    onLocationConfirmed = { confirmedDestination = it },
                    onOpenListPicker = {},
                    speechRecognizerFactory = {
                        ControllableSpeechSession(autoReady = true).also { sessions.add(it) }
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { sessions.last().emitResults(listOf("cho tôi đến cổng phụ")) }
        composeRule.waitForIdle()

        val expectedPrompt = "Có hai địa điểm phù hợp. Vui lòng chọn một địa điểm hoặc ghi âm lại."
        assertEquals(
            1,
            composeRule.onAllNodes(
                SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, expectedPrompt),
                useUnmergedTree = true,
            ).fetchSemanticsNodes().size,
        )
        composeRule.onNodeWithText("Cổng phụ trái").assertExists()
        composeRule.onNodeWithText("Cổng phụ phải").assertExists()
        composeRule.onNodeWithText("Ghi âm lại").assertExists()

        composeRule.onNodeWithText("Cổng phụ trái").performClick()
        composeRule.waitForIdle()

        assertEquals("N01", confirmedDestination)
    }

    @Test
    fun `generic building group toa on origin step opens menu with four buildings`() {
        val app = RuntimeEnvironment.getApplication()
        val sessions = mutableListOf<ControllableSpeechSession>()
        var confirmedOrigin: String? = null

        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.ORIGIN,
                    pois = surveyedPois,
                    currentSelectedPoi = null,
                    otherEndpointPoi = null,
                    engineStatus = EngineStatus.READY,
                    onLocationConfirmed = { confirmedOrigin = it },
                    onOpenListPicker = {},
                    speechRecognizerFactory = {
                        ControllableSpeechSession(autoReady = true).also { sessions.add(it) }
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { sessions.last().emitResults(listOf("tòa")) }
        composeRule.waitForIdle()

        val expectedPrompt = "Có bốn địa điểm phù hợp. Vui lòng chọn một địa điểm hoặc ghi âm lại."
        assertEquals(
            1,
            composeRule.onAllNodes(
                SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, expectedPrompt),
                useUnmergedTree = true,
            ).fetchSemanticsNodes().size,
        )
        composeRule.onNodeWithText("Tòa B").assertExists()
        composeRule.onNodeWithText("Tòa I").assertExists()
        composeRule.onNodeWithText("Tòa C").assertExists()
        composeRule.onNodeWithText("Tòa A").assertExists()
        composeRule.onNodeWithText("Ghi âm lại").assertExists()

        composeRule.onNodeWithText("Tòa A").performClick()
        composeRule.waitForIdle()

        assertEquals("N13", confirmedOrigin)
    }

    @Test
    fun `hearing cong phu opens menu with both side gates and record again and confirms tapped gate`() {
        val app = RuntimeEnvironment.getApplication()
        val sessions = mutableListOf<ControllableSpeechSession>()
        var confirmedId: String? = null

        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.ORIGIN,
                    pois = surveyedPois,
                    currentSelectedPoi = null,
                    otherEndpointPoi = null,
                    engineStatus = EngineStatus.READY,
                    onLocationConfirmed = { confirmedId = it },
                    onOpenListPicker = {},
                    speechRecognizerFactory = {
                        ControllableSpeechSession(autoReady = true).also { sessions.add(it) }
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { sessions.last().emitResults(listOf("cổng phụ")) }
        composeRule.waitForIdle()

        assertNull(confirmedId)
        val expectedPrompt = "Có hai địa điểm phù hợp. Vui lòng chọn một địa điểm hoặc ghi âm lại."
        val menuPaneMatches = composeRule.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, expectedPrompt),
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertEquals(1, menuPaneMatches.size)

        // Prompt must be announced once through the dialog paneTitle, not duplicated in a live region.
        val liveRegionMatches = composeRule.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion),
            useUnmergedTree = true,
        ).fetchSemanticsNodes().flatMap { node ->
            node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.map { it.text }
        }
        assertTrue(
            "Expected no duplicate live-region announcement while menu is open, got $liveRegionMatches",
            liveRegionMatches.none { it.contains("địa điểm phù hợp") },
        )

        composeRule.onNodeWithText("Cổng phụ trái").assertExists()
        composeRule.onNodeWithText("Cổng phụ phải").assertExists()
        composeRule.onNodeWithText("Ghi âm lại").assertExists()

        composeRule.onNodeWithText("Cổng phụ phải").performClick()
        composeRule.waitForIdle()

        assertEquals("N02", confirmedId)
    }

    @Test
    fun `generic building group toa opens menu with matching count on origin and excludes origin on destination`() {
        val app = RuntimeEnvironment.getApplication()
        val sessions = mutableListOf<ControllableSpeechSession>()
        var confirmedDestination: String? = null
        val originToaB = surveyedPois.first { it.id == "N10" }

        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.DESTINATION,
                    pois = surveyedPois,
                    currentSelectedPoi = null,
                    otherEndpointPoi = originToaB,
                    engineStatus = EngineStatus.READY,
                    onLocationConfirmed = { confirmedDestination = it },
                    onOpenListPicker = {},
                    speechRecognizerFactory = {
                        ControllableSpeechSession(autoReady = true).also { sessions.add(it) }
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { sessions.last().emitResults(listOf("tòa")) }
        composeRule.waitForIdle()

        val expectedPrompt = "Có ba địa điểm phù hợp. Vui lòng chọn một địa điểm hoặc ghi âm lại."
        val menuPaneMatches = composeRule.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, expectedPrompt),
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertEquals(1, menuPaneMatches.size)

        composeRule.onNodeWithText("Tòa B").assertDoesNotExist()
        composeRule.onNodeWithText("Tòa I").assertExists()
        composeRule.onNodeWithText("Tòa C").assertExists()
        composeRule.onNodeWithText("Tòa A").assertExists()
        composeRule.onNodeWithText("Ghi âm lại").assertExists()

        composeRule.onNodeWithText("Tòa C").performClick()
        composeRule.waitForIdle()

        assertEquals("N12", confirmedDestination)
    }

    @Test
    fun `conflicting multi-results open menu and endpoint conflict offers record again and list fallback`() {
        val app = RuntimeEnvironment.getApplication()
        val sessions = mutableListOf<ControllableSpeechSession>()
        var confirmedDestination: String? = null
        var openedListPicker = 0
        val originToaB = surveyedPois.first { it.id == "N10" }

        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.DESTINATION,
                    pois = surveyedPois,
                    currentSelectedPoi = null,
                    otherEndpointPoi = originToaB,
                    engineStatus = EngineStatus.READY,
                    onLocationConfirmed = { confirmedDestination = it },
                    onOpenListPicker = { openedListPicker++ },
                    speechRecognizerFactory = {
                        ControllableSpeechSession(autoReady = true).also { sessions.add(it) }
                    },
                )
            }
        }

        // 1. Conflicting multi-results pointing to two selectable destinations open the menu.
        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { sessions.last().emitResults(listOf("Tòa I", "Tòa C")) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Tòa I").assertExists()
        composeRule.onNodeWithText("Tòa C").assertExists()
        composeRule.onNodeWithText("Ghi âm lại").performClick()
        composeRule.waitForIdle()
        assertEquals(2, sessions.size)

        // 2. Speaking the already-selected origin reports conflict and offers Ghi âm lại + Chọn bằng danh sách.
        composeRule.runOnIdle { sessions.last().emitResults(listOf("Tòa B")) }
        composeRule.waitForIdle()

        assertNull(confirmedDestination)
        composeRule.onNodeWithText(app.getString(R.string.origin_dest_same_warning)).assertExists()
        composeRule.onNodeWithText("Ghi âm lại").assertExists()
        composeRule.onNodeWithText(app.getString(R.string.choose_from_list))
            .assertExists()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(1, openedListPicker)
        assertNull(confirmedDestination)
    }

    @Test
    fun `unmatched speech offers record again and list fallback without updating selection`() {
        val app = RuntimeEnvironment.getApplication()
        val sessions = mutableListOf<ControllableSpeechSession>()
        var confirmedOrigin: String? = null
        var openedList = 0

        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.ORIGIN,
                    pois = surveyedPois,
                    currentSelectedPoi = null,
                    otherEndpointPoi = null,
                    engineStatus = EngineStatus.READY,
                    onLocationConfirmed = { confirmedOrigin = it },
                    onOpenListPicker = { openedList++ },
                    speechRecognizerFactory = {
                        ControllableSpeechSession(autoReady = true).also { sessions.add(it) }
                    },
                )
            }
        }

        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        composeRule.runOnIdle { sessions.last().emitResults(listOf("sân vận động quốc tế")) }
        composeRule.waitForIdle()

        assertNull(confirmedOrigin)
        composeRule.onNodeWithText(app.getString(R.string.unrecognized_location_message))
            .assertExists()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        composeRule.onNodeWithText("Ghi âm lại").assertExists()
        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).assertExists()

        // Tapping Ghi âm lại starts a new recording session on the same step.
        composeRule.onNodeWithText("Ghi âm lại").performClick()
        composeRule.waitForIdle()
        assertEquals(2, sessions.size)

        // Tapping Chọn bằng danh sách cancels active recognition and opens list picker.
        composeRule.onNodeWithText(app.getString(R.string.choose_from_list)).performClick()
        composeRule.waitForIdle()
        assertTrue(sessions.last().cancelled)
        assertEquals(1, openedList)
        assertNull(confirmedOrigin)
    }

    @Test
    fun `mic ready pulses short vibration without live announcement and record again ignores stale callbacks`() {
        val app = RuntimeEnvironment.getApplication()
        val vibrator = currentVibrator()
        val sessions = mutableListOf<ControllableSpeechSession>()
        var confirmedOrigin: String? = null

        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.ORIGIN,
                    pois = surveyedPois,
                    currentSelectedPoi = null,
                    otherEndpointPoi = null,
                    engineStatus = EngineStatus.READY,
                    onLocationConfirmed = { confirmedOrigin = it },
                    onOpenListPicker = {},
                    speechRecognizerFactory = {
                        ControllableSpeechSession(autoReady = false).also { sessions.add(it) }
                    },
                )
            }
        }

        // 1. Start attempt 1: no vibration before onReadyForSpeech, and no live-region speech while listening.
        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_button_desc)).performClick()
        composeRule.waitForIdle()
        val firstSession = sessions.single()
        assertFalse(shadowOf(vibrator).isVibrating)

        val liveRegionsDuringListening = composeRule.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion),
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertTrue(
            "App must not announce live-region prompts while mic is listening",
            liveRegionsDuringListening.isEmpty(),
        )

        // 2. onReadyForSpeech pulses short vibration once for attempt 1.
        composeRule.runOnIdle { firstSession.triggerReady() }
        composeRule.waitForIdle()
        assertTrue("Expected short haptic pulse on onReadyForSpeech", shadowOf(vibrator).isVibrating)
        assertTrue(
            "Mic-ready pulse should be brief (<= 100ms), got ${shadowOf(vibrator).milliseconds}",
            shadowOf(vibrator).milliseconds in 1L..100L,
        )

        vibrator.cancel()
        assertFalse(shadowOf(vibrator).isVibrating)
        // Duplicate onReadyForSpeech for same attempt must not vibrate twice.
        composeRule.runOnIdle { firstSession.triggerReady() }
        composeRule.waitForIdle()
        assertFalse(shadowOf(vibrator).isVibrating)

        // 3. Open disambiguation menu, then choose Ghi âm lại to start attempt 2.
        composeRule.runOnIdle { firstSession.emitResults(listOf("cổng phụ")) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Ghi âm lại").performClick()
        composeRule.waitForIdle()
        assertEquals(2, sessions.size)
        val secondSession = sessions.last()

        // 4. Stale callbacks from attempt 1 must not vibrate or alter screen state.
        composeRule.runOnIdle {
            firstSession.triggerReady()
            firstSession.emitError(SpeechRecognizer.ERROR_NO_MATCH)
            firstSession.emitResults(listOf("Tòa A"))
        }
        composeRule.waitForIdle()
        assertFalse("Stale onReadyForSpeech must not vibrate", shadowOf(vibrator).isVibrating)
        assertNull(confirmedOrigin)
        assertTrue(
            composeRule.onAllNodesWithText(app.getString(R.string.voice_unrecognized_speech))
                .fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithText(app.getString(R.string.confirm_point_action))
                .fetchSemanticsNodes().isEmpty(),
        )

        // 5. Active attempt 2 gets its own short pulse when onReadyForSpeech fires.
        composeRule.runOnIdle { secondSession.triggerReady() }
        composeRule.waitForIdle()
        assertTrue("Expected fresh haptic pulse on Ghi âm lại", shadowOf(vibrator).isVibrating)

        // 6. Post-recording error on attempt 2 IS announced via polite live region.
        composeRule.runOnIdle { secondSession.emitError(SpeechRecognizer.ERROR_NO_MATCH) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(app.getString(R.string.voice_unrecognized_speech))
            .assertExists()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }
}
