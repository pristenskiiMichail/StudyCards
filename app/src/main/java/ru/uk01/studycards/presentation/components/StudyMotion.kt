package ru.uk01.studycards.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal const val StudyMotionDuration = 260

@Composable
internal fun Modifier.studyEntrance(distance: Dp = 10.dp): Modifier {
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(entrance) {
        entrance.animateTo(1f, tween(StudyMotionDuration, easing = FastOutSlowInEasing))
    }
    return graphicsLayer {
        val fraction = entrance.value
        alpha = .32f + .68f * fraction
        scaleX = .981f + .019f * fraction
        scaleY = scaleX
        transformOrigin = TransformOrigin(.5f, 0f)
        translationY = distance.toPx() * (1f - fraction)
    }
}

@Composable
internal fun <T> AnimatedStudyFace(face: T, modifier: Modifier = Modifier, content: @Composable (T) -> Unit) {
    AnimatedContent(
        targetState = face,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(tween(185, delayMillis = 38)) + slideInVertically(tween(190)) { it / 5 }) togetherWith
                fadeOut(tween(90))
        },
        label = "study face"
    ) { value -> content(value) }
}

@Composable
internal fun <T> StudyCardTurn(face: T, modifier: Modifier = Modifier, content: @Composable (T) -> Unit) {
    AnimatedContent(
        targetState = face,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(tween(185, delayMillis = 52)) togetherWith fadeOut(tween(136))).using(
                SizeTransform(clip = false)
            )
        },
        label = "turn card"
    ) { side ->
        val lean = transition.animateFloat(
            transitionSpec = { tween(240, easing = FastOutSlowInEasing) },
            label = "card angle"
        ) {
            when (it) {
                EnterExitState.PreEnter -> -72f
                EnterExitState.Visible -> 0f
                EnterExitState.PostExit -> 72f
            }
        }
        Box(Modifier.graphicsLayer {
            rotationY = lean.value
            cameraDistance = 14f * density
        }) { content(side) }
    }
}

@Composable
internal fun Modifier.studyPress(pressed: Boolean): Modifier {
    val scale = animateFloatAsState(if (pressed) .91f else 1f, spring(stiffness = 520f), label = "press feedback")
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

@Composable
internal fun StudyReveal(visible: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(StudyMotionDuration)) + expandVertically(tween(StudyMotionDuration)),
        exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
    ) { content() }
}
