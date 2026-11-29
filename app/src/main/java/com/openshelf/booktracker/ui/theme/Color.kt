package com.openshelf.booktracker.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// "Quill & Ink" — a warm, editorial, bookish palette.
// Deep plum + antique gold on warm ivory (light) / noir purple-tinted (dark).
// ---------------------------------------------------------------------------

// ---- Shared accents ----
val GoldLight      = Color(0xFFD9A441)   // antique gold (stars, achievements)
val GoldDark       = Color(0xFFF2C36B)
val InkBlack       = Color(0xFF1E1B23)   // deep ink for light-theme text

// ---- Light palette ----
val PrimaryLight           = Color(0xFF4C2D6E)   // deep plum
val OnPrimaryLight         = Color(0xFFFFFFFF)
val PrimaryContainerLight  = Color(0xFFE8DDF7)
val OnPrimaryContainerLight= Color(0xFF29124F)

val SecondaryLight         = Color(0xFF7D5636)   // walnut / cognac
val OnSecondaryLight       = Color(0xFFFFFFFF)
val SecondaryContainerLight= Color(0xFFF6DEC6)
val OnSecondaryContainerLight = Color(0xFF3B1B00)

val TertiaryLight          = Color(0xFF9A6B1D)   // antique gold
val OnTertiaryLight        = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFFBE7C0)
val OnTertiaryContainerLight = Color(0xFF2F1E00)

val BackgroundLight        = Color(0xFFF7F3EC)   // warm ivory
val OnBackgroundLight      = Color(0xFF1E1B23)
val SurfaceLight           = Color(0xFFFDFBF6)   // warm paper
val OnSurfaceLight         = Color(0xFF1E1B23)
val SurfaceVariantLight    = Color(0xFFEAE4DB)
val OnSurfaceVariantLight  = Color(0xFF4C463B)
val OutlineLight           = Color(0xFF7E766B)
val OutlineVariantLight    = Color(0xFFCFC7BB)

val ErrorLight             = Color(0xFFBA1A1A)
val OnErrorLight           = Color(0xFFFFFFFF)
val ErrorContainerLight    = Color(0xFFFFDAD6)
val OnErrorContainerLight  = Color(0xFF410002)

// ---- Dark palette ----
val PrimaryDark            = Color(0xFFCEB8EE)
val OnPrimaryDark         = Color(0xFF361359)
val PrimaryContainerDark   = Color(0xFF4C2D6E)
val OnPrimaryContainerDark = Color(0xFFE8DDF7)

val SecondaryDark          = Color(0xFFE8BC91)
val OnSecondaryDark        = Color(0xFF4E2603)
val SecondaryContainerDark = Color(0xFF663C1E)
val OnSecondaryContainerDark = Color(0xFFF6DEC6)

val TertiaryDark           = Color(0xFFE8BC5F)
val OnTertiaryDark         = Color(0xFF3E2E00)
val TertiaryContainerDark  = Color(0xFF6B4B00)
val OnTertiaryContainerDark = Color(0xFFFBE7C0)

val BackgroundDark         = Color(0xFF15111A)   // noir, purple-tinted
val OnBackgroundDark       = Color(0xFFE9E0EC)
val SurfaceDark            = Color(0xFF1C1724)
val OnSurfaceDark          = Color(0xFFE9E0EC)
val SurfaceVariantDark     = Color(0xFF4A4453)
val OnSurfaceVariantDark   = Color(0xFFCBC3D2)
val OutlineDark            = Color(0xFF958D9E)
val OutlineVariantDark     = Color(0xFF4A4453)

val ErrorDark              = Color(0xFFFFB4AB)
val OnErrorDark            = Color(0xFF690005)
val ErrorContainerDark     = Color(0xFF93000A)
val OnErrorContainerDark   = Color(0xFFFFDAD6)

// ---- Book-cover palette (fallback covers in the add/edit sheet) ----
val CoverPalette = listOf(
    0xFF4C2D6E, // plum
    0xFF0F6B5A, // deep teal
    0xFF9A3B4C, // oxblood
    0xFFB07D2B, // bronze
    0xFF3C5876, // steel blue
    0xFF7A5C3E, // walnut
    0xFF8A3F8F, // orchid
    0xFF2F6F74  // petrol
)