package com.hcmus.campusnav.ui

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
    fun `campus nav app integrates brand symbols and window insets`() {
        val appFile = resolveSourceFile("ui/CampusNavApp.kt")
        val content = appFile.readText()
        assertTrue(
            "CampusNavApp must reference light brand symbol",
            content.contains("R.drawable.ic_brand_symbol"),
        )
        assertTrue(
            "CampusNavApp must reference dark brand symbol",
            content.contains("R.drawable.ic_brand_symbol_dark"),
        )
        assertTrue(
            "CampusNavApp must handle TopAppBar window insets",
            content.contains("TopAppBarDefaults.windowInsets"),
        )
        assertTrue(
            "CampusNavApp must set title maxLines to 1 for responsive layout",
            content.contains("maxLines = 1"),
        )
        assertTrue(
            "CampusNavApp must set title overflow ellipsis",
            content.contains("TextOverflow.Ellipsis"),
        )
        assertTrue(
            "CampusNavApp must constrain title with weight(1f, fill = false)",
            content.contains("weight(1f, fill = false)"),
        )
    }

    @Test
    fun `components mode switcher satisfies 48dp touch targets and clean semantics`() {
        val compFile = resolveSourceFile("ui/Components.kt")
        val content = compFile.readText()
        assertTrue(
            "ModeSwitcher must group segments using selectableGroup()",
            content.contains("selectableGroup()"),
        )
        assertTrue(
            "ModeSegment must specify Role.RadioButton for TalkBack",
            content.contains("Role.RadioButton"),
        )
        assertTrue(
            "ModeSegment must guarantee 48dp minimum touch target height",
            content.contains("heightIn(min = 48.dp)"),
        )
        assertTrue(
            "ModeSegment must guarantee 48dp minimum touch target width",
            content.contains("widthIn(min = 48.dp)"),
        )
    }
}
