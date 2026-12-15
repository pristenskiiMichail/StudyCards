package ru.uk01.studycards.presentation.test

import androidx.compose.runtime.mutableIntStateOf
import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import ru.uk01.studycards.data.media.PhotoTarget
import ru.uk01.studycards.data.media.StudyPhotoSlot
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.test.AnswerOutcome
import ru.uk01.studycards.domain.test.GradedAnswer
import ru.uk01.studycards.domain.test.QuestionAnswer
import ru.uk01.studycards.domain.test.QuestionType
import ru.uk01.studycards.domain.test.TestAttempt
import ru.uk01.studycards.domain.test.TestSession
import ru.uk01.studycards.domain.test.TestSettings
import ru.uk01.studycards.presentation.components.EditorField
import ru.uk01.studycards.presentation.components.LearningBody
import ru.uk01.studycards.presentation.components.LearningPages
import ru.uk01.studycards.presentation.components.LocalStudyPageActive
import ru.uk01.studycards.presentation.components.StudyBackHandler
import ru.uk01.studycards.presentation.components.StudyButton
import ru.uk01.studycards.presentation.components.StudyFrame
import ru.uk01.studycards.presentation.components.StudyMotionDuration
import ru.uk01.studycards.presentation.components.StudyOutlinedButton
import ru.uk01.studycards.presentation.components.StudyPageTransition
import ru.uk01.studycards.presentation.components.StudyPhotoPanel
import ru.uk01.studycards.presentation.components.StudyProgress
import ru.uk01.studycards.presentation.components.StudyReveal
import ru.uk01.studycards.presentation.components.ToggleField
import ru.uk01.studycards.presentation.components.mascot.CatAction
import ru.uk01.studycards.presentation.components.mascot.ContentCat
import ru.uk01.studycards.presentation.components.studyPress
import ru.uk01.studycards.presentation.components.timeLabel
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Muted
import ru.uk01.studycards.presentation.theme.Outline
import ru.uk01.studycards.presentation.theme.Peach
import ru.uk01.studycards.presentation.theme.Surface
import ru.uk01.studycards.presentation.theme.adaptiveTint

private enum class TestStage { LIBRARY, SETUP, RUNNING, RESULT }

private data class TestPage(val stage: TestStage, val test: TestSession?)

@Composable
internal fun TestFlow(
    deck: Deck,
    model: ActiveTestViewModel,
    onBack: () -> Unit,
    onOpenProgress: () -> Unit,
    onEditQuestion: (Int?) -> Unit,
    onDeleteQuestion: (Int) -> Unit,
    recordAttempt: suspend (TestAttempt) -> Unit
) {
    val state by model.state.collectAsStateWithLifecycle()
    val test = state.test?.takeIf { it.deckId == deck.id }
    var settingsOpen by rememberSaveable(deck.id) { mutableStateOf(!deck.isLocal) }
    var replace by rememberSaveable { mutableStateOf<TestSettings?>(null) }
    val leaveSettings: () -> Unit = { if (deck.isLocal) settingsOpen = false else onBack() }
    val stage = when {
        test == null && !settingsOpen -> TestStage.LIBRARY
        test == null -> TestStage.SETUP
        test.finishedAt == null -> TestStage.RUNNING
        else -> TestStage.RESULT
    }
    StudyPageTransition(
        TestPage(stage, test), pageKey = { it.stage to it.test?.id }, animateHeader = true,
        direction = { from, to -> if (to.stage.ordinal >= from.stage.ordinal) 1 else -1 }
    ) { page ->
        val current = page.test
        when (page.stage) {
            TestStage.SETUP -> {
                StudyBackHandler(onBack = leaveSettings)
                TestSetup(deck, ready = !state.loading, onBack = leaveSettings) { options ->
                    if (state.test?.finishedAt == null && state.test != null) replace = options
                    else model.start(deck, options)
                }
            }
            TestStage.LIBRARY -> {
                TestLibrary(deck, onBack, onEditQuestion, onDeleteQuestion, onStart = { settingsOpen = true })
            }
            TestStage.RUNNING -> {
                StudyBackHandler(onBack = onBack)
                RunningTest(checkNotNull(current), model, storageError = state.storageError, onBack = onBack)
            }
            TestStage.RESULT -> {
                val test = checkNotNull(current)
                val active = LocalStudyPageActive.current
                val result = remember(test) { test.grade() }
                var saveError by rememberSaveable(test.id) { mutableStateOf(false) }
                var recorded by rememberSaveable(test.id) { mutableStateOf(false) }
                var retry by rememberSaveable(test.id) { mutableIntStateOf(0) }
                LaunchedEffect(active, test.id, retry) {
                    if (active && !recorded) try {
                        saveError = false
                        recordAttempt(TestAttempt(
                            test.id, test.deckTitle, checkNotNull(test.finishedAt), result.correctCount, result.mistakes.size,
                            result.skippedCount, result.percentage, test.mistakesOnly, test.deckId, result
                        ))
                        recorded = true
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        saveError = true
                    }
                }
                val backFromResult: () -> Unit = {
                    if (recorded) {
                        settingsOpen = !deck.isLocal
                        model.clear()
                        if (!deck.isLocal) onBack()
                    } else onBack()
                }
                StudyBackHandler(onBack = backFromResult)
                val mistakes = result.mistakes.map { it.questionIndex }.filter { deck.questionIndex(it) >= 0 }.toSet()
                TestResultScreen(
                    deck = deck.copy(title = test.deckTitle), result = result, onBack = backFromResult,
                    onRetryMistakes = if (recorded && mistakes.isNotEmpty() && !deck.archived) {
                        { model.start(deck, test.settings.copy(count = mistakes.size), mistakes) }
                    } else null,
                    noRetryQuestions = mistakes.isEmpty(),
                    onRestart = if (recorded && deck.preview.questions.isNotEmpty() && !deck.archived) {
                        { model.start(deck, test.settings) }
                    } else null,
                    onOpenProgress = onOpenProgress,
                    onRetrySave = if (saveError) ({ retry += 1 }) else null,
                    celebratePerfectScore = !test.mistakesOnly
                )
            }
        }
    }
    if (test == null) {
        replace?.let { options ->
            AlertDialog(
                onDismissRequest = { replace = null },
                title = { Text("Начать новый тест?") },
                text = { Text("Незавершённая попытка в другом наборе будет удалена.") },
                confirmButton = {
                    TextButton(onClick = { replace = null; model.start(deck, options) }) { Text("Начать") }
                },
                dismissButton = { TextButton(onClick = { replace = null }) { Text("Отмена") } }
            )
        }
    }
}

@Composable
private fun TestSetup(deck: Deck, ready: Boolean, onBack: () -> Unit, onStart: (TestSettings) -> Unit) {
    val available = deck.questionCount
    var count by rememberSaveable(deck.id) { mutableStateOf(available.toString()) }
    var timed by rememberSaveable(deck.id) { mutableStateOf(false) }
    var minutes by rememberSaveable(deck.id) { mutableStateOf("5") }
    var randomQuestions by rememberSaveable(deck.id) { mutableStateOf(false) }
    var randomAnswers by rememberSaveable(deck.id) { mutableStateOf(false) }
    var exam by rememberSaveable(deck.id) { mutableStateOf(false) }
    val number = count.toIntOrNull() ?: 0
    val time = minutes.toIntOrNull()?.takeIf { it > 0 }
    val valid = number in 1..available && (!timed || time != null) && !deck.archived
    StudyFrame("Настройка теста", deck.title, onBack) {
        LearningBody {
            if (available == 0) Text("В наборе пока нет вопросов.", color = Muted)
            if (deck.archived) Text("Восстанови набор из архива, чтобы начать тест.", color = Muted)
            EditorField(
                "Количество вопросов · до $available", count, { count = it.filter(Char::isDigit) },
                available > 0, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                error = if (available > 0 && number !in 1..available) "Доступно от 1 до $available" else null
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ContentCat(CatAction.TEST_SETUP, size = 64.dp)
                Column(Modifier.weight(1f)) { ToggleField("Таймер", timed) { timed = it } }
            }
            StudyReveal(timed) {
                EditorField(
                    "Минуты", minutes, { minutes = it.filter(Char::isDigit) }, true,
                    error = if (time == null) "Укажи целое число минут больше нуля" else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
            ToggleField("Экзамен", exam) { exam = it }
            if (exam) Text("Ответы и объяснения появятся после завершения теста.", color = Muted)
            ToggleField("Перемешать вопросы", randomQuestions) { randomQuestions = it }
            ToggleField("Перемешать варианты ответа", randomAnswers) { randomAnswers = it }
            StudyButton(
                enabled = ready && valid, modifier = Modifier.fillMaxWidth(),
                onClick = { onStart(TestSettings(number, time.takeIf { timed }, randomQuestions, randomAnswers, exam)) }
            ) { Text("Начать тест") }
        }
    }
}

@Composable
private fun RunningTest(test: TestSession, model: ActiveTestViewModel, storageError: Boolean, onBack: () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val stage by lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val active = LocalStudyPageActive.current
    LaunchedEffect(active, stage, test.id) {
        if (active && stage == Lifecycle.State.RESUMED) {
            var previous = SystemClock.elapsedRealtime()
            try {
                while (true) {
                    delay(500)
                    val now = SystemClock.elapsedRealtime()
                    model.tick(now - previous)
                    previous = now
                }
            } finally {
                model.checkpoint()
            }
        }
    }
    DisposableEffect(lifecycle, model) {
        val listener = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) model.checkpoint()
        }
        lifecycle.addObserver(listener)
        onDispose {
            lifecycle.removeObserver(listener)
            model.checkpoint()
        }
    }

    val time = test.remainingMillis?.let { timeLabel((it + 999L) / 1_000L) }
    var confirmFinish by rememberSaveable(test.id) { mutableStateOf(false) }
    val skipped = test.answers.zip(test.questions).count { (value, current) ->
        value.label(current.question).isBlank()
    }
    StudyFrame(
        if (test.settings.exam) "Экзамен" else "Тестирование", test.deckTitle, onBack,
        backDescription = "Приостановить тест",
        status = time,
        progress = (test.position + 1f) / test.questions.size,
        headerPageIndex = test.position
    ) {
        LearningPages(test, index = { it.position }) { current ->
            val item = current.questions[current.position]
            val question = item.question
            val answer = current.answers[current.position]
            val graded = GradedAnswer(item.position, question, answer)
            StudyProgress("Вопрос", current.position, current.questions.size)
            if (storageError) Text("Не удалось сохранить попытку. Следующее изменение повторит запись.", color = MaterialTheme.colorScheme.error)
            Text(question.prompt, color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            if (question.code.isNotBlank()) {
                Text(question.code, color = Ink, fontFamily = FontFamily.Monospace,
                    modifier = Modifier.fillMaxWidth().background(Surface, RoundedCornerShape(12.dp)).padding(12.dp))
            }
            StudyPhotoPanel(StudyPhotoSlot(test.deckId, PhotoTarget.QUESTION, item.position), question.photo, editable = false)
            if (question.type == QuestionType.TEXT) {
                EditorField("Твой ответ", answer.text, { model.answer(QuestionAnswer(text = it)) }, true)
            } else {
                val multiple = question.type == QuestionType.MULTIPLE
                if (multiple) Text("Можно отметить несколько вариантов", color = Muted)
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.optionOrder.forEach { option ->
                        val selected = option in answer.selected
                        val shape = RoundedCornerShape(14.dp)
                        val targetTint = when {
                            current.checked && option in question.correctIndices -> adaptiveTint(Color(0xFFE0EDE3))
                            current.checked && selected -> adaptiveTint(Color(0xFFFFE3DE))
                            selected -> Peach
                            else -> Surface
                        }
                        val tint = animateColorAsState(targetTint, tween(StudyMotionDuration), label = "answer selection")
                        val input = remember(option) { MutableInteractionSource() }
                        val change = {
                            val values = if (!multiple) setOf(option)
                                else if (selected) answer.selected - option else answer.selected + option
                            model.answer(QuestionAnswer(selected = values))
                        }
                        val control = if (multiple) Modifier.toggleable(
                            selected, interactionSource = input, indication = LocalIndication.current,
                            role = Role.Checkbox, onValueChange = { change() }
                        ) else Modifier.selectable(
                            selected, interactionSource = input, indication = LocalIndication.current,
                            role = Role.RadioButton, onClick = change
                        )
                        Row(
                            Modifier.fillMaxWidth().studyPress(input.collectIsPressedAsState().value)
                                .clip(shape).drawBehind { drawRect(tint.value) }.border(1.dp, Outline, shape)
                                .then(control).heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (multiple) Checkbox(checked = selected, onCheckedChange = null)
                            else RadioButton(selected = selected, onClick = null)
                            Text(question.choices[option], color = Ink)
                        }
                    }
                }
            }
            if (!current.settings.exam) QuizFeedback(
                outcome = graded.outcome.takeIf { current.checked },
                answerLabel = question.answerLabel,
                answerReady = graded.outcome != AnswerOutcome.SKIPPED,
                questionPosition = current.position,
                onCheck = model::check
            )
            StudyReveal(!current.settings.exam && current.checked && question.explanation.isNotBlank()) {
                Text(question.explanation, color = Muted)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudyOutlinedButton(
                    onClick = { model.move(-1) }, enabled = current.position > 0, modifier = Modifier.weight(1f)
                ) { Text("Назад") }
                if (current.position < current.questions.lastIndex) {
                    StudyButton(onClick = { model.move(1) }, modifier = Modifier.weight(1f)) {
                        Text(if (graded.outcome == AnswerOutcome.SKIPPED) "Пропустить" else "Далее")
                    }
                }
            }
            TextButton(onClick = { if (skipped == 0) model.finish() else confirmFinish = true }) {
                Text("Завершить тест")
            }
        }
    }
    if (confirmFinish) {
        AlertDialog(
            onDismissRequest = { confirmFinish = false }, title = { Text("Завершить тест?") },
            text = { Text("Вопросов без ответа · $skipped") },
            confirmButton = { TextButton(onClick = { confirmFinish = false; model.finish() }) { Text("Завершить") } },
            dismissButton = { TextButton(onClick = { confirmFinish = false }) { Text("Продолжить") } }
        )
    }
}
