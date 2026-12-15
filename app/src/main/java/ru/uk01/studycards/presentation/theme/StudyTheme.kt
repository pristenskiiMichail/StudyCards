package ru.uk01.studycards.presentation.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import ru.uk01.studycards.domain.profile.ThemeMode
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

internal val HeaderInk = Color(0xFF1C192A)
internal val HeaderText = Color(0xFFFFFEFD)
internal val HeaderPeach = Color(0xFFFFBA95)
internal val Ink @Composable get() = MaterialTheme.colorScheme.onBackground
internal val Paper @Composable get() = MaterialTheme.colorScheme.background
internal val Surface @Composable get() = MaterialTheme.colorScheme.surface
internal val Peach @Composable get() = MaterialTheme.colorScheme.secondary
internal val Muted @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
internal val Mist @Composable get() = MaterialTheme.colorScheme.inverseOnSurface
internal val Outline @Composable get() = MaterialTheme.colorScheme.outlineVariant

private val StudyColors = lightColorScheme(
    primary = HeaderInk, onPrimary = HeaderText,
    secondary = HeaderPeach, onSecondary = HeaderInk,
    background = Color(0xFFFFFAF6), onBackground = HeaderInk,
    surface = HeaderText, onSurface = HeaderInk,
    onSurfaceVariant = Color(0xFF686373), inverseOnSurface = Color(0xFFCCC6D7),
    outlineVariant = Color(0xFFE7E0E9)
)

private val NightColors = darkColorScheme(
    primary = Color(0xFFFFBA95), onPrimary = HeaderInk,
    secondary = Color(0xFF613A30), onSecondary = Color(0xFFFFE9DA),
    background = Color(0xFF19151F), onBackground = Color(0xFFF6EAF5),
    surface = Color(0xFF26212D), onSurface = Color(0xFFF6EAF5),
    onSurfaceVariant = Color(0xFFC7BACA), inverseOnSurface = Color(0xFF534655),
    outlineVariant = Color(0xFF514457)
)

internal val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
fun StudyTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    CompositionLocalProvider(LocalDarkTheme provides dark) {
        MaterialTheme(colorScheme = if (dark) NightColors else StudyColors, content = content)
    }
}

@Composable
internal fun adaptiveTint(light: Color): Color =
    if (LocalDarkTheme.current) lerp(light, Paper, .80f) else light
