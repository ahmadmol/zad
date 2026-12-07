package com.example.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.designsystem.R

private val UiFamily = FontFamily(
    Font(R.font.ibm_plex_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_arabic_bold, FontWeight.Bold)
)

@OptIn(ExperimentalTextApi::class)
private val DisplayFamily = FontFamily(
    Font(R.font.readex_pro, weight = FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.readex_pro, weight = FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700)))
)

private val DevotionalFamily = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold)
)

private fun uiStyle(weight: FontWeight, size: Int, lineHeight: Int, family: FontFamily = UiFamily) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = 0.sp
)

/** Arabic-first type scale. Arabic UI text should not inherit Latin letter spacing. */
val Typography = Typography(
    displayLarge = uiStyle(FontWeight.Bold, 88, 96, DisplayFamily),
    displayMedium = uiStyle(FontWeight.Bold, 40, 48, DisplayFamily),
    displaySmall = uiStyle(FontWeight.Bold, 32, 44, DisplayFamily),
    headlineLarge = uiStyle(FontWeight.Bold, 32, 44, DisplayFamily),
    headlineMedium = uiStyle(FontWeight.Bold, 24, 34, DisplayFamily),
    headlineSmall = uiStyle(FontWeight.SemiBold, 19, 28, DisplayFamily),
    titleLarge = uiStyle(FontWeight.Bold, 24, 34, DisplayFamily),
    titleMedium = uiStyle(FontWeight.Bold, 16, 24),
    titleSmall = uiStyle(FontWeight.SemiBold, 15, 24),
    bodyLarge = uiStyle(FontWeight.Normal, 15, 24),
    bodyMedium = uiStyle(FontWeight.Normal, 15, 24),
    bodySmall = uiStyle(FontWeight.Normal, 13, 20),
    labelLarge = uiStyle(FontWeight.SemiBold, 15, 24),
    labelMedium = uiStyle(FontWeight.Medium, 12, 16),
    labelSmall = uiStyle(FontWeight.Medium, 12, 16)
)

@Immutable
data class ReadingTypography(
    val quran: TextStyle = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 25.sp,
        lineHeight = 54.sp,
        letterSpacing = 0.sp,
        textAlign = TextAlign.Center
    ),
    val devotional: TextStyle = uiStyle(FontWeight.Normal, 20, 38, DevotionalFamily),
    val source: TextStyle = Typography.bodySmall
)

val LocalReadingTypography = staticCompositionLocalOf { ReadingTypography() }
