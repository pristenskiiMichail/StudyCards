package ru.uk01.studycards.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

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

@Composable
fun StudyTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) NightColors else StudyColors, content = content)
}

@Composable
internal fun adaptiveTint(light: Color): Color =
    if (isSystemInDarkTheme()) lerp(light, Paper, .80f) else light

internal fun Modifier.studyHeaderBackground() = drawBehind {
    val width = size.width
    val edge = size.height - 17.dp.toPx()
    drawPath(
        path = Path().apply {
            moveTo(0f, 0f)
            lineTo(width, 0f)
            lineTo(width, edge)
            cubicTo(width * .92f, edge - 4.dp.toPx(), width * .85f, size.height, width * .71f, size.height)
            cubicTo(width * .55f, size.height, width * .48f, edge - 6.dp.toPx(), width * .32f, edge - 3.dp.toPx())
            cubicTo(width * .18f, edge, width * .10f, size.height, 0f, size.height)
            close()
        },
        color = HeaderInk
    )
}
