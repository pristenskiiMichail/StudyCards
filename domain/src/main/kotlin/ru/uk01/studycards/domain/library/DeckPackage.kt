package ru.uk01.studycards.domain.library

import ru.uk01.studycards.domain.test.TestQuestion

data class DeckPackage(
    val id: String,
    val draft: DeckDraft,
    val cards: List<Flashcard>,
    val questions: List<TestQuestion>,
    val links: List<Pair<Int, Int>>
) {
    init {
        require(id.isNotBlank())
        require(links.all { (a, b) -> a in cards.indices && b in cards.indices && a < b })
        require(links.distinct().size == links.size)
    }
}
