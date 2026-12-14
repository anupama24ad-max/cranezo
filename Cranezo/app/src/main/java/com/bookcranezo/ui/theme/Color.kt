package com.bookcranezo.ui.theme

import androidx.compose.ui.graphics.Color

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

val Blackish = Color(0xFF222222)
val LightGrey = Color(0xFF333333)
val DarkGrey = Color(0xFF4D4D4D)
val DarkBlack = Color(0xFF121212)
val MidGrey = Color(0xFFB3B3B3)
val DarkBlue = Color(0xFF2562A0)
val WhitishGrey = Color(0xFFE2E2E2)
val White = Color(0xFFFFFFFF)
val BlackGrey = Color(0xFF212121)
val SkyBlue = Color(0xFFE8F4FF)
val Greyish = Color(0xFF787878)
val Green = Color(0xFF1b5e20)
val LightSkyBluish = Color(0xFFE4F2FD)
val MidSkyBlue = Color(0xFFA5C8FD)
val DarkGreyish = Color(0xFF6D6D6D)
val MidLightGreen = Color(0xFFC8E6C9)

// --- Added for Login & Brand UI ---
val AmberPrimary = Color(0xFFFFA000)
val AmberSecondary = Color(0xFFFF8F00)
val AmberDark = Color(0xFFF57C00)
val AmberLight = Color(0xFFFFB300)

val Red = Color(0xFFEF4444)
val DarkRed = Color(0xFFB91C1C)
val Maroon = Color(0xFF7F1D1D)

val GlassDarkBg = Color(0x66181C24)
val GlassCardBg = Color(0xE60D1117)
val GlassBorder = Color(0x26FFFFFF)
val MutedSlate = Color(0xFF94A3B8)
val DarkSlate = Color(0xFF64748B)
val SubtitleGrey = Color(0xFF758295)
val LightYellow = Color(0xFFFFAE1A)
val DarkYellow = Color(0xFFE67E00)
val Grey = Color(0xFF8A99AD)
val LightGreyish = Color(0xFF979797)
val DarkBlackish = Color(0xFF3D3D3D)
val LightWhitish = Color(0xFFE2E8F0)
val DarkBluish = Color(0xFF030814)
val DarkGreen = Color(0xFF009C0A)

/** Badges: a light tint of their colour inside, a border and text in the colour itself (the text is a little darker in light mode) */
fun badgeFill(color: Color): Color = color.copy(alpha = 0.18f)

@androidx.compose.runtime.Composable
fun badgeText(color: Color): Color =
    if (appColors.isDark) color else androidx.compose.ui.graphics.lerp(color, Color.Black, 0.35f)
