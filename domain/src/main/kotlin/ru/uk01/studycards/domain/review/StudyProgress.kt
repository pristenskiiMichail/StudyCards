package ru.uk01.studycards.domain.review

import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

val RecallGrade.isLearned: Boolean get() = this == RecallGrade.GOOD || this == RecallGrade.EASY

data class ReviewCounts(val new: Int, val dueToday: Int, val overdue: Int)

fun reviewCounts(cards: Iterable<ScheduledCard>, today: LocalDate, zone: ZoneId): ReviewCounts {
    var new = 0
    var dueToday = 0
    var overdue = 0
    cards.forEach { card ->
        when {
            card.grade == null -> new++
            card.dueDate(zone) == today -> dueToday++
            card.dueDate(zone) < today -> overdue++
        }
    }
    return ReviewCounts(new, dueToday, overdue)
}

fun learnedPercent(learned: Int, total: Int): Int = if (total > 0) (learned * 100.0 / total).roundToInt() else 0

fun dailyStudyTarget(remaining: Int, today: LocalDate, target: LocalDate): Int? {
    if (target < today) return null
    val days = ChronoUnit.DAYS.between(today, target).coerceAtLeast(1L)
    return ((remaining + days - 1L) / days).toInt()
}
