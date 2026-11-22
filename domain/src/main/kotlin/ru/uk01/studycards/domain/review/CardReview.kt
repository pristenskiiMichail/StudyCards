package ru.uk01.studycards.domain.review

import java.io.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.library.StudyHome

data class ReviewKey(val deckId: Long, val cardIndex: Int) : Serializable

enum class RecallGrade(val label: String) {
    AGAIN("Не знаю"),
    HARD("Сложно"),
    GOOD("Знаю"),
    EASY("Очень легко")
}

data class ScheduledCard(
    val key: ReviewKey,
    val dueAtMillis: Long,
    val grade: RecallGrade? = null,
    val successfulReviews: Int = 0
) {
    fun dueDate(zone: ZoneId): LocalDate = Instant.ofEpochMilli(dueAtMillis).atZone(zone).toLocalDate()
}

data class CardReview(
    val id: String,
    val key: ReviewKey,
    val grade: RecallGrade,
    val reviewedAtMillis: Long,
    val zone: ZoneId,
    val reversed: Boolean
)

data class ReviewSession(val id: String, val finishedAt: Long, val durationMillis: Long, val grades: Int)

interface ReviewRepository {
    suspend fun loadSchedule(initial: List<ScheduledCard>): List<ScheduledCard>
    suspend fun record(event: CardReview): ScheduledCard
    suspend fun forget(deckId: Long, cardIndex: Int? = null)
    suspend fun readSessions(): List<ReviewSession>
    suspend fun saveSession(session: ReviewSession)
}

fun reschedule(card: ScheduledCard, grade: RecallGrade, now: Instant, zone: ZoneId): ScheduledCard {
    val successes = when (grade) {
        RecallGrade.AGAIN, RecallGrade.HARD -> 0
        RecallGrade.GOOD, RecallGrade.EASY -> card.successfulReviews + 1
    }
    val interval = (successes - 1).coerceIn(0, 3)
    val days = when (grade) {
        RecallGrade.AGAIN -> 0L
        RecallGrade.HARD -> 1L
        RecallGrade.GOOD -> listOf(3L, 7L, 14L, 30L)[interval]
        RecallGrade.EASY -> listOf(7L, 14L, 30L, 60L)[interval]
    }
    val nextDue = if (grade == RecallGrade.AGAIN) {
        now.plus(1, ChronoUnit.HOURS)
    } else {
        now.atZone(zone).toLocalDate().plusDays(days).atTime(9, 0).atZone(zone).toInstant()
    }
    return card.copy(dueAtMillis = nextDue.toEpochMilli(), grade = grade, successfulReviews = successes)
}

fun seedReviewSchedule(home: StudyHome, zone: ZoneId): List<ScheduledCard> {
    val decks = home.decks.associateBy(Deck::id)
    return home.reviews.flatMap { plan ->
        val cards = decks[plan.deckId]?.preview?.cards.orEmpty()
        val time = plan.date.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        cards.indices.take(plan.cardCount).map { index ->
            ScheduledCard(ReviewKey(plan.deckId, index), time)
        }
    }
}
