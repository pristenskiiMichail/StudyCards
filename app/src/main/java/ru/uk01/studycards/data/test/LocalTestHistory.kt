package ru.uk01.studycards.data.test

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import ru.uk01.studycards.domain.test.TestAttempt
import ru.uk01.studycards.domain.test.TestHistoryRepository

internal class LocalTestHistory(context: Context) : TestHistoryRepository {
    private val database = HistoryDatabase(context.applicationContext)

    override suspend fun save(attempt: TestAttempt) {
        withContext(Dispatchers.IO) {
            val values = ContentValues().apply {
                put("attempt_id", attempt.id)
                put("deck_title", attempt.deckTitle)
                put("finished_at", attempt.finishedAtMillis)
                put("correct", attempt.correctCount)
                put("errors", attempt.errorCount)
                put("skipped", attempt.skippedCount)
                put("percentage", attempt.percentage)
                put("mistakes_only", if (attempt.mistakesOnly) 1 else 0)
                put("deck_id", attempt.deckId)
                put("review", attempt.result?.encode()?.toString())
            }
            database.writableDatabase.insertWithOnConflict(
                "test_attempts", null, values, SQLiteDatabase.CONFLICT_IGNORE
            )
        }
    }

    override suspend fun readAttempts(): List<TestAttempt> = withContext(Dispatchers.IO) {
        database.readableDatabase.rawQuery(
        """
            SELECT attempt_id, deck_title, finished_at, correct, errors, skipped, percentage, mistakes_only,
                   deck_id, review
            FROM test_attempts ORDER BY finished_at DESC, attempt_id DESC
        """.trimIndent(),
        null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        TestAttempt(
                            id = cursor.getString(0),
                            deckTitle = cursor.getString(1),
                            finishedAtMillis = cursor.getLong(2),
                            correctCount = cursor.getInt(3),
                            errorCount = cursor.getInt(4),
                            skippedCount = cursor.getInt(5),
                            percentage = cursor.getInt(6),
                            mistakesOnly = cursor.getInt(7) != 0,
                            deckId = if (cursor.isNull(8)) null else cursor.getLong(8),
                            result = cursor.getString(9)?.let { JSONObject(it).testResult() }
                        )
                    )
                }
            }
        }
    }
}

private class HistoryDatabase(context: Context) : SQLiteOpenHelper(context, "test-history.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
                CREATE TABLE test_attempts (
                  attempt_id TEXT PRIMARY KEY NOT NULL,
                  deck_title TEXT NOT NULL,
                  finished_at INTEGER NOT NULL,
                  correct INTEGER NOT NULL,
                  errors INTEGER NOT NULL,
                  skipped INTEGER NOT NULL,
                  percentage INTEGER NOT NULL,
                  mistakes_only INTEGER NOT NULL
                )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX test_attempts_finished_at ON test_attempts(finished_at)")
        addDetails(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) addDetails(db)
    }

    private fun addDetails(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE test_attempts ADD COLUMN deck_id INTEGER")
        db.execSQL("ALTER TABLE test_attempts ADD COLUMN review TEXT")
    }
}
