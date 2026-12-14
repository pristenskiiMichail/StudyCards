package ru.uk01.studycards.presentation.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID
import kotlinx.coroutines.CancellationException
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.library.DeckDraft
import ru.uk01.studycards.domain.library.DeckIcon
import ru.uk01.studycards.domain.library.Flashcard
import ru.uk01.studycards.presentation.components.EditorField
import ru.uk01.studycards.presentation.components.EditorFrame
import ru.uk01.studycards.presentation.components.StudyBackHandler
import ru.uk01.studycards.presentation.components.StudyButton
import ru.uk01.studycards.presentation.components.displayIcon
import ru.uk01.studycards.presentation.components.mascot.CatAction
import ru.uk01.studycards.presentation.components.mascot.ContentCat
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Muted
import ru.uk01.studycards.presentation.theme.Outline
import ru.uk01.studycards.presentation.theme.Peach
import ru.uk01.studycards.presentation.theme.Surface

@Composable
internal fun DeckEditorScreen(
    deck: Deck?,
    onBack: () -> Unit,
    onSave: suspend (Long?, String, DeckDraft) -> Deck,
    onSaved: (Long) -> Unit
) {
    val initialTitle = deck?.title.orEmpty()
    val initialSubject = deck?.subjectName.orEmpty()
    val initialTopic = deck?.topic.orEmpty()
    val initialDescription = deck?.description.orEmpty()
    val initialIcon = deck?.displayIcon ?: DeckIcon.FOLDER
    val canAddCard = deck?.preview?.cards.isNullOrEmpty()
    val creationKey = rememberSaveable(deck?.id) { UUID.randomUUID().toString() }
    var title by rememberSaveable(deck?.id) { mutableStateOf(initialTitle) }
    var subject by rememberSaveable(deck?.id) { mutableStateOf(initialSubject) }
    var topic by rememberSaveable(deck?.id) { mutableStateOf(initialTopic) }
    var description by rememberSaveable(deck?.id) { mutableStateOf(initialDescription) }
    var icon by rememberSaveable(deck?.id) { mutableStateOf(initialIcon) }
    var firstCard by rememberSaveable(deck?.id) { mutableStateOf(false) }
    var term by rememberSaveable(deck?.id) { mutableStateOf("") }
    var definition by rememberSaveable(deck?.id) { mutableStateOf("") }
    var submitted by rememberSaveable(deck?.id) { mutableStateOf(false) }
    var pending by rememberSaveable(deck?.id) { mutableStateOf(false) }
    var saveError by rememberSaveable(deck?.id) { mutableStateOf(false) }
    var confirmExit by rememberSaveable(deck?.id) { mutableStateOf(false) }
    val includeCard = canAddCard && firstCard
    val focusManager = LocalFocusManager.current
    val dirty = title != initialTitle || subject != initialSubject || topic != initialTopic ||
        description != initialDescription || icon != initialIcon || term.isNotBlank() || definition.isNotBlank()
    val requestExit: () -> Unit = {
        if (!pending) {
            if (dirty) confirmExit = true else onBack()
        }
    }
    StudyBackHandler(onBack = requestExit)

    LaunchedEffect(pending) {
        if (!pending) return@LaunchedEffect
        try {
            val card = if (includeCard) Flashcard(term, definition) else null
            val saved = onSave(deck?.id, creationKey, DeckDraft(title, subject, topic, description, card, icon))
            onSaved(saved.id)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            saveError = true
            pending = false
        }
    }

    EditorFrame(
        title = if (deck == null) "Новый набор" else "Изменить набор",
        onBack = requestExit
    ) {
        Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 540.dp).fillMaxSize()) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth()
                        .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 13.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorField(
                        "Название *", title, { title = it }, !pending,
                        error = if (submitted && title.isBlank()) "Введи название набора" else null
                    )
                    DeckIconPicker(icon, enabled = !pending) { icon = it }
                    EditorField("Предмет", subject, { subject = it }, !pending)
                    EditorField("Тема", topic, { topic = it }, !pending)
                    EditorField("Описание", description, { description = it }, !pending, multiline = true)
                    if (canAddCard) {
                        val shape = RoundedCornerShape(17.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(shape)
                                .background(if (includeCard) Peach.copy(alpha = .37f) else Surface)
                                .border(1.dp, if (includeCard) Peach else Outline, shape)
                                .toggleable(includeCard, enabled = !pending, role = Role.Switch) { firstCard = it }
                                .heightIn(min = 53.dp).padding(horizontal = 12.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Добавить первую карточку",
                                color = Ink, fontSize = 14.sp, lineHeight = 18.sp,
                                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)
                            )
                            Switch(checked = includeCard, onCheckedChange = null, enabled = !pending)
                        }
                    }
                    if (includeCard) {
                        EditorField(
                            "Термин *", term, { term = it }, !pending,
                            error = if (submitted && term.isBlank()) "Введи термин" else null
                        )
                        EditorField(
                            "Определение *", definition, { definition = it }, !pending,
                            multiline = true,
                            error = if (submitted && definition.isBlank()) "Введи определение" else null
                        )
                    }
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 9.dp)) {
                    if (saveError) {
                        Text(
                            "Не удалось сохранить набор. Попробуй ещё раз.",
                            color = Muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ContentCat(CatAction.DECK_EDITOR, size = 62.dp)
                        StudyButton(
                            onClick = {
                                submitted = true
                                focusManager.clearFocus()
                                if (title.isNotBlank() && (!includeCard || (term.isNotBlank() && definition.isNotBlank()))) {
                                    saveError = false
                                    pending = true
                                }
                            },
                            enabled = !pending,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(if (pending) "Сохраняем…" else "Сохранить набор")
                        }
                    }
                }
            }
        }
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Выйти из редактора?") },
            text = { Text("Введённые изменения будут потеряны.") },
            confirmButton = { TextButton(onClick = onBack) { Text("Выйти") } },
            dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Продолжить") } }
        )
    }
}
