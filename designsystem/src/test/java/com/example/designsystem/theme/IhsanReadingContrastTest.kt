package com.example.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Long-form Arabic (Quran, hadith, azkar) needs WCAG AAA contrast so diacritics stay legible. */
class IhsanReadingContrastTest {
    private val aaa = 7.0f

    private fun contrast(foreground: Color, background: Color): Float {
        val bg = background.compositeOver(Color.White)
        val fg = foreground.compositeOver(bg)
        val a = fg.luminance(); val b = bg.luminance()
        return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
    }

    @Test
    fun `dark reading text meets AAA on every dark surface`() {
        val c = DarkIhsanSemanticColors
        listOf(c.textPrimary, c.textBody, c.textSecondary).forEach { fg ->
            listOf(c.surfaceBase, c.surfaceElevated, c.surfaceMuted).forEach { bg ->
                assertTrue("Contrast ${contrast(fg, bg)} for $fg over $bg", contrast(fg, bg) >= aaa)
            }
        }
    }

    @Test
    fun `light reading text meets AAA`() {
        val c = LightIhsanSemanticColors
        listOf(c.textPrimary, c.textBody).forEach { fg ->
            listOf(c.surfaceBase, c.surfaceElevated).forEach { bg ->
                assertTrue("Contrast ${contrast(fg, bg)} for $fg over $bg", contrast(fg, bg) >= aaa)
            }
        }
    }

    @Test
    fun `mushaf ink meets AAA on paper`() {
        assertTrue(contrast(QuranInk, QuranPaper) >= aaa)
    }
}
