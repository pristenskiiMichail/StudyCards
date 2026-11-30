package ru.uk01.studycards.data.library

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import org.json.JSONArray

internal val deckMigrations = arrayOf(
    migration(1) { db ->
        db.execSQL("ALTER TABLE cards ADD COLUMN explanation TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE cards ADD COLUMN creation_key TEXT")
        db.execSQL("CREATE UNIQUE INDEX card_creation_key ON cards(creation_key)")
    },
    migration(2, ::createQuestions),
    migration(3, ::addLibraryFields),
    migration(4) { it.execSQL("CREATE TABLE photo_operations (operation_id TEXT PRIMARY KEY NOT NULL)") },
    migration(5) { it.execSQL("ALTER TABLE decks ADD COLUMN icon TEXT") },
    migration(6, ::adoptRoomSchema),
    migration(7, ::normalizeQuestionOptions)
)

private fun migration(from: Int, update: (SupportSQLiteDatabase) -> Unit): Migration =
    object : Migration(from, from + 1) {
        override fun migrate(db: SupportSQLiteDatabase) = update(db)
    }

private fun normalizeQuestionOptions(db: SupportSQLiteDatabase) {
    db.execSQL("ALTER TABLE questions RENAME TO legacy_questions")
    db.execSQL("""
        CREATE TABLE questions (
            deck_id INTEGER NOT NULL, position INTEGER NOT NULL, prompt TEXT NOT NULL, explanation TEXT NOT NULL,
            points INTEGER NOT NULL CHECK(points BETWEEN 1 AND 100), difficulty TEXT NOT NULL,
            creation_key TEXT NOT NULL, type TEXT NOT NULL DEFAULT 'SINGLE', code TEXT NOT NULL DEFAULT '',
            external_id TEXT, PRIMARY KEY(deck_id, position),
            FOREIGN KEY(deck_id) REFERENCES decks(id) ON DELETE CASCADE
        )
    """.trimIndent())
    db.execSQL("""
        INSERT INTO questions (deck_id, position, prompt, explanation, points, difficulty, creation_key, type, code, external_id)
        SELECT deck_id, position, prompt, explanation, points, difficulty, creation_key, type, code, external_id
        FROM legacy_questions
    """.trimIndent())
    db.execSQL("""
        CREATE TABLE question_options (
            deck_id INTEGER NOT NULL, question_position INTEGER NOT NULL, option_index INTEGER NOT NULL,
            option_text TEXT NOT NULL, is_correct INTEGER,
            PRIMARY KEY(deck_id, question_position, option_index),
            FOREIGN KEY(deck_id, question_position) REFERENCES questions(deck_id, position) ON DELETE CASCADE
        )
    """.trimIndent())
    db.query("SELECT deck_id, position, choices, correct_index, correct_indices, type FROM legacy_questions").use { rows ->
        db.compileStatement("""
            INSERT INTO question_options (deck_id, question_position, option_index, option_text, is_correct)
            VALUES (?, ?, ?, ?, ?)
        """.trimIndent()).use { insert ->
            while (rows.moveToNext()) {
                val choices = JSONArray(rows.getString(2))
                val textQuestion = rows.getString(5) == "TEXT"
                val correct = when {
                    textQuestion -> emptySet()
                    rows.isNull(4) -> setOf(rows.getInt(3))
                    else -> JSONArray(rows.getString(4)).let { indices ->
                        List(indices.length(), indices::getInt).toSet()
                    }
                }
                check(correct.all { it in 0 until choices.length() })
                for (index in 0 until choices.length()) {
                    insert.bindLong(1, rows.getLong(0))
                    insert.bindLong(2, rows.getLong(1))
                    insert.bindLong(3, index.toLong())
                    insert.bindString(4, choices.getString(index))
                    if (textQuestion) insert.bindNull(5)
                    else insert.bindLong(5, if (index in correct) 1L else 0L)
                    insert.executeInsert()
                }
            }
        }
    }
    db.execSQL("DROP TABLE legacy_questions")
    db.execSQL("CREATE UNIQUE INDEX index_questions_creation_key ON questions(creation_key)")
}

private fun adoptRoomSchema(db: SupportSQLiteDatabase) {
    // Renaming the parent tables redirects the old foreign keys to the renamed tables.
    val columns = linkedMapOf(
        "decks" to "id, creation_key, title, subject_name, topic, description, updated_at, icon, archived",
        "cards" to "deck_id, position, term, definition, explanation, creation_key, note, category, favorite, external_id",
        "questions" to "deck_id, position, prompt, choices, correct_index, explanation, points, difficulty, " +
            "creation_key, type, correct_indices, code, external_id",
        "card_links" to "first_deck, first_card, second_deck, second_card",
        "position_counters" to "deck_id, kind, next_position",
        "last_import" to "singleton, deck_id"
    )
    columns.keys.forEach { db.execSQL("ALTER TABLE $it RENAME TO legacy_$it") }
    db.execSQL("""
        CREATE TABLE decks (
            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, creation_key TEXT NOT NULL, title TEXT NOT NULL,
            subject_name TEXT NOT NULL, topic TEXT NOT NULL, description TEXT NOT NULL, updated_at INTEGER NOT NULL,
            icon TEXT, archived INTEGER NOT NULL DEFAULT 0
        )
    """.trimIndent())
    db.execSQL("""
        CREATE TABLE cards (
            deck_id INTEGER NOT NULL, position INTEGER NOT NULL, term TEXT NOT NULL, definition TEXT NOT NULL,
            explanation TEXT NOT NULL DEFAULT '', creation_key TEXT, note TEXT NOT NULL DEFAULT '',
            category TEXT NOT NULL DEFAULT '', favorite INTEGER NOT NULL DEFAULT 0, external_id TEXT,
            PRIMARY KEY(deck_id, position), FOREIGN KEY(deck_id) REFERENCES decks(id) ON DELETE CASCADE
        )
    """.trimIndent())
    db.execSQL("""
        CREATE TABLE questions (
            deck_id INTEGER NOT NULL, position INTEGER NOT NULL, prompt TEXT NOT NULL, choices TEXT NOT NULL,
            correct_index INTEGER NOT NULL, explanation TEXT NOT NULL, points INTEGER NOT NULL CHECK(points BETWEEN 1 AND 100),
            difficulty TEXT NOT NULL, creation_key TEXT NOT NULL, type TEXT NOT NULL DEFAULT 'SINGLE',
            correct_indices TEXT, code TEXT NOT NULL DEFAULT '', external_id TEXT,
            PRIMARY KEY(deck_id, position), FOREIGN KEY(deck_id) REFERENCES decks(id) ON DELETE CASCADE
        )
    """.trimIndent())
    db.execSQL("""
        CREATE TABLE card_links (
            first_deck INTEGER NOT NULL, first_card INTEGER NOT NULL, second_deck INTEGER NOT NULL, second_card INTEGER NOT NULL,
            PRIMARY KEY(first_deck, first_card, second_deck, second_card),
            FOREIGN KEY(first_deck, first_card) REFERENCES cards(deck_id, position) ON DELETE CASCADE,
            FOREIGN KEY(second_deck, second_card) REFERENCES cards(deck_id, position) ON DELETE CASCADE
        )
    """.trimIndent())
    db.execSQL("""
        CREATE TABLE position_counters (
            deck_id INTEGER NOT NULL, kind TEXT NOT NULL, next_position INTEGER NOT NULL,
            PRIMARY KEY(deck_id, kind), FOREIGN KEY(deck_id) REFERENCES decks(id) ON DELETE CASCADE
        )
    """.trimIndent())
    db.execSQL("""
        CREATE TABLE last_import (
            singleton INTEGER PRIMARY KEY NOT NULL CHECK(singleton = 1),
            deck_id INTEGER NOT NULL, FOREIGN KEY(deck_id) REFERENCES decks(id) ON DELETE CASCADE
        )
    """.trimIndent())
    db.execSQL("CREATE UNIQUE INDEX index_decks_creation_key ON decks(creation_key)")
    db.execSQL("CREATE UNIQUE INDEX index_cards_creation_key ON cards(creation_key)")
    db.execSQL("CREATE UNIQUE INDEX index_questions_creation_key ON questions(creation_key)")
    db.execSQL("CREATE INDEX index_card_links_second_deck_second_card ON card_links(second_deck, second_card)")
    db.execSQL("CREATE INDEX index_last_import_deck_id ON last_import(deck_id)")
    columns.forEach { (table, fields) ->
        db.execSQL("INSERT INTO $table ($fields) SELECT $fields FROM legacy_$table")
    }
    // Retain the high-water mark even when the highest deck ID was deleted before migration.
    db.execSQL("""
        UPDATE sqlite_sequence SET seq = MAX(seq, COALESCE(
            (SELECT seq FROM sqlite_sequence WHERE name = 'legacy_decks'), seq
        )) WHERE name = 'decks'
    """.trimIndent())
    db.execSQL("""
        INSERT INTO sqlite_sequence (name, seq)
        SELECT 'decks', seq FROM sqlite_sequence WHERE name = 'legacy_decks'
        AND NOT EXISTS (SELECT 1 FROM sqlite_sequence WHERE name = 'decks')
    """.trimIndent())
    columns.keys.reversed().forEach { db.execSQL("DROP TABLE legacy_$it") }
}

private fun addLibraryFields(db: SupportSQLiteDatabase) {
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

private fun createQuestions(db: SupportSQLiteDatabase) {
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
