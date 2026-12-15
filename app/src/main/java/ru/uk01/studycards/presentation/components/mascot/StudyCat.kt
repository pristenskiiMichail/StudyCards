package ru.uk01.studycards.presentation.components.mascot

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import ru.uk01.studycards.presentation.theme.LocalDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.uk01.studycards.R
import ru.uk01.studycards.presentation.components.studyPress

@Composable
internal fun StudyCat(
    action: CatAction,
    modifier: Modifier = Modifier,
    actionKey: Any? = Unit,
    variantSeed: Int? = null
) {
    var tap by remember(action, actionKey) { mutableIntStateOf(0) }
    val timeline = remember { Animatable(1f) }
    val transition = remember { Animatable(1f) }
    var drawing by remember { mutableStateOf(action) }
    var previousDrawing by remember { mutableStateOf(action) }
    var variant by remember { mutableStateOf<CatVariant?>(null) }
    val nextVariant = remember { mutableMapOf<CatAction, Int>() }
    val face = ImageBitmap.imageResource(R.drawable.study_cat_head)
    val dark = LocalDarkTheme.current
    val input = remember { MutableInteractionSource() }
    val pressed by input.collectIsPressedAsState()
    LaunchedEffect(action, actionKey, variantSeed, tap) {
        if (timeline.value < 1f) {
            timeline.animateTo(1f, tween(160, easing = FastOutSlowInEasing))
        }
        if (transition.value < 1f) {
            transition.animateTo(1f, tween(120, easing = FastOutSlowInEasing))
        }
        if (drawing != action) {
            previousDrawing = drawing
            transition.snapTo(0f)
            variant = null
            drawing = action
            transition.animateTo(1f, tween(175, easing = FastOutSlowInEasing))
        }
        if (tap > 0 || action.playOnEntry) {
            val index = if (variantSeed != null) {
                variantSeed + tap
            } else {
                val next = nextVariant[action] ?: 0
                nextVariant[action] = next + 1
                next
            }
            variant = action.variantAt(index)
            timeline.snapTo(0f)
            timeline.animateTo(1f, tween(variant?.gesture?.duration ?: action.duration, easing = LinearEasing))
        }
    }
    Box(
        modifier.clip(if (action == CatAction.HOME) CircleShape else RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = input, indication = LocalIndication.current,
                role = Role.Button,
                onClickLabel = if (action == CatAction.HOME) action.playLabel else "Проиграть следующую анимацию кота"
            ) { if (!timeline.isRunning && !transition.isRunning) tap++ }
            .studyPress(pressed)
            .semantics { contentDescription = variant?.description ?: action.description }
    ) {
        if (action == CatAction.HOME) {
            Image(
                bitmap = face, contentDescription = null,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 1f - sceneOpacity(timeline.value) }
            )
        }
        Canvas(Modifier.fillMaxSize().graphicsLayer {
            if (action == CatAction.HOME) alpha = sceneOpacity(timeline.value)
        }) {
            drawCatScene(drawing, face, timeline.value, dark, variant, previousDrawing, transition.value)
        }
    }
}

@Composable
internal fun ContentCat(
    action: CatAction,
    modifier: Modifier = Modifier,
    size: Dp = 74.dp,
    actionKey: Any? = Unit,
    variantSeed: Int? = null
) {
    StudyCat(action, modifier.size(size), actionKey, variantSeed)
}
