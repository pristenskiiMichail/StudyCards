package ru.uk01.studycards.domain.test

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class AnswerOutcome { CORRECT, INCORRECT, SKIPPED }

data class QuestionAnswer(val selected: Set<Int> = emptySet(), val text: String = "") {
    fun label(question: TestQuestion): String = if (question.type == QuestionType.TEXT) text.trim()
        else question.choices.filterIndexed { index, _ -> index in selected }.joinToString(", ")
}

data class GradedAnswer(
    val questionIndex: Int,
    val question: TestQuestion,
    val answer: QuestionAnswer
) {
    init {
        require(answer.selected.all { it in question.choices.indices })
    }

    val outcome: AnswerOutcome
        get() = if (question.type == QuestionType.TEXT) {
            val value = answer.text.trim()
            when {
                value.isEmpty() -> AnswerOutcome.SKIPPED
                question.choices.any { it.equals(value, ignoreCase = true) } -> AnswerOutcome.CORRECT
                else -> AnswerOutcome.INCORRECT
            }
        } else when {
            answer.selected.isEmpty() -> AnswerOutcome.SKIPPED
            answer.selected == question.correctIndices -> AnswerOutcome.CORRECT
            else -> AnswerOutcome.INCORRECT
        }

    val points: BigDecimal get() = when {
        outcome == AnswerOutcome.CORRECT -> question.points.toBigDecimal()
        outcome == AnswerOutcome.SKIPPED || question.type != QuestionType.MULTIPLE -> BigDecimal.ZERO
        else -> {
            val right = answer.selected.count { it in question.correctIndices }
            val wrong = answer.selected.size - right
            (question.points * (right - wrong).coerceAtLeast(0)).toBigDecimal()
                .divide(question.correctIndices.size.toBigDecimal(), MathContext.DECIMAL128)
        }
    }
}

data class TestResult(val answers: List<GradedAnswer>, val durationMillis: Long = 0L) {
    val correctCount = answers.count { it.outcome == AnswerOutcome.CORRECT }
    val skippedCount = answers.count { it.outcome == AnswerOutcome.SKIPPED }
    val mistakes = answers.filter { it.outcome == AnswerOutcome.INCORRECT }
    val earnedPoints = answers.sumOf(GradedAnswer::points)
    val maximumPoints = answers.sumOf { it.question.points }
    val percentage = when {
        maximumPoints == 0 || earnedPoints.signum() == 0 -> 0
        correctCount == answers.size -> 100
        else -> earnedPoints.multiply(BigDecimal(100))
            .divide(maximumPoints.toBigDecimal(), 0, RoundingMode.HALF_UP).toInt().coerceIn(1, 99)
    }
}
