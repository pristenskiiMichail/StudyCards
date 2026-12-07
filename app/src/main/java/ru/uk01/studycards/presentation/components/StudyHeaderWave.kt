package ru.uk01.studycards.presentation.components

import android.graphics.PathMeasure
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import ru.uk01.studycards.presentation.theme.HeaderInk

internal val LocalStudyHeaderWave = staticCompositionLocalOf<StudyHeaderWave?> { null }

private const val WaveRadius = .23f
private const val EdgeSamples = 64

internal class StudyHeaderWave(
    private val position: State<Float>,
    private val strength: Float,
    private val parent: StudyHeaderWave?
) {
    val isMoving: Boolean
        get() = position.value % 1f != 0f || parent?.isMoving == true

    fun liftAt(x: Float): Float {
        val progress = position.value - floor(position.value)
        val center = progress * (1f + WaveRadius * 2f) - WaveRadius
        val distance = (x - center) / WaveRadius
        val falloff = (1f - distance * distance).coerceAtLeast(0f)
        return (falloff * falloff * strength + (parent?.liftAt(x) ?: 0f)).coerceAtMost(1f)
    }
}

@Composable
internal fun <T> rememberStudyHeaderWave(
    page: T,
    pageKey: Any? = page,
    strength: Float = 1f,
    direction: (from: T, to: T) -> Int
): StudyHeaderWave {
    val inherited = LocalStudyHeaderWave.current
    val position = remember { Animatable(0f) }
    var previous by remember { mutableStateOf(page) }
    val axis = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
    LaunchedEffect(pageKey) {
        val from = previous
        previous = page
        if (from == page) return@LaunchedEffect
        val forward = direction(from, page) * axis > 0
        val current = position.value
        val end = if (forward) floor(current) + 1f else ceil(current) - 1f
        val duration = (410f * abs(end - current)).toInt().coerceAtLeast(90)
        position.animateTo(end, tween(duration, easing = LinearEasing))
    }
    return remember(position, strength, inherited) {
        StudyHeaderWave(position.asState(), strength, inherited)
    }
}

internal fun Modifier.studyHeaderBackground(wave: StudyHeaderWave?): Modifier = drawWithCache {
    val width = size.width
    val bottom = size.height
    val unit = 1.dp.toPx()
    val edge = bottom - 17f * unit
    val contour = Path().apply {
        moveTo(0f, bottom)
        cubicTo(width * .10f, bottom, width * .18f, edge, width * .32f, edge - 3f * unit)
        cubicTo(width * .48f, edge - 6f * unit, width * .55f, bottom, width * .71f, bottom)
        cubicTo(width * .85f, bottom, width * .92f, edge - 4f * unit, width, edge)
    }
    val still = Path().apply {
        addPath(contour)
        closeHeader(width)
    }
    val measure = PathMeasure(contour.asAndroidPath(), false)
    val length = measure.length
    val sample = FloatArray(2)
    val fractions = FloatArray(EdgeSamples + 1)
    val heights = FloatArray(EdgeSamples + 1)
    if (width > 0f) {
        for (index in fractions.indices) {
            measure.getPosTan(length * index / EdgeSamples, sample, null)
            fractions[index] = sample[0] / width
            heights[index] = sample[1]
        }
    }
    val moving = Path()
    val height = 7.dp.toPx()

    onDrawBehind {
        if (wave?.isMoving != true || width <= 0f) {
            drawPath(still, color = HeaderInk)
        } else {
            moving.rewind()
            moving.moveTo(0f, heights[0] - height * wave.liftAt(0f))
            for (index in 1..EdgeSamples) {
                val x = fractions[index]
                moving.lineTo(x * width, heights[index] - height * wave.liftAt(x))
            }
            moving.closeHeader(width)
            drawPath(moving, color = HeaderInk)
        }
    }
}

private fun Path.closeHeader(width: Float) {
    lineTo(width, 0f)
    lineTo(0f, 0f)
    close()
}
