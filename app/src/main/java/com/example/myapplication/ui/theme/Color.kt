package com.example.myapplication.ui.theme

import androidx.compose.ui.graphics.Color

// =============================================================================
// MODERN ISLAMIC MINIMALISM COLOR PALETTE
// Deep emerald green, warm ivory backgrounds, and restrained soft gold accents.
// =============================================================================

// --- Light Theme: Warm Ivory & Deep Emerald ---
val EmeraldPrimaryLight = Color(0xFF0D3E27)       // Deep Noble Emerald
val EmeraldOnPrimaryLight = Color(0xFFFFFFFF)
val EmeraldContainerLight = Color(0xFFE3EFE8)     // Soft emerald tint
val EmeraldOnContainerLight = Color(0xFF052416)

val GoldSecondaryLight = Color(0xFFC0953E)        // Soft antique gold
val GoldOnSecondaryLight = Color(0xFFFFFFFF)
val GoldContainerLight = Color(0xFFFAF3E3)        // Warm champagne cream
val GoldOnContainerLight = Color(0xFF46340B)

val MintTertiaryLight = Color(0xFF1B6D47)         // Sage botanical green
val MintOnTertiaryLight = Color(0xFFFFFFFF)
val MintContainerLight = Color(0xFFE5F4ED)
val MintOnContainerLight = Color(0xFF08281A)

val BackgroundLight = Color(0xFFFAF8F3)          // Warm Ivory / Handmade parchment
val SurfaceLight = Color(0xFFFFFFFF)             // Clean pure white surface
val SurfaceVariantLight = Color(0xFFF1ECE2)      // Subtle warm divider tint
val OnSurfaceLight = Color(0xFF19251E)           // Deep charcoal emerald
val OnSurfaceVariantLight = Color(0xFF5A6960)    // Muted slate sage
val OutlineLight = Color(0xFFE2DACD)             // Elegant hairline divider
val OutlineVariantLight = Color(0xFFEDE7DC)

// --- Dark Theme: Nocturnal Oasis & Luminous Emerald ---
val EmeraldPrimaryDark = Color(0xFF4EB885)        // Luminous emerald
val EmeraldOnPrimaryDark = Color(0xFF003820)
val EmeraldContainerDark = Color(0xFF0F3B26)
val EmeraldOnContainerDark = Color(0xFFBAF0D3)

val GoldSecondaryDark = Color(0xFFDEC074)         // Refined evening gold
val GoldOnSecondaryDark = Color(0xFF3F2E00)
val GoldContainerDark = Color(0xFF483508)
val GoldOnContainerDark = Color(0xFFFFECC4)

val MintTertiaryDark = Color(0xFF68C99B)
val MintOnTertiaryDark = Color(0xFF003820)
val MintContainerDark = Color(0xFF144730)
val MintOnContainerDark = Color(0xFFC2F5DC)

val BackgroundDark = Color(0xFF0A130E)            // Deep midnight spruce
val SurfaceDark = Color(0xFF101B15)               // Midnight slate surface
val SurfaceVariantDark = Color(0xFF17261E)
val OnSurfaceDark = Color(0xFFECF2ED)
val OnSurfaceVariantDark = Color(0xFFA0B1A7)
val OutlineDark = Color(0xFF24362B)
val OutlineVariantDark = Color(0xFF1D2C23)

// --- Custom Hifz Curriculum Badges ---
val SabaqColor = Color(0xFF1B628B)                // Oceanic Teal (New memorization)
val SabaqContainerLight = Color(0xFFE6F2F8)
val SabqiColor = Color(0xFF1E6B47)                // Deep Emerald (Recent revision)
val SabqiContainerLight = Color(0xFFE5F3EC)
val ManzilColor = Color(0xFF9E651E)               // Burnished Amber (Long-term retention)
val ManzilContainerLight = Color(0xFFFAF1E4)

// --- Convenience Aliases for Modern Islamic Minimalism UI ---
val EmeraldPrimary = EmeraldPrimaryLight
val GoldAccent = GoldSecondaryLight
val GoldLight = GoldSecondaryDark

// --- Reading Accents ---
val QuranPaperWarm = Color(0xFFFAF6EE)            // Comfortable reading background
val QuranAyahGold = Color(0xFFB88E36)             // Traditional Ayah end marker
val QuranTextBlack = Color(0xFF1A1D1B)            // High contrast reading text
val TextSecondaryLight = OnSurfaceVariantLight     // Accessible secondary muted text
