package ru.uk01.studycards.presentation.exchange

import android.app.Application
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.uk01.studycards.data.exchange.DeckExchange
import ru.uk01.studycards.data.exchange.ImportedDeck
import ru.uk01.studycards.data.library.LocalDeckRepository
import ru.uk01.studycards.domain.library.CardLink
import ru.uk01.studycards.domain.library.Deck

internal data class ImportSummary(val title: String, val cards: Int, val questions: Int, val photos: Int)

internal data class ExchangeState(
    val preview: ImportSummary? = null,
    val busy: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val lastImport: Long? = null,
    val shareFile: Uri? = null
)

internal class ExchangeViewModel(
    private val context: Application,
    private val decks: LocalDeckRepository
) : ViewModel() {
    private val exchange = DeckExchange(context)
    private val mutableState = MutableStateFlow(ExchangeState())
    val state = mutableState.asStateFlow()
    private var imported: ImportedDeck? = null

    fun refresh() {
        viewModelScope.launch {
            runCatching { decks.lastImportedId() }.onSuccess { id ->
                mutableState.update { it.copy(lastImport = id) }
            }
        }
    }

    fun preview(uri: Uri, knownIds: Set<String>) = perform("Не удалось проверить файл.") {
        val result = withContext(Dispatchers.IO) { exchange.read(uri, knownIds) }
        imported?.close()
        imported = result
        val material = result.material
        mutableState.update {
            it.copy(preview = ImportSummary(material.draft.title, material.cards.size, material.questions.size, result.imageCount))
        }
    }

    fun cancelPreview() {
        if (mutableState.value.busy) return
        imported?.close()
        imported = null
        mutableState.update { it.copy(preview = null, error = null) }
    }

    fun commit(onChanged: () -> Unit) = perform("Не удалось импортировать набор.") {
        val data = imported ?: return@perform
        val result = decks.importDeck(data)
        withContext(Dispatchers.IO) { data.close() }
        imported = null
        mutableState.update {
            it.copy(lastImport = result.id, preview = null, notice = "Набор «${result.title}» импортирован.")
        }
        onChanged()
    }

    fun undo(id: Long, delete: suspend (Long) -> Unit) = perform("Не удалось отменить импорт.") {
        if (decks.lastImportedId() == id) {
            delete(id)
            mutableState.update { it.copy(lastImport = null, notice = "Последний импорт отменён.") }
        } else refresh()
    }

    fun export(uri: Uri, deck: Deck, links: List<CardLink>) = perform("Не удалось сохранить ZIP.") {
        withContext(Dispatchers.IO) {
            val output = context.contentResolver.openOutputStream(uri, "wt") ?: error("Не удалось открыть файл.")
            output.use { exchange.write(deck, links, it) }
        }
        mutableState.update { it.copy(notice = "Набор сохранён в ZIP.") }
    }

    fun share(deck: Deck, links: List<CardLink>) = perform("Не удалось подготовить ZIP.") {
        val uri = withContext(Dispatchers.IO) {
            val folder = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File.createTempFile("study-set-", ".zip", folder)
            try {
                file.outputStream().use { exchange.write(deck, links, it) }
                FileProvider.getUriForFile(context, "${context.packageName}.exchange", file)
            } catch (error: Exception) {
                file.delete()
                throw error
            }
        }
        mutableState.update { it.copy(shareFile = uri) }
    }

    fun clearShare() = mutableState.update { it.copy(shareFile = null) }

    private fun perform(fallback: String, action: suspend () -> Unit) {
        if (mutableState.value.busy) return
        mutableState.update { it.copy(busy = true, error = null, notice = null) }
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                val reason = error.message.orEmpty()
                val message = if (reason.any { it in 'А'..'я' }) reason else fallback
                mutableState.update { it.copy(error = message) }
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }

    override fun onCleared() {
        imported?.close()
    }
}
