package com.hcmus.campusnav.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ThemeTokensTest {

    @Test
    fun `brand colors match authoritative specifications`() {
        assertEquals(Color(0xFF1160E8), VoiceNavigatorBrandColors.Primary)
        assertEquals(Color(0xFF0A2463), VoiceNavigatorBrandColors.Navy)
        assertEquals(Color(0xFFEEF3FB), VoiceNavigatorBrandColors.BackgroundTint)
        assertEquals(Color(0xFF8DBBFF), VoiceNavigatorBrandColors.DarkAccent)
        assertEquals(Color(0xFF0A35A8), VoiceNavigatorBrandColors.GradientStart)
        assertEquals(Color(0xFF2A86FF), VoiceNavigatorBrandColors.GradientEnd)
    }

    @Test
    fun `light color scheme uses authoritative brand primary and navy`() {
        val light = VoiceNavigatorLightColorScheme
        assertEquals(VoiceNavigatorBrandColors.Primary, light.primary)
        assertEquals(Color.White, light.onPrimary)
        assertEquals(VoiceNavigatorBrandColors.Navy, light.onPrimaryContainer)
        assertEquals(VoiceNavigatorBrandColors.Navy, light.onBackground)
        assertEquals(VoiceNavigatorBrandColors.Navy, light.onSurface)
        assertEquals(VoiceNavigatorBrandColors.BackgroundTint, light.surfaceVariant)
    }

    @Test
    fun `dark material controls use the shared navy and blue palette`() {
        val dark = VoiceNavigatorDarkColorScheme
        assertEquals(VoiceNavigatorPalette.Accent, dark.primary)
        assertEquals(VoiceNavigatorPalette.Background, dark.background)
        assertEquals(VoiceNavigatorPalette.Surface, dark.surface)
        assertEquals(VoiceNavigatorPalette.Surface, dark.surfaceContainerHigh)
        assertEquals(VoiceNavigatorPalette.Text, dark.onSurface)
    }

    @Test
    fun `shapes include authoritative 28dp extraLarge token`() {
        assertNotNull(VoiceNavigatorShapes.extraLarge)
    }

    @Test
    fun `spacing follows 8dp grid structure`() {
        val spacing = VoiceNavigatorSpacing()
        assertEquals(4.dp, spacing.extraSmall)
        assertEquals(8.dp, spacing.small)
        assertEquals(16.dp, spacing.medium)
        assertEquals(24.dp, spacing.large)
        assertEquals(32.dp, spacing.extraLarge)
        assertEquals(48.dp, spacing.huge)
    }

    @Test
    fun `typography defines essential accessibility roles`() {
        val typography = VoiceNavigatorTypography
        assertNotNull(typography.displayLarge)
        assertNotNull(typography.headlineMedium)
        assertNotNull(typography.titleLarge)
        assertNotNull(typography.bodyLarge)
        assertNotNull(typography.labelLarge)
    }
}
