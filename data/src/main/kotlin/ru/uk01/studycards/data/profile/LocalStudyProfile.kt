package ru.uk01.studycards.data.profile

import ru.uk01.studycards.domain.profile.ThemeMode
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.uk01.studycards.domain.library.normalized
import ru.uk01.studycards.domain.profile.ProfileRepository
import ru.uk01.studycards.domain.profile.StudyProfile

class LocalStudyProfile(context: Context) : ProfileRepository {
    private val prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE)

    private val goals = context.getSharedPreferences("study-goals", Context.MODE_PRIVATE)

    override suspend fun loadGoals(): Map<Long, Long> = withContext(Dispatchers.IO) {
        goals.all.mapNotNull { (key, value) ->
            val id = key.toLongOrNull() ?: return@mapNotNull null
            id to (value as? Long ?: return@mapNotNull null)
        }.toMap()
    }

    override suspend fun saveGoal(deckId: Long, epochDay: Long?) = withContext(Dispatchers.IO) {
        val key = deckId.toString()
        val edit = goals.edit()
        if (epochDay == null) edit.remove(key) else edit.putLong(key, epochDay)
        check(edit.commit())
    }

    override suspend fun load(): StudyProfile = withContext(Dispatchers.IO) {
        StudyProfile(
            prefs.getString("name", "").orEmpty(),
            prefs.getString("group", "").orEmpty(),
            prefs.getBoolean("reminders", false),
            ThemeMode.entries.firstOrNull { it.name == prefs.getString("theme", null) } ?: ThemeMode.SYSTEM,
            prefs.getInt("minuteOfDay", 540).coerceIn(0, 1439)
        )
    }

    override suspend fun save(profile: StudyProfile): StudyProfile = withContext(Dispatchers.IO) {
        val value = profile.normalized()
        check(prefs.edit().putString("name", value.name).putString("group", value.group)
            .putString("theme", value.theme.name).putInt("minuteOfDay", value.minuteOfDay)
            .putBoolean("reminders", value.reminders).commit())
        value
    }
}
