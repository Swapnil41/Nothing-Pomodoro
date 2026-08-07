package com.nothing.nothingpomodoro.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.nothing.nothingpomodoro.R
import com.nothing.nothingpomodoro.ui.layout.asp

val NType82FontFamily = FontFamily(Font(R.font.ntype82_regular))
val DotMatrixFontFamily = FontFamily(Font(R.font.ndot_55))

val Typography = Typography(
    displayLarge = TextStyle(fontFamily = NType82FontFamily),
    displayMedium = TextStyle(fontFamily = NType82FontFamily),
    displaySmall = TextStyle(fontFamily = NType82FontFamily),
    headlineLarge = TextStyle(fontFamily = NType82FontFamily),
    headlineMedium = TextStyle(fontFamily = NType82FontFamily),
    headlineSmall = TextStyle(fontFamily = NType82FontFamily),
    titleLarge = TextStyle(fontFamily = NType82FontFamily),
    titleMedium = TextStyle(fontFamily = NType82FontFamily),
    titleSmall = TextStyle(fontFamily = NType82FontFamily),
    bodyLarge = TextStyle(fontFamily = NType82FontFamily),
    bodyMedium = TextStyle(fontFamily = NType82FontFamily),
    bodySmall = TextStyle(fontFamily = NType82FontFamily),
    labelLarge = TextStyle(fontFamily = NType82FontFamily),
    labelMedium = TextStyle(fontFamily = NType82FontFamily),
    labelSmall = TextStyle(fontFamily = NType82FontFamily)
)

/** Reference design: 64sp / 1sp letter spacing; scales with [asp] on other devices. */
@Composable
fun dotMatrixStyle(): TextStyle = TextStyle(
    fontFamily = DotMatrixFontFamily,
    fontSize = asp(64),
    letterSpacing = asp(1)
)

/** Non-scaling style; prefer [dotMatrixStyle] in UI under [ProvideScreenAdaptation]. */
val DotMatrix = TextStyle(
    fontFamily = DotMatrixFontFamily,
    fontSize = 64.sp,
    letterSpacing = 1.sp
)