package ru.uk01.studycards.data.library

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

internal data class LocalCardKey(@ColumnInfo(name = "deck_id") val deckId: Long, val position: Int)

@Dao
internal interface LibraryDao {
    @Query("SELECT * FROM decks ORDER BY updated_at DESC, id DESC")
    fun decks(): List<DeckRow>

    @Query("SELECT * FROM decks WHERE id = :id")
    fun deck(id: Long): DeckRow?

    @Query("SELECT id FROM decks WHERE creation_key = :key")
    fun createdDeck(key: String): Long?

    @Query("SELECT EXISTS(SELECT 1 FROM decks WHERE id = :id)")
    fun deckExists(id: Long): Boolean

    @Insert
    fun insertDeck(deck: DeckRow): Long

    @Update
    fun updateDeck(deck: DeckRow): Int

    @Query("UPDATE decks SET archived = :archived WHERE id = :id")
    fun archiveDeck(id: Long, archived: Boolean): Int

    @Query("UPDATE decks SET updated_at = :updatedAt WHERE id = :id")
    fun touchDeck(id: Long, updatedAt: Long): Int

    @Query("DELETE FROM decks WHERE id = :id")
    fun deleteDeck(id: Long): Int

    @Query("SELECT * FROM cards ORDER BY deck_id, position")
    fun cards(): List<CardRow>

    @Query("SELECT deck_id, position FROM cards")
    fun cardKeys(): List<LocalCardKey>

    @Query("SELECT * FROM cards WHERE deck_id = :deckId ORDER BY position")
    fun cardsInDeck(deckId: Long): List<CardRow>

    @Query("SELECT EXISTS(SELECT 1 FROM cards WHERE deck_id = :deckId)")
    fun hasCards(deckId: Long): Boolean

    @Query("SELECT * FROM cards WHERE deck_id = :deckId AND position = :position")
    fun card(deckId: Long, position: Int): CardRow?

    @Query("SELECT position FROM cards WHERE deck_id = :deckId AND creation_key = :key")
    fun createdCard(deckId: Long, key: String): Int?

    @Insert
    fun insertCard(card: CardRow)

    @Update
    fun updateCard(card: CardRow): Int

    @Query("DELETE FROM cards WHERE deck_id = :deckId AND position = :position")
    fun deleteCard(deckId: Long, position: Int): Int

    @Query("UPDATE cards SET favorite = :favorite WHERE deck_id = :deckId AND position = :position")
    fun favorite(deckId: Long, position: Int, favorite: Boolean): Int

    @Query("SELECT * FROM questions ORDER BY deck_id, position")
    fun questions(): List<QuestionRow>

    @Query("SELECT * FROM questions WHERE deck_id = :deckId ORDER BY position")
    fun questionsInDeck(deckId: Long): List<QuestionRow>

    @Query("SELECT * FROM questions WHERE deck_id = :deckId AND position = :position")
    fun question(deckId: Long, position: Int): QuestionRow?

    @Query("SELECT position FROM questions WHERE deck_id = :deckId AND creation_key = :key")
    fun createdQuestion(deckId: Long, key: String): Int?

    @Insert
    fun insertQuestion(question: QuestionRow)

    @Update
    fun updateQuestion(question: QuestionRow): Int

    @Query("DELETE FROM questions WHERE deck_id = :deckId AND position = :position")
    fun deleteQuestion(deckId: Long, position: Int): Int

    @Query("SELECT * FROM question_options ORDER BY deck_id, question_position, option_index")
    fun questionOptions(): List<QuestionOptionRow>

    @Query("SELECT * FROM question_options WHERE deck_id = :deckId ORDER BY question_position, option_index")
    fun questionOptionsInDeck(deckId: Long): List<QuestionOptionRow>

    @Insert
    fun insertQuestionOptions(options: List<QuestionOptionRow>)

    @Query("DELETE FROM question_options WHERE deck_id = :deckId AND question_position = :position")
    fun deleteQuestionOptions(deckId: Long, position: Int)

    @Query("SELECT * FROM card_links")
    fun links(): List<CardLinkRow>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertLink(link: CardLinkRow)

    @Query("""
        DELETE FROM card_links
        WHERE first_deck = :firstDeck AND first_card = :firstCard
          AND second_deck = :secondDeck AND second_card = :secondCard
    """)
    fun deleteLink(firstDeck: Long, firstCard: Int, secondDeck: Long, secondCard: Int)

    @Query("SELECT next_position FROM position_counters WHERE deck_id = :deckId AND kind = :kind")
    fun nextPosition(deckId: Long, kind: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun setCounter(row: PositionCounterRow)

    @Query("SELECT deck_id FROM last_import WHERE singleton = 1")
    fun lastImportedDeck(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun setLastImport(row: LastImportRow)

    @Query("SELECT EXISTS(SELECT 1 FROM photo_operations WHERE operation_id = :key)")
    fun photoSaved(key: String): Boolean

    @Insert
    fun recordPhoto(row: PhotoOperationRow)
}
