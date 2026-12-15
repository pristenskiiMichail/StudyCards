package ru.uk01.studycards.data.test

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import ru.uk01.studycards.domain.test.TestAttempt
import ru.uk01.studycards.domain.test.TestHistoryRepository

class LocalTestHistory(context: Context) : TestHistoryRepository {
    private val dao = HistoryDatabase.get(context).history()

    override suspend fun save(attempt: TestAttempt) = withContext(Dispatchers.IO) {
        dao.insert(TestAttemptRow(
            attempt.id, attempt.deckTitle, attempt.finishedAtMillis, attempt.correctCount, attempt.errorCount,
            attempt.skippedCount, attempt.percentage, attempt.mistakesOnly, attempt.deckId,
            attempt.result?.encode()?.toString(), attempt.durationMillis
        ))
    }

    override suspend fun readResult(id: String) = withContext(Dispatchers.IO) {
        dao.review(id)?.let { JSONObject(it).testResult() }
    }

    override suspend fun readAttempts(): List<TestAttempt> = withContext(Dispatchers.IO) {
        dao.read().map {
            TestAttempt(
                id = it.id, deckTitle = it.deckTitle, finishedAtMillis = it.finishedAt, correctCount = it.correct,
                errorCount = it.errors, skippedCount = it.skipped, percentage = it.percentage,
                mistakesOnly = it.mistakesOnly, deckId = it.deckId,
                durationMillis = it.duration
            )
        }
    }
}
