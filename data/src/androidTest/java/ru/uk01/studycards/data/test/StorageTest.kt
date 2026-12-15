package ru.uk01.studycards.data.test

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import ru.uk01.studycards.data.profile.LocalStudyProfile
import ru.uk01.studycards.domain.profile.StudyProfile
import ru.uk01.studycards.domain.profile.ThemeMode
import ru.uk01.studycards.domain.test.*
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class StorageTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun goalsAndThemeSurviveRepositoryRecreation() = runBlocking {
        val store = LocalStudyProfile(context)
        store.saveGoal(41, 20455)
        store.saveGoal(42, 20482)
        store.save(StudyProfile(theme = ThemeMode.DARK, minuteOfDay = 1070))
        val restored = LocalStudyProfile(context)
        assertEquals(20455L, restored.loadGoals()[41L])
        assertEquals(20482L, restored.loadGoals()[42L])
        restored.saveGoal(41, null)
        assertNull(restored.loadGoals()[41L])
        assertEquals(20482L, restored.loadGoals()[42L])
        assertEquals(ThemeMode.DARK, restored.load().theme)
        assertEquals(1070, restored.load().minuteOfDay)
    }

    @Test fun upgradePreservesAnswersAndLoadsSummariesSeparately() {
        val name = "migration-${UUID.randomUUID()}.db"
        val answer = GradedAnswer(0, TestQuestion("1 + 1", listOf("1", "2"), 1, "2"), QuestionAnswer(setOf(1)))
        val json = TestResult(listOf(answer), 12500).encode().toString()
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
            db.execSQL("""CREATE TABLE test_attempts (attempt_id TEXT NOT NULL, deck_title TEXT NOT NULL,
                finished_at INTEGER NOT NULL, correct INTEGER NOT NULL, errors INTEGER NOT NULL,
                skipped INTEGER NOT NULL, percentage INTEGER NOT NULL, mistakes_only INTEGER NOT NULL,
                deck_id INTEGER, review TEXT, PRIMARY KEY(attempt_id))""")
            db.execSQL("CREATE INDEX test_attempts_finished_at ON test_attempts (finished_at)")
            db.execSQL("INSERT INTO test_attempts VALUES ('ok','A',12,1,0,0,100,0,1,?)", arrayOf(json))
            db.execSQL("INSERT INTO test_attempts VALUES ('old','B',10,0,1,0,0,0,NULL,NULL)")
            db.version = 3
        }
        try {
            val database = Room.databaseBuilder(context, HistoryDatabase::class.java, name)
                .addMigrations(historyDurationMigration).build()
            try {
                val dao = database.history()
                val rows = dao.read()
                assertEquals(2, rows.size)
                assertEquals(12500L, rows.first().duration)
                assertNull(rows.first().review)
                assertEquals(json, dao.review("ok"))
                assertNull(rows.last().duration)
            } finally {
                database.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
