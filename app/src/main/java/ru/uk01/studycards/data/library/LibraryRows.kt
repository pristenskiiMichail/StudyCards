package ru.uk01.studycards.data.library

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.ForeignKey.Companion.CASCADE
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "decks", indices = [Index(value = ["creation_key"], unique = true)])
internal data class DeckRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "creation_key") val creationKey: String,
    val title: String,
    @ColumnInfo(name = "subject_name") val subject: String,
    val topic: String,
    val description: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    val icon: String?,
    @ColumnInfo(defaultValue = "0") val archived: Boolean = false
)

@Entity(
    tableName = "cards",
    primaryKeys = ["deck_id", "position"],
    foreignKeys = [ForeignKey(entity = DeckRow::class, parentColumns = ["id"], childColumns = ["deck_id"], onDelete = CASCADE)],
    indices = [Index(value = ["creation_key"], unique = true)]
)
internal data class CardRow(
    @ColumnInfo(name = "deck_id") val deckId: Long,
    val position: Int,
    val term: String,
    val definition: String,
    @ColumnInfo(defaultValue = "''") val explanation: String,
    @ColumnInfo(name = "creation_key") val creationKey: String?,
    @ColumnInfo(defaultValue = "''") val note: String,
    @ColumnInfo(defaultValue = "''") val category: String,
    @ColumnInfo(defaultValue = "0") val favorite: Boolean = false,
    @ColumnInfo(name = "external_id") val externalId: String? = null
)

@Entity(
    tableName = "questions",
    primaryKeys = ["deck_id", "position"],
    foreignKeys = [ForeignKey(entity = DeckRow::class, parentColumns = ["id"], childColumns = ["deck_id"], onDelete = CASCADE)],
    indices = [Index(value = ["creation_key"], unique = true)]
)
internal data class QuestionRow(
    @ColumnInfo(name = "deck_id") val deckId: Long,
    val position: Int,
    val prompt: String,
    val explanation: String,
    val points: Int,
    val difficulty: String,
    @ColumnInfo(name = "creation_key") val creationKey: String,
    @ColumnInfo(defaultValue = "'SINGLE'") val type: String,
    @ColumnInfo(defaultValue = "''") val code: String,
    @ColumnInfo(name = "external_id") val externalId: String? = null
)

@Entity(
    tableName = "question_options",
    primaryKeys = ["deck_id", "question_position", "option_index"],
    foreignKeys = [
        ForeignKey(
            entity = QuestionRow::class,
            parentColumns = ["deck_id", "position"],
            childColumns = ["deck_id", "question_position"],
            onDelete = CASCADE
        )
    ]
)
internal data class QuestionOptionRow(
    @ColumnInfo(name = "deck_id") val deckId: Long,
    @ColumnInfo(name = "question_position") val questionPosition: Int,
    @ColumnInfo(name = "option_index") val optionIndex: Int,
    @ColumnInfo(name = "option_text") val optionText: String,
    @ColumnInfo(name = "is_correct") val isCorrect: Boolean?
)

@Entity(
    tableName = "card_links",
    primaryKeys = ["first_deck", "first_card", "second_deck", "second_card"],
    foreignKeys = [
        ForeignKey(entity = CardRow::class, parentColumns = ["deck_id", "position"],
            childColumns = ["first_deck", "first_card"], onDelete = CASCADE),
        ForeignKey(entity = CardRow::class, parentColumns = ["deck_id", "position"],
            childColumns = ["second_deck", "second_card"], onDelete = CASCADE)
    ],
    indices = [Index(value = ["second_deck", "second_card"])]
)
internal data class CardLinkRow(
    @ColumnInfo(name = "first_deck") val firstDeck: Long,
    @ColumnInfo(name = "first_card") val firstCard: Int,
    @ColumnInfo(name = "second_deck") val secondDeck: Long,
    @ColumnInfo(name = "second_card") val secondCard: Int
)

@Entity(
    tableName = "position_counters",
    primaryKeys = ["deck_id", "kind"],
    foreignKeys = [ForeignKey(entity = DeckRow::class, parentColumns = ["id"], childColumns = ["deck_id"], onDelete = CASCADE)]
)
internal data class PositionCounterRow(
    @ColumnInfo(name = "deck_id") val deckId: Long,
    val kind: String,
    @ColumnInfo(name = "next_position") val nextPosition: Int
)

@Entity(
    tableName = "last_import",
    foreignKeys = [ForeignKey(entity = DeckRow::class, parentColumns = ["id"], childColumns = ["deck_id"], onDelete = CASCADE)],
    indices = [Index(value = ["deck_id"])]
)
internal data class LastImportRow(
    @PrimaryKey val singleton: Int = 1,
    @ColumnInfo(name = "deck_id") val deckId: Long
)

@Entity(tableName = "photo_operations")
internal data class PhotoOperationRow(@PrimaryKey @ColumnInfo(name = "operation_id") val id: String)
