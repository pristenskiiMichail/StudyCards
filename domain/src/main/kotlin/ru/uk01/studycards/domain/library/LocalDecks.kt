package ru.uk01.studycards.domain.library

import ru.uk01.studycards.domain.review.ReviewKey
import ru.uk01.studycards.domain.test.TestQuestion

data class DeckDraft(
    val title: String,
    val subject: String,
    val topic: String,
    val description: String,
    val firstCard: Flashcard? = null,
    val icon: DeckIcon? = null
) {
    fun normalized(): DeckDraft {
        val card = firstCard?.normalized()
        val draft = copy(
            title = title.trim(), subject = subject.trim(), topic = topic.trim(),
            description = description.trim(), firstCard = card
        )
        require(draft.title.isNotEmpty())
        return draft
    }
}

fun Flashcard.normalized(): Flashcard {
    val card = copy(
        term = term.trim(), definition = definition.trim(), explanation = explanation.trim(),
        note = note.trim(), category = category.trim()
    )
    require(card.term.isNotEmpty() && card.definition.isNotEmpty())
    return card
}

fun TestQuestion.normalized(): TestQuestion {
    val question = copy(
        prompt = prompt.trim(), choices = choices.map(String::trim),
        explanation = explanation.trim(), code = code.trim()
    )
    require(question.prompt.isNotEmpty())
    require(question.choices.all(String::isNotEmpty))
    require(question.choices.map(String::lowercase).toSet().size == question.choices.size)
    return question
}

data class SavedDeckItem(val deck: Deck, val index: Int)

enum class AttachmentChange { KEEP, REPLACE, REMOVE }

data class CardLink(val first: ReviewKey, val second: ReviewKey) {
    init { require(first != second) }
    fun other(key: ReviewKey): ReviewKey? = when (key) {
        first -> second
        second -> first
        else -> null
    }

    fun ordered(): CardLink = if (compareValuesBy(first, second, ReviewKey::deckId, ReviewKey::cardIndex) < 0) this
        else CardLink(second, first)
}

interface DeckRepository {
    suspend fun loadDecks(): List<Deck>
    suspend fun saveDeck(deckId: Long?, operationId: String, draft: DeckDraft): Deck
    suspend fun saveCard(
        deckId: Long, index: Int?, operationId: String, draft: Flashcard, attachment: AttachmentChange = AttachmentChange.KEEP
    ): SavedDeckItem
    suspend fun saveQuestion(
        deckId: Long, index: Int?, operationId: String, draft: TestQuestion, attachment: AttachmentChange = AttachmentChange.KEEP
    ): SavedDeckItem
    suspend fun archiveDeck(deckId: Long, archived: Boolean)
    suspend fun deleteDeck(deckId: Long)
    suspend fun deleteItem(deckId: Long, position: Int, question: Boolean)
    suspend fun setFavorite(key: ReviewKey, favorite: Boolean)
    suspend fun loadLinks(): List<CardLink>
    suspend fun setLink(link: CardLink, linked: Boolean)
}
