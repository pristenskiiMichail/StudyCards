package ru.uk01.studycards.presentation.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ru.uk01.studycards.data.media.PhotoTarget
import ru.uk01.studycards.data.media.StudyPhotoSlot
import ru.uk01.studycards.domain.library.AttachmentChange
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.library.Flashcard
import ru.uk01.studycards.domain.library.SavedDeckItem
import ru.uk01.studycards.presentation.components.EditorField
import ru.uk01.studycards.presentation.components.EditorPhotoField
import ru.uk01.studycards.presentation.components.StudyBackHandler
import ru.uk01.studycards.presentation.components.StudyButton
import ru.uk01.studycards.presentation.components.StudyFrame
import ru.uk01.studycards.presentation.components.mascot.CatAction
import ru.uk01.studycards.presentation.components.rememberEditorPhotoDraft
import ru.uk01.studycards.presentation.theme.Muted

@Composable
internal fun CardEditorScreen(
    deck: Deck,
    index: Int?,
    onBack: () -> Unit,
    onSave: suspend (Long, Int?, String, Flashcard, AttachmentChange) -> SavedDeckItem,
    onSaved: (Int) -> Unit
) {
    val original = index?.let { deck.preview.cards.getOrNull(it) }
    val position = index?.let(deck::cardPosition)
    val originalSlot = position?.let { StudyPhotoSlot(deck.id, PhotoTarget.CARD, it) }
    val operation = rememberSaveable(deck.id, index) { UUID.randomUUID().toString() }
    val photo = rememberEditorPhotoDraft(operation, originalSlot)
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current

    var term by rememberSaveable { mutableStateOf(original?.term.orEmpty()) }
    var definition by rememberSaveable { mutableStateOf(original?.definition.orEmpty()) }
    var explanation by rememberSaveable { mutableStateOf(original?.explanation.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(original?.category.orEmpty()) }
    var note by rememberSaveable { mutableStateOf(original?.note.orEmpty()) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var pending by rememberSaveable { mutableStateOf(false) }
    var saveError by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmExit by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(pending) {
        if (!pending) return@LaunchedEffect
        try {
            val card = Flashcard(term = term, definition = definition, explanation = explanation, category = category, note = note)
            val saved = onSave(deck.id, position, operation, card, photo.change)
            onSaved(saved.index)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            saveError = "Не удалось сохранить карточку. Попробуй ещё раз."
            pending = false
        }
    }

    val dirty = term != original?.term.orEmpty() || definition != original?.definition.orEmpty() ||
        explanation != original?.explanation.orEmpty() || category != original?.category.orEmpty() ||
        note != original?.note.orEmpty() || photo.changed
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
        title = if (index == null) "Новая карточка" else "Изменить карточку",
        subtitle = deck.title,
        onBack = requestBack,
        backDescription = "Назад к карточкам"
    ) {
        Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 540.dp).fillMaxSize()) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth()
                        .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 13.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorField(
                        "Термин *", term, { term = it }, !pending,
                        error = if (submitted && term.isBlank()) "Введи термин" else null
                    )
                    EditorField(
                        "Определение *", definition, { definition = it }, !pending, multiline = true,
                        error = if (submitted && definition.isBlank()) "Введи определение" else null
                    )
                    EditorPhotoField(photo, !pending, description = "Фото карточки", mascot = CatAction.CARD_EDITOR)
                    EditorField("Пояснение", explanation, { explanation = it }, !pending, multiline = true)
                    EditorField("Категория", category, { category = it }, !pending)
                    EditorField("Заметка", note, { note = it }, !pending, multiline = true)
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 9.dp)) {
                    saveError?.let { message ->
                        Text(message, color = Muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 4.dp))
                    }
                    StudyButton(
                        onClick = {
                            submitted = true
                            focus.clearFocus()
                            if (term.isNotBlank() && definition.isNotBlank()) {
                                saveError = null
                                pending = true
                            }
                        },
                        enabled = !pending && !photo.busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(if (pending) "Сохраняем…" else "Сохранить карточку")
                    }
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
