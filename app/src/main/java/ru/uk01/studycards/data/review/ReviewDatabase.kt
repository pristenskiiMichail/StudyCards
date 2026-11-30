package ru.uk01.studycards.data.review

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "review_schedule", primaryKeys = ["deck_id", "card_index"])
internal data class ScheduleRow(
    @ColumnInfo(name = "deck_id") val deckId: Long,
    @ColumnInfo(name = "card_index") val cardIndex: Int,
    @ColumnInfo(name = "due_at") val dueAt: Long,
    val grade: String?,
    val successes: Int
)

@Entity(tableName = "review_events")
internal data class ReviewEventRow(
    @PrimaryKey @ColumnInfo(name = "event_id") val eventId: String,
    @ColumnInfo(name = "deck_id") val deckId: Long,
    @ColumnInfo(name = "card_index") val cardIndex: Int,
    @ColumnInfo(name = "due_at") val dueAt: Long,
    val grade: String,
    val successes: Int,
    @ColumnInfo(name = "reviewed_at") val reviewedAt: Long,
    val reversed: Boolean
)

@Entity(tableName = "review_sessions")
internal data class ReviewSessionRow(
    @PrimaryKey @ColumnInfo(name = "session_id") val id: String,
    @ColumnInfo(name = "finished_at") val finishedAt: Long,
    val duration: Long,
    val grades: Int
)

internal data class LatestReview(
    @ColumnInfo(name = "deck_id") val deckId: Long,
    @ColumnInfo(name = "reviewed_at") val reviewedAt: Long
)

@Dao
internal interface ReviewDao {
    @Query("SELECT deck_id, MAX(reviewed_at) AS reviewed_at FROM review_events GROUP BY deck_id")
    fun latest(): List<LatestReview>

    @Query("DELETE FROM review_schedule WHERE deck_id = :deckId")
    fun forgetDeck(deckId: Long)

    @Query("DELETE FROM review_schedule WHERE deck_id = :deckId AND card_index = :index")
    fun forgetCard(deckId: Long, index: Int)

    @Query("SELECT * FROM review_sessions ORDER BY finished_at DESC")
    fun sessions(): List<ReviewSessionRow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveSession(row: ReviewSessionRow)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun seed(rows: List<ScheduleRow>)

    @Query("SELECT * FROM review_schedule ORDER BY due_at, deck_id, card_index")
    fun schedule(): List<ScheduleRow>

    @Query("SELECT * FROM review_schedule WHERE deck_id = :deckId AND card_index = :index")
    fun scheduledCard(deckId: Long, index: Int): ScheduleRow?

    @Query("SELECT EXISTS(SELECT 1 FROM review_events WHERE event_id = :id)")
    fun recorded(id: String): Boolean

    @Insert
    fun insert(event: ReviewEventRow)

    @Update
    fun update(card: ScheduleRow): Int
}

@Database(entities = [ScheduleRow::class, ReviewEventRow::class, ReviewSessionRow::class], version = 3)
internal abstract class ReviewDatabase : RoomDatabase() {
    abstract fun reviews(): ReviewDao

    companion object {
        private var instance: ReviewDatabase? = null

        @Synchronized
        fun get(context: Context): ReviewDatabase = instance ?: Room.databaseBuilder(
            context.applicationContext, ReviewDatabase::class.java, "card-review.db"
        ).addMigrations(
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """CREATE TABLE review_sessions (
                        session_id TEXT PRIMARY KEY NOT NULL, finished_at INTEGER NOT NULL,
                        duration INTEGER NOT NULL, grades INTEGER NOT NULL)"""
                    )
                }
            },
            object : Migration(2, 3) {
                // The existing schema already matches the Room entities.
                override fun migrate(db: SupportSQLiteDatabase) = Unit
            }
        ).build().also { instance = it }
    }
}
