package ru.uk01.studycards.data.review

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.uk01.studycards.domain.review.CardReview
import ru.uk01.studycards.domain.review.RecallGrade
import ru.uk01.studycards.domain.review.ReviewKey
import ru.uk01.studycards.domain.review.ReviewRepository
import ru.uk01.studycards.domain.review.ReviewSession
import ru.uk01.studycards.domain.review.ScheduledCard
import ru.uk01.studycards.domain.review.reschedule

internal class LocalReviewRepository(context: Context) : ReviewRepository {
    private val database = ReviewDatabase(context.applicationContext)

    suspend fun latestReviews(): Map<Long, Long> = withContext(Dispatchers.IO) {
        database.readableDatabase.rawQuery("SELECT deck_id, MAX(reviewed_at) FROM review_events GROUP BY deck_id", null).use { cursor ->
            buildMap { while (cursor.moveToNext()) put(cursor.getLong(0), cursor.getLong(1)) }
        }
    }

    override suspend fun forget(deckId: Long, cardIndex: Int?) = withContext(Dispatchers.IO) {
        val extra = if (cardIndex == null) "" else " AND card_index = ?"
        val args = if (cardIndex == null) arrayOf(deckId.toString()) else arrayOf(deckId.toString(), cardIndex.toString())
        database.writableDatabase.delete("review_schedule", "deck_id = ?$extra", args)
        Unit
    }

    override suspend fun readSessions(): List<ReviewSession> = withContext(Dispatchers.IO) {
        database.readableDatabase.rawQuery(
            "SELECT session_id, finished_at, duration, grades FROM review_sessions ORDER BY finished_at DESC",
            null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(
                    ReviewSession(cursor.getString(0), cursor.getLong(1), cursor.getLong(2), cursor.getInt(3))
                )
            }
        }
    }

    override suspend fun saveSession(session: ReviewSession) = withContext(Dispatchers.IO) {
        database.writableDatabase.execSQL(
            "INSERT OR REPLACE INTO review_sessions VALUES (?, ?, ?, ?)",
            arrayOf(session.id, session.finishedAt, session.durationMillis, session.grades)
        )
    }

    override suspend fun loadSchedule(initial: List<ScheduledCard>): List<ScheduledCard> =
        withContext(Dispatchers.IO) {
            database.writableDatabase.inTransaction {
                initial.forEach { card ->
                    insertWithOnConflict("review_schedule", null, card.values(), SQLiteDatabase.CONFLICT_IGNORE)
                }
                rawQuery(
                    "SELECT deck_id, card_index, due_at, grade, successes FROM review_schedule ORDER BY due_at, deck_id, card_index",
                    null
                ).use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) add(cursor.scheduledCard())
                    }
                }
            }
        }

    override suspend fun record(event: CardReview): ScheduledCard = withContext(Dispatchers.IO) {
        database.writableDatabase.inTransaction {
            val keyValues = arrayOf(event.key.deckId.toString(), event.key.cardIndex.toString())
            val previous = rawQuery(
                "SELECT deck_id, card_index, due_at, grade, successes FROM review_schedule WHERE deck_id = ? AND card_index = ?",
                keyValues
            ).use { cursor ->
                check(cursor.moveToFirst()) { "Card is missing from the review schedule" }
                cursor.scheduledCard()
            }
            val recorded = rawQuery(
                "SELECT 1 FROM review_events WHERE event_id = ?",
                arrayOf(event.id)
            ).use(Cursor::moveToFirst)
            if (recorded) {
                previous
            } else {
                val next = reschedule(
                    previous, event.grade, Instant.ofEpochMilli(event.reviewedAtMillis), event.zone
                )
                val eventValues = next.values().apply {
                    put("event_id", event.id)
                    put("reviewed_at", event.reviewedAtMillis)
                    put("reversed", if (event.reversed) 1 else 0)
                }
                insertOrThrow("review_events", null, eventValues)
                check(update("review_schedule", next.values(), "deck_id = ? AND card_index = ?", keyValues) == 1)
                next
            }
        }
    }

    private fun Cursor.scheduledCard() = ScheduledCard(
        key = ReviewKey(getLong(0), getInt(1)),
        dueAtMillis = getLong(2),
        grade = getString(3)?.let(RecallGrade::valueOf),
        successfulReviews = getInt(4)
    )

    private fun ScheduledCard.values() = ContentValues().apply {
        put("deck_id", key.deckId)
        put("card_index", key.cardIndex)
        put("due_at", dueAtMillis)
        put("grade", grade?.name)
        put("successes", successfulReviews)
    }

    private inline fun <T> SQLiteDatabase.inTransaction(block: SQLiteDatabase.() -> T): T {
        beginTransaction()
        try {
            return block().also { setTransactionSuccessful() }
        } finally {
            endTransaction()
        }
    }
}

private class ReviewDatabase(context: Context) : SQLiteOpenHelper(context, "card-review.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
                CREATE TABLE review_schedule (
                  deck_id INTEGER NOT NULL,
                  card_index INTEGER NOT NULL,
                  due_at INTEGER NOT NULL,
                  grade TEXT,
                  successes INTEGER NOT NULL,
                  PRIMARY KEY (deck_id, card_index)
                )
            """.trimIndent()
        )
        db.execSQL(
            """
                CREATE TABLE review_events (
                  event_id TEXT PRIMARY KEY NOT NULL,
                  deck_id INTEGER NOT NULL,
                  card_index INTEGER NOT NULL,
                  due_at INTEGER NOT NULL,
                  grade TEXT NOT NULL,
                  successes INTEGER NOT NULL,
                  reviewed_at INTEGER NOT NULL,
                  reversed INTEGER NOT NULL
                )
            """.trimIndent()
        )
        createSessions(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createSessions(db)
    }

    private fun createSessions(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE review_sessions (
                session_id TEXT PRIMARY KEY NOT NULL,
                finished_at INTEGER NOT NULL,
                duration INTEGER NOT NULL,
                grades INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }
}
