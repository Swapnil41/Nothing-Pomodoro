package com.nothing.nothingpomodoro.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import com.nothing.nothingpomodoro.ui.layout.ProvideScreenAdaptation

private val NothingColorScheme = darkColorScheme(
    primary = SignatureRed,
    secondary = QuickSilver,
    tertiary = DarkGrey,
    background = Black,
    surface = DarkGrey,
    onPrimary = PaperWhite,
    onSecondary = PaperWhite,
    onTertiary = PaperWhite,
    onBackground = PaperWhite,
    onSurface = PaperWhite
)

@Composable
fun NothingPomodoroTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NothingColorScheme,
        typography = Typography,
        content = {
            ProvideScreenAdaptation(content = content)
        }
    )
}