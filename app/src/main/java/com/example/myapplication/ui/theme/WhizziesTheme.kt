package com.example.myapplication

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Blueprint palette: Theme B, Medical Blue & White. Gold only for streaks and achievements.
val WzBg = Color(0xFFF8F6F0)
val WzWhite = Color(0xFFFFFFFF)
val WzPrimary = Color(0xFF0B2448)
val WzSky = Color(0xFF55749B)
val WzPale = Color(0xFFE3ECF8)
val WzNavy = Color(0xFF0A1F3D)
val WzGold = Color(0xFFE3B94F)
val WzLine = Color(0xFFD5E3F1)
val WzGreen = Color(0xFF0F4D38)
val WzGood = Color(0xFFC8E6C9)
val WzBad = Color(0xFFF8C9C4)

private val Scheme = lightColorScheme(
    primary = WzPrimary, onPrimary = WzWhite,
    primaryContainer = WzPale, onPrimaryContainer = WzNavy,
    secondary = WzSky, onSecondary = WzWhite,
    secondaryContainer = WzPale, onSecondaryContainer = WzNavy,
    tertiary = WzGold, onTertiary = WzNavy,
    tertiaryContainer = Color(0xFFF6EBD0), onTertiaryContainer = WzNavy,
    background = WzBg, onBackground = WzNavy,
    surface = WzWhite, onSurface = WzNavy,
    surfaceVariant = Color(0xFFE9F1F9), onSurfaceVariant = Color(0xFF3B4E63),
    surfaceContainerLowest = WzWhite, surfaceContainerLow = WzWhite,
    surfaceContainer = Color(0xFFEEF4FB), surfaceContainerHigh = Color(0xFFE9F1F9),
    surfaceContainerHighest = WzWhite,
    outline = WzSky, outlineVariant = WzLine
)

private val WzShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

/** Pass a course to recolour buttons, active items and page background to that course's palette. */
@Composable
fun WhizziesTheme(course: CourseTheme? = null, content: @Composable () -> Unit) {
    val t = course ?: DefaultCourse
    val scheme = if (course == null) Scheme else Scheme.copy(
        primary = t.primary, primaryContainer = t.light, secondaryContainer = t.light,
        background = t.light, surfaceContainer = t.light, surfaceVariant = androidx.compose.ui.graphics.lerp(t.light, WzWhite, 0.5f),
        outline = t.primary.copy(alpha = 0.6f), outlineVariant = t.primary.copy(alpha = 0.15f)
    )
    androidx.compose.runtime.CompositionLocalProvider(LocalCourse provides t) {
        MaterialTheme(colorScheme = scheme, shapes = WzShapes) { FitScreen(content) }
    }
}
