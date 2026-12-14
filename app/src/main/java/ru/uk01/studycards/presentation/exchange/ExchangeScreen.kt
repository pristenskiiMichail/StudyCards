package ru.uk01.studycards.presentation.exchange

import android.content.ClipData
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.presentation.components.LearningBody
import ru.uk01.studycards.presentation.components.StudyBackHandler
import ru.uk01.studycards.presentation.components.StudyButton
import ru.uk01.studycards.presentation.components.StudyFrame
import ru.uk01.studycards.presentation.components.StudyOutlinedButton
import ru.uk01.studycards.presentation.components.mascot.CatAction
import ru.uk01.studycards.presentation.components.mascot.ContentCat
import ru.uk01.studycards.presentation.home.HomeState
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Muted

@Composable
internal fun ExchangeScreen(
    home: HomeState,
    initialDeck: Long?,
    model: ExchangeViewModel,
    onBack: () -> Unit,
    onImport: () -> Unit,
    onUndo: suspend (Long) -> Unit
) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val decks = home.home.decks
    var chosen by rememberSaveable(initialDeck) { mutableStateOf(initialDeck) }
    var confirmUndo by rememberSaveable { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val deck = decks.firstOrNull { it.id == chosen }
    val close: () -> Unit = {
        if (!state.busy) { model.cancelPreview(); onBack() }
    }
    StudyBackHandler(onBack = close)
    LaunchedEffect(Unit) { model.refresh() }
    LaunchedEffect(state.shareFile) {
        state.shareFile?.let { uri ->
            val send = Intent(Intent.ACTION_SEND).setType("application/zip").putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            send.clipData = ClipData.newRawUri("Набор", uri)
            context.startActivity(Intent.createChooser(send, "Поделиться набором"))
            model.clearShare()
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { model.preview(it, decks.map(Deck::exchangeId).toSet()) }
    }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null && deck != null) model.export(uri, deck, home.links)
    }
    StudyFrame("Обмен наборами", null, close) {
        LearningBody {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Импорт", color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    StudyButton(onClick = { open.launch(arrayOf("*/*")) }, enabled = !state.busy && state.preview == null) {
                        Text("Выбрать JSON или ZIP")
                    }
                }
                ContentCat(CatAction.EXCHANGE, size = 82.dp)
            }
            state.preview?.let { pending ->
                Text(pending.title, color = Ink, fontWeight = FontWeight.Bold)
                Text("Карточки · ${pending.cards}   Вопросы · ${pending.questions}   Фото · ${pending.photos}", color = Muted)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    StudyButton(onClick = { model.commit(onImport) }, enabled = !state.busy) { Text("Импортировать") }
                    TextButton(onClick = model::cancelPreview, enabled = !state.busy) { Text("Отмена") }
                }
            }
            val last = decks.firstOrNull { it.id == state.lastImport }
            if (last != null) TextButton(onClick = { confirmUndo = true }, enabled = !state.busy) {
                Text("Отменить последний импорт")
            }
            Text("Экспорт", color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Box {
                StudyOutlinedButton(onClick = { picking = true }, enabled = !state.busy && decks.isNotEmpty()) {
                    Text(deck?.title ?: "Выбрать набор")
                }
                DropdownMenu(picking, onDismissRequest = { picking = false }) {
                    decks.forEach { candidate ->
                        DropdownMenuItem(text = { Text(candidate.title) }, onClick = { chosen = candidate.id; picking = false })
                    }
                }
            }
            if (deck != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                StudyButton(
                    onClick = { create.launch(deck.title.replace(Regex("[\\\\/]"), "-") + ".zip") },
                    enabled = !state.busy, modifier = Modifier.weight(1f)
                ) { Text("Сохранить ZIP") }
                StudyOutlinedButton(
                    onClick = { model.share(deck, home.links) },
                    enabled = !state.busy, modifier = Modifier.weight(1f)
                ) { Text("Поделиться") }
            }
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.notice?.let { Text(it, color = Muted) }
        }
    }
    if (confirmUndo) {
        val id = state.lastImport
        val last = decks.firstOrNull { it.id == id }
        if (id != null && last != null) AlertDialog(
            onDismissRequest = { confirmUndo = false },
            title = { Text("Отменить импорт «${last.title}»?") },
            text = { Text("Набор, его материалы, новые правки и расписание повторений будут удалены.") },
            confirmButton = { TextButton(onClick = { confirmUndo = false; model.undo(id, onUndo) }) { Text("Отменить импорт") } },
            dismissButton = { TextButton(onClick = { confirmUndo = false }) { Text("Оставить набор") } }
        )
    }
}
