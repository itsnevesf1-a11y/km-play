package pt.kmplay.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val KmColors = darkColorScheme(
    primary = Color(0xFF9B8CFF),
    onPrimary = Color(0xFF100D24),
    secondary = Color(0xFFB7AEFF),
    background = Color(0xFF070812),
    surface = Color(0xFF111321),
    surfaceVariant = Color(0xFF1A1D31),
    onBackground = Color(0xFFF7F6FF),
    onSurface = Color(0xFFF7F6FF),
    onSurfaceVariant = Color(0xFFB8B8C9)
)

@Composable
fun KmPlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KmColors,
        content = content
    )
}
