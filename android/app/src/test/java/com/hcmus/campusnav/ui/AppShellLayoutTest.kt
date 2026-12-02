package com.hcmus.campusnav.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppShellLayoutTest {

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

    @Test
    fun `main activity enables edge to edge`() {
        val mainActivity = resolveSourceFile("MainActivity.kt")
        val content = mainActivity.readText()
        assertTrue(
            "MainActivity must call enableEdgeToEdge()",
            content.contains("enableEdgeToEdge()"),
        )
        assertTrue(
            "MainActivity must import enableEdgeToEdge",
            content.contains("import androidx.activity.enableEdgeToEdge"),
        )
    }

    @Test
    fun `campus nav app exposes no demo mode shell`() {
        val appFile = resolveSourceFile("ui/CampusNavApp.kt")
        val content = appFile.readText()

        assertFalse(
            "CampusNavApp must not host DemoModeScreen",
            content.contains("DemoModeScreen("),
        )
        assertFalse(
            "CampusNavApp must not expose ModeSwitcher",
            content.contains("ModeSwitcher("),
        )
        assertFalse(
            "CampusNavApp must not branch on JourneyMode",
            content.contains("JourneyMode"),
        )
        assertFalse(
            "CampusNavApp must not render a demo TopAppBar",
            content.contains("TopAppBar"),
        )
        assertFalse(
            "CampusNavApp must not expose a developer-zone entry",
            content.contains("onOpenDeveloperZone"),
        )
    }

    @Test
    fun `visual back control delegates to the Android back dispatcher`() {
        val headerFile = resolveSourceFile("ui/VoiceComponents.kt")
        val content = headerFile.readText()

        assertTrue(
            "Back control must use the existing Android navigation handler",
            content.contains("dispatcher?.onBackPressed()"),
        )
        assertTrue(
            "Back control must display the back-arrow asset",
            content.contains("ic_arrow_back"),
        )
    }
}
