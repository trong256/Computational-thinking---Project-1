package com.hcmus.campusnav.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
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
import com.hcmus.campusnav.state.EngineStatus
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
class VoiceScreenAccessibilityTest {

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

    private fun showOrigin(
        engineStatus: EngineStatus = EngineStatus.READY,
        pois: List<PoiSummary> = listOf(origin, destination),
    ) {
        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.ORIGIN,
                    pois = pois,
                    currentSelectedPoi = null,
                    otherEndpointPoi = null,
                    engineStatus = engineStatus,
                    onLocationConfirmed = {},
                    onOpenListPicker = {},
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

    @Test
    fun `origin screen announces prompt and guide hint via pane title and focuses mic first`() {
        val app = RuntimeEnvironment.getApplication()
        val instruction = app.getString(R.string.tap_to_speak_origin)
        val title = app.getString(R.string.where_are_you)
        showOrigin()
        composeRule.onNodeWithText(app.getString(R.string.rehearsal_purpose_subtitle)).assertDoesNotExist()

        val paneTitle = composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
            useUnmergedTree = true,
        ).fetchSemanticsNode().config[SemanticsProperties.PaneTitle]
        assertEquals("$title $instruction", paneTitle)

        // Hero title and guide hint are read automatically via paneTitle so TalkBack
        // does not require extra swipes before reaching the microphone button.
        assertTrue(composeRule.onAllNodesWithText(title).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText(instruction).fetchSemanticsNodes().isEmpty())

        val actions = clickableLabels()
        assertEquals(app.getString(R.string.mic_button_desc), actions.first())
    }

    @Test
    fun `static onboarding stays non-live and appears only when data is ready`() {
        val app = RuntimeEnvironment.getApplication()
        val title = app.getString(R.string.where_are_you)
        val instruction = app.getString(R.string.tap_to_speak_origin)
        val loading = app.getString(R.string.voice_engine_loading)
        val engineStatus = mutableStateOf(EngineStatus.STARTING)

        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.ORIGIN,
                    pois = listOf(origin, destination),
                    currentSelectedPoi = null,
                    otherEndpointPoi = null,
                    engineStatus = engineStatus.value,
                    onLocationConfirmed = {},
                    onOpenListPicker = {},
                )
            }
        }

        // Onboarding is hidden while campus data is still loading.
        assertTrue(
            composeRule.onAllNodesWithText(instruction).fetchSemanticsNodes().isEmpty(),
        )
        assertEquals(
            app.getString(R.string.select_origin_title),
            composeRule.onNode(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
                useUnmergedTree = true,
            ).fetchSemanticsNode().config[SemanticsProperties.PaneTitle],
        )
        composeRule.onNodeWithText(loading)
            .assertExists()
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.LiveRegion,
                    LiveRegionMode.Polite,
                ),
            )

        composeRule.runOnIdle { engineStatus.value = EngineStatus.READY }
        composeRule.waitForIdle()

        assertEquals(
            "$title $instruction",
            composeRule.onNode(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
                useUnmergedTree = true,
            ).fetchSemanticsNode().config[SemanticsProperties.PaneTitle],
        )
        assertTrue(
            composeRule.onAllNodesWithText(loading).fetchSemanticsNodes().isEmpty(),
        )
        assertEquals(app.getString(R.string.mic_button_desc), clickableLabels().first())
    }

    @Test
    fun `voice screen exposes no app-owned back or developer control`() {
        showOrigin()

        assertTrue(
            composeRule.onAllNodesWithContentDescription("Quay lại").fetchSemanticsNodes().isEmpty(),
        )
        assertTrue(
            composeRule.onAllNodesWithContentDescription(
                "Chuyển sang chế độ chẩn đoán kỹ thuật",
            ).fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `destination screen focuses mic first and places back at bottom without repeating origin`() {
        val app = RuntimeEnvironment.getApplication()
        val title = app.getString(R.string.where_do_you_want_to_go)
        val instruction = app.getString(R.string.tap_to_speak_dest)

        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.DESTINATION,
                    pois = listOf(origin, destination),
                    currentSelectedPoi = null,
                    otherEndpointPoi = origin,
                    engineStatus = EngineStatus.READY,
                    onLocationConfirmed = {},
                    onOpenListPicker = {},
                )
            }
        }

        val paneTitle = composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
            useUnmergedTree = true,
        ).fetchSemanticsNode().config[SemanticsProperties.PaneTitle]
        assertEquals("$title $instruction", paneTitle)
        assertTrue(
            composeRule.onAllNodesWithText(origin.nameVi).fetchSemanticsNodes().isEmpty(),
        )

        val actions = clickableLabels()
        assertEquals(app.getString(R.string.mic_button_desc), actions.first())
        assertEquals(app.getString(R.string.navigate_back), actions.last())

        val listBounds = composeRule.onNodeWithText(app.getString(R.string.choose_from_list))
            .fetchSemanticsNode().boundsInRoot
        val backBounds = composeRule.onNodeWithContentDescription(app.getString(R.string.navigate_back))
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Back button must be positioned below the list fallback button at the bottom of the screen",
            backBounds.top >= listBounds.bottom,
        )
    }

    @Test
    fun `origin screen surfaces engine loading instead of an indefinite splash`() {
        val loading = RuntimeEnvironment.getApplication()
            .getString(R.string.voice_engine_loading)
        showOrigin(engineStatus = EngineStatus.STARTING)

        composeRule.onNodeWithText(loading)
            .assertExists()
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.LiveRegion,
                    LiveRegionMode.Polite,
                ),
            )
    }

    @Test
    fun `campus data empty hides mic and list and offers retry`() {
        var retryCount = 0
        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.ORIGIN,
                    pois = emptyList(),
                    currentSelectedPoi = null,
                    otherEndpointPoi = null,
                    engineStatus = EngineStatus.READY,
                    onLocationConfirmed = {},
                    onOpenListPicker = {},
                    onRetryEngine = { retryCount++ },
                )
            }
        }

        val app = RuntimeEnvironment.getApplication()
        composeRule.onNodeWithText(app.getString(R.string.no_pois)).assertExists()
        composeRule.onNodeWithText(app.getString(R.string.retry))
            .assertExists()
            .performClick()
        assertEquals(1, retryCount)
        assertTrue(
            composeRule.onAllNodesWithText(app.getString(R.string.choose_from_list))
                .fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `campus data error hides mic and list and offers retry`() {
        var retryCount = 0
        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.ORIGIN,
                    pois = emptyList(),
                    currentSelectedPoi = null,
                    otherEndpointPoi = null,
                    engineStatus = EngineStatus.ERROR,
                    engineErrorMessage = "Không tải được dữ liệu.",
                    onLocationConfirmed = {},
                    onOpenListPicker = {},
                    onRetryEngine = { retryCount++ },
                )
            }
        }

        val app = RuntimeEnvironment.getApplication()
        composeRule.onNodeWithText("Không tải được dữ liệu.").assertExists()
        composeRule.onNodeWithText(app.getString(R.string.retry))
            .assertExists()
            .performClick()
        assertEquals(1, retryCount)
        assertTrue(
            composeRule.onAllNodesWithText(app.getString(R.string.choose_from_list))
                .fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `recognized place panel exposes one place-specific confirmation action`() {
        var confirmed = false

        composeRule.setContent {
            VoiceNavigatorTheme {
                RecognizedPlaceConfirmation(
                    poi = destination,
                    onConfirm = { confirmed = true },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Dùng địa điểm Thư viện")
            .assertExists()
            .performClick()
        assertTrue(confirmed)
        assertTrue(
            composeRule.onAllNodesWithText(destination.nameVi).fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun `recognized place status announces place name without zone and includes confirmation cue`() {
        val message = recognizedPlaceStatusMessage(
            RuntimeEnvironment.getApplication(),
            destination,
        )

        assertTrue(message.contains(destination.nameVi))
        assertFalse(message.contains(destination.zone))
        assertTrue(message.contains("Dùng điểm này"))
    }

    @Test
    fun `origin voice screen announces hero prompt and guide hint in pane title`() {
        val app = RuntimeEnvironment.getApplication()
        showOrigin()

        val originPane = composeRule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle),
            useUnmergedTree = true,
        ).fetchSemanticsNode().config[SemanticsProperties.PaneTitle]
        assertEquals(
            "${app.getString(R.string.where_are_you)} ${app.getString(R.string.tap_to_speak_origin)}",
            originPane,
        )
    }

    @Test
    fun `processing mic button exposes busy description and disabled semantics`() {
        val app = RuntimeEnvironment.getApplication()
        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceMicButton(
                    isListening = false,
                    enabled = false,
                    isProcessing = true,
                    onClick = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription(app.getString(R.string.mic_processing_desc))
            .assertExists()
            .assertIsNotEnabled()
    }
}
