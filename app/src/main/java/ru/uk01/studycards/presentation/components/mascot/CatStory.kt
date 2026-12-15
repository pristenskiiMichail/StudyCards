package ru.uk01.studycards.presentation.components.mascot

import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import ru.uk01.studycards.presentation.theme.LocalDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import ru.uk01.studycards.R
import ru.uk01.studycards.presentation.components.LocalStudyPageActive

private const val FrameWidth = 192
private const val FrameHeight = 144
private const val AtlasColumns = 8

internal enum class CatStory(
    @DrawableRes val atlas: Int,
    val frameCount: Int,
    val duration: Int,
    val tint: Color,
    val description: String,
    val playLabel: String
) {
    PERFECT_TEST(
        R.drawable.cat_story_perfect_test, 83, 3430, Color(0xFFFFE1CB),
        "Кот чихает от конфетти", "Повторить конфетти"
    ),
    CARDS(
        R.drawable.cat_story_cards, 83, 3420, Color(0xFFF8E8C6),
        "Кот под стопкой карточек", "Устроить карточкопад"
    ),
    STREAK(
        R.drawable.cat_story_streak, 86, 3550, Color(0xFFD9ECDF),
        "Кот со звездой на хвосте", "Поймать звезду хвостом"
    )
}

@Composable
internal fun rememberCatStoryFrames(story: CatStory): ImageBitmap? {
    val resources = LocalContext.current.resources
    return produceState<ImageBitmap?>(null, story, resources) {
        value = withContext(Dispatchers.IO) {
            BitmapFactory.decodeResource(resources, story.atlas)?.asImageBitmap()
        }
    }.value
}

@Composable
internal fun StoryCat(
    story: CatStory,
    modifier: Modifier,
    frames: ImageBitmap? = rememberCatStoryFrames(story),
    playOnEntry: Boolean = false
) {
    val timeline = remember(story) { Animatable(1f) }
    var playedOnEntry by rememberSaveable(story) { mutableStateOf(false) }
    var replay by remember(story) { mutableIntStateOf(0) }
    var handledReplay by remember(story) { mutableIntStateOf(0) }
    val active = LocalStudyPageActive.current
    LaunchedEffect(story, frames, active, playOnEntry, replay) {
        if (frames == null || !active) return@LaunchedEffect
        if ((playOnEntry && !playedOnEntry) || replay != handledReplay) {
            playedOnEntry = true
            handledReplay = replay
            timeline.snapTo(0f)
            timeline.animateTo(1f, tween(story.duration, easing = LinearEasing))
        } else {
            timeline.snapTo(1f)
        }
    }
    val tint = story.tint.copy(alpha = if (LocalDarkTheme.current) .92f else .74f)
    Box(
        modifier.aspectRatio(FrameWidth.toFloat() / FrameHeight)
            .clip(RoundedCornerShape(16.dp)).background(tint)
            .clickable(enabled = active && frames != null, role = Role.Button, onClickLabel = story.playLabel) {
                if (!timeline.isRunning) replay++
            }
            .semantics { contentDescription = story.description },
        contentAlignment = Alignment.Center
    ) {
        if (frames == null) {
            Image(painterResource(R.drawable.study_cat_head), null, modifier = Modifier.size(43.dp))
        } else {
            Canvas(Modifier.fillMaxSize()) {
                val frame = (timeline.value * (story.frameCount - 1)).roundToInt()
                drawImage(
                    image = frames,
                    srcOffset = IntOffset((frame % AtlasColumns) * FrameWidth, (frame / AtlasColumns) * FrameHeight),
                    srcSize = IntSize(FrameWidth, FrameHeight),
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.Medium
                )
            }
        }
    }
}
