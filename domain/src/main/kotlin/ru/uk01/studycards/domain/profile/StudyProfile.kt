package ru.uk01.studycards.domain.profile

import ru.uk01.studycards.domain.library.normalized

data class StudyProfile(val name: String = "", val group: String = "", val reminders: Boolean = false) {
    fun normalized(): StudyProfile = copy(name = name.trim(), group = group.trim()).also {
        require(it.name.length in 1..100 && it.group.length <= 50)
    }
}

interface ProfileRepository {
    suspend fun load(): StudyProfile
    suspend fun save(profile: StudyProfile): StudyProfile
}
