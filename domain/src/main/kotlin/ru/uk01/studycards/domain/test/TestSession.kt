package ru.uk01.studycards.domain.test

import java.io.Serializable
import java.util.UUID
import ru.uk01.studycards.domain.library.Deck

data class TestSettings(
    val count: Int,
    val minutes: Int? = null,
    val shuffleQuestions: Boolean = false,
    val shuffleAnswers: Boolean = false,
    val exam: Boolean = false
) : Serializable {
    init {
        require(count > 0)
        require(minutes == null || minutes > 0)
    }
}

data class SessionQuestion(
    val position: Int,
    val question: TestQuestion,
    val optionOrder: List<Int>
)

data class TestSession(
    val id: String,
    val deckId: Long,
    val deckTitle: String,
    val settings: TestSettings,
    val questions: List<SessionQuestion>,
    val answers: List<QuestionAnswer>,
    val position: Int = 0,
    val checked: Boolean = false,
    val elapsedMillis: Long = 0L,
    val finishedAt: Long? = null,
    val mistakesOnly: Boolean = false
) {
    val remainingMillis get() = settings.minutes?.let { (it * 60_000L - elapsedMillis).coerceAtLeast(0) }

    fun grade(): TestResult = TestResult(questions.mapIndexed { index, item ->
        GradedAnswer(item.position, item.question, answers[index])
    }, elapsedMillis)

    companion object {
        fun start(deck: Deck, settings: TestSettings, mistakes: Set<Int>? = null): TestSession {
            val eligible = deck.preview.questions.indices.filter { index ->
                mistakes == null || deck.questionPosition(index) in mistakes
            }
            require(!deck.archived && eligible.isNotEmpty())
            val order = if (settings.shuffleQuestions) eligible.shuffled() else eligible
            val questions = order.take(settings.count).map { index ->
                val question = deck.preview.questions[index]
                val options = question.choices.indices.toList()
                SessionQuestion(
                    deck.questionPosition(index), question,
                    if (settings.shuffleAnswers && question.type in setOf(QuestionType.SINGLE, QuestionType.MULTIPLE)) {
                        options.shuffled()
                    } else options
                )
            }
            return TestSession(
                UUID.randomUUID().toString(), deck.id, deck.title, settings, questions,
                List(questions.size) { QuestionAnswer() }, mistakesOnly = mistakes != null
            )
        }
    }
}

interface ActiveTestRepository {
    suspend fun load(): TestSession?
    suspend fun save(session: TestSession?)
}
