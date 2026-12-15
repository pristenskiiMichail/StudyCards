package ru.uk01.studycards.domain.profile

import ru.uk01.studycards.domain.library.normalized

enum class ThemeMode(val title: String) {
    SYSTEM("Как в системе"), LIGHT("Светлая"), DARK("Тёмная")
}

data class StudyProfile(
    val name: String = "",
    val group: String = "",
    val reminders: Boolean = false,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val minuteOfDay: Int = 540
) {
    fun normalized(): StudyProfile = copy(name = name.trim(), group = group.trim()).also {
        require(it.name.length <= 100 && it.group.length <= 50 && it.minuteOfDay in 0..1439)
    }
}

interface ProfileRepository {
    suspend fun loadGoals(): Map<Long, Long>
    suspend fun saveGoal(deckId: Long, epochDay: Long?)
    suspend fun load(): StudyProfile
    suspend fun save(profile: StudyProfile): StudyProfile
}
