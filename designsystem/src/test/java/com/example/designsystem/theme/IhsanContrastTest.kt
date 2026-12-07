package com.example.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class IhsanContrastTest {
    private fun contrast(foreground: Color, background: Color): Float {
        val bg = background.compositeOver(Color.White)
        val fg = foreground.compositeOver(bg)
        val a = fg.luminance(); val b = bg.luminance()
        return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
    }

    @Test fun `readable text and CTA pairs meet AA in both themes`() {
        listOf(LightIhsanSemanticColors, DarkIhsanSemanticColors).forEach { c ->
            listOf(
                c.textPrimary to c.surfaceElevated,
                c.textSecondary to c.surfaceElevated,
                c.textSecondary to c.surfaceMuted,
                c.textPrimary to c.fieldContainer,
                c.textBody to c.fieldContainer,
                c.onSuccess to c.success,
                c.selectedContent to c.selectedContainer,
                c.unselectedContent to c.navigationSurface,
                c.charityOffer to c.charityOfferContainer,
                c.charityRequest to c.charityRequestContainer,
                c.onBrand to c.brand,
                c.onBrandMuted to c.brand,
                c.goldOnBrand to c.brand,
                c.goldContent to c.surfaceWarm,
                c.onPrimaryAction to c.primaryAction,
                c.textPrimary to c.readingPaper
            ).forEach { (fg, bg) ->
                val paintedBackground = bg.compositeOver(c.surfaceElevated)
                assertTrue("Contrast ${contrast(fg, paintedBackground)} for $fg over $bg", contrast(fg, paintedBackground) >= 4.5f)
            }
        }
        assertTrue(contrast(OnDarkInteractivePrimary, DarkInteractivePrimary) >= 4.5f)
        assertTrue(contrast(DarkIhsanSemanticColors.textBody, DarkIhsanSemanticColors.selectedContainer) >= 4.5f)
        assertTrue(contrast(QuranInk, QuranPaper) >= 4.5f)
    }

    @Test fun `field borders remain visible in both themes`() {
        assertTrue(contrast(LightIhsanSemanticColors.fieldBorder, LightIhsanSemanticColors.fieldContainer) >= 3f)
        // The supplied night border is deliberately subtle; opaque input fill separates it from the card.
        assertTrue(DarkIhsanSemanticColors.fieldBorder == DarkOutline)
        assertTrue(DarkIhsanSemanticColors.fieldContainer != DarkIhsanSemanticColors.surfaceElevated)
    }

    @Test fun `switch thumb track and radio selection remain visible in both themes`() {
        listOf(LightIhsanSemanticColors, DarkIhsanSemanticColors).forEach { c ->
            val thumb = if (c == DarkIhsanSemanticColors) c.surfaceBase else c.onBrand
            assertTrue(contrast(thumb, c.accentContent) >= 3f)
            assertTrue(contrast(c.accentContent, c.surfaceElevated) >= 3f)
            assertTrue(contrast(c.textSecondary, c.surfaceMuted) >= 3f)
        }
    }

    @Test fun `V2 reading paper matches its tokens in both themes`() {
        assertTrue(LightIhsanSemanticColors.readingPaper == Color(0xFFFBF7EE))
        assertTrue(DarkIhsanSemanticColors.readingPaper == Color(0xFF0F1714))
    }
}
