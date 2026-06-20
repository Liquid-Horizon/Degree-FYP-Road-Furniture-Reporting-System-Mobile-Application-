package com.example.roadreportapplication.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CustomButtonColor = Color(0xFF00285F)
// Relevant light color scheme that is used
private val LightColorPalette = lightColorScheme(
    primary = CustomButtonColor,
    secondary = CustomButtonColor,
    onPrimary = Color.White,
    onSecondary = Color.White,
    // If needed can always have addition of other color scheme
)

// Relevant dark color scheme that is used
private val DarkColorPalette = darkColorScheme(
    primary = CustomButtonColor,
    secondary = CustomButtonColor,
    onPrimary = Color.White,
    onSecondary = Color.White,
    // If needed can always have addition of other color scheme
)


@Composable
fun RoadReportApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // The dynamic colors that is available on the Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
){
    val colors = if (darkTheme) {
        LightColorPalette
    } else {
        LightColorPalette
    }

    MaterialTheme(
        colorScheme = colors,
        typography = Typography,
        content = content
    )
}
