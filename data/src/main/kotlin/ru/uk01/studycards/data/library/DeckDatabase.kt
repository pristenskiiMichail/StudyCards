package ru.uk01.studycards.data.library

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DeckRow::class, CardRow::class, QuestionRow::class, QuestionOptionRow::class, CardLinkRow::class,
        PositionCounterRow::class, LastImportRow::class, PhotoOperationRow::class
    ],
    version = 8
)
internal abstract class DeckDatabase : RoomDatabase() {
    abstract fun library(): LibraryDao

    companion object {
        private var instance: DeckDatabase? = null

        @Synchronized
        fun get(context: Context): DeckDatabase = instance ?: Room.databaseBuilder(
            context.applicationContext, DeckDatabase::class.java, "study-decks.db"
        ).addMigrations(*deckMigrations).build().also { instance = it }
    }
}
