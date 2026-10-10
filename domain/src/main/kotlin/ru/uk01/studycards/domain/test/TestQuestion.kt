package ru.uk01.studycards.domain.test

import ru.uk01.studycards.domain.library.SamplePhoto

enum class QuestionDifficulty(val label: String) {
    EASY("Лёгкий"), MEDIUM("Средний"), HARD("Сложный")
}

enum class QuestionType(val label: String) {
    SINGLE("Один ответ"), MULTIPLE("Несколько ответов"), BOOLEAN("Верно / неверно"), TEXT("Ввод текста")
}

val booleanChoices = listOf("Верно", "Неверно")

data class TestQuestion(
    val prompt: String,
    val choices: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val photo: SamplePhoto? = null,
    val points: Int = 1,
    val difficulty: QuestionDifficulty = QuestionDifficulty.MEDIUM,
    val type: QuestionType = QuestionType.SINGLE,
    val correctIndices: Set<Int> = if (type == QuestionType.TEXT) emptySet() else setOf(correctIndex),
    val code: String = "",
    val position: Int = -1,
    val exchangeId: String = ""
) {
    init {
        require(points in 1..100)
        require(correctIndices.all { it in choices.indices })
        require(when (type) {
            QuestionType.SINGLE -> choices.size >= 2 && correctIndices.size == 1
            QuestionType.MULTIPLE -> choices.size >= 2 && correctIndices.size >= 2
            QuestionType.BOOLEAN -> choices == booleanChoices && correctIndices.size == 1
            QuestionType.TEXT -> choices.isNotEmpty() && correctIndices.isEmpty()
        })
    }

    val answerLabel: String get() = if (type == QuestionType.TEXT) choices.joinToString(" / ")
        else choices.filterIndexed { index, _ -> index in correctIndices }.joinToString(", ")
}
