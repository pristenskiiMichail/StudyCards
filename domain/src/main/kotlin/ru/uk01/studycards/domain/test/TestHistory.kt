package ru.uk01.studycards.domain.test

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt
import ru.uk01.studycards.domain.review.ReviewSession

data class TestAttempt(
    val id: String,
    val deckTitle: String,
    val finishedAtMillis: Long,
    val correctCount: Int,
    val errorCount: Int,
    val skippedCount: Int,
    val percentage: Int,
    val mistakesOnly: Boolean,
    val deckId: Long? = null,
    val result: TestResult? = null
) {
    val questionCount get() = correctCount + errorCount + skippedCount

    fun date(zone: ZoneId): LocalDate = Instant.ofEpochMilli(finishedAtMillis).atZone(zone).toLocalDate()
}

interface TestHistoryRepository {
    suspend fun readAttempts(): List<TestAttempt>
    suspend fun save(attempt: TestAttempt)
}

data class StudyDay(val date: LocalDate, val attemptCount: Int)

data class TestProgress(
    val attempts: List<TestAttempt>,
    val week: List<StudyDay>,
    val correctPercent: Int,
    val streak: Int
)

fun summarizeTestProgress(
    attempts: List<TestAttempt>, today: LocalDate, zone: ZoneId, sessions: List<ReviewSession> = emptyList()
): TestProgress {
    val dayCounts = (attempts.map { it.date(zone) } + sessions.map {
        Instant.ofEpochMilli(it.finishedAt).atZone(zone).toLocalDate()
    }).groupingBy { it }.eachCount()
    val week = (6L downTo 0L).map { offset ->
        val date = today.minusDays(offset)
        StudyDay(date, dayCounts.getOrDefault(date, 0))
    }
    val streakEnd = if (today in dayCounts) today else today.minusDays(1)
    val streak = generateSequence(streakEnd) { it.minusDays(1) }.takeWhile { it in dayCounts }.count()
    val questions = attempts.sumOf { it.questionCount.toLong() }
    val correctPercent = if (questions == 0L) 0 else {
        (attempts.sumOf { it.correctCount.toLong() } * 100.0 / questions).roundToInt()
    }
    return TestProgress(attempts, week, correctPercent, streak)
}
