package ru.uk01.studycards.data.library

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.UUID
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import ru.uk01.studycards.data.exchange.ImportedDeck
import ru.uk01.studycards.data.media.LocalStudyPhotos
import ru.uk01.studycards.data.media.PhotoJournal
import ru.uk01.studycards.data.media.PhotoTarget
import ru.uk01.studycards.data.media.StudyPhotoSlot
import ru.uk01.studycards.domain.library.CardLink
import ru.uk01.studycards.domain.library.AttachmentChange
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.library.DeckDraft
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

private const val LocalDeckIdOffset = 1_000_000L
private val mediaWrites = ReentrantLock()

internal class LocalDeckRepository(context: Context) : DeckRepository {
    private val database = DeckDatabase(context.applicationContext)
    private val photos = LocalStudyPhotos(context.applicationContext)
    private val journal = PhotoJournal(context.applicationContext, photos)

    private fun rowId(deckId: Long): Long = (deckId - LocalDeckIdOffset).also { require(it > 0) }

    override suspend fun archiveDeck(deckId: Long, archived: Boolean) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply { put("archived", archived) }
        check(database.writableDatabase.update("decks", values, "id = ?", arrayOf(rowId(deckId).toString())) == 1)
    }

    override suspend fun deleteDeck(deckId: Long) = withContext(Dispatchers.IO) {
        check(database.writableDatabase.delete("decks", "id = ?", arrayOf(rowId(deckId).toString())) == 1)
        runCatching { photos.removeDeck(deckId) }
        Unit
    }

    override suspend fun deleteItem(deckId: Long, position: Int, question: Boolean) = withContext(Dispatchers.IO) {
        val db = database.writableDatabase
        val table = if (question) "questions" else "cards"
        check(db.delete(table, "deck_id = ? AND position = ?", arrayOf(rowId(deckId).toString(), position.toString())) == 1)
        val target = if (question) PhotoTarget.QUESTION else PhotoTarget.CARD
        runCatching { photos.remove(StudyPhotoSlot(deckId, target, position)) }
        Unit
    }

    override suspend fun setFavorite(key: ReviewKey, favorite: Boolean) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply { put("favorite", favorite) }
        check(database.writableDatabase.update(
            "cards", values, "deck_id = ? AND position = ?",
            arrayOf(rowId(key.deckId).toString(), key.cardIndex.toString())
        ) == 1)
    }

    override suspend fun loadLinks(): List<CardLink> = withContext(Dispatchers.IO) {
        database.readableDatabase.rawQuery("SELECT first_deck, first_card, second_deck, second_card FROM card_links", null)
            .use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(
                        CardLink(
                            ReviewKey(cursor.getLong(0) + LocalDeckIdOffset, cursor.getInt(1)),
                            ReviewKey(cursor.getLong(2) + LocalDeckIdOffset, cursor.getInt(3))
                        )
                    )
                }
            }
    }

    override suspend fun setLink(link: CardLink, linked: Boolean) = withContext(Dispatchers.IO) {
        val pair = link.ordered()
        val first = rowId(pair.first.deckId)
        val second = rowId(pair.second.deckId)
        val db = database.writableDatabase
        if (linked) {
            db.execSQL(
                "INSERT OR IGNORE INTO card_links VALUES (?, ?, ?, ?)",
                arrayOf(first, pair.first.cardIndex, second, pair.second.cardIndex)
            )
        } else {
            db.execSQL(
                "DELETE FROM card_links WHERE first_deck = ? AND first_card = ? AND second_deck = ? AND second_card = ?",
                arrayOf(first, pair.first.cardIndex, second, pair.second.cardIndex)
            )
        }
    }

    override suspend fun loadDecks(): List<Deck> = withContext(Dispatchers.IO) {
        mediaWrites.withLock {
            database.readableDatabase.also(::recoverMedia).readDecks()
        }
    }

    suspend fun lastImportedId(): Long? = withContext(Dispatchers.IO) {
        database.readableDatabase.rawQuery("SELECT deck_id FROM last_import", null).use {
            if (it.moveToFirst()) it.getLong(0) + LocalDeckIdOffset else null
        }
    }

    suspend fun importDeck(preview: ImportedDeck): Deck = withContext(Dispatchers.IO) {
        mediaWrites.withLock { doImport(preview) }
    }

    private fun doImport(preview: ImportedDeck): Deck {
        val material = preview.material
        val db = database.writableDatabase.also(::recoverMedia)
        var pending: Long? = null
        val newDeck = try {
            db.inTransaction {
                check(db.createdId(material.id) == null) { "Набор с таким идентификатором уже существует." }
                val id = db.insertOrThrow("decks", null, material.draft.values().apply { put("creation_key", material.id) })
                val publicId = id + LocalDeckIdOffset
                material.cards.forEachIndexed { index, card ->
                    db.insertOrThrow("cards", null, card.values().apply {
                        put("deck_id", id)
                        put("position", index)
                        put("external_id", card.exchangeId)
                    })
                }
                material.questions.forEachIndexed { index, question ->
                    db.insertOrThrow("questions", null, question.values().apply {
                        put("deck_id", id)
                        put("position", index)
                        put("creation_key", UUID.randomUUID().toString())
                        put("external_id", question.exchangeId)
                    })
                }
                material.links.forEach { (first, second) ->
                    db.execSQL("INSERT INTO card_links VALUES (?, ?, ?, ?)", arrayOf(id, first, id, second))
                }
                db.execSQL("INSERT INTO position_counters VALUES (?, 'cards', ?)", arrayOf(id, material.cards.size))
                db.execSQL("INSERT INTO position_counters VALUES (?, 'questions', ?)", arrayOf(id, material.questions.size))
                if (preview.imageCount > 0) {
                    journal.beginImport(publicId)
                    pending = publicId
                }
                preview.cardImages.forEach { (index, file) -> photos.install(StudyPhotoSlot(publicId, PhotoTarget.CARD, index), file) }
                preview.questionImages.forEach { (index, file) -> photos.install(StudyPhotoSlot(publicId, PhotoTarget.QUESTION, index), file) }
                db.execSQL("INSERT OR REPLACE INTO last_import VALUES (1, ?)", arrayOf(id))
                db.readDecks(id).single()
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
            mediaWrites.withLock {
                val material = draft.normalized()
                val db = database.writableDatabase.also(::recoverMedia)
                db.inTransaction {
                    val existingId = if (deckId == null) db.createdId(operationId) else null
                    val savedId = when {
                        existingId != null -> existingId
                        deckId == null -> db.insertOrThrow("decks", null, material.values().apply {
                            put("creation_key", operationId)
                        })
                        else -> {
                            val id = deckId - LocalDeckIdOffset
                            check(id > 0 && db.update("decks", material.values(), "id = ?", arrayOf(id.toString())) == 1)
                            id
                        }
                    }
                    if (existingId == null && !db.hasCards(savedId)) {
                        material.firstCard?.let { card ->
                            val values = card.values().apply {
                                put("deck_id", savedId)
                                put("position", db.allocatePosition(savedId, "cards"))
                            }
                            db.insertOrThrow("cards", null, values)
                        }
                    }
                    db.readDecks(savedId).single()
                }
            }
        }

    override suspend fun saveCard(
        deckId: Long, index: Int?, operationId: String, draft: Flashcard, attachment: AttachmentChange
    ): SavedDeckItem = saveItem("cards", deckId, index, operationId, draft.normalized().values(), attachment)

    override suspend fun saveQuestion(
        deckId: Long, index: Int?, operationId: String, draft: TestQuestion, attachment: AttachmentChange
    ): SavedDeckItem = saveItem("questions", deckId, index, operationId, draft.normalized().values(), attachment)

    private suspend fun saveItem(
        table: String, deckId: Long, index: Int?, operationId: String, values: ContentValues, attachment: AttachmentChange
    ): SavedDeckItem = withContext(Dispatchers.IO) {
        mediaWrites.withLock {
            val localId = rowId(deckId)
            val db = database.writableDatabase.also(::recoverMedia)
            val saved = try {
                db.inTransaction {
                    val knownPosition = index ?: db.createdPosition(table, localId, operationId)
                    val position = if (knownPosition != null) {
                        val count = db.update(
                            table, values, "deck_id = ? AND position = ?",
                            arrayOf(localId.toString(), knownPosition.toString())
                        )
                        check(count == 1)
                        knownPosition
                    } else {
                        val nextPosition = db.allocatePosition(localId, table)
                        db.insertOrThrow(table, null, values.apply {
                            put("deck_id", localId)
                            put("position", nextPosition)
                            put("creation_key", operationId)
                        })
                        nextPosition
                    }
                    val stamp = ContentValues().apply { put("updated_at", System.currentTimeMillis()) }
                    check(db.update("decks", stamp, "id = ?", arrayOf(localId.toString())) == 1)
                    if (attachment != AttachmentChange.KEEP && !db.mediaSaved(operationId)) {
                        val target = if (table == "cards") PhotoTarget.CARD else PhotoTarget.QUESTION
                        journal.apply(operationId, StudyPhotoSlot(deckId, target, position), attachment)
                        db.execSQL("INSERT INTO photo_operations VALUES (?)", arrayOf(operationId))
                    }
                    val deck = db.readDecks(localId).single()
                    val displayIndex = if (table == "cards") deck.cardIndex(position) else deck.questionIndex(position)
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

    private fun recoverMedia(db: SQLiteDatabase) = journal.recover(isSaved = { db.mediaSaved(it) }, hasDeck = { deckId ->
        db.rawQuery("SELECT 1 FROM decks WHERE id = ?", arrayOf(rowId(deckId).toString())).use { it.moveToFirst() }
    })

    private fun SQLiteDatabase.mediaSaved(key: String): Boolean =
        rawQuery("SELECT 1 FROM photo_operations WHERE operation_id = ?", arrayOf(key)).use { it.moveToFirst() }

    private inline fun <T> SQLiteDatabase.inTransaction(block: () -> T): T {
        beginTransaction()
        try {
            return block().also { setTransactionSuccessful() }
        } finally {
            endTransaction()
        }
    }

    private fun SQLiteDatabase.createdPosition(table: String, id: Long, key: String): Int? =
        rawQuery(
            "SELECT position FROM $table WHERE deck_id = ? AND creation_key = ?",
            arrayOf(id.toString(), key)
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else null }

    private fun Flashcard.values() = ContentValues().apply {
        put("term", term)
        put("definition", definition)
        put("explanation", explanation)
        put("note", note)
        put("category", category)
    }

    private fun TestQuestion.values() = ContentValues().apply {
        put("prompt", prompt)
        put("choices", JSONArray(choices).toString())
        put("correct_index", correctIndex)
        put("explanation", explanation)
        put("points", points)
        put("difficulty", difficulty.name)
        put("type", type.name)
        put("correct_indices", JSONArray(correctIndices.sorted()).toString())
        put("code", code)
    }

    private fun SQLiteDatabase.createdId(key: String): Long? =
        rawQuery("SELECT id FROM decks WHERE creation_key = ?", arrayOf(key)).use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else null
        }

    private fun SQLiteDatabase.hasCards(id: Long): Boolean =
        rawQuery("SELECT 1 FROM cards WHERE deck_id = ? LIMIT 1", arrayOf(id.toString())).use {
            it.moveToFirst()
        }

    private fun SQLiteDatabase.allocatePosition(id: Long, table: String): Int {
        val next = rawQuery(
            "SELECT next_position FROM position_counters WHERE deck_id = ? AND kind = ?",
            arrayOf(id.toString(), table)
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
        execSQL(
            "INSERT OR REPLACE INTO position_counters (deck_id, kind, next_position) VALUES (?, ?, ?)",
            arrayOf(id, table, next + 1)
        )
        return next
    }

    private fun DeckDraft.values() = ContentValues().apply {
        put("title", title)
        put("subject_name", subject)
        put("topic", topic)
        put("description", description)
        put("updated_at", System.currentTimeMillis())
    }

    private fun SQLiteDatabase.readDecks(id: Long? = null): List<Deck> {
        val arguments = id?.let { arrayOf(it.toString()) }
        val itemWhere = if (id == null) "" else "WHERE deck_id = ?"
        val deckWhere = if (id == null) "" else "WHERE id = ?"
        val cardsByDeck = mutableMapOf<Long, MutableList<Flashcard>>()
        rawQuery(
            """
                SELECT deck_id, term, definition, explanation, note, category, favorite, position, COALESCE(external_id, creation_key)
                FROM cards $itemWhere ORDER BY deck_id, position
            """.trimIndent(), arguments
        ).use { cursor ->
            while (cursor.moveToNext()) {
                cardsByDeck.getOrPut(cursor.getLong(0)) { mutableListOf() }
                    .add(Flashcard(
                        cursor.getString(1), cursor.getString(2), explanation = cursor.getString(3),
                        note = cursor.getString(4), category = cursor.getString(5), favorite = cursor.getInt(6) != 0,
                        position = cursor.getInt(7), exchangeId = cursor.getString(8).orEmpty()
                    ))
            }
        }
        val questionsByDeck = mutableMapOf<Long, MutableList<TestQuestion>>()
        rawQuery(
            """
                SELECT deck_id, prompt, choices, correct_index, explanation, points, difficulty,
                       type, correct_indices, code, position, COALESCE(external_id, creation_key)
                FROM questions $itemWhere ORDER BY deck_id, position
            """.trimIndent(),
            arguments
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val choices = JSONArray(cursor.getString(2))
                val correctness = cursor.getString(8)?.let(::JSONArray)
                questionsByDeck.getOrPut(cursor.getLong(0)) { mutableListOf() }.add(
                    TestQuestion(
                        prompt = cursor.getString(1),
                        choices = List(choices.length(), choices::getString),
                        correctIndex = cursor.getInt(3),
                        explanation = cursor.getString(4),
                        points = cursor.getInt(5),
                        difficulty = QuestionDifficulty.valueOf(cursor.getString(6)),
                        type = QuestionType.valueOf(cursor.getString(7)),
                        correctIndices = correctness?.let { List(it.length(), it::getInt).toSet() } ?: setOf(cursor.getInt(3)),
                        code = cursor.getString(9), position = cursor.getInt(10), exchangeId = cursor.getString(11).orEmpty()
                    )
                )
            }
        }
        return rawQuery(
            """
                SELECT id, title, subject_name, topic, description, archived, creation_key, updated_at
                FROM decks $deckWhere ORDER BY updated_at DESC, id DESC
            """.trimIndent(),
            arguments
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val storedId = cursor.getLong(0)
                    val cards = cardsByDeck[storedId].orEmpty()
                    val questions = questionsByDeck[storedId].orEmpty()
                    add(
                        Deck(
                            id = storedId + LocalDeckIdOffset,
                            title = cursor.getString(1), subject = Subject.OTHER,
                            cardCount = cards.size, questionCount = questions.size, preview = DeckPreview(cards, questions),
                            subjectName = cursor.getString(2), topic = cursor.getString(3),
                            description = cursor.getString(4), isLocal = true, archived = cursor.getInt(5) != 0,
                            exchangeId = cursor.getString(6), updatedAt = cursor.getLong(7)
                        )
                    )
                }
            }
        }
    }
}

private class DeckDatabase(context: Context) : SQLiteOpenHelper(context, "study-decks.db", null, 5) {
    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
                CREATE TABLE decks (
                  id INTEGER PRIMARY KEY AUTOINCREMENT,
                  creation_key TEXT NOT NULL UNIQUE,
                  title TEXT NOT NULL,
                  subject_name TEXT NOT NULL,
                  topic TEXT NOT NULL,
                  description TEXT NOT NULL,
                  updated_at INTEGER NOT NULL
                )
            """.trimIndent()
        )
        db.execSQL(
            """
                CREATE TABLE cards (
                  deck_id INTEGER NOT NULL REFERENCES decks(id) ON DELETE CASCADE,
                  position INTEGER NOT NULL,
                  term TEXT NOT NULL,
                  definition TEXT NOT NULL,
                  explanation TEXT NOT NULL DEFAULT '',
                  creation_key TEXT,
                  PRIMARY KEY (deck_id, position)
                )
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX card_creation_key ON cards(creation_key)")
        createQuestions(db)
        addLibraryFields(db)
        createPhotoOperations(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE cards ADD COLUMN explanation TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE cards ADD COLUMN creation_key TEXT")
            db.execSQL("CREATE UNIQUE INDEX card_creation_key ON cards(creation_key)")
        }
        if (oldVersion < 3) createQuestions(db)
        if (oldVersion < 4) addLibraryFields(db)
        if (oldVersion < 5) createPhotoOperations(db)
    }

    private fun createPhotoOperations(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE photo_operations (operation_id TEXT PRIMARY KEY NOT NULL)")
    }

    private fun addLibraryFields(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE decks ADD COLUMN archived INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE cards ADD COLUMN note TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE cards ADD COLUMN category TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE cards ADD COLUMN favorite INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE cards ADD COLUMN external_id TEXT")
        db.execSQL("ALTER TABLE questions ADD COLUMN type TEXT NOT NULL DEFAULT 'SINGLE'")
        db.execSQL("ALTER TABLE questions ADD COLUMN correct_indices TEXT")
        db.execSQL("ALTER TABLE questions ADD COLUMN code TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE questions ADD COLUMN external_id TEXT")
        db.execSQL(
            """
                CREATE TABLE card_links (
                  first_deck INTEGER NOT NULL,
                  first_card INTEGER NOT NULL,
                  second_deck INTEGER NOT NULL,
                  second_card INTEGER NOT NULL,
                  PRIMARY KEY (first_deck, first_card, second_deck, second_card),
                  FOREIGN KEY(first_deck, first_card) REFERENCES cards(deck_id, position) ON DELETE CASCADE,
                  FOREIGN KEY(second_deck, second_card) REFERENCES cards(deck_id, position) ON DELETE CASCADE
                )
            """.trimIndent()
        )
        db.execSQL(
            """
                CREATE TABLE position_counters (
                  deck_id INTEGER NOT NULL REFERENCES decks(id) ON DELETE CASCADE,
                  kind TEXT NOT NULL,
                  next_position INTEGER NOT NULL,
                  PRIMARY KEY (deck_id, kind)
                )
            """.trimIndent()
        )
        db.execSQL(
            """
                CREATE TABLE last_import (
                  singleton INTEGER PRIMARY KEY CHECK(singleton = 1),
                  deck_id INTEGER NOT NULL REFERENCES decks(id) ON DELETE CASCADE
                )
            """.trimIndent()
        )
        listOf("cards", "questions").forEach { table ->
            db.execSQL(
                "INSERT INTO position_counters SELECT deck_id, ?, MAX(position) + 1 FROM $table GROUP BY deck_id", arrayOf(table)
            )
        }
    }

    private fun createQuestions(db: SQLiteDatabase) {
        db.execSQL(
            """
                CREATE TABLE questions (
                  deck_id INTEGER NOT NULL REFERENCES decks(id) ON DELETE CASCADE,
                  position INTEGER NOT NULL,
                  prompt TEXT NOT NULL,
                  choices TEXT NOT NULL,
                  correct_index INTEGER NOT NULL,
                  explanation TEXT NOT NULL,
                  points INTEGER NOT NULL CHECK (points BETWEEN 1 AND 100),
                  difficulty TEXT NOT NULL,
                  creation_key TEXT NOT NULL UNIQUE,
                  PRIMARY KEY (deck_id, position)
                )
            """.trimIndent()
        )
    }
}
