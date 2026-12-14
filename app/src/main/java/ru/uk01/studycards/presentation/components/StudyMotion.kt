package ru.uk01.studycards.presentation.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

internal const val StudyMotionDuration = 260
internal val StudyEaseOut = CubicBezierEasing(.15f, .74f, .28f, 1f)
internal val LocalStudyPageActive = staticCompositionLocalOf { true }

@Composable
internal fun StudyBackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    BackHandler(enabled && LocalStudyPageActive.current, onBack)
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun <T> StudyPageTransition(
    page: T,
    modifier: Modifier = Modifier,
    distance: Dp = 26.dp,
    pageKey: (T) -> Any? = { it },
    animateHeader: Boolean = false,
    direction: (from: T, to: T) -> Int,
    content: @Composable (T) -> Unit
) {
    val offset = with(LocalDensity.current) { distance.roundToPx() }
    val axis = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
    val parentActive = LocalStudyPageActive.current
    val wave = if (animateHeader) rememberStudyHeaderWave(page, pageKey(page), direction = direction)
        else LocalStudyHeaderWave.current
    AnimatedContent(
        targetState = page,
        contentKey = pageKey,
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize().clipToBounds(),
        transitionSpec = {
            if (animateHeader) {
                (fadeIn(tween(175, easing = StudyEaseOut), initialAlpha = .85f) togetherWith
                    fadeOut(tween(145))).using(null)
            } else {
                val shift = direction(initialState, targetState) * offset * axis
                val enter = fadeIn(tween(235, easing = StudyEaseOut)) +
                    slideInHorizontally(tween(295, easing = StudyEaseOut)) { shift }
                val exit = fadeOut(tween(170)) +
                    slideOutHorizontally(tween(200, easing = StudyEaseOut)) { -shift / 2 }
                (enter togetherWith exit).using(null)
            }
        },
        label = "study page"
    ) { visiblePage ->
        val active = parentActive && pageKey(visiblePage) == pageKey(page)
        val interaction = if (active) Modifier else Modifier.clearAndSetSemantics { invisibleToUser() }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                    }
                }
            }
        CompositionLocalProvider(LocalStudyPageActive provides active, LocalStudyHeaderWave provides wave) {
            Box(Modifier.fillMaxSize().then(interaction), contentAlignment = Alignment.TopCenter) {
                content(visiblePage)
            }
        }
    }
}

@Composable
internal fun <T> AnimatedStudyFace(
    face: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    AnimatedContent(
        targetState = face,
        modifier = modifier,
        transitionSpec = {
            val enter = fadeIn(tween(205, easing = StudyEaseOut)) +
                slideInVertically(tween(235, easing = StudyEaseOut)) { it / 5 }
            val exit = fadeOut(tween(120)) + slideOutVertically(tween(170)) { -it / 6 }
            (enter togetherWith exit).using(SizeTransform(clip = false) { _, _ -> tween(250, easing = StudyEaseOut) })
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
            (fadeIn(tween(175, delayMillis = 65)) togetherWith fadeOut(tween(130))).using(
                SizeTransform(clip = false) { _, _ -> tween(275, easing = FastOutSlowInEasing) }
            )
        },
        label = "turn card"
    ) { side ->
        val lean = transition.animateFloat(
            transitionSpec = { tween(240, easing = FastOutSlowInEasing) },
            label = "card angle"
        ) {
            when (it) {
                EnterExitState.PreEnter -> -58f
                EnterExitState.Visible -> 0f
                EnterExitState.PostExit -> 58f
            }
        }
        Box(Modifier.graphicsLayer {
            rotationY = lean.value
            cameraDistance = size.width * 1.8f
        }) { content(side) }
    }
}

@Composable
internal fun Modifier.studyPress(pressed: Boolean): Modifier {
    val scale = animateFloatAsState(
        if (pressed) .965f else 1f,
        if (pressed) tween(85, easing = StudyEaseOut) else spring(dampingRatio = .72f, stiffness = 460f),
        label = "press feedback"
    )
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
        enter = fadeIn(tween(205, delayMillis = 25)) +
            expandVertically(tween(285, easing = StudyEaseOut), expandFrom = Alignment.Top),
        exit = fadeOut(tween(125)) + shrinkVertically(tween(220, easing = StudyEaseOut), shrinkTowards = Alignment.Top)
    ) { content() }
}
