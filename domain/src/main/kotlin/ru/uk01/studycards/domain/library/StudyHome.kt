package ru.uk01.studycards.domain.library

import java.time.LocalDate
import ru.uk01.studycards.domain.test.TestQuestion

enum class Subject {
    PROGRAMMING, DATABASES, ARCHITECTURE, ENGLISH, OTHER
}

data class Deck(
    val id: Long,
    val title: String,
    val subject: Subject,
    val cardCount: Int,
    val questionCount: Int,
    val preview: DeckPreview = DeckPreview(),
    val subjectName: String = "",
    val topic: String = "",
    val description: String = "",
    val isLocal: Boolean = false,
    val archived: Boolean = false,
    val exchangeId: String = id.toString(),
    val updatedAt: Long = 0L,
    val icon: DeckIcon? = null
) {
    fun cardPosition(index: Int): Int = preview.cards[index].position.takeIf { it >= 0 } ?: index
    fun questionPosition(index: Int): Int = preview.questions[index].position.takeIf { it >= 0 } ?: index
    fun cardIndex(position: Int): Int = preview.cards.indices.firstOrNull { cardPosition(it) == position } ?: -1
    fun questionIndex(position: Int): Int = preview.questions.indices.firstOrNull { questionPosition(it) == position } ?: -1
}

enum class SamplePhoto { KEYBOARD }

data class Flashcard(
    val term: String,
    val definition: String,
    val photo: SamplePhoto? = null,
    val explanation: String = "",
    val note: String = "",
    val category: String = "",
    val favorite: Boolean = false,
    val position: Int = -1,
    val exchangeId: String = ""
)

data class DeckPreview(
    val cards: List<Flashcard> = emptyList(),
    val questions: List<TestQuestion> = emptyList()
)

data class PlannedReview(val date: LocalDate, val deckId: Long, val cardCount: Int)

data class StudyHome(
    val decks: List<Deck>,
    val reviews: List<PlannedReview>
)

fun interface StudyHomeRepository {
    fun load(referenceDate: LocalDate): StudyHome
}

class LoadStudyHome(private val repository: StudyHomeRepository) {
    operator fun invoke(today: LocalDate): StudyHome = repository.load(today)
}
