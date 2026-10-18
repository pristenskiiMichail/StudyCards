package ru.uk01.studycards.data.profile

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.uk01.studycards.domain.library.normalized
import ru.uk01.studycards.domain.profile.ProfileRepository
import ru.uk01.studycards.domain.profile.StudyProfile

internal class LocalStudyProfile(context: Context) : ProfileRepository {
    private val prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE)

    override suspend fun load(): StudyProfile = withContext(Dispatchers.IO) {
        StudyProfile(
            prefs.getString("name", "").orEmpty(),
            prefs.getString("group", "").orEmpty(),
            prefs.getBoolean("reminders", false)
        )
    }

    override suspend fun save(profile: StudyProfile): StudyProfile = withContext(Dispatchers.IO) {
        val value = profile.normalized()
        check(prefs.edit().putString("name", value.name).putString("group", value.group)
            .putBoolean("reminders", value.reminders).commit())
        value
    }
}
