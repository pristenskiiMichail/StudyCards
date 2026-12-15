package ru.uk01.studycards

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test
import ru.uk01.studycards.domain.library.*
import ru.uk01.studycards.domain.review.*
import ru.uk01.studycards.presentation.home.HomeState

class HomeStateTest {
    @Test fun rollOverUpdatesTodayAndKeepsArchivedCardsOutOfQueue() {
        val zone = ZoneId.of("Europe/Moscow")
        val today = LocalDate.of(2026, 12, 15)
        val now = today.atTime(23, 30).atZone(zone).toInstant()
        val deck = Deck(1, "Kotlin", Subject.PROGRAMMING, 1, 0)
        val home = StudyHome(listOf(deck, deck.copy(id = 2, archived = true)), emptyList())
        val cards = listOf(1L, 2L).map { ScheduledCard(ReviewKey(it, 0), now.plusSeconds(3600).toEpochMilli(), RecallGrade.AGAIN) }
        val state = HomeState(today, today, home, schedule = cards, now = now, zone = zone)
        val later = state.at(now.plusSeconds(3600), zone)
        assertEquals(today.plusDays(1), later.today)
        assertEquals(later.today, later.selectedDate)
        assertEquals(listOf(cards.first()), later.selectedReviews)
    }
}
