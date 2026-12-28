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
        assertEquals(Color(0xFF0F1923), VoiceNavigatorPalette.Background)
        assertEquals(Color(0xFF172737), VoiceNavigatorPalette.Surface)
        assertEquals(Color(0xFF22384B), VoiceNavigatorPalette.Raised)
        assertEquals(Color(0xFFABC9F2), VoiceNavigatorPalette.Accent)
        assertEquals(Color(0xFFF2F5FA), VoiceNavigatorPalette.Text)
        assertEquals(Color(0xFFBDCADA), VoiceNavigatorPalette.Muted)
        assertEquals(Color(0xFF3D5064), VoiceNavigatorPalette.BorderDivider)
        assertEquals(Color(0xFF132840), VoiceNavigatorPalette.OnAccent)
        assertEquals(Color(0xFF415F80), VoiceNavigatorPalette.PrimaryAction)
        assertEquals(Color.White, VoiceNavigatorPalette.OnPrimaryAction)
        assertEquals(Color(0xFF1A2633), VoiceNavigatorPalette.OutlinedAction)
        assertEquals(Color(0xFF73869E), VoiceNavigatorPalette.ControlOutline)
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
    fun `step guidance supports swipe and guards touch exploration`() {
        val guidanceFile = resolveSourceFile("ui/StepGuidanceScreen.kt")
        val content = guidanceFile.readText()

        // Verifies horizontal swipe gesture support
        assertTrue(
            "Step guidance screen must implement horizontal drag gestures",
            content.contains("detectHorizontalDragGestures"),
        )

        assertTrue(
            "Explicit step buttons should not duplicate their actions in the TalkBack menu",
            !content.contains("CustomAccessibilityAction"),
        )
        assertTrue(
            "Step guidance screen must protect TalkBack swipe gestures",
            content.contains("isTouchExplorationEnabled"),
        )
    }

    @Test
    fun `focus order does not force focus or use deprecated announcements`() {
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
        assertFalse(
            "The simplified guidance controls must not expose blockage reporting",
            content.contains("guidance_block_button"),
        )
        assertTrue(
            "StepGuidanceScreen must expose the confirmed reset action to TalkBack",
            content.contains("contentDescription = stringResource(R.string.reset_route_action_desc)"),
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
    fun `step guidance uses TalkBack alone with pane title and assertive live region`() {
        val guidanceFile = resolveSourceFile("ui/StepGuidanceScreen.kt")
        val content = guidanceFile.readText()
        val speechFile = resolveSourceFile("ui/GuidanceSpeech.kt")
        val speechContent = speechFile.readText()

        assertTrue(
            "Pane title must carry Vietnamese destination context so TalkBack never falls back to app_name",
            content.contains("R.string.guidance_pane_title") && content.contains("paneTitle = paneTitleText"),
        )
        assertTrue(
            "Step updates must be announced through a single assertive live region",
            content.contains("liveRegion = LiveRegionMode.Assertive"),
        )
        assertFalse(
            "Guidance must not use a separate app-owned TextToSpeech engine that conflicts with TalkBack",
            content.contains("TextToSpeech") || speechContent.contains("TextToSpeech"),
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
