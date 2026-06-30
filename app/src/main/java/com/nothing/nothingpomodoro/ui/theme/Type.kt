package com.nothing.nothingpomodoro.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.nothing.nothingpomodoro.R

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

val DotMatrix = TextStyle(
    fontFamily = DotMatrixFontFamily,
    fontSize = 64.sp,
    letterSpacing = 1.sp
)