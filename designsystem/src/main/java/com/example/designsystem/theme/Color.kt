package com.example.designsystem.theme

import androidx.compose.ui.graphics.Color

// Primary Palette from Global Style Guide
val Primary50 = Color(0xFFF2FBFC)
val Primary100 = Color(0xFFE6F7F9)
val Primary200 = Color(0xFFC2EDF1)
val Primary300 = Color(0xFF9EE3E9)
val Primary400 = Color(0xFF7AD9E1)
val Primary500 = Color(0xFF56CFD9)
val Primary600 = Color(0xFF45A6AE)
val Primary700 = Color(0xFF347C82)
val Primary800 = Color(0xFF225357)
val Primary900 = Color(0xFF11292B)

// Neutral Palette from Global Style Guide
val Neutral50 = Color(0xFFF9FAFB)
val Neutral100 = Color(0xFFF3F4F6)
val Neutral200 = Color(0xFFE5E7EB)
val Neutral300 = Color(0xFFD1D5DB)
val Neutral400 = Color(0xFF9CA3AF)
val Neutral500 = Color(0xFF6B7280)
val Neutral600 = Color(0xFF4B5563)
val Neutral700 = Color(0xFF374151)
val Neutral800 = Color(0xFF1F2937)
val Neutral900 = Color(0xFF111827)

// Brand fill for large green surfaces (heroes, emphasized cards) — same in Light/Dark.
val PrimaryTeal = Color(0xFF073028)
val OnPrimaryWhite = Color(0xFFFFFFFF)
val PrimaryContainerTeal = Color(0xFFE2F2EB)
val OnPrimaryContainerTeal = Primary900

val SecondaryTeal = Primary200
val OnSecondaryTeal = Primary800
val SecondaryContainerTeal = Color(0xFFEDF5F0)
val OnSecondaryContainerTeal = Primary900

val TertiaryCream = Color(0xFFFCF8F5)
val OnTertiaryTeal = Primary700
val TertiaryContainerWhite = Color(0xFFFFFFFF)

val NeutralGrey = Neutral500
val NeutralVariantGrey = Neutral100

val ErrorRed = Color(0xFFBA1A1A)
val OnErrorWhite = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFFDAD6)
val OnErrorContainerLight = Color(0xFF410002)
val ErrorContainerDark = Color(0xFF302023)
val OnErrorContainerDark = Color(0xFFF2F5F2)

val BackgroundCream = Color(0xFFFAF8F3)
val OnBackgroundDark = Neutral900

val SurfaceWhite = Color(0xFFFFFFFF)
val OnSurfaceDark = Neutral900
val SurfaceVariantLight = Neutral50
val OnSurfaceVariantGrey = Color(0xFF59645F)

val OutlineGrey = Neutral300
val OutlineVariantLight = Neutral200

// Dark Emerald / Charcoal: opaque surfaces separate canvas, cards and inputs.
// Mint is reserved for active indicators; primary remains an emerald button fill.
val DarkBackground = Color(0xFF111315)
val DarkSurface = Color(0xFF191C1F)
val DarkSurfaceElevated = Color(0xFF202427)
val DarkSurfaceMuted = Color(0xFF2A2F32)
val DarkSurfaceWarm = Color(0xFF302A22)
val DarkOnSurface = Color(0xFFD7E0DC)
val DarkOnSurfaceVariant = Color(0xFFAFBFB8) // AAA reading contrast on every dark surface (Arabic diacritics); was 0xFFA7B8B1
val DarkInteractivePrimary = Color(0xFF0D7564)
val DarkInteractivePrimaryContainer = Color(0xFF174D43)
val OnDarkInteractivePrimary = Color(0xFFF2F5F2)
val DarkOutline = Color(0xFF7A8780)
val DarkOutlineVariant = Color(0xFF3B4242)
val DarkScrim = Color(0xCC111315)
val DarkBrandElevated = Color(0xFF174D43)
val DarkGoldAccent = Color(0xFFC7A35C)

// Legacy / Utility Colors
val White = Color(0xFFFFFFFF)
val Dark = Neutral900
val Grey = Neutral300

val DarkHeading = Color(0xFFF2F5F2)
val DarkDisabled = Color(0xFF6F817A)
val DarkAccentMint = Color(0xFF33C6AE)
val DarkNavigation = Color(0xFF191C1F)
val DarkNavigationInactive = Color(0xFFABB6B0)
val DarkWarning = Color(0xFFD89A45)
val DarkError = Color(0xFFD9676E)

// Intentional reading palette: the page stays warm and light in both app themes.
val QuranPaper = Color(0xFFF8F3E7)
val QuranInk = Color(0xFF123A32)
val QuranDecorativeGreen = Color(0xFF537D70)
val QuranDecorativeGold = Color(0xFFB99350)
