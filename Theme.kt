package com.liftai.workout.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val LimeAccent = Color(0xFFC6FF00)
val ElectricTeal = Color(0xFF00E5FF)
val DeepSlate = Color(0xFF0F1419)
val CardSurface = Color(0xFF1A222D)
val ElevatedSurface = Color(0xFF242E3D)
val TextPrimary = Color(0xFFF3F6F9)
val TextSecondary = Color(0xFF9BA8B8)
val WarnAmber = Color(0xFFFFB300)
val SuccessGreen = Color(0xFF4CAF50)

private val LiftAiDarkColors = darkColorScheme(
    primary = LimeAccent,
    onPrimary = Color(0xFF0D1100),
    secondary = ElectricTeal,
    onSecondary = Color(0xFF001417),
    background = DeepSlate,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = TextSecondary
)

@Composable
fun LiftAiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LiftAiDarkColors,
        content = content
    )
}
