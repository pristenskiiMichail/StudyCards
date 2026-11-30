package ru.uk01.studycards.data.library

import android.content.Context
import android.util.Log
import java.io.File
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.uk01.studycards.data.exchange.ImportedDeck
import ru.uk01.studycards.data.media.LocalStudyPhotos
import ru.uk01.studycards.data.media.PhotoJournal
import ru.uk01.studycards.data.media.PhotoTarget
import ru.uk01.studycards.data.media.StudyPhotoSlot
import ru.uk01.studycards.data.review.ReviewDatabase
import ru.uk01.studycards.domain.library.AttachmentChange
import ru.uk01.studycards.domain.library.CardLink
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.library.DeckDraft
import ru.uk01.studycards.domain.library.DeckIcon
import ru.uk01.studycards.domain.library.DeckPreview
import ru.uk01.studycards.domain.library.DeckRepository
import ru.uk01.studycards.domain.library.Flashcard
import ru.uk01.studycards.domain.library.SavedDeckItem
import ru.uk01.studycards.domain.library.Subject
import ru.uk01.studycards.domain.library.normalized
import ru.uk01.studycards.domain.review.ReviewKey
import ru.uk01.studycards.domain.test.QuestionDifficulty
import ru.uk01.studycards.domain.test.QuestionType
import ru.uk01.studycards.domain.test.TestQuestion

internal const val LocalDeckIdOffset = 1_000_000L
internal val studyLibraryLock = ReentrantLock()

internal class LocalDeckRepository(context: Context) : DeckRepository {
    private val database = DeckDatabase.get(context)
    private val dao = database.library()
    private val schedules by lazy { ReviewDatabase.get(context).reviews() }
    private val photos = LocalStudyPhotos(context.applicationContext)
    private val journal = PhotoJournal(context.applicationContext, photos)

    private fun rowId(deckId: Long): Long = (deckId - LocalDeckIdOffset).also { require(it > 0) }

    override suspend fun archiveDeck(deckId: Long, archived: Boolean) = withContext(Dispatchers.IO) {
        check(dao.archiveDeck(rowId(deckId), archived) == 1)
    }

    override suspend fun deleteDeck(deckId: Long) = withContext(Dispatchers.IO) {
        studyLibraryLock.withLock {
            val id = rowId(deckId)
            recoverMedia()
            val marker = journal.beginDeletion(deckId)
            try {
                dao.deleteDeck(id)
            } finally {
                finishDeletion(marker)
            }
            Unit
        }
    }

    override suspend fun deleteItem(deckId: Long, position: Int, question: Boolean) = withContext(Dispatchers.IO) {
        studyLibraryLock.withLock {
            val id = rowId(deckId)
            recoverMedia()
            val target = if (question) PhotoTarget.QUESTION else PhotoTarget.CARD
            val marker = journal.beginDeletion(deckId, StudyPhotoSlot(deckId, target, position))
            try {
                if (question) dao.deleteQuestion(id, position) else dao.deleteCard(id, position)
            } finally {
                finishDeletion(marker)
            }
            Unit
        }
    }

    override suspend fun setFavorite(key: ReviewKey, favorite: Boolean) = withContext(Dispatchers.IO) {
        check(dao.favorite(rowId(key.deckId), key.cardIndex, favorite) == 1)
    }

    override suspend fun loadLinks(): List<CardLink> = withContext(Dispatchers.IO) {
        dao.links().map {
            CardLink(
                ReviewKey(it.firstDeck + LocalDeckIdOffset, it.firstCard),
                ReviewKey(it.secondDeck + LocalDeckIdOffset, it.secondCard)
            )
        }
    }

    override suspend fun setLink(link: CardLink, linked: Boolean) = withContext(Dispatchers.IO) {
        val (a, b) = link.ordered()
        val first = rowId(a.deckId)
        val second = rowId(b.deckId)
        if (linked) dao.insertLink(CardLinkRow(first, a.cardIndex, second, b.cardIndex))
        else dao.deleteLink(first, a.cardIndex, second, b.cardIndex)
    }

    override suspend fun loadDecks(): List<Deck> = withContext(Dispatchers.IO) {
        studyLibraryLock.withLock {
            recoverMedia()
            transaction {
                val cards = dao.cards().groupBy(CardRow::deckId)
                val questions = dao.questions().groupBy(QuestionRow::deckId)
                val options = dao.questionOptions().groupBy(QuestionOptionRow::deckId)
                dao.decks().map {
                    it.toDeck(cards[it.id].orEmpty(), questions[it.id].orEmpty(), options[it.id].orEmpty())
                }
            }
        }
    }

    suspend fun lastImportedId(): Long? = withContext(Dispatchers.IO) {
        dao.lastImportedDeck()?.plus(LocalDeckIdOffset)
    }

    suspend fun importDeck(preview: ImportedDeck): Deck = withContext(Dispatchers.IO) {
        studyLibraryLock.withLock { doImport(preview) }
    }

    private fun doImport(preview: ImportedDeck): Deck {
        val material = preview.material
        recoverMedia()
        var pending: Long? = null
        val newDeck = try {
            transaction {
                check(dao.createdDeck(material.id) == null) { "Набор с таким идентификатором уже существует." }
                val id = dao.insertDeck(material.draft.toRow(material.id))
                val publicId = id + LocalDeckIdOffset
                material.cards.forEachIndexed { index, card ->
                    dao.insertCard(card.toRow(id, index, creationKey = null, externalId = card.exchangeId))
                }
                material.questions.forEachIndexed { index, question ->
                    dao.insertQuestion(question.toRow(id, index, UUID.randomUUID().toString(), question.exchangeId))
                    dao.insertQuestionOptions(question.toOptionRows(id, index))
                }
                material.links.forEach { (first, second) ->
                    dao.insertLink(CardLinkRow(id, first, id, second))
                }
                dao.setCounter(PositionCounterRow(id, "cards", material.cards.size))
                dao.setCounter(PositionCounterRow(id, "questions", material.questions.size))
                if (preview.imageCount > 0) {
                    journal.beginImport(publicId)
                    pending = publicId
                }
                preview.cardImages.forEach { (index, file) -> photos.install(StudyPhotoSlot(publicId, PhotoTarget.CARD, index), file) }
                preview.questionImages.forEach { (index, file) -> photos.install(StudyPhotoSlot(publicId, PhotoTarget.QUESTION, index), file) }
                dao.setLastImport(LastImportRow(deckId = id))
                readDeck(id)
            }
        } catch (error: Exception) {
            pending?.let { id -> runCatching { journal.finishImport(id, committed = false) } }
            throw error
        }
        pending?.let { id -> runCatching { journal.finishImport(id, committed = true) } }
        return newDeck
    }

    override suspend fun saveDeck(deckId: Long?, operationId: String, draft: DeckDraft): Deck =
        withContext(Dispatchers.IO) {
            studyLibraryLock.withLock {
                val material = draft.normalized()
                recoverMedia()
                transaction {
                    val existingId = if (deckId == null) dao.createdDeck(operationId) else null
                    val savedId = when {
                        existingId != null -> existingId
                        deckId == null -> dao.insertDeck(material.toRow(operationId))
                        else -> {
                            val previous = checkNotNull(dao.deck(rowId(deckId)))
                            check(dao.updateDeck(
                                material.toRow(previous.creationKey).copy(id = previous.id, archived = previous.archived)
                            ) == 1)
                            previous.id
                        }
                    }
                    if (existingId == null && !dao.hasCards(savedId)) {
                        material.firstCard?.let { card ->
                            val position = allocatePosition(savedId, "cards")
                            dao.insertCard(card.toRow(savedId, position, creationKey = null))
                        }
                    }
                    readDeck(savedId)
                }
            }
        }

    override suspend fun saveCard(
        deckId: Long, index: Int?, operationId: String, draft: Flashcard, attachment: AttachmentChange
    ): SavedDeckItem {
        val card = draft.normalized()
        return saveItem(deckId, operationId, attachment, PhotoTarget.CARD) { localId ->
            val position = index ?: dao.createdCard(localId, operationId)
            if (position == null) {
                val next = allocatePosition(localId, "cards")
                dao.insertCard(card.toRow(localId, next, operationId))
                next
            } else {
                val previous = checkNotNull(dao.card(localId, position))
                val updated = card.toRow(localId, position, previous.creationKey, previous.externalId)
                check(dao.updateCard(updated.copy(favorite = previous.favorite)) == 1)
                position
            }
        }
    }

    override suspend fun saveQuestion(
        deckId: Long, index: Int?, operationId: String, draft: TestQuestion, attachment: AttachmentChange
    ): SavedDeckItem {
        val question = draft.normalized()
        return saveItem(deckId, operationId, attachment, PhotoTarget.QUESTION) { localId ->
            val existingPosition = index ?: dao.createdQuestion(localId, operationId)
            val position = if (existingPosition == null) {
                val next = allocatePosition(localId, "questions")
                dao.insertQuestion(question.toRow(localId, next, operationId))
                next
            } else {
                val previous = checkNotNull(dao.question(localId, existingPosition))
                check(dao.updateQuestion(
                    question.toRow(localId, existingPosition, previous.creationKey, previous.externalId)
                ) == 1)
                dao.deleteQuestionOptions(localId, existingPosition)
                existingPosition
            }
            dao.insertQuestionOptions(question.toOptionRows(localId, position))
            position
        }
    }

    private suspend fun saveItem(
        deckId: Long, operationId: String, attachment: AttachmentChange, target: PhotoTarget, write: (Long) -> Int
    ): SavedDeckItem = withContext(Dispatchers.IO) {
        studyLibraryLock.withLock {
            val localId = rowId(deckId)
            recoverMedia()
            val saved = try {
                transaction {
                    val position = write(localId)
                    check(dao.touchDeck(localId, System.currentTimeMillis()) == 1)
                    if (attachment != AttachmentChange.KEEP && !dao.photoSaved(operationId)) {
                        journal.apply(operationId, StudyPhotoSlot(deckId, target, position), attachment)
                        dao.recordPhoto(PhotoOperationRow(operationId))
                    }
                    val deck = readDeck(localId)
                    val displayIndex = if (target == PhotoTarget.CARD) deck.cardIndex(position) else deck.questionIndex(position)
                    SavedDeckItem(deck, displayIndex)
                }
            } catch (error: Exception) {
                if (attachment != AttachmentChange.KEEP) runCatching { journal.finish(operationId, committed = false) }
                throw error
            }
            if (attachment != AttachmentChange.KEEP) runCatching { journal.finish(operationId, committed = true) }
            saved
        }
    }

    private fun recoverMedia() {
        journal.recover(isSaved = dao::photoSaved, hasDeck = { dao.deckExists(rowId(it)) })
        journal.pendingDeletions().forEach(::finishDeletion)
    }

    private fun finishDeletion(marker: File) {
        try {
            journal.finishDeletion(
                marker,
                exists = { deckId, slot ->
                    val id = rowId(deckId)
                    when (slot?.target) {
                        null -> dao.deckExists(id)
                        PhotoTarget.CARD -> dao.card(id, slot.itemIndex) != null
                        PhotoTarget.QUESTION -> dao.question(id, slot.itemIndex) != null
                    }
                },
                forgetSchedule = { deckId, position ->
                    if (position == null) schedules.forgetDeck(deckId) else schedules.forgetCard(deckId, position)
                }
            )
        } catch (error: Exception) {
            Log.w("StudyCards", "Will retry cleanup for ${marker.name}", error)
        }
    }

    private fun <T> transaction(block: () -> T): T = database.runInTransaction(Callable { block() })

    private fun allocatePosition(id: Long, kind: String): Int {
        val next = dao.nextPosition(id, kind) ?: 0
        dao.setCounter(PositionCounterRow(id, kind, next + 1))
        return next
    }

    private fun readDeck(id: Long): Deck =
        checkNotNull(dao.deck(id)).toDeck(dao.cardsInDeck(id), dao.questionsInDeck(id), dao.questionOptionsInDeck(id))

    private fun DeckDraft.toRow(creationKey: String) = DeckRow(
        creationKey = creationKey, title = title, subject = subject, topic = topic, description = description,
        updatedAt = System.currentTimeMillis(), icon = icon?.id
    )

    private fun Flashcard.toRow(id: Long, position: Int, creationKey: String?, externalId: String? = null) = CardRow(
        id, position, term, definition, explanation, creationKey, note, category, externalId = externalId
    )

    private fun TestQuestion.toRow(id: Long, position: Int, creationKey: String, externalId: String? = null) = QuestionRow(
        id, position, prompt, explanation, points, difficulty.name, creationKey, type.name, code, externalId
    )

    private fun TestQuestion.toOptionRows(id: Long, position: Int): List<QuestionOptionRow> =
        choices.mapIndexed { index, text ->
            val isCorrect = if (type == QuestionType.TEXT) null else index in correctIndices
            QuestionOptionRow(id, position, index, text, isCorrect)
        }

    private fun DeckRow.toDeck(
        cards: List<CardRow>, questions: List<QuestionRow>, options: List<QuestionOptionRow>
    ): Deck {
        val optionsByQuestion = options.groupBy(QuestionOptionRow::questionPosition)
        return Deck(
            id = id + LocalDeckIdOffset, title = title, subject = Subject.OTHER,
            cardCount = cards.size, questionCount = questions.size,
            preview = DeckPreview(
                cards.map { it.toCard() },
                questions.map { it.toQuestion(optionsByQuestion[it.position].orEmpty()) }
            ),
            subjectName = subject, topic = topic, description = description, isLocal = true, archived = archived,
            exchangeId = creationKey, updatedAt = updatedAt, icon = DeckIcon.fromId(icon)
        )
    }

    private fun CardRow.toCard() = Flashcard(
        term, definition, explanation = explanation, note = note, category = category, favorite = favorite,
        position = position, exchangeId = (externalId ?: creationKey).orEmpty()
    )

    private fun QuestionRow.toQuestion(options: List<QuestionOptionRow>): TestQuestion {
        val correctIndices = options.mapIndexedNotNull { index, option ->
            index.takeIf { option.isCorrect == true }
        }.toSet()
        return TestQuestion(
            prompt = prompt, choices = options.map(QuestionOptionRow::optionText),
            correctIndex = correctIndices.firstOrNull() ?: -1, explanation = explanation, points = points,
            difficulty = QuestionDifficulty.valueOf(difficulty), type = QuestionType.valueOf(type),
            correctIndices = correctIndices, code = code, position = position, exchangeId = externalId ?: creationKey
        )
    }
}
