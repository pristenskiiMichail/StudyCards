package ru.uk01.studycards.data.review

import android.content.Context
import java.time.Instant
import java.util.concurrent.Callable
import kotlin.concurrent.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.uk01.studycards.data.library.DeckDatabase
import ru.uk01.studycards.data.library.LocalDeckIdOffset
import ru.uk01.studycards.data.library.studyLibraryLock
import ru.uk01.studycards.domain.review.CardReview
import ru.uk01.studycards.domain.review.RecallGrade
import ru.uk01.studycards.domain.review.ReviewKey
import ru.uk01.studycards.domain.review.ReviewRepository
import ru.uk01.studycards.domain.review.ReviewSession
import ru.uk01.studycards.domain.review.ScheduledCard
import ru.uk01.studycards.domain.review.reschedule

class LocalReviewRepository(context: Context) : ReviewRepository {
    private val database = ReviewDatabase.get(context)
    private val dao = database.reviews()
    private val library = DeckDatabase.get(context).library()

    suspend fun latestReviews(): Map<Long, Long> = withContext(Dispatchers.IO) {
        dao.latest().associate { it.deckId to it.reviewedAt }
    }

    override suspend fun readSessions(): List<ReviewSession> = withContext(Dispatchers.IO) {
        dao.sessions().map { ReviewSession(it.id, it.finishedAt, it.duration, it.grades) }
    }

    override suspend fun saveSession(session: ReviewSession) = withContext(Dispatchers.IO) {
        dao.saveSession(ReviewSessionRow(session.id, session.finishedAt, session.durationMillis, session.grades))
    }

    override suspend fun loadSchedule(initial: List<ScheduledCard>): List<ScheduledCard> =
        withContext(Dispatchers.IO) {
            studyLibraryLock.withLock {
                val localCards = library.cardKeys().mapTo(HashSet()) { ReviewKey(it.deckId + LocalDeckIdOffset, it.position) }
                fun exists(key: ReviewKey): Boolean = key.deckId <= LocalDeckIdOffset || key in localCards

                database.runInTransaction(Callable {
                    dao.seed(initial.filter { exists(it.key) }.map { it.toRow() })
                    val (live, removed) = dao.schedule().map { it.toCard() }.partition { exists(it.key) }
                    // Also clean up any orphaned schedules left by older builds.
                    removed.forEach { dao.forgetCard(it.key.deckId, it.key.cardIndex) }
                    live
                })
            }
        }

    override suspend fun record(event: CardReview): ScheduledCard = withContext(Dispatchers.IO) {
        studyLibraryLock.withLock {
            val (deckId, position) = event.key
            if (deckId > LocalDeckIdOffset) {
                check(library.card(deckId - LocalDeckIdOffset, position) != null) { "Card was deleted" }
            }
            database.runInTransaction(Callable {
                val previous = checkNotNull(dao.scheduledCard(deckId, position)) {
                    "Card is missing from the review schedule"
                }.toCard()
                if (dao.recorded(event.id)) {
                    previous
                } else {
                    val next = reschedule(previous, event.grade, Instant.ofEpochMilli(event.reviewedAtMillis), event.zone, event.minuteOfDay)
                    dao.insert(ReviewEventRow(
                        event.id, deckId, position, next.dueAtMillis,
                        event.grade.name, next.successfulReviews, event.reviewedAtMillis, event.reversed
                    ))
                    check(dao.update(next.toRow()) == 1)
                    next
                }
            })
        }
    }

    private fun ScheduleRow.toCard() = ScheduledCard(
        ReviewKey(deckId, cardIndex), dueAt, grade?.let(RecallGrade::valueOf), successes
    )

    private fun ScheduledCard.toRow() = ScheduleRow(key.deckId, key.cardIndex, dueAtMillis, grade?.name, successfulReviews)
}
