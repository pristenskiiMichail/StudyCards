package ru.uk01.studycards.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import ru.uk01.studycards.presentation.components.AnimatedStudyFace
import ru.uk01.studycards.presentation.components.cards
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Muted
import ru.uk01.studycards.presentation.theme.Outline
import ru.uk01.studycards.presentation.theme.Surface

@Composable
internal fun PlanContent(
    state: HomeState,
    onDateSelected: (LocalDate) -> Unit,
    onStartReview: () -> Unit,
    onReloadReviews: () -> Unit
) {
    val dueCounts = state.selectedReviews.groupingBy { it.key.deckId }.eachCount()
    val decks = state.activeDecks.filter { it.id in dueCounts }
    LazyColumn(
        modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        item("calendar") { ReviewCalendar(state, onDateSelected, title = "Неделя", showCat = true) }
        item("summary") { ReviewHero(state, onStartReview, onReloadReviews) }
        if (decks.isNotEmpty()) {
            item("scheduled decks") {
                Text(
                    "Наборы на день", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 18.dp, top = 6.dp, bottom = 10.dp)
                )
            }
        }
        items(decks, key = { it.id }) { deck ->
            val shape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier.animateItem().fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 8.dp)
                    .background(Surface, shape).border(1.dp, Outline, shape).padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(deck.title, color = Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                AnimatedStudyFace(dueCounts.getValue(deck.id)) { count ->
                    Text(count.cards(), color = Muted, fontSize = 13.sp)
                }
            }
        }
    }
}
