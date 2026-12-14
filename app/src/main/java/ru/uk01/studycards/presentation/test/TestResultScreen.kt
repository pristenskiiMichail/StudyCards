package ru.uk01.studycards.presentation.test

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.uk01.studycards.R
import ru.uk01.studycards.data.media.PhotoTarget
import ru.uk01.studycards.data.media.StudyPhotoSlot
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.test.AnswerOutcome
import ru.uk01.studycards.domain.test.GradedAnswer
import ru.uk01.studycards.domain.test.TestResult
import ru.uk01.studycards.presentation.components.StudyButton
import ru.uk01.studycards.presentation.components.StudyFrame
import ru.uk01.studycards.presentation.components.StudyList
import ru.uk01.studycards.presentation.components.StudyOutlinedButton
import ru.uk01.studycards.presentation.components.StudyPhotoPanel
import ru.uk01.studycards.presentation.components.StudyReveal
import ru.uk01.studycards.presentation.components.mascot.CatAction
import ru.uk01.studycards.presentation.components.mascot.CatStory
import ru.uk01.studycards.presentation.components.mascot.ContentCat
import ru.uk01.studycards.presentation.components.mascot.StoryCat
import ru.uk01.studycards.presentation.components.timeLabel
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Muted
import ru.uk01.studycards.presentation.theme.Outline
import ru.uk01.studycards.presentation.theme.Paper
import ru.uk01.studycards.presentation.theme.Surface
import ru.uk01.studycards.presentation.theme.adaptiveTint

private val ResultTint = Color(0xFFFFE1D0)
private val SuccessTint = Color(0xFFE1EEE4)
private val ErrorTint = Color(0xFFFFE4DE)

@Composable
internal fun TestResultScreen(
    deck: Deck,
    result: TestResult,
    onBack: () -> Unit,
    onRetryMistakes: (() -> Unit)?,
    noRetryQuestions: Boolean,
    onRestart: (() -> Unit)?,
    onOpenProgress: () -> Unit,
    onRetrySave: (() -> Unit)?,
    showPhotos: Boolean = true,
    celebratePerfectScore: Boolean = false
) {
    var mistakesOnly by rememberSaveable { mutableStateOf(result.mistakes.isNotEmpty()) }
    var openQuestion by rememberSaveable { mutableStateOf(result.mistakes.firstOrNull()?.questionIndex) }
    val entries = if (mistakesOnly) result.mistakes else result.answers

    StudyFrame(
        title = "Результат теста",
        subtitle = deck.title,
        onBack = onBack,
        backDescription = if (deck.isLocal) "Назад к тестам" else "Назад к наборам"
    ) {
        StudyList {
            item("controls") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val perfect = celebratePerfectScore && result.answers.isNotEmpty() &&
                        result.correctCount == result.answers.size
                    ScoreSummary(result, perfect)
                    if (onRetrySave != null) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Не удалось сохранить попытку",
                                color = Muted, fontSize = 13.sp, modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onRetrySave) { Text("Повторить") }
                        }
                    }
                    if (onRetryMistakes != null) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StudyButton(onClick = onRetryMistakes, modifier = Modifier.weight(1.2f)) {
                                Text("Повторить ошибки", fontSize = 13.sp)
                            }
                            if (onRestart != null) {
                                StudyOutlinedButton(onClick = onRestart, modifier = Modifier.weight(1f)) {
                                    Text("Весь тест", fontSize = 13.sp)
                                }
                            }
                        }
                    } else if (onRestart != null) {
                        StudyButton(onClick = onRestart, modifier = Modifier.fillMaxWidth()) {
                            Text("Пройти заново")
                        }
                    }
                    if (noRetryQuestions) {
                        Text("Нет вопросов для теста по ошибкам.", color = Muted, fontSize = 13.sp)
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "Разбор ответов", color = Ink, fontSize = 22.sp,
                            fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onOpenProgress) { Text("Прогресс") }
                    }
                    ReviewFilter(mistakesOnly) { mistakesOnly = it }
                    if (entries.isEmpty()) {
                        Text("В этой попытке нет неверных ответов", color = Muted, fontSize = 14.sp, lineHeight = 20.sp)
                    }
                }
            }
            items(entries, key = GradedAnswer::questionIndex) { answer ->
                AnswerReview(
                    answer = answer,
                    deckId = deck.id,
                    showPhoto = showPhotos,
                    expanded = openQuestion == answer.questionIndex,
                    onToggle = {
                        openQuestion = if (openQuestion == answer.questionIndex) null else answer.questionIndex
                    }
                )
            }
        }
    }
}

@Composable
private fun ScoreSummary(result: TestResult, celebrate: Boolean) {
    val target = result.earnedPoints.toFloat() / result.maximumPoints.coerceAtLeast(1)
    val score = remember { Animatable(0f) }
    LaunchedEffect(target) {
        score.animateTo(target, tween(620, easing = FastOutSlowInEasing))
    }
    Column(
        modifier = Modifier.fillMaxWidth().background(adaptiveTint(ResultTint), RoundedCornerShape(23.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (celebrate) {
                    StoryCat(CatStory.PERFECT_TEST, Modifier.weight(1f, fill = false).width(112.dp), playOnEntry = true)
                } else {
                    ContentCat(CatAction.TEST_RESULT, size = 72.dp)
                }
                Text(
                    "${result.percentage}%", color = Ink, fontSize = 40.sp, lineHeight = 42.sp,
                    letterSpacing = (-1).sp, fontWeight = FontWeight.Bold
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Баллы", color = Muted, fontSize = 12.sp, lineHeight = 16.sp)
                Text(
                    "${result.earnedPoints.setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')} из ${result.maximumPoints}", color = Ink,
                    fontSize = 19.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold
                )
            }
        }
        LinearProgressIndicator(
            progress = { score.value },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
            color = Ink,
            trackColor = Surface
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AnswerCount("Верно", result.correctCount, SuccessTint, Modifier.weight(1f))
            AnswerCount("Ошибки", result.mistakes.size, ErrorTint, Modifier.weight(1f))
            AnswerCount("Пропущено", result.skippedCount, Surface, Modifier.weight(1f))
        }
        Text("Время · ${timeLabel(result.durationMillis / 1_000L)}", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun AnswerCount(label: String, value: Int, tint: Color, modifier: Modifier) {
    Column(
        modifier = modifier.background(adaptiveTint(tint), RoundedCornerShape(12.dp)).padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value.toString(), color = Ink, fontSize = 17.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Ink, fontSize = 11.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun ReviewFilter(mistakesOnly: Boolean, onSelect: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        listOf(false, true).forEach { showMistakes ->
            val active = mistakesOnly == showMistakes
            Text(
                if (showMistakes) "Только ошибки" else "Все ответы",
                color = if (active) Surface else Ink,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clip(CircleShape).background(if (active) Ink else Surface)
                    .border(1.dp, if (active) Ink else Outline, CircleShape)
                    .selectable(active, role = Role.Tab, onClick = { onSelect(showMistakes) })
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            )
        }
    }
}

@Composable
private fun AnswerReview(answer: GradedAnswer, deckId: Long, showPhoto: Boolean, expanded: Boolean, onToggle: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val (symbol, label, tint) = when (answer.outcome) {
        AnswerOutcome.CORRECT -> Triple("✓", "Верно", SuccessTint)
        AnswerOutcome.INCORRECT -> Triple("×", "Неверно", ErrorTint)
        AnswerOutcome.SKIPPED -> Triple("–", "Пропущен", Paper)
    }
    Column(Modifier.fillMaxWidth().clip(shape).background(Surface).border(1.dp, Outline, shape)) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onToggle)
                .padding(11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(Modifier.size(33.dp).background(adaptiveTint(tint), CircleShape), contentAlignment = Alignment.Center) {
                Text(symbol, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.weight(1f)) {
                Text(label, color = Muted, fontSize = 11.sp, lineHeight = 15.sp)
                Text(
                    answer.question.prompt, color = Ink, fontSize = 15.sp,
                    lineHeight = 20.sp, fontWeight = FontWeight.SemiBold
                )
            }
            Icon(
                painterResource(R.drawable.ic_arrow_forward),
                contentDescription = if (expanded) "Свернуть ответ" else "Развернуть ответ",
                tint = Ink, modifier = Modifier.size(17.dp).rotate(if (expanded) -90f else 90f)
            )
        }
        StudyReveal(expanded) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 13.dp, end = 13.dp, bottom = 13.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val chosen = answer.answer.label(answer.question).ifBlank { "Вопрос пропущен" }
                AnswerValue("Твой ответ", chosen)
                AnswerValue("Правильный ответ", answer.question.answerLabel)
                if (answer.question.explanation.isNotBlank()) {
                    Text(answer.question.explanation, color = Muted, fontSize = 13.sp, lineHeight = 18.sp)
                }
                if (showPhoto || answer.question.photo != null) StudyPhotoPanel(
                    StudyPhotoSlot(deckId, PhotoTarget.QUESTION, answer.questionIndex),
                    answer.question.photo,
                    editable = false
                )
            }
        }
    }
}

@Composable
private fun AnswerValue(label: String, detail: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, color = Muted, fontSize = 11.sp, lineHeight = 15.sp)
        Text(detail, color = Ink, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium)
    }
}
