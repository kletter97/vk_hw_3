package com.droids.vk_hw_3.ui

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.droids.vk_hw_3.R

val Charis = FontFamily(Font(R.font.charis_regular), Font(R.font.charis_bold, FontWeight.Bold))
val Inter = FontFamily(Font(R.font.inter_regular), Font(R.font.inter_medium, FontWeight.Medium))
val Mono = FontFamily(Font(R.font.jetbrains_mono))

private fun style(font: FontFamily, size: TextUnit, line: TextUnit, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = font, fontSize = size, lineHeight = line, fontWeight = weight)

private val AppTypography = Typography(
    headlineLarge = style(Charis, 36.sp, 48.sp, FontWeight.Bold),  // Header
    headlineSmall = style(Charis, 24.sp, 36.sp, FontWeight.Bold),  // Subheader
    bodyLarge = style(Inter, 16.sp, 24.sp),                        // Main Text
    labelLarge = style(Charis, 14.sp, 20.sp, FontWeight.Bold),     // Button Text
    bodySmall = style(Inter, 14.sp, 18.sp, FontWeight.Medium),     // Field
    labelSmall = style(Inter, 10.sp, 14.sp),                       // Caption
    bodyMedium = style(Mono, 14.sp, 18.sp),                        // Code
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val black = colorResource(R.color.bg_accent)
    val white = colorResource(R.color.bg_main)

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = black,
            onPrimary = white,
            background = white,
            onBackground = black,
            surface = white,
            onSurface = black,
        ),
        typography = AppTypography,
        content = content,
    )
}