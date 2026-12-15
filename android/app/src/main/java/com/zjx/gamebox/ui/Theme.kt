package com.zjx.gamebox.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Colors extracted verbatim from the GG Game Space 2.1.9 APK (res/values/colors.xml). */
object C {
    val Primary = Color(0xFFF37016)
    val Primary2 = Color(0xFFF36916)
    val PrimaryDark = Color(0xFFE37030)
    val Peach = Color(0xFFFFA36D)
    val BrandBrown = Color(0xFF7B210B)
    val Brown2 = Color(0xFF971900)
    val SelectOrange = Color(0xFFBA4F0F)
    val TabBg = Color(0x85971C00)
    val Overlay = Color(0x61971900)
    val Warning = Color(0x8CCA1F24)
    val Danger = Color(0xFFF14668)
    val Success = Color(0xFF48C78E)
    val Amber = Color(0xFFFFB020)
    val Ink = Color(0xFF120D0A)
    val Panel = Color(0xFF1B130D)
    val Panel2 = Color(0xFF241A12)
    val Line = Color(0x24FFA766)
    val TextDim = Color(0x9EFFF7F1)
    val White = Color(0xFFFFFFFF)
}

private val darkScheme = darkColorScheme(
    primary = C.Primary,
    onPrimary = Color.White,
    secondary = C.Peach,
    background = C.Ink,
    surface = C.Panel,
    onBackground = Color.White,
    onSurface = Color.White,
)

@Composable
fun GGTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkScheme, content = content)
}
