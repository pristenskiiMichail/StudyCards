package ru.uk01.studycards.data.demo

import java.time.LocalDate
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.library.DeckPreview
import ru.uk01.studycards.domain.library.PlannedReview
import ru.uk01.studycards.domain.library.StudyHome
import ru.uk01.studycards.domain.library.StudyHomeRepository
import ru.uk01.studycards.domain.library.Subject

class DemoStudyHomeRepository : StudyHomeRepository {
    override fun load(referenceDate: LocalDate): StudyHome = StudyHome(
        decks = listOf(
            demoDeck(1, "Основы Kotlin", Subject.PROGRAMMING, kotlinPreview),
            demoDeck(2, "SQL и базы данных", Subject.DATABASES, databasesPreview),
            demoDeck(3, "Чистая архитектура", Subject.ARCHITECTURE, architecturePreview),
            demoDeck(4, "Английский для IT", Subject.ENGLISH, englishPreview)
        ),
        reviews = listOf(
            PlannedReview(referenceDate, deckId = 1, cardCount = 8),
            PlannedReview(referenceDate, deckId = 2, cardCount = 4),
            PlannedReview(referenceDate.plusDays(1), deckId = 3, cardCount = 6),
            PlannedReview(referenceDate.plusDays(3), deckId = 4, cardCount = 5)
        )
    )

    private fun demoDeck(id: Long, title: String, subject: Subject, preview: DeckPreview) =
        Deck(id, title, subject, preview.cards.size, preview.questions.size, preview)
}
