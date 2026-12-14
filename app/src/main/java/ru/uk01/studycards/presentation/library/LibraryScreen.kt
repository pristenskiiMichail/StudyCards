package ru.uk01.studycards.presentation.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.uk01.studycards.domain.library.CardLink
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.review.ReviewKey
import ru.uk01.studycards.domain.review.isLearned
import ru.uk01.studycards.domain.review.learnedPercent
import ru.uk01.studycards.presentation.components.DeckIconBadge
import ru.uk01.studycards.presentation.components.EditorField
import ru.uk01.studycards.presentation.components.StudyButton
import ru.uk01.studycards.presentation.components.StudyFrame
import ru.uk01.studycards.presentation.components.StudyList
import ru.uk01.studycards.presentation.components.StudyOutlinedButton
import ru.uk01.studycards.presentation.components.displayIcon
import ru.uk01.studycards.presentation.components.mascot.CatAction
import ru.uk01.studycards.presentation.components.mascot.ContentCat
import ru.uk01.studycards.presentation.home.HomeState
import ru.uk01.studycards.presentation.home.StudyMaterial
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Muted
import ru.uk01.studycards.presentation.theme.Outline
import ru.uk01.studycards.presentation.theme.Surface

private enum class LibraryPage(val title: String) {
    ACTIVE("Наборы"), FAVORITES("Избранное"), ARCHIVE("Архив")
}

@Composable
internal fun LibraryScreen(
    state: HomeState,
    onBack: () -> Unit,
    onNew: () -> Unit,
    onOpen: (Long, StudyMaterial, Int) -> Unit,
    onArchive: (Deck, Boolean) -> Unit,
    onDelete: (Deck) -> Unit,
    onExport: (Deck) -> Unit
) {
    var page by rememberSaveable { mutableStateOf(LibraryPage.ACTIVE) }
    var query by rememberSaveable { mutableStateOf("") }
    var byProgress by rememberSaveable { mutableStateOf(false) }
    val search = query.trim()
    val candidates = if (page == LibraryPage.ARCHIVE) state.home.decks.filter(Deck::archived) else state.activeDecks
    val studied = remember(state.schedule) {
        state.schedule.orEmpty().filter { it.grade?.isLearned == true }
            .groupingBy { it.key.deckId }.eachCount()
    }
    val deckMatches = remember(candidates, search, byProgress, studied, page) {
        if (page == LibraryPage.FAVORITES) emptyList()
        else candidates.filter { it.title.contains(search, true) }.let { decks ->
            if (byProgress) decks.sortedByDescending { learnedPercent(studied[it.id] ?: 0, it.cardCount) }
            else decks.sortedByDescending(Deck::updatedAt)
        }
    }
    val cardMatches = remember(candidates, search, page) {
        if (page == LibraryPage.ARCHIVE || (page == LibraryPage.ACTIVE && search.isEmpty())) emptyList()
        else candidates.flatMap { deck ->
            deck.preview.cards.mapIndexedNotNull { index, card ->
                if (page == LibraryPage.FAVORITES && !card.favorite) null
                else if (listOf(card.term, card.definition, card.category, card.note, deck.topic)
                        .any { it.contains(search, true) }) deck to index
                else null
            }
        }
    }

    StudyFrame("Библиотека", null, onBack) {
        StudyList {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    EditorField("Поиск наборов и карточек", query, { query = it }, true, modifier = Modifier.weight(1f))
                    ContentCat(CatAction.LIBRARY, size = 64.dp)
                }
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    LibraryPage.entries.forEach { option ->
                        FilterChip(page == option, onClick = { page = option }, label = { Text(option.title) })
                    }
                }
            }
            if (page == LibraryPage.ACTIVE) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudyOutlinedButton(onNew, modifier = Modifier.weight(1f)) { Text("+ Набор") }
                        TextButton(onClick = { byProgress = !byProgress }) {
                            Text(if (byProgress) "По прогрессу ▾" else "По дате ▾")
                        }
                    }
                }
            }
            if (deckMatches.isEmpty() && cardMatches.isEmpty()) {
                item {
                    Text(
                        when {
                            search.isNotEmpty() -> "По этому запросу ничего не найдено."
                            page == LibraryPage.FAVORITES -> "Отмеченные карточки появятся здесь."
                            page == LibraryPage.ARCHIVE -> "Архив пока пуст."
                            else -> "Создай первый набор."
                        }, color = Muted
                    )
                }
            }
            items(deckMatches, key = { "deck/${it.id}" }) { deck ->
                val known = studied[deck.id] ?: 0
                LibraryPanel(Modifier.animateItem()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DeckIconBadge(deck.displayIcon, size = 36.dp, describe = true)
                        Text(deck.title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                    Text(
                        "Карточки · ${deck.cardCount}   Тесты · ${deck.questionCount}",
                        color = Muted, fontSize = 13.sp
                    )
                    Text("Изучено $known из ${deck.cardCount} · ${learnedPercent(known, deck.cardCount)}%",
                        color = Muted, fontSize = 13.sp)
                    if (!deck.archived) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            StudyButton(onClick = { onOpen(deck.id, StudyMaterial.CARDS, 0) }, modifier = Modifier.weight(1f)) {
                                Text("Карточки")
                            }
                            StudyOutlinedButton(
                                onClick = { onOpen(deck.id, StudyMaterial.TESTS, 0) },
                                enabled = deck.isLocal || deck.questionCount > 0, modifier = Modifier.weight(1f)
                            ) { Text("Тесты") }
                        }
                    }
                    if (deck.isLocal) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                            TextButton(onClick = { onArchive(deck, !deck.archived) }) {
                                Text(if (deck.archived) "Восстановить" else "В архив")
                            }
                            TextButton(onClick = { onExport(deck) }) { Text("Экспорт") }
                            TextButton(onClick = { onDelete(deck) }) { Text("Удалить") }
                        }
                    }
                }
            }
            items(cardMatches, key = { (deck, index) -> "card/${deck.id}/${deck.cardPosition(index)}" }) { (deck, index) ->
                val card = deck.preview.cards[index]
                LibraryPanel(Modifier.animateItem()) { OpenCardRow(card.term, deck.title) { onOpen(deck.id, StudyMaterial.CARDS, index) } }
            }
        }
    }
}

@Composable
internal fun CardLinksScreen(
    state: HomeState,
    key: ReviewKey,
    onBack: () -> Unit,
    onOpen: (Long, Int) -> Unit,
    onLink: (CardLink, Boolean) -> Unit
) {
    var query by rememberSaveable(key) { mutableStateOf("") }
    val linked = state.links.mapNotNull { it.other(key) }.toSet()
    val decks = state.activeDecks.filter(Deck::isLocal)
    val term = decks.firstOrNull { it.id == key.deckId }?.let {
        it.preview.cards.getOrNull(it.cardIndex(key.cardIndex))?.term
    }
    val candidates = remember(decks, key, query, linked) {
        decks.flatMap { deck ->
            deck.preview.cards.mapIndexedNotNull { index, card ->
                val other = ReviewKey(deck.id, deck.cardPosition(index))
                if (other != key && card.term.contains(query.trim(), true)) Triple(deck, index, other) else null
            }
        }.sortedByDescending { (_, _, other) -> other in linked }
    }

    StudyFrame("Связи карточки", term, onBack) {
        StudyList {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ContentCat(CatAction.LINKS, size = 64.dp)
                    EditorField("Найти карточку", query, { query = it }, true, modifier = Modifier.weight(1f))
                }
            }
            if (candidates.isEmpty()) item { Text("Подходящих карточек нет.", color = Muted) }
            items(candidates, key = { (_, _, other) -> "${other.deckId}/${other.cardIndex}" }) { (deck, index, other) ->
                LibraryPanel(Modifier.animateItem()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            OpenCardRow(deck.preview.cards[index].term, deck.title) { onOpen(deck.id, index) }
                        }
                        val isLinked = other in linked
                        TextButton(onClick = { onLink(CardLink(key, other), !isLinked) }) {
                            Text(if (isLinked) "Убрать связь" else "Связать")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ConfirmDelete(label: String, onDismiss: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Удалить «$label»?") },
        text = { Text("Материал исчезнет из будущих занятий.") },
        confirmButton = { TextButton(onClick = onDelete) { Text("Удалить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun LibraryPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(17.dp)
    Column(
        modifier.fillMaxWidth().background(Surface, shape).border(1.dp, Outline, shape).padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) { content() }
}

@Composable
private fun OpenCardRow(title: String, subtitle: String, onOpen: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onOpen).padding(6.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(title, color = Ink, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(subtitle, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
