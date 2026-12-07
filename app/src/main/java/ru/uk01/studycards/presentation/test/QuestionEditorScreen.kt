package ru.uk01.studycards.presentation.test

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ru.uk01.studycards.data.media.PhotoTarget
import ru.uk01.studycards.data.media.StudyPhotoSlot
import ru.uk01.studycards.domain.library.AttachmentChange
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.library.SavedDeckItem
import ru.uk01.studycards.domain.test.QuestionDifficulty
import ru.uk01.studycards.domain.test.QuestionType
import ru.uk01.studycards.domain.test.TestQuestion
import ru.uk01.studycards.domain.test.booleanChoices
import ru.uk01.studycards.presentation.components.EditorField
import ru.uk01.studycards.presentation.components.EditorPhotoField
import ru.uk01.studycards.presentation.components.StudyBackHandler
import ru.uk01.studycards.presentation.components.StudyButton
import ru.uk01.studycards.presentation.components.StudyFrame
import ru.uk01.studycards.presentation.components.mascot.CatAction
import ru.uk01.studycards.presentation.components.mascot.ContentCat
import ru.uk01.studycards.presentation.components.rememberEditorPhotoDraft
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Muted

@Composable
internal fun QuestionEditorScreen(
    deck: Deck,
    index: Int?,
    onBack: () -> Unit,
    onSave: suspend (Long, Int?, String, TestQuestion, AttachmentChange) -> SavedDeckItem
) {
    val original = index?.let { deck.preview.questions.getOrNull(it) }
    val initialChoices = original?.choices?.takeIf { original.type in listOf(QuestionType.SINGLE, QuestionType.MULTIPLE) }
        ?: listOf("", "")
    val initialText = original?.choices?.takeIf { original.type == QuestionType.TEXT }?.joinToString("\n").orEmpty()
    val initialCorrect = original?.correctIndices?.takeIf { original.type in listOf(QuestionType.SINGLE, QuestionType.MULTIPLE) }.orEmpty()
    val initialBool = original?.correctIndex?.takeIf { original.type == QuestionType.BOOLEAN } ?: -1
    val initialType = original?.type ?: QuestionType.SINGLE
    val initialDifficulty = original?.difficulty ?: QuestionDifficulty.MEDIUM
    val initialPoints = (original?.points ?: 1).toString()
    val operation = rememberSaveable(deck.id, index) { UUID.randomUUID().toString() }
    val position = index?.let(deck::questionPosition)
    val photo = rememberEditorPhotoDraft(operation, position?.let { StudyPhotoSlot(deck.id, PhotoTarget.QUESTION, it) })
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var prompt by rememberSaveable { mutableStateOf(original?.prompt.orEmpty()) }
    var choices by rememberSaveable { mutableStateOf<List<String>>(ArrayList(initialChoices)) }
    var type by rememberSaveable { mutableStateOf(initialType) }
    var correct by rememberSaveable { mutableStateOf<List<Int>>(ArrayList(initialCorrect)) }
    var boolAnswer by rememberSaveable { mutableIntStateOf(initialBool) }
    var accepted by rememberSaveable { mutableStateOf(initialText) }
    var code by rememberSaveable { mutableStateOf(original?.code.orEmpty()) }
    var points by rememberSaveable { mutableStateOf(initialPoints) }
    var difficulty by rememberSaveable { mutableStateOf(initialDifficulty) }
    var explanation by rememberSaveable { mutableStateOf(original?.explanation.orEmpty()) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var pending by rememberSaveable { mutableStateOf(false) }
    var saveError by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmExit by rememberSaveable { mutableStateOf(false) }
    var showTypes by rememberSaveable { mutableStateOf(false) }

    val choiceKeys = choices.map { it.trim().lowercase() }
    val duplicateChoices = choiceKeys.filter(String::isNotEmpty).groupingBy { it }.eachCount()
    val pointValue = points.toIntOrNull() ?: 0
    val textAnswers = accepted.lineSequence().map(String::trim).filter(String::isNotEmpty)
        .distinctBy(String::lowercase).toList()
    val options = when (type) {
        QuestionType.BOOLEAN -> booleanChoices
        QuestionType.TEXT -> textAnswers
        else -> choices
    }
    val correctAnswers = when (type) {
        QuestionType.BOOLEAN -> setOf(boolAnswer).filter { it in booleanChoices.indices }.toSet()
        QuestionType.TEXT -> emptySet()
        else -> correct.toSet()
    }
    val validChoices = choiceKeys.all(String::isNotEmpty) && duplicateChoices.values.none { it > 1 }
    val validAnswers = when (type) {
        QuestionType.SINGLE -> validChoices && correctAnswers.size == 1
        QuestionType.MULTIPLE -> validChoices && correctAnswers.size >= 2
        QuestionType.BOOLEAN -> correctAnswers.size == 1
        QuestionType.TEXT -> textAnswers.isNotEmpty()
    }
    val valid = prompt.isNotBlank() && validAnswers && pointValue in 1..100

    LaunchedEffect(pending) {
        if (!pending) return@LaunchedEffect
        try {
            val question = TestQuestion(
                prompt, options.toList(), correctAnswers.firstOrNull() ?: -1, explanation,
                points = pointValue, difficulty = difficulty, type = type, correctIndices = correctAnswers, code = code
            )
            onSave(deck.id, position, operation, question, photo.change)
            onBack()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            saveError = "Не удалось сохранить вопрос. Попробуй ещё раз."
            pending = false
        }
    }

    val dirty = prompt != original?.prompt.orEmpty() || choices != initialChoices ||
        correct.toSet() != initialCorrect || type != initialType || boolAnswer != initialBool ||
        accepted != initialText || code != original?.code.orEmpty() || points != initialPoints ||
        difficulty != initialDifficulty || explanation != original?.explanation.orEmpty() || photo.changed
    val exit: () -> Unit = {
        scope.launch {
            photo.discard()
            onBack()
        }
    }
    val requestBack: () -> Unit = {
        if (!pending && !photo.busy) {
            if (dirty) confirmExit = true else exit()
        }
    }
    StudyBackHandler(onBack = requestBack)

    StudyFrame(
        title = if (index == null) "Новый вопрос" else "Изменить вопрос",
        subtitle = deck.title,
        onBack = requestBack,
        backDescription = "Назад к тестам"
    ) {
        Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 540.dp).fillMaxSize()) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth()
                        .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 13.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EditorField(
                        "Вопрос *", prompt, { prompt = it }, !pending, multiline = true,
                        error = if (submitted && prompt.isBlank()) "Введи вопрос" else null
                    )
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            TextButton(onClick = { showTypes = true }, enabled = !pending) { Text("Тип · ${type.label} ▾") }
                            DropdownMenu(expanded = showTypes, onDismissRequest = { showTypes = false }) {
                                QuestionType.entries.forEach { next ->
                                    DropdownMenuItem(text = { Text(next.label) }, onClick = {
                                        if (next == QuestionType.SINGLE && correct.size > 1) correct = arrayListOf(correct.first())
                                        type = next
                                        showTypes = false
                                    })
                                }
                            }
                        }
                        ContentCat(CatAction.QUESTION_EDITOR, size = 62.dp)
                    }
                    if (type == QuestionType.TEXT) {
                        EditorField(
                            "Допустимые ответы, по одному на строку *", accepted, { accepted = it },
                            !pending, multiline = true,
                            error = if (submitted && !validAnswers) "Введи хотя бы один допустимый ответ" else null
                        )
                    } else if (type == QuestionType.BOOLEAN) {
                        Text("Правильный ответ", color = if (submitted && !validAnswers) MaterialTheme.colorScheme.error else Ink)
                        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            booleanChoices.forEachIndexed { boolIndex, label ->
                                FilterChip(
                                    selected = boolAnswer == boolIndex, onClick = { boolAnswer = boolIndex },
                                    label = { Text(label) }, enabled = !pending
                                )
                            }
                        }
                    } else Column(
                        modifier = Modifier.fillMaxWidth().selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Варианты ответа", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                        val multiple = type == QuestionType.MULTIPLE
                        val answerError = submitted && correct.size < if (multiple) 2 else 1
                        Text(
                            if (multiple) "Отметь не меньше двух правильных вариантов" else "Отметь один правильный вариант",
                            color = if (answerError) MaterialTheme.colorScheme.error else Muted,
                            fontSize = 13.sp
                        )
                        choices.forEachIndexed { choiceIndex, choice ->
                            val number = choiceIndex + 1
                            val choiceError = when {
                                !submitted -> null
                                choice.isBlank() -> "Введи вариант ответа"
                                (duplicateChoices[choiceKeys[choiceIndex]] ?: 0) > 1 -> "Уже есть такой вариант"
                                else -> null
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                val answerLabel = Modifier.semantics { contentDescription = "Правильный вариант $number" }
                                if (multiple) {
                                    Checkbox(
                                        checked = choiceIndex in correct,
                                        onCheckedChange = { checked ->
                                            correct = ArrayList(correct).apply {
                                                if (checked) add(choiceIndex) else remove(choiceIndex)
                                            }
                                        },
                                        enabled = !pending, modifier = answerLabel
                                    )
                                } else {
                                    RadioButton(
                                        selected = choiceIndex in correct, onClick = { correct = arrayListOf(choiceIndex) },
                                        enabled = !pending, modifier = answerLabel
                                    )
                                }
                                EditorField(
                                    "Вариант $number", choice,
                                    { value -> choices = ArrayList(choices).apply { set(choiceIndex, value) } },
                                    !pending, error = choiceError, modifier = Modifier.weight(1f)
                                )
                                if (choices.size > 2) {
                                    TextButton(
                                        onClick = {
                                            focus.clearFocus()
                                            choices = ArrayList(choices).apply { removeAt(choiceIndex) }
                                            correct = ArrayList(correct.filter { it != choiceIndex }
                                                .map { if (it > choiceIndex) it - 1 else it })
                                        },
                                        enabled = !pending,
                                        modifier = Modifier.semantics { contentDescription = "Удалить вариант $number" }
                                    ) { Text("×", fontSize = 21.sp) }
                                }
                            }
                        }
                        TextButton(
                            onClick = { choices = ArrayList(choices).apply { add("") } },
                            enabled = !pending
                        ) { Text("+ Вариант") }
                    }
                    EditorPhotoField(photo, !pending, description = "Фото вопроса")
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Сложность", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuestionDifficulty.entries.forEach { level ->
                                FilterChip(
                                    selected = level == difficulty, onClick = { difficulty = level },
                                    label = { Text(level.label) }, enabled = !pending
                                )
                            }
                        }
                    }
                    EditorField(
                        "Баллы *", points, { if (it.length <= 3 && it.all { char -> char in '0'..'9' }) points = it },
                        !pending, error = if (submitted && pointValue !in 1..100) "От 1 до 100 баллов" else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    EditorField("Пояснение к ответу", explanation, { explanation = it }, !pending, multiline = true)
                    EditorField("Код", code, { code = it }, !pending, multiline = true)
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 9.dp)) {
                    saveError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp,
                            modifier = Modifier.padding(bottom = 4.dp))
                    }
                    StudyButton(
                        onClick = {
                            submitted = true
                            focus.clearFocus()
                            if (valid) {
                                saveError = null
                                pending = true
                            }
                        },
                        enabled = !pending && !photo.busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text(if (pending) "Сохраняем…" else "Сохранить вопрос") }
                }
            }
        }
    }
    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Выйти из редактора?") },
            text = {
                Text("Введённые изменения будут потеряны.")
            },
            confirmButton = { TextButton(onClick = exit) { Text("Выйти") } },
            dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Продолжить") } }
        )
    }
}
