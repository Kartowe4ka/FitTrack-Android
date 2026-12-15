package ru.fittrack.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Ink = Color(0xFF152440)
val Mint = Color(0xFF136B56)
val PaleMint = Color(0xFFE6F7EE)
val SoftBackground = Color(0xFFF6F8FC)

private val light = lightColorScheme(
    primary = Mint,
    onPrimary = Color.White,
    background = SoftBackground,
    surface = Color.White,
    onSurface = Ink,
    secondaryContainer = PaleMint
)
private val dark = darkColorScheme(primary = Color(0xFF83DBBB))

@Composable
fun FitTrackTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = light, content = content)
}
