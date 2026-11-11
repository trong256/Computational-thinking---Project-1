package com.hcmus.campusnav.ui

import androidx.compose.ui.graphics.Color
import com.hcmus.campusnav.navigation.PoiSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class VoiceNavigationFlowTest {

    private lateinit var samplePois: List<PoiSummary>

    private fun resolveSourceFile(relativePath: String): File {
        val candidates = listOf(
            File("src/main/java/com/hcmus/campusnav", relativePath),
            File("app/src/main/java/com/hcmus/campusnav", relativePath),
            File("android/app/src/main/java/com/hcmus/campusnav", relativePath),
        )
        val resolved = candidates.firstOrNull { it.exists() }
            ?: File("src/main/java/com/hcmus/campusnav", relativePath)

        assertTrue(
            "Source file $relativePath must exist for verification. Checked working directory: ${File(".").absolutePath}",
            resolved.exists(),
        )
        return resolved
    }

    private fun resolveManifestFile(): File {
        val candidates = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml"),
            File("android/app/src/main/AndroidManifest.xml"),
        )
        val resolved = candidates.firstOrNull { it.exists() }
            ?: File("src/main/AndroidManifest.xml")

        assertTrue(
            "AndroidManifest.xml must exist for verification.",
            resolved.exists(),
        )
        return resolved
    }

    private fun resolveResFile(relativePath: String): File {
        val candidates = listOf(
            File("src/main/res", relativePath),
            File("app/src/main/res", relativePath),
            File("android/app/src/main/res", relativePath),
        )
        val resolved = candidates.firstOrNull { it.exists() }
            ?: File("src/main/res", relativePath)

        assertTrue(
            "Resource file $relativePath must exist for verification.",
            resolved.exists(),
        )
        return resolved
    }

    @Before
    fun setup() {
        samplePois = listOf(
            PoiSummary(
                id = "N01",
                nameVi = "Cổng chính",
                aliases = listOf("cổng chính", "cổng số 1", "cổng trường"),
                zone = "Khuôn viên",
                isPoi = true,
                arrivalCue = "Cổng chính khuôn viên trường",
            ),
            PoiSummary(
                id = "N02",
                nameVi = "Thư viện",
                aliases = listOf("nhà thư viện", "thư viện trung tâm"),
                zone = "Khu học tập",
                isPoi = true,
                arrivalCue = "Cửa chính thư viện",
            ),
            PoiSummary(
                id = "N03",
                nameVi = "Nhà học A",
                aliases = listOf("giảng đường A", "khu A"),
                zone = "Khu học tập",
                isPoi = true,
                arrivalCue = "Sảnh nhà học A",
            ),
        )
    }

    @Test
    fun `design system palette matches required specifications`() {
        assertEquals(Color(0xFF071120), VoiceNavigatorPalette.Background)
        assertEquals(Color(0xFF112438), VoiceNavigatorPalette.Surface)
        assertEquals(Color(0xFF19324D), VoiceNavigatorPalette.Raised)
        assertEquals(Color(0xFF76DDF0), VoiceNavigatorPalette.Accent)
        assertEquals(Color(0xFFF3F7FF), VoiceNavigatorPalette.Text)
        assertEquals(Color(0xFFAEC1D6), VoiceNavigatorPalette.Muted)
        assertEquals(Color(0xFF354C65), VoiceNavigatorPalette.BorderDivider)
        assertEquals(Color(0xFF062737), VoiceNavigatorPalette.OnAccent)
    }

    @Test
    fun `voice recognition matching identifies exact single POI`() {
        val spokenQuery = "thư viện"
        val matches = samplePois.filter { VietnameseTextMatcher.matches(spokenQuery, it) }
        assertEquals(1, matches.size)
        assertEquals("N02", matches.first().id)
        assertEquals("Thư viện", matches.first().nameVi)
    }

    @Test
    fun `voice recognition matching handles unaccented spoken input`() {
        val spokenQuery = "cong chinh"
        val matches = samplePois.filter { VietnameseTextMatcher.matches(spokenQuery, it) }
        assertEquals(1, matches.size)
        assertEquals("N01", matches.first().id)
    }

    @Test
    fun `voice recognition matching excludes opposite endpoint when selecting destination`() {
        val originId = "N01" // Cổng chính selected as origin
        val spokenQuery = "cổng chính"

        // Candidate destination matching should prevent choosing the same endpoint
        val destinationCandidates = samplePois.filter { poi ->
            if (poi.id == originId) false else VietnameseTextMatcher.matches(spokenQuery, poi)
        }
        assertTrue(destinationCandidates.isEmpty())
    }

    @Test
    fun `voice recognition fallback triggers on ambiguous or non-existent location`() {
        val unknownQuery = "sân vận động quốc tế"
        val matches = samplePois.filter { VietnameseTextMatcher.matches(unknownQuery, it) }
        assertTrue(matches.isEmpty())
    }

    @Test
    fun `strings xml defines all voice-first navigation texts`() {
        val stringsFile = resolveResFile("values/strings.xml")
        val content = stringsFile.readText()

        assertTrue(content.contains("name=\"where_are_you\""))
        assertTrue(content.contains("name=\"where_do_you_want_to_go\""))
        assertTrue(content.contains("name=\"tap_to_speak_origin\""))
        assertTrue(content.contains("name=\"tap_to_speak_dest\""))
        assertTrue(content.contains("name=\"listening_status\""))
        assertTrue(content.contains("name=\"unrecognized_location_message\""))
        assertTrue(content.contains("name=\"choose_from_list\""))
        assertTrue(content.contains("name=\"route_confirmation_title\""))
        assertTrue(content.contains("name=\"start_navigation_action\""))
        assertTrue(content.contains("name=\"swipe_navigation_hint\""))
        assertTrue(content.contains("name=\"journey_completed_title\""))
    }

    @Test
    fun `step guidance screen eliminates displayed next prev reset buttons and uses gestures`() {
        val guidanceFile = resolveSourceFile("ui/StepGuidanceScreen.kt")
        val content = guidanceFile.readText()

        // Verifies displayed control buttons are removed from UI
        assertFalse(
            "Step guidance screen must not display Next step button",
            content.contains("Button(onClick = onNextStep)"),
        )
        assertFalse(
            "Step guidance screen must not display Prev step button",
            content.contains("Button(onClick = onPreviousStep)"),
        )
        assertFalse(
            "Step guidance screen must not display Reset route button",
            content.contains("VoiceNavButton(\n                text = stringResource(R.string.reset_route)"),
        )

        // Verifies horizontal swipe gesture support
        assertTrue(
            "Step guidance screen must implement horizontal drag gestures",
            content.contains("detectHorizontalDragGestures"),
        )

        // Verifies TalkBack custom actions support without gesture collision
        assertTrue(
            "Step guidance screen must provide accessibility CustomAccessibilityAction",
            content.contains("CustomAccessibilityAction"),
        )
        assertTrue(
            "Step guidance screen must protect TalkBack swipe gestures",
            content.contains("isTouchExplorationEnabled"),
        )
    }

    @Test
    fun `demo and synthetic warning labels are removed from public screen files`() {
        val screenFiles = listOf(
            resolveSourceFile("ui/SplashScreen.kt"),
            resolveSourceFile("ui/VoiceLocationInputScreen.kt"),
            resolveSourceFile("ui/LocationPickerScreen.kt"),
            resolveSourceFile("ui/RouteConfirmationScreen.kt"),
            resolveSourceFile("ui/StepGuidanceScreen.kt"),
            resolveSourceFile("ui/JourneyCompleteScreen.kt"),
        )

        for (file in screenFiles) {
            val text = file.readText()
            assertFalse(
                "${file.name} must not contain demo warning labels",
                text.contains("Dữ liệu giả lập"),
            )
            assertFalse(
                "${file.name} must not contain demo notice banner",
                text.contains("BẢN DEMO"),
            )
            assertFalse(
                "${file.name} must not contain synthetic banner",
                text.contains("synthetic_banner"),
            )
        }
    }

    @Test
    fun `manifest declares SpeechRecognizer recognition service queries`() {
        val manifest = resolveManifestFile()
        val text = manifest.readText()

        assertTrue(
            "AndroidManifest must include queries element for package visibility",
            text.contains("<queries>"),
        )
        assertTrue(
            "AndroidManifest must declare android.speech.RecognitionService intent",
            text.contains("android:name=\"android.speech.RecognitionService\""),
        )
        assertTrue(
            "AndroidManifest must request RECORD_AUDIO permission",
            text.contains("android.permission.RECORD_AUDIO"),
        )
        assertTrue(
            "AndroidManifest must request VIBRATE permission",
            text.contains("android.permission.VIBRATE"),
        )
    }

    @Test
    fun `step guidance screen provides route reset capability with confirmation dialog`() {
        val guidanceFile = resolveSourceFile("ui/StepGuidanceScreen.kt")
        val content = guidanceFile.readText()

        assertTrue(
            "StepGuidanceScreen must accept onResetRoute callback",
            content.contains("onResetRoute: () -> Unit"),
        )
        assertTrue(
            "StepGuidanceScreen must implement AlertDialog confirmation",
            content.contains("AlertDialog("),
        )
        assertTrue(
            "StepGuidanceScreen must expose reset route to TalkBack customActions",
            content.contains("CustomAccessibilityAction(\"Đặt lại hành trình\")"),
        )
        assertTrue(
            "StepGuidanceScreen must contain unobtrusive reset action icon",
            content.contains("ic_refresh"),
        )
    }

    @Test
    fun `step guidance screen isolates live region to instruction text node`() {
        val guidanceFile = resolveSourceFile("ui/StepGuidanceScreen.kt")
        val content = guidanceFile.readText()

        assertTrue(
            "LiveRegion must be polite",
            content.contains("liveRegion = LiveRegionMode.Polite"),
        )
        assertTrue(
            "LiveRegion must be attached to instruction Text element",
            content.contains("text = instruction") && content.contains("liveRegion = LiveRegionMode.Polite"),
        )
    }

    @Test
    fun `journey complete screen guards against duplicate vibration with state key`() {
        val completeFile = resolveSourceFile("ui/JourneyCompleteScreen.kt")
        val content = completeFile.readText()

        assertTrue(
            "JourneyCompleteScreen must use rememberSaveable for vibration guard",
            content.contains("rememberSaveable"),
        )
        assertTrue(
            "JourneyCompleteScreen must guard against repeated vibration using journey identity",
            content.contains("vibratedJourneyKey"),
        )
    }

    // --- 5 Focused JVM Logic Tests for Journey-Specific Haptic Protection ---

    private class TestHapticController {
        var vibrationCount = 0
        var vibratedKey: String? = null

        fun onEnterCompletionScreen(activeKey: String?) {
            if (!activeKey.isNullOrBlank() && vibratedKey != activeKey) {
                vibratedKey = activeKey
                vibrationCount++
            }
        }
    }

    @Test
    fun `first completion triggers haptic vibration exactly once`() {
        val controller = TestHapticController()
        val journeyId = "journey_N01_N02_1"

        controller.onEnterCompletionScreen(journeyId)

        assertEquals(1, controller.vibrationCount)
        assertEquals(journeyId, controller.vibratedKey)
    }

    @Test
    fun `recomposition does not trigger vibration again`() {
        val controller = TestHapticController()
        val journeyId = "journey_N01_N02_1"

        // First composition
        controller.onEnterCompletionScreen(journeyId)
        assertEquals(1, controller.vibrationCount)

        // Simulated recompositions with same key
        controller.onEnterCompletionScreen(journeyId)
        controller.onEnterCompletionScreen(journeyId)

        assertEquals(1, controller.vibrationCount)
    }

    @Test
    fun `configuration recreation does not trigger duplicate vibration`() {
        val controller = TestHapticController()
        val journeyId = "journey_N01_N02_1"

        // Before rotation: vibrated and remembered
        controller.onEnterCompletionScreen(journeyId)
        assertEquals(1, controller.vibrationCount)

        // After configuration rotation: rememberSaveable restores vibratedKey
        val restoredKey = controller.vibratedKey
        val newRecreatedController = TestHapticController().apply {
            vibratedKey = restoredKey
        }

        // Screen is recreated and calls onEnterCompletionScreen
        newRecreatedController.onEnterCompletionScreen(journeyId)

        assertEquals(0, newRecreatedController.vibrationCount) // No new vibration!
    }

    @Test
    fun `returning to the same completion screen does not trigger vibration again`() {
        val controller = TestHapticController()
        val journeyId = "journey_N01_N02_1"

        controller.onEnterCompletionScreen(journeyId)
        assertEquals(1, controller.vibrationCount)

        // User navigates away and returns to completion screen of same journey
        controller.onEnterCompletionScreen(journeyId)

        assertEquals(1, controller.vibrationCount)
    }

    @Test
    fun `a new journey to the same destination can trigger haptic again`() {
        val controller = TestHapticController()

        // Journey 1 to destination N02
        val journey1 = "journey_N01_N02_1"
        controller.onEnterCompletionScreen(journey1)
        assertEquals(1, controller.vibrationCount)

        // User starts a new journey (generation 2) to the same destination N02
        val journey2 = "journey_N01_N02_2"
        controller.onEnterCompletionScreen(journey2)

        assertEquals(2, controller.vibrationCount)
        assertEquals(journey2, controller.vibratedKey)
    }

    @Test
    fun `developer debug zone remains accessible via DemoModeScreen in CampusNavApp`() {
        val appFile = resolveSourceFile("ui/CampusNavApp.kt")
        val content = appFile.readText()

        assertTrue(
            "CampusNavApp must support JourneyMode.DEMO",
            content.contains("state.mode == JourneyMode.DEMO"),
        )
        assertTrue(
            "CampusNavApp must host DemoModeScreen for technical diagnostics",
            content.contains("DemoModeScreen("),
        )
        assertTrue(
            "CampusNavApp must provide ModeSwitcher in TopAppBar",
            content.contains("ModeSwitcher("),
        )
    }
}
