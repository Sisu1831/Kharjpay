package com.example.game2048.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgTop       = Color(0xFF2A2144)
val BgBottom    = Color(0xFF0E0C16)
val BoardBg     = Color(0xFF1A1630)
val EmptyCell   = Color(0x0CFFFFFF)
val CardBg      = Color(0x14FFFFFF)
val Accent      = Color(0xFF6D4AFF)
val AccentLight = Color(0xFFA96BFF)
val TextColor   = Color(0xFFEAE6F7)
val Muted       = Color(0xFF9A92B8)
val Surface     = Color(0xFF221C38)

@Composable
fun Game2048Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            background = BgBottom,
            surface = Surface,
            onSurface = TextColor
        ),
        content = content
    )
}
