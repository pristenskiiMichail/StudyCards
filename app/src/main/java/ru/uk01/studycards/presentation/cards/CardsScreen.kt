package ru.uk01.studycards.presentation.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.uk01.studycards.data.media.PhotoTarget
import ru.uk01.studycards.data.media.StudyPhotoSlot
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.review.ReviewKey
import ru.uk01.studycards.presentation.components.LearningPages
import ru.uk01.studycards.presentation.components.StudyButton
import ru.uk01.studycards.presentation.components.StudyCardTurn
import ru.uk01.studycards.presentation.components.StudyFrame
import ru.uk01.studycards.presentation.components.StudyOutlinedButton
import ru.uk01.studycards.presentation.components.StudyPhotoPanel
import ru.uk01.studycards.presentation.components.StudyProgress
import ru.uk01.studycards.presentation.components.mascot.CatAction
import ru.uk01.studycards.presentation.components.mascot.CatStory
import ru.uk01.studycards.presentation.components.mascot.ContentCat
import ru.uk01.studycards.presentation.components.mascot.StoryCat
import ru.uk01.studycards.presentation.components.mascot.rememberCatStoryFrames
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Muted
import ru.uk01.studycards.presentation.theme.Outline
import ru.uk01.studycards.presentation.theme.Paper
import ru.uk01.studycards.presentation.theme.Peach
import ru.uk01.studycards.presentation.theme.Surface

@Composable
internal fun CardsScreen(
    deck: Deck,
    index: Int,
    onIndexChange: (Int) -> Unit,
    onBack: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onEditCard: ((Int?) -> Unit)? = null,
    onFavorite: ((ReviewKey, Boolean) -> Unit)? = null,
    onLinks: ((ReviewKey) -> Unit)? = null,
    onDelete: ((Int) -> Unit)? = null
) {
    val cards = deck.preview.cards
    val selectedIndex = index.coerceIn(0, cards.lastIndex.coerceAtLeast(0))
    val avalanche = if (cards.isNotEmpty()) rememberCatStoryFrames(CatStory.CARDS) else null

    StudyFrame(
        title = "Карточки",
        subtitle = deck.title,
        onBack = onBack,
        progress = if (cards.isEmpty()) null else (selectedIndex + 1f) / cards.size,
        headerPageIndex = selectedIndex
    ) {
        LearningPages(selectedIndex, index = { it }) { displayIndex ->
            val card = cards.getOrNull(displayIndex)
            var revealed by rememberSaveable(deck.id, card?.position, displayIndex) { mutableStateOf(false) }
            if (onEdit != null) {
                DeckDetails(deck, onEdit)
            }
            if (card == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ContentCat(CatAction.CARDS, size = 65.dp)
                    Text("В наборе пока нет карточек", color = Muted)
                }
                if (onEditCard != null) {
                    StudyButton(onClick = { onEditCard(null) }) { Text("Добавить первую карточку") }
                }
            } else {
                if (onEditCard != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        StudyButton(
                            onClick = { onEditCard(null) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Peach, contentColor = Ink)
                        ) {
                            Text("+ Карточка", fontSize = 13.sp)
                        }
                        StudyOutlinedButton(onClick = { onEditCard(displayIndex) }, modifier = Modifier.weight(1f)) {
                            Text("Изменить карточку", fontSize = 13.sp)
                        }
                    }
                }
                StudyProgress(
                    if (deck.isLocal) "Карточка" else "Примеры карточек",
                    displayIndex, cards.size
                ) {
                    StoryCat(CatStory.CARDS, Modifier.width(114.dp), frames = avalanche)
                }
                val shape = RoundedCornerShape(25.dp)
                Box(Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 5.dp)) {
                    Box(Modifier.matchParentSize().offset(4.dp, 5.dp).background(Peach, shape))
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp)
                            .background(Surface, shape).border(1.dp, Ink, shape)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        StudyCardTurn(revealed, Modifier.fillMaxWidth()) { showAnswer ->
                            Column(
                                Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Text(
                                    if (showAnswer) "Определение" else "Термин",
                                    color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                                    modifier = Modifier.background(Paper, CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                                Text(
                                    if (showAnswer) card.definition else card.term,
                                    color = Ink, textAlign = TextAlign.Center,
                                    fontSize = if (showAnswer) 20.sp else 30.sp,
                                    lineHeight = if (showAnswer) 26.sp else 33.sp,
                                    fontWeight = if (showAnswer) FontWeight.Medium else FontWeight.Bold
                                )
                                if (showAnswer && card.explanation.isNotBlank()) {
                                    Text(
                                        card.explanation, color = Muted, textAlign = TextAlign.Center,
                                        fontSize = 14.sp, lineHeight = 19.sp
                                    )
                                }
                                if (card.category.isNotBlank()) Text(card.category, color = Muted, fontSize = 12.sp)
                                if (showAnswer && card.note.isNotBlank()) {
                                    Text(card.note, color = Muted, textAlign = TextAlign.Center, fontSize = 14.sp)
                                }
                            }
                        }
                        StudyPhotoPanel(
                            StudyPhotoSlot(deck.id, PhotoTarget.CARD, deck.cardPosition(displayIndex)),
                            card.photo, editable = onEditCard == null
                        )
                        StudyButton(
                            onClick = { revealed = !revealed },
                            colors = ButtonDefaults.buttonColors(containerColor = Peach, contentColor = Ink)
                        ) {
                            Text(if (revealed) "Вернуться к термину" else "Показать ответ")
                        }
                    }
                }
                if (onFavorite != null && onLinks != null && onDelete != null) {
                    val key = ReviewKey(deck.id, deck.cardPosition(displayIndex))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { onFavorite(key, !card.favorite) }) {
                            Text(if (card.favorite) "★ Избранное" else "☆ В избранное")
                        }
                        TextButton(onClick = { onLinks(key) }) { Text("Связи") }
                        TextButton(onClick = { onDelete(displayIndex) }) { Text("Удалить") }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudyOutlinedButton(
                        onClick = { onIndexChange(displayIndex - 1) },
                        enabled = displayIndex > 0,
                        modifier = Modifier.weight(1f)
                    ) { Text("Предыдущая") }
                    StudyButton(
                        onClick = { onIndexChange(displayIndex + 1) },
                        enabled = displayIndex < cards.lastIndex,
                        modifier = Modifier.weight(1f)
                    ) { Text("Следующая") }
                }
            }
        }
    }
}

@Composable
private fun DeckDetails(deck: Deck, onEdit: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier.fillMaxWidth().background(Surface, shape)
            .border(1.dp, Outline, shape).padding(start = 13.dp, end = 7.dp, bottom = 9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("О наборе", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = onEdit) { Text("Изменить") }
        }
        val subtitle = listOf(deck.subjectName, deck.topic).filter(String::isNotBlank).joinToString(" · ")
        if (subtitle.isNotEmpty()) {
            Text(subtitle, color = Ink, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
        }
        if (deck.description.isNotBlank()) {
            Text(deck.description, color = Muted, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}
