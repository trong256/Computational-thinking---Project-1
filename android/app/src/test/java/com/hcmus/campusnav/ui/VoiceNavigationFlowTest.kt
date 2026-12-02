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
        assertEquals(Color(0xFF0B1421), VoiceNavigatorPalette.Background)
        assertEquals(Color(0xFF1A2A3C), VoiceNavigatorPalette.Surface)
        assertEquals(Color(0xFF243B50), VoiceNavigatorPalette.Raised)
        assertEquals(Color(0xFF7CDCE8), VoiceNavigatorPalette.Accent)
        assertEquals(Color(0xFFF5F8FC), VoiceNavigatorPalette.Text)
        assertEquals(Color(0xFFBCCAD9), VoiceNavigatorPalette.Muted)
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
    fun `focus order remediation uses semantic order rather than focus hacks`() {
        val screenFiles = listOf(
            resolveSourceFile("ui/LocationPickerScreen.kt"),
            resolveSourceFile("ui/RouteConfirmationScreen.kt"),
            resolveSourceFile("ui/StepGuidanceScreen.kt"),
            resolveSourceFile("ui/JourneyCompleteScreen.kt"),
        )

        for (file in screenFiles) {
            val content = file.readText()
            assertFalse(
                "${file.name} must not force Compose input focus",
                content.contains("FocusRequester") || content.contains("requestFocus"),
            )
            assertFalse(
                "${file.name} must not reorder traversal with traversalIndex",
                content.contains("traversalIndex"),
            )
            assertFalse(
                "${file.name} must not use deprecated accessibility announcements",
                content.contains("announceForAccessibility"),
            )
        }
    }

    @Test
    fun `demo warning labels are removed from public screen files`() {
        val screenFiles = listOf(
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
            "StepGuidanceScreen must expose blocked-segment reporting to TalkBack customActions",
            content.contains("guidance_block_button"),
        )
        assertFalse(
            "StepGuidanceScreen must no longer expose reset as a TalkBack custom action",
            content.contains("CustomAccessibilityAction(\"Đặt lại hành trình\")"),
        )
        assertTrue(
            "StepGuidanceScreen must use an unmistakable close icon for visual reset",
            content.contains("ic_close"),
        )
        assertTrue(
            "StepGuidanceScreen must expose a visible repeat button for accessibility users",
            content.contains("guidance_repeat_button"),
        )
    }

    @Test
    fun `step guidance announces through a single polite live region with a static pane title`() {
        val guidanceFile = resolveSourceFile("ui/StepGuidanceScreen.kt")
        val content = guidanceFile.readText()

        assertTrue(
            "Pane title must remain static destination context",
            content.contains("guidance_pane_title"),
        )
        assertTrue(
            "Pane title must be applied to the guidance root",
            content.contains("paneTitle = paneTitleText"),
        )
        assertTrue(
            "Step summary must be announced through a polite live region",
            content.contains("liveRegion = LiveRegionMode.Polite"),
        )
        assertFalse(
            "Guidance must not use the deprecated announcement API",
            content.contains("announceForAccessibility"),
        )
        assertTrue(
            "Instruction text must be excluded from traversal",
            content.contains("text = instruction") &&
                content.contains("clearAndSetSemantics"),
        )
    }

    @Test
    fun `final-step haptic moved from completion screen to guidance`() {
        val completeFile = resolveSourceFile("ui/JourneyCompleteScreen.kt")
        val completeContent = completeFile.readText()
        val guidanceFile = resolveSourceFile("ui/StepGuidanceScreen.kt")
        val guidanceContent = guidanceFile.readText()

        assertFalse(
            "JourneyCompleteScreen must no longer own haptic vibration",
            completeContent.contains("Vibrator"),
        )
        assertTrue(
            "StepGuidanceScreen must own the final-step haptic gate",
            guidanceContent.contains("FinalStepHapticGate"),
        )
    }

    // --- Final-step haptic gate tests ---

    @Test
    fun `first final-step entry triggers haptic exactly once`() {
        val gate = FinalStepHapticGate(initialStepIndex = 0)

        assertTrue(gate.onStepChanged(stepIndex = 1, lastStepIndex = 1))
        assertFalse(gate.onStepChanged(stepIndex = 1, lastStepIndex = 1))
    }

    @Test
    fun `remaining on the final step does not trigger haptic again`() {
        val gate = FinalStepHapticGate(initialStepIndex = 0)

        assertTrue(gate.onStepChanged(stepIndex = 1, lastStepIndex = 1))
        assertFalse(gate.onStepChanged(stepIndex = 1, lastStepIndex = 1))
        assertFalse(gate.onStepChanged(stepIndex = 1, lastStepIndex = 1))
    }

    @Test
    fun `initial composition on the final step does not trigger haptic`() {
        val gate = FinalStepHapticGate(initialStepIndex = 2)

        assertFalse(gate.onStepChanged(stepIndex = 2, lastStepIndex = 2))
        assertFalse(gate.onStepChanged(stepIndex = 2, lastStepIndex = 2))
    }

    @Test
    fun `re-entering the final step after going back triggers one new haptic`() {
        val gate = FinalStepHapticGate(initialStepIndex = 0)

        assertFalse(gate.onStepChanged(stepIndex = 1, lastStepIndex = 2))
        assertTrue(gate.onStepChanged(stepIndex = 2, lastStepIndex = 2))
        assertFalse(gate.onStepChanged(stepIndex = 1, lastStepIndex = 2))
        assertTrue(gate.onStepChanged(stepIndex = 2, lastStepIndex = 2))
    }

    @Test
    fun `single-step journey does not trigger a penultimate transition haptic`() {
        val gate = FinalStepHapticGate(initialStepIndex = 0)

        assertFalse(gate.onStepChanged(stepIndex = 0, lastStepIndex = 0))
    }

    @Test
    fun `user-facing app has no demo entry point or redundant in-app splash`() {
        val appFile = resolveSourceFile("ui/CampusNavApp.kt")
        val content = appFile.readText()

        assertFalse(
            "CampusNavApp must not branch into DemoMode",
            content.contains("DemoModeScreen(") || content.contains("JourneyMode.DEMO"),
        )
        assertFalse(
            "CampusNavApp must not expose the demo ModeSwitcher",
            content.contains("ModeSwitcher("),
        )
        assertFalse(
            "CampusNavApp must not expose a developer-zone entry",
            content.contains("onOpenDeveloperZone"),
        )
        assertFalse(
            "CampusNavApp must start directly at the first interactive screen",
            content.contains("SplashScreen(") || content.contains("VoiceNavScreen.SPLASH"),
        )
    }
}
