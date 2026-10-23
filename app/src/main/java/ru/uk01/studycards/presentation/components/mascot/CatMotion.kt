package ru.uk01.studycards.presentation.components.mascot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

internal val CatInk = Color(0xFF1A162B)
internal val CatIvory = Color(0xFFFFF4E0)
internal val CatPeach = Color(0xFFF58C69)
internal val CatLilac = Color(0xFFCBBCEB)
internal val CatGold = Color(0xFFFBE0A0)

internal fun easePhase(start: Float, end: Float, progress: Float): Float {
    val time = ((progress - start) / (end - start)).coerceIn(0f, 1f)
    return time * time * (3f - 2f * time)
}

internal fun sceneOpacity(progress: Float): Float =
    easePhase(0f, .15f, progress) * (1f - easePhase(.83f, 1f, progress))

internal fun wave(turns: Float): Float = sin(turns * 2f * PI).toFloat()

internal data class CatBeat(val progress: Float) {
    val lift = easePhase(.05f, .29f, progress) * (1f - easePhase(.76f, .99f, progress))
    val action = easePhase(.23f, .57f, progress) * (1f - easePhase(.76f, 1f, progress))
    val flick = wave(((progress - .22f) / .57f).coerceIn(0f, 1f) * 2f)
}

private data class CatPose(
    val hip: Float,
    val stand: Float,
    val lean: Float,
    val tilt: Float,
    val leftPaw: Offset,
    val rightPaw: Offset
) {
    fun reach(target: CatPose, amount: Float) = CatPose(
        hip + (target.hip - hip) * amount,
        stand + (target.stand - stand) * amount,
        lean + (target.lean - lean) * amount,
        tilt + (target.tilt - tilt) * amount,
        leftPaw + (target.leftPaw - leftPaw) * amount,
        rightPaw + (target.rightPaw - rightPaw) * amount
    )
}

private val seatedForQuiz = CatPose(43f, .23f, 0f, 0f, Offset(34f, 81f), Offset(55f, 81f))

private fun CatAction.pose(beat: CatBeat): CatPose {
    val (progress) = beat
    val lift = beat.lift
    val gesture = beat.action
    val flick = beat.flick
    return when (this) {
        CatAction.HOME -> CatPose(
            45f, .13f + .87f * lift, -3f * lift, 4f * flick * lift,
            Offset(31f, 80f - 7f * lift), Offset(57f + 14f * lift + 6f * flick * lift, 81f - 44f * lift)
        )
        CatAction.PLAN -> CatPose(37f, .46f - .17f * lift, 9f * lift, 13f * lift,
            Offset(30f, 83f), Offset(55f + 19f * lift, 67f + 5f * flick * lift))
        CatAction.CARDS -> CatPose(33f, .55f + .23f * lift, 6f * lift, -6f * flick * lift,
            Offset(29f, 78f), Offset(59f + 7f * gesture, 62f - 14f * lift))
        CatAction.CARD_EDITOR -> CatPose(35f, .34f + .48f * lift, 4f, -8f * lift,
            Offset(29f, 78f), Offset(61f + 5f * gesture, 77f - 22f * lift))
        CatAction.LIBRARY -> CatPose(34f, .38f + .46f * lift, 7f * lift, 8f * lift,
            Offset(42f, 74f), Offset(57f + 15f * gesture, 52f + 13f * gesture))
        CatAction.LINKS -> CatPose(43f, .58f + .15f * lift, 0f, -5f * lift,
            Offset(26f + 13f * gesture, 68f - 4f * gesture), Offset(80f - 13f * gesture, 68f - 4f * gesture))
        CatAction.DECK_EDITOR -> CatPose(34f, .76f - .36f * gesture, 8f * lift, 13f * gesture,
            Offset(28f, 80f), Offset(63f + 7f * gesture, 52f + 16f * gesture))
        CatAction.PROFILE -> CatPose(47f, .39f + .5f * lift, -2f * lift, -12f * lift,
            Offset(34f + 8f * lift, 75f - 15f * lift), Offset(67f - 13f * lift, 74f - 15f * lift))
        CatAction.REVIEW -> CatPose(43f, .42f + .18f * lift, -6f * lift, 5f * lift,
            Offset(27f, 78f), Offset(68f - 11f * gesture, 77f - 18f * gesture))
        CatAction.REVIEW_DONE -> CatPose(45f, .25f + .75f * lift, -4f, -14f * lift,
            Offset(30f, 79f), Offset(59f + 12f * lift, 72f - 38f * lift))
        CatAction.TEST_LIBRARY -> CatPose(34f, .45f + .19f * lift, 5f, 10f * lift,
            Offset(35f, 79f), Offset(55f + 21f * gesture, 65f - 7f * gesture))
        CatAction.TEST_SETUP -> CatPose(34f, .6f + .2f * lift, 8f * lift, -10f * lift,
            Offset(28f, 80f), Offset(57f + 14f * lift, 67f - 22f * lift))
        CatAction.TEST_QUESTION -> seatedForQuiz.reach(
            CatPose(40f, .35f, 9f, 12f, Offset(32f, 82f), Offset(63f + 9f * gesture, 71f + 3f * flick)),
            lift
        )
        CatAction.TEST_CORRECT -> seatedForQuiz.reach(
            CatPose(45f, .72f, 0f, 6f * flick, Offset(23f, 39f), Offset(73f, 36f)),
            lift
        )
        CatAction.TEST_INCORRECT -> seatedForQuiz.reach(
            CatPose(42f, .31f, -4f, -19f + 9f * flick, Offset(28f, 81f), Offset(57f + 4f * flick, 37f + 3f * flick)),
            lift
        )
        CatAction.TEST_RESULT -> CatPose(38f, .35f + .56f * lift, 2f, -9f * lift,
            Offset(35f, 79f), Offset(60f + 9f * gesture, 56f + 19f * gesture))
        CatAction.QUESTION_EDITOR -> CatPose(35f, .49f + .13f * lift, 6f, 4f * flick * lift,
            Offset(28f, 81f), Offset(56f + 12f * lift, 59f + 14f * gesture))
        CatAction.PROGRESS -> CatPose(33f, .27f + .71f * gesture, 5f * lift, -9f * gesture,
            Offset(29f, 81f), Offset(58f + 22f * gesture, 75f - 28f * gesture))
        CatAction.EXCHANGE -> CatPose(45f, .49f + .25f * lift, -10f + 19f * gesture, 4f * flick * lift,
            Offset(28f + 31f * gesture, 70f - 15f * lift), Offset(43f + 32f * gesture, 69f - 16f * lift))
    }.let { pose ->
        if (progress > .78f) {
            pose.copy(tilt = pose.tilt * (1f - easePhase(.78f, 1f, progress)))
        } else pose
    }
}

internal fun DrawScope.drawCatScene(action: CatAction, face: ImageBitmap, progress: Float, dark: Boolean) {
    val beat = CatBeat(progress)
    val pose = action.pose(beat)
    val side = size.minDimension
    val neck = Offset(pose.hip + pose.lean, 59f - 19f * pose.stand)
    val jump = if (action == CatAction.TEST_CORRECT) {
        10f * easePhase(.24f, .44f, progress) * (1f - easePhase(.44f, .73f, progress))
    } else 0f
    withTransform({
        translate((size.width - side) / 2f, (size.height - side) / 2f)
        scale(side / 100f, side / 100f, pivot = Offset.Zero)
    }) {
        if (action != CatAction.HOME) {
            drawOval(
                Brush.radialGradient(
                    listOf(CatGold.copy(alpha = if (dark) .92f else .58f), CatGold.copy(alpha = 0f)),
                    center = Offset(50f, 60f), radius = 53f
                ),
                topLeft = Offset(1f, 13f), size = Size(98f, 81f)
            )
        }
        drawOval(CatInk.copy(alpha = .12f - jump * .004f), Offset(pose.hip - 23f, 86f), Size(47f, 6f))
        drawSceneProp(action, beat, pose.rightPaw)
        translate(top = -jump) {
            drawTorso(pose, neck, beat)
            drawForeleg(neck + Offset(-10f, 10f), pose.leftPaw, -1)
            if (!action.isQuiz) drawForeleg(neck + Offset(9f, 11f), pose.rightPaw, 1)
            rotate(pose.tilt, neck) {
                drawImage(
                    image = face,
                    dstOffset = IntOffset((neck.x - 29f).roundToInt(), (neck.y - 43f).roundToInt()),
                    dstSize = IntSize(58, 54),
                    filterQuality = FilterQuality.Medium
                )
            }
            if (action.isQuiz) drawForeleg(neck + Offset(9f, 11f), pose.rightPaw, 1)
        }
        drawSceneAccent(action, beat, neck)
    }
}

private fun DrawScope.drawTorso(pose: CatPose, neck: Offset, beat: CatBeat) {
    val hip = pose.hip
    val tailY = 58f - beat.lift * 11f + beat.flick * beat.lift * 7f
    drawPath(Path().apply {
        moveTo(hip - 13f, 78f)
        cubicTo(hip - 25f, 84f, hip - 31f, 73f, hip - 25f, tailY + 8f)
        cubicTo(hip - 23f, tailY + 3f, hip - 22f, tailY + 1f, hip - 27f, tailY)
    }, CatInk, style = Stroke(width = 6.5f, cap = StrokeCap.Round))

    drawOval(CatInk, Offset(hip - 20f, 78f), Size(21f, 10f))
    drawOval(CatInk, Offset(hip + 2f, 78f), Size(19f, 10f))
    drawPath(Path().apply {
        moveTo(neck.x - 10f, neck.y - 2f)
        cubicTo(neck.x - 14f, neck.y + 12f, hip - 20f, 69f, hip - 17f, 79f)
        cubicTo(hip - 16f, 86f, hip + 13f, 87f, hip + 17f, 80f)
        cubicTo(hip + 21f, 69f, neck.x + 11f, neck.y + 13f, neck.x + 11f, neck.y - 2f)
        close()
    }, CatInk)
    drawPath(Path().apply {
        moveTo(hip + 6f, 68f)
        cubicTo(hip + 1f, 75f, hip + 2f, 80f, hip + 5f, 82f)
    }, CatIvory.copy(alpha = .85f), style = Stroke(width = 1.25f, cap = StrokeCap.Round))
}

private fun DrawScope.drawForeleg(shoulder: Offset, paw: Offset, side: Int) {
    val elbow = Offset((shoulder.x + paw.x) / 2f + side * 3f, (shoulder.y + paw.y) / 2f + 9f)
    drawPath(Path().apply {
        moveTo(shoulder.x, shoulder.y)
        cubicTo(elbow.x, elbow.y, elbow.x, elbow.y, paw.x, paw.y)
    }, CatInk, style = Stroke(width = 7f, cap = StrokeCap.Round))
    drawCircle(CatInk, 4.1f, paw)
    drawLine(CatIvory, paw + Offset(-.3f, -2.1f), paw + Offset(1.6f, -.5f), 1.1f, StrokeCap.Round)
}
