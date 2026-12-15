package ru.uk01.studycards.domain

import java.time.*
import org.junit.Assert.*
import org.junit.Test
import ru.uk01.studycards.domain.review.*
import ru.uk01.studycards.domain.test.*

class StudyRulesTest {
    private val zone = ZoneId.of("Europe/Moscow")
    private val today = LocalDate.of(2026, 12, 15)
    private val start = today.atTime(14, 0).atZone(zone).toInstant()
    private val key = ReviewKey(1, 0)
    private val card = ScheduledCard(key, start.toEpochMilli())

    @Test fun failedRecallIsDueExactlyOneHourLater() {
        val due = reschedule(card, RecallGrade.AGAIN, start, zone)
        assertFalse(due.inPlan(today, start.plusSeconds(3599), zone))
        assertTrue(due.inPlan(today, start.plusSeconds(3600), zone))
        assertEquals(start.plusSeconds(3600).toEpochMilli(), due.reminderAt(zone, 540))
    }

    @Test fun retryAcrossMidnightDoesNotResetTheInterval() {
        val now = today.atTime(23, 45).atZone(zone).toInstant()
        val due = reschedule(card, RecallGrade.AGAIN, now, zone)
        assertFalse(due.inPlan(today.plusDays(1), now.plusSeconds(1200), zone))
        assertTrue(due.inPlan(today.plusDays(1), now.plusSeconds(3600), zone))
    }

    @Test fun newCardsStaySeparateAndOverdueCardsReturn() {
        assertFalse(card.inPlan(today, start, zone))
        val due = reschedule(card, RecallGrade.HARD, start, zone)
        assertTrue(due.inPlan(today.plusDays(1), start, zone))
        assertTrue(due.inPlan(today.plusDays(2), start.plusSeconds(172800), zone))
    }

    @Test fun goodProgressionAndReset() {
        var current = card
        for (days in listOf(3L, 7L, 14L, 30L, 30L)) {
            current = reschedule(current, RecallGrade.GOOD, start, zone)
            assertEquals(today.plusDays(days), current.dueDate(zone))
        }
        assertEquals(0, reschedule(current, RecallGrade.HARD, start, zone).successfulReviews)
    }

    @Test fun profileTimeAndReminderRespectTheDueInstant() {
        val due = reschedule(card, RecallGrade.EASY, start, zone, 1035)
        val expected = today.plusDays(7).atTime(17, 15).atZone(zone).toInstant().toEpochMilli()
        assertEquals(expected, due.dueAtMillis)
        assertEquals(expected, due.reminderAt(zone, 300))
    }

    @Test fun dailyTargetRoundsUpAndHandlesDeadlines() {
        assertEquals(4, dailyStudyTarget(10, today, today.plusDays(3)))
        assertEquals(10, dailyStudyTarget(10, today, today))
        assertNull(dailyStudyTarget(10, today, today.minusDays(1)))
    }

    private fun answer(weight: Int, selected: Int) = GradedAnswer(0,
        TestQuestion("Q", listOf("A", "B"), 0, "A", points = weight),
        QuestionAnswer(setOf(selected)))

    @Test fun roundingNeverAwardsPerfectScoreForAMistake() {
        val result = TestResult(listOf(answer(100, 0), answer(100, 0), answer(1, 1)))
        assertEquals(99, result.percentage)
        assertEquals(1, result.mistakes.size)
    }

    @Test fun nonZeroPointsStayVisible() {
        assertEquals(1, TestResult(listOf(answer(100, 1), answer(100, 1), answer(1, 0))).percentage)
        assertEquals(100, TestResult(listOf(answer(1, 0))).percentage)
        assertEquals(0, TestResult(listOf(answer(1, 1))).percentage)
    }

    @Test fun multipleChoiceAwardsPartialCredit() {
        val q = TestQuestion("Q", listOf("A", "B", "C"), 0, "A and B", type = QuestionType.MULTIPLE,
            correctIndices = setOf(0, 1))
        val result = TestResult(listOf(GradedAnswer(0, q, QuestionAnswer(setOf(0)))))
        assertEquals(50, result.percentage)
        assertEquals(1, result.mistakes.size)
    }

    @Test fun calendarCombinesTestsAndReviewsWithoutDoubleCountingDays() {
        val last = start.toEpochMilli()
        val attempts = listOf(TestAttempt("a", "Deck", last, 1, 0, 0, 100, false))
        val sessions = listOf(ReviewSession("b", last, 5000, 2), ReviewSession("c", last - 86400000L, 4000, 1))
        val result = summarizeTestProgress(attempts, today, zone, sessions)
        assertEquals(28, result.month.size)
        assertEquals(7, result.week.size)
        assertEquals(2, result.week.last().attemptCount)
        assertEquals(2, result.streak)
    }
}
