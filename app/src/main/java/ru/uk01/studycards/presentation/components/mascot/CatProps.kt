package ru.uk01.studycards.presentation.components.mascot

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawSceneProp(action: CatAction, beat: CatBeat, paw: Offset) {
    val step = beat.action
    val lift = beat.lift
    when (action) {
        CatAction.PLAN -> {
            val center = Offset(73f, 71f)
            panel(center, 28f, 24f)
            drawLine(CatInk, Offset(60f, 65f), Offset(86f, 65f), 1.5f, StrokeCap.Round)
            listOf(66f, 80f).forEach { x -> drawLine(CatInk, Offset(x, 57f), Offset(x, 62f), 2.4f, StrokeCap.Round) }
            repeat(6) { index ->
                val cell = Offset(65f + index % 3 * 8f, 70f + index / 3 * 7f)
                drawCircle(if (index == 4 && step > .37f) CatPeach else CatLilac, 2.45f, cell)
                if (index == 4) checkMark(cell, easePhase(.39f, .95f, step), 2.3f)
            }
        }
        CatAction.CARDS -> {
            val turn = step * PI
            val width = 21f * abs(cos(turn)).toFloat() + 2.5f
            val center = Offset(69f + 4f * lift, 67f - 12f * lift)
            rotate(-13f + 21f * step, center) {
                panel(center, width, 29f, fill = if (step < .5f) CatIvory else CatLilac)
                if (width > 9f) {
                    if (step < .5f) sparkle(center, 4f, CatPeach)
                    else ruled(center + Offset(0f, 1f), width * .5f, 2)
                }
            }
        }
        CatAction.CARD_EDITOR -> {
            val center = Offset(73f, 74f - 15f * lift)
            rotate(-16f + 14f * step, center) {
                panel(center, 26f, 23f)
                val picture = center + Offset(-9f, -8f)
                drawRoundRect(CatLilac, picture, Size(18f, 12f), CornerRadius(1.5f))
                drawCircle(CatGold, 2f, picture + Offset(13f, 3f))
                drawPath(Path().apply {
                    moveTo(picture.x + 1f, picture.y + 10f)
                    lineTo(picture.x + 7f, picture.y + 4f)
                    lineTo(picture.x + 14f, picture.y + 10f)
                    close()
                }, CatInk)
                if (step > .58f) drawCircle(CatPeach, 2.5f, center + Offset(8f, -9f))
            }
        }
        CatAction.LIBRARY -> {
            val y = 66f + 5f * (1f - lift)
            val spine = Offset(70f, y)
            panel(spine + Offset(6f, 1f), 22f, 22f, CatLilac)
            val cover = 7f + 14f * step
            rotate(-15f * (1f - step), spine) {
                panel(Offset(spine.x - cover * .38f, y - 1f), cover, 23f)
            }
            drawLine(CatInk, Offset(70f, y - 10f), Offset(70f, y + 10f), 1.45f)
            ruled(Offset(76f, y - 4f), 8f, 2)
        }
        CatAction.LINKS -> {
            val left = Offset(23f + 15f * step, 73f - 5f * step)
            val right = Offset(81f - 14f * step, 73f - 5f * step)
            rotate(-22f + 12f * step, left) { panel(left, 18f, 21f, CatLilac) }
            rotate(20f - 10f * step, right) { panel(right, 18f, 21f) }
            if (step > .5f) {
                drawLine(CatInk, left + Offset(5f, 0f), right - Offset(5f, 0f), 1.8f, StrokeCap.Round)
                drawCircle(CatPeach, 3.7f, (left + right) / 2f)
            }
        }
        CatAction.DECK_EDITOR -> {
            val box = Offset(73f, 74f)
            panel(box, 29f, 19f, CatLilac)
            val note = Offset(71f, 48f + 19f * step)
            rotate(-14f * (1f - step), note) { panel(note, 15f, 20f) }
            panel(box + Offset(0f, 4f), 29f, 12f, CatPeach)
            val lid = Offset(box.x, box.y - 5f)
            rotate(-31f * (1f - step), lid) { panel(lid, 31f, 7f) }
        }
        CatAction.REVIEW -> {
            val center = Offset(77f - 19f * step, 74f - 14f * step)
            panel(Offset(76f, 76f), 21f, 14f, CatLilac)
            rotate(18f - 36f * step, center) {
                panel(center, 18f, 25f)
                ruled(center + Offset(0f, -4f), 9f, 3)
            }
        }
        CatAction.REVIEW_DONE -> {
            val star = Offset(78f - 9f * step, 23f + 15f * step)
            rotate(90f * step, star) { sparkle(star, 8f, CatGold) }
        }
        CatAction.TEST_LIBRARY -> {
            repeat(3) { index ->
                val fan = index - 1
                val center = Offset(73f + fan * 6f * step, 67f - fan * 6f * step)
                rotate(fan * 29f * step, center) {
                    panel(center, 17f, 23f, if (index == 2) CatIvory else CatLilac)
                    ruled(center + Offset(0f, -4f), 7f, 2)
                }
            }
        }
        CatAction.TEST_SETUP -> {
            val center = Offset(73f, 63f - 10f * lift)
            rotate(180f * step, center) {
                panel(center, 19f, 28f)
                drawPath(Path().apply {
                    moveTo(center.x - 5f, center.y - 7f)
                    lineTo(center.x + 5f, center.y - 7f)
                    lineTo(center.x - 5f, center.y + 7f)
                    lineTo(center.x + 5f, center.y + 7f)
                }, CatPeach, style = Stroke(2f, cap = StrokeCap.Round))
                drawCircle(CatPeach, 1.65f, center + Offset(0f, 5f * wave(step * .5f)))
            }
        }
        CatAction.TEST_QUESTION, CatAction.TEST_CORRECT, CatAction.TEST_INCORRECT -> {
            panel(Offset(75f, 80f), 24f, 13f)
            ruled(Offset(75f, 78f), 10f, 2)
            if (action == CatAction.TEST_QUESTION) {
                drawLine(CatInk.copy(alpha = lift), Offset(68f, 77f), Offset(68f + 13f * step, 77f), 1.55f, StrokeCap.Round)
                if (lift > .01f) pencil(paw + Offset(1f, -1f), 38f, alpha = lift)
            }
        }
        CatAction.TEST_RESULT -> {
            val length = 15f + 17f * step
            val center = Offset(72f, 59f + length / 4f)
            panel(center, 24f, length)
            panel(Offset(72f, center.y - length / 2f), 27f, 5f, CatLilac)
            checkMark(center + Offset(0f, -2f), step, 4.4f)
            if (step > .75f) ruled(center + Offset(0f, 6f), 12f, 1)
        }
        CatAction.QUESTION_EDITOR -> {
            panel(Offset(73f, 67f), 26f, 30f)
            repeat(3) { index ->
                val y = 59f + 8f * index
                panel(Offset(66f, y), 5f, 5f)
                drawLine(CatInk, Offset(72f, y), Offset(80f, y), 1.3f, StrokeCap.Round)
                if (index != 1) checkMark(Offset(66f, y), easePhase(index * .19f, .46f + index * .22f, step), 2.4f)
            }
            pencil(paw + Offset(4f, 0f), 55f)
        }
        CatAction.PROGRESS -> {
            panel(Offset(73f, 69f), 29f, 28f)
            repeat(3) { index ->
                val height = (5f + index * 5f) * easePhase(index * .18f, .64f + index * .16f, step).coerceAtLeast(.15f)
                drawRoundRect(
                    color = if (index == 2) CatPeach else CatLilac,
                    topLeft = Offset(64f + 7f * index, 78f - height),
                    size = Size(4.8f, height), cornerRadius = CornerRadius(1.2f)
                )
            }
        }
        CatAction.EXCHANGE -> {
            envelope(Offset(24f, 77f), CatIvory)
            envelope(Offset(76f, 77f), CatLilac)
            val paper = Offset(27f + 47f * step, 68f - 22f * sin(PI * step).toFloat())
            rotate(-16f + 25f * step, paper) {
                panel(paper, 16f, 19f)
                ruled(paper + Offset(0f, -3f), 8f, 2)
            }
        }
        CatAction.HOME, CatAction.PROFILE -> Unit
    }
}

internal fun DrawScope.drawSceneAccent(action: CatAction, beat: CatBeat, neck: Offset) {
    val step = beat.action
    val lift = beat.lift
    when (action) {
        CatAction.HOME -> if (lift > .25f) {
            sparkle(Offset(77f, 29f - 4f * beat.flick), 4.8f * lift, CatIvory)
            sparkle(Offset(83f, 40f), 2.4f * lift, CatPeach)
        }
        CatAction.PROFILE -> {
            val center = neck + Offset(0f, 16f)
            rotate(19f * beat.flick * lift, center) {
                listOf(-1f, 1f).forEach { direction ->
                    drawPath(Path().apply {
                        moveTo(center.x, center.y)
                        lineTo(center.x + 10f * direction, center.y - 5f)
                        lineTo(center.x + 10f * direction, center.y + 5f)
                        close()
                    }, CatPeach)
                }
                drawCircle(CatIvory, 2.5f, center)
            }
        }
        CatAction.TEST_CORRECT -> {
            val travel = easePhase(.28f, .96f, beat.progress)
            val alpha = easePhase(.29f, .41f, beat.progress) * (1f - easePhase(.66f, .98f, beat.progress))
            if (alpha > 0f) repeat(7) { index ->
                val angle = (198f + index * 24f) / 180f * PI
                val range = 14f + 30f * travel
                val center = Offset(
                    49f + cos(angle).toFloat() * range,
                    48f + sin(angle).toFloat() * range + 21f * travel * travel
                )
                val tint = when (index % 3) {
                    0 -> CatPeach
                    1 -> CatLilac
                    else -> CatGold
                }
                rotate(170f * travel, center) {
                    sparkle(center, 2f + (index % 3) * .85f, tint.copy(alpha = alpha))
                }
            }
        }
        CatAction.TEST_INCORRECT -> {
            val strength = easePhase(.50f, .77f, step)
            if (strength > 0f) {
                val tint = CatInk.copy(alpha = strength)
                val center = Offset(76f, 34f - 7f * strength)
                drawPath(Path().apply {
                    moveTo(center.x - 3f, center.y - 4f)
                    cubicTo(center.x - 2f, center.y - 10f, center.x + 8f, center.y - 7f, center.x + 4f, center.y - 1f)
                    cubicTo(center.x + 3f, center.y + 1f, center.x, center.y + 1f, center.x, center.y + 4f)
                }, tint, style = Stroke(2.4f, cap = StrokeCap.Round))
                drawCircle(tint, 1.35f, center + Offset(0f, 8f))
            }
        }
        else -> Unit
    }
}

internal fun DrawScope.drawVariantProp(
    variant: CatVariant,
    center: Offset,
    angle: Float,
    amount: Float,
    paw: Offset
) {
    val turnsOver = variant.gesture == CatGesture.TURN
    val faceWidth = if (turnsOver) .12f + .88f * abs(cos(PI * amount)).toFloat() else 1f
    rotate(if (turnsOver) 11f * sin(PI * amount).toFloat() else angle, center) {
        when (variant.prop) {
            CatProp.PIN -> {
                panel(center, 24f, 21f)
                ruled(center + Offset(1f, 0f), 11f, 2)
                val pin = center + Offset(-5f, -16f + 10f * amount)
                drawLine(CatInk, pin, pin + Offset(0f, 6f), 1.6f, StrokeCap.Round)
                drawCircle(CatPeach, 3.3f, pin)
            }
            CatProp.CARD -> {
                if (variant.gesture == CatGesture.ALIGN) {
                    val gap = 24f - 14f * amount
                    panel(center - Offset(gap / 2f, 0f), 15f, 23f, CatLilac)
                    panel(center + Offset(gap / 2f, 0f), 15f, 23f)
                } else {
                    panel(center + Offset(-3f, 3f), 20f * faceWidth, 25f, CatLilac)
                    panel(center, 22f * faceWidth, 27f, if (amount > .5f && turnsOver) CatLilac else CatIvory)
                    if (faceWidth > .45f) ruled(center + Offset(0f, -4f), 12f * faceWidth, 3)
                }
            }
            CatProp.PHOTO -> {
                panel(center, 26f, 22f)
                drawRoundRect(CatLilac, center - Offset(9f, 8f), Size(18f, 13f), CornerRadius(1.3f))
                drawCircle(CatGold, 2.3f, center + Offset(4f, -4f))
                drawPath(Path().apply {
                    moveTo(center.x - 8f, center.y + 5f)
                    lineTo(center.x - 2f, center.y - 1f)
                    lineTo(center.x + 3f, center.y + 2f)
                    lineTo(center.x + 8f, center.y + 5f)
                    close()
                }, CatInk)
                if (variant.gesture == CatGesture.PRESS) {
                    drawCircle(CatPeach, 2.5f, center + Offset(-10f, -8f + 4f * amount))
                }
            }
            CatProp.BOOK -> {
                panel(center, 25f, 26f, CatLilac)
                val fold = (1f - faceWidth) * 7f
                drawLine(CatInk, center - Offset(fold, 12f), center + Offset(-fold, 12f), 1.4f)
                ruled(center + Offset(6f, -4f), 6f, 2)
                drawLine(CatPeach, center - Offset(6f, 12f), center - Offset(6f, 5f - 7f * amount),
                    3.15f, StrokeCap.Round)
            }
            CatProp.THREAD -> {
                val left = Offset(27f, 78f)
                val right = Offset(84f, 77f)
                panel(left, 13f, 17f, CatLilac)
                val end = if (amount < .99f) paw else right
                drawPath(Path().apply {
                    moveTo(left.x, left.y)
                    cubicTo(43f, 90f, end.x - 10f, end.y + 13f, end.x, end.y)
                }, CatPeach, style = Stroke(2.1f, cap = StrokeCap.Round))
                panel(right, 13f, 17f)
                drawCircle(CatPeach, 2.8f, end)
            }
            CatProp.BOX -> {
                panel(center, 27f, 19f, CatLilac)
                val lid = center - Offset(0f, 9f)
                rotate(-29f * sin(PI * amount).toFloat(), lid) { panel(lid, 29f, 7f) }
                drawLine(CatInk, center + Offset(-4f, 3f), center + Offset(4f, 3f), 1.4f, StrokeCap.Round)
            }
            CatProp.STAR -> {
                sparkle(center, 9f, CatGold)
                sparkle(center + Offset(-10f, 8f), 2.5f, CatPeach)
            }
            CatProp.BADGE -> {
                drawCircle(CatInk, 11.5f, center)
                drawCircle(CatGold, 10f, center)
                drawCircle(CatIvory, 7.6f, center)
                checkMark(center, easePhase(.24f, .74f, amount), 4.8f)
            }
            CatProp.TIMER -> {
                drawCircle(CatInk, 11f, center)
                drawCircle(CatIvory, 9.6f, center)
                drawLine(CatInk, center - Offset(0f, 11f), center - Offset(0f, 14f), 2.1f, StrokeCap.Round)
                rotate(255f * amount, center) {
                    drawLine(CatPeach, center, center - Offset(0f, 6f), 1.8f, StrokeCap.Round)
                }
            }
            CatProp.PENCIL -> {
                panel(center, 27f, 17f)
                drawArc(CatPeach, startAngle = 15f, sweepAngle = 347f * amount, useCenter = false,
                    topLeft = center - Offset(8f, 4f), size = Size(16f, 8f), style = Stroke(1.6f))
                pencil(paw + Offset(4f, -3f), 38f)
            }
            CatProp.FLAG -> {
                val pole = center + Offset(-6f, 0f)
                drawLine(CatInk, pole - Offset(0f, 11f), pole + Offset(0f, 12f), 2.25f, StrokeCap.Round)
                drawPath(Path().apply {
                    moveTo(pole.x, pole.y - 11f)
                    quadraticTo(pole.x + 9f, pole.y - 14f, pole.x + 17f, pole.y - 10f + 2f * wave(amount))
                    lineTo(pole.x + 12f, pole.y - 5f)
                    lineTo(pole.x + 16f, pole.y - 1f)
                    quadraticTo(pole.x + 9f, pole.y - 4f, pole.x, pole.y)
                    close()
                }, CatPeach)
            }
            CatProp.ERASER -> {
                val page = Offset(73f, 76f)
                panel(page, 27f, 21f)
                val remaining = 13f * (1f - amount)
                if (remaining > .2f) ruled(page + Offset(0f, -5f), remaining, 3)
                if (amount > .7f) checkMark(page, easePhase(.7f, .98f, amount), 4f)
                panel(paw + Offset(2f, -3f), 11f, 6f, CatLilac)
            }
            CatProp.LENS -> {
                val lens = center + Offset(1f, -3f)
                drawLine(CatInk, lens + Offset(-5f, 6f), lens + Offset(-11f, 13f), 3.6f, StrokeCap.Round)
                drawCircle(CatIvory, 8.2f, lens)
                drawCircle(CatInk, 8.5f, lens, style = Stroke(1.8f))
                drawArc(CatLilac, 210f, 92f, useCenter = false, topLeft = lens - Offset(5f, 5f),
                    size = Size(10f, 10f), style = Stroke(1.4f, cap = StrokeCap.Round))
            }
            CatProp.REPORT -> {
                panel(center, 23f, 28f)
                ruled(center + Offset(0f, -1f), 12f, 3)
                if (variant.gesture == CatGesture.PRESS) {
                    drawCircle(CatPeach, 3f, center - Offset(0f, 13f))
                } else {
                    checkMark(center - Offset(0f, 7f), amount, 3.25f)
                }
            }
            CatProp.CHART -> {
                panel(center, 27f, 23f)
                val points = listOf(Offset(-8f, 5f), Offset(-3f, 0f), Offset(2f, 1f), Offset(8f, -6f))
                points.zipWithNext().forEachIndexed { index, (from, to) ->
                    val segment = easePhase(index / 3f, (index + 1) / 3f, amount)
                    if (segment > 0f) drawLine(CatPeach, center + from, center + from + (to - from) * segment,
                        2.15f, StrokeCap.Round)
                }
            }
            CatProp.ENVELOPE -> {
                envelope(center, CatIvory)
                drawCircle(CatPeach, 3.6f * easePhase(.22f, .71f, amount), center + Offset(0f, 2f))
            }
            CatProp.BELL -> {
                drawPath(Path().apply {
                    moveTo(center.x - 9f, center.y + 5f)
                    quadraticTo(center.x - 6f, center.y + 2f, center.x - 6f, center.y - 4f)
                    cubicTo(center.x - 6f, center.y - 12f, center.x + 6f, center.y - 12f, center.x + 6f, center.y - 4f)
                    quadraticTo(center.x + 6f, center.y + 2f, center.x + 9f, center.y + 5f)
                    close()
                }, CatGold)
                drawLine(CatInk, center + Offset(-9f, 5f), center + Offset(9f, 5f), 1.5f, StrokeCap.Round)
                drawCircle(CatInk, 1.8f, center + Offset(0f, 8f))
                val ring = abs(wave(amount * 2f))
                if (ring > .1f) {
                    drawArc(CatPeach, -48f, 95f, useCenter = false, topLeft = center - Offset(13f, 14f),
                        size = Size(26f, 26f), alpha = ring, style = Stroke(1.6f, cap = StrokeCap.Round))
                }
            }
            CatProp.LAMP -> {
                val strength = easePhase(.16f, .75f, amount)
                drawPath(Path().apply {
                    moveTo(center.x - 6f, center.y + 2f)
                    lineTo(center.x - 19f, center.y + 17f)
                    lineTo(center.x + 10f, center.y + 17f)
                    lineTo(center.x + 5f, center.y + 2f)
                    close()
                }, CatGold.copy(alpha = .45f * strength))
                panel(center - Offset(0f, 2f), 13f, 10f, CatPeach)
                drawLine(CatInk, center + Offset(5f, 2f), center + Offset(7f, 10f), 1.7f, StrokeCap.Round)
            }
            CatProp.TABS -> {
                repeat(3) { index ->
                    val sheet = center + Offset(index * 3f - 3f, 3f - index * 4f * amount)
                    panel(sheet, 18f * faceWidth, 22f, if (index == 2) CatIvory else CatLilac)
                    if (faceWidth > .5f) drawLine(CatPeach, sheet + Offset(4f, -8f), sheet + Offset(4f, -3f),
                        2.4f, StrokeCap.Round)
                }
            }
            CatProp.CALENDAR -> {
                panel(center, 26f * faceWidth, 21f)
                if (faceWidth > .5f) {
                    drawLine(CatInk, center + Offset(-10f, -4f), center + Offset(10f, -4f), 1.35f)
                    repeat(3) { index ->
                        drawCircle(if (index == 1 && amount > .5f) CatPeach else CatLilac,
                            2.1f, center + Offset(-6f + 6f * index, 3f))
                    }
                }
            }
            CatProp.CLIP -> {
                panel(center - Offset(4f, 1f), 16f, 20f, CatLilac)
                panel(center + Offset(4f, 2f), 16f, 20f)
                drawRoundRect(CatInk, center + Offset(0f, -15f + 5f * amount),
                    Size(4f, 9f), CornerRadius(2f), style = Stroke(1.2f))
            }
            CatProp.PAW -> Unit
        }
    }
}

private fun DrawScope.panel(center: Offset, width: Float, height: Float, fill: Color = CatIvory) {
    val corner = CornerRadius(2.4f)
    val topLeft = center - Offset(width / 2, height / 2)
    val panelSize = Size(width, height)
    drawRoundRect(fill, topLeft, panelSize, corner)
    drawRoundRect(CatInk, topLeft, panelSize, corner, style = Stroke(1.55f))
}

private fun DrawScope.ruled(origin: Offset, width: Float, count: Int) {
    repeat(count) { index ->
        val y = origin.y + index * 4f
        drawLine(CatInk, Offset(origin.x - width / 2, y), Offset(origin.x + width / 2, y), 1.1f, StrokeCap.Round)
    }
}

private fun DrawScope.checkMark(center: Offset, progress: Float, radius: Float) {
    if (progress <= 0f) return
    val start = center + Offset(-radius, -.05f * radius)
    val corner = center + Offset(-.26f * radius, .65f * radius)
    val end = center + Offset(radius, -.85f * radius)
    drawLine(CatInk, start, start + (corner - start) * (progress * 2f).coerceAtMost(1f), 1.4f, StrokeCap.Round)
    if (progress > .5f) drawLine(CatInk, corner, corner + (end - corner) * (progress * 2f - 1f), 1.4f, StrokeCap.Round)
}

private fun DrawScope.sparkle(center: Offset, radius: Float, tint: Color) {
    drawPath(Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + radius * .16f, center.y - radius * .14f, center.x + radius, center.y)
        quadraticTo(center.x + radius * .16f, center.y + radius * .14f, center.x, center.y + radius)
        quadraticTo(center.x - radius * .16f, center.y + radius * .14f, center.x - radius, center.y)
        quadraticTo(center.x - radius * .16f, center.y - radius * .14f, center.x, center.y - radius)
        close()
    }, tint)
}

private fun DrawScope.pencil(center: Offset, angle: Float, alpha: Float = 1f) {
    rotate(angle, center) {
        drawLine(CatInk.copy(alpha = alpha), center - Offset(0f, 10f), center + Offset(0f, 9f), 4.2f, StrokeCap.Round)
        drawLine(CatGold.copy(alpha = alpha), center - Offset(0f, 8f), center + Offset(0f, 6f), 2.2f, StrokeCap.Round)
    }
}

private fun DrawScope.envelope(center: Offset, tint: Color) {
    panel(center, 22f, 13f, tint)
    drawPath(Path().apply {
        moveTo(center.x - 9f, center.y - 5f)
        lineTo(center.x, center.y + 1.5f)
        lineTo(center.x + 9f, center.y - 5f)
    }, CatInk, style = Stroke(width = 1.2f, cap = StrokeCap.Round))
}
