package ru.uk01.studycards.data.test

import org.json.JSONObject
import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "test_attempts", indices = [Index(value = ["finished_at"], name = "test_attempts_finished_at")])
internal data class TestAttemptRow(
    @PrimaryKey @ColumnInfo(name = "attempt_id") val id: String,
    @ColumnInfo(name = "deck_title") val deckTitle: String,
    @ColumnInfo(name = "finished_at") val finishedAt: Long,
    val correct: Int,
    val errors: Int,
    val skipped: Int,
    val percentage: Int,
    @ColumnInfo(name = "mistakes_only") val mistakesOnly: Boolean,
    @ColumnInfo(name = "deck_id") val deckId: Long?,
    val review: String?,
    val duration: Long?
)

@Dao
internal interface TestHistoryDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insert(row: TestAttemptRow)

    @Query("SELECT review FROM test_attempts WHERE attempt_id = :id")
    fun review(id: String): String?

    @Query("SELECT attempt_id, deck_title, finished_at, correct, errors, skipped, percentage, " +
        "mistakes_only, deck_id, NULL AS review, duration FROM test_attempts ORDER BY finished_at DESC, attempt_id DESC")
    fun read(): List<TestAttemptRow>
}

@Database(entities = [TestAttemptRow::class], version = 4)
internal abstract class HistoryDatabase : RoomDatabase() {
    abstract fun history(): TestHistoryDao

    companion object {
        private var instance: HistoryDatabase? = null

        @Synchronized
        fun get(context: Context): HistoryDatabase = instance ?: Room.databaseBuilder(
            context.applicationContext, HistoryDatabase::class.java, "test-history.db"
        ).addMigrations(
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE test_attempts ADD COLUMN deck_id INTEGER")
                    db.execSQL("ALTER TABLE test_attempts ADD COLUMN review TEXT")
                }
            },
            object : Migration(2, 3) {
                // The existing schema already matches the Room entity.
                override fun migrate(db: SupportSQLiteDatabase) = Unit
            },
            historyDurationMigration
        ).build().also { instance = it }
    }
}

internal val historyDurationMigration = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE test_attempts ADD COLUMN duration INTEGER")
        db.query("SELECT attempt_id, review FROM test_attempts WHERE review IS NOT NULL").use { rows ->
            db.compileStatement("UPDATE test_attempts SET duration = ?, percentage = ? WHERE attempt_id = ?").use { update ->
                while (rows.moveToNext()) {
                    // A broken legacy answer should not block access to the rest of the history.
                    val result = runCatching { JSONObject(rows.getString(1)).testResult() }.getOrNull() ?: continue
                    update.bindLong(1, result.durationMillis)
                    update.bindLong(2, result.percentage.toLong())
                    update.bindString(3, rows.getString(0))
                    update.executeUpdateDelete()
                }
            }
        }
    }
}
