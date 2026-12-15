package ru.uk01.studycards.presentation.home

import java.time.Instant
import ru.uk01.studycards.domain.review.inPlan
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.uk01.studycards.domain.library.CardLink
import ru.uk01.studycards.domain.library.AttachmentChange
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.library.DeckDraft
import ru.uk01.studycards.domain.library.DeckRepository
import ru.uk01.studycards.domain.library.Flashcard
import ru.uk01.studycards.domain.library.LoadStudyHome
import ru.uk01.studycards.domain.library.SavedDeckItem
import ru.uk01.studycards.domain.library.StudyHome
import ru.uk01.studycards.domain.library.Subject
import ru.uk01.studycards.domain.profile.ProfileRepository
import ru.uk01.studycards.domain.profile.StudyProfile
import ru.uk01.studycards.domain.review.CardReview
import ru.uk01.studycards.domain.review.RecallGrade
import ru.uk01.studycards.domain.review.ReviewKey
import ru.uk01.studycards.domain.review.ReviewRepository
import ru.uk01.studycards.domain.review.ReviewSession
import ru.uk01.studycards.domain.review.ScheduledCard
import ru.uk01.studycards.domain.review.seedReviewSchedule
import ru.uk01.studycards.domain.review.isLearned
import ru.uk01.studycards.domain.test.TestQuestion

enum class StudyMaterial {
    CARDS, TESTS
}

data class HomeState(
    val today: LocalDate,
    val selectedDate: LocalDate,
    val home: StudyHome,
    val selectedSubject: Subject? = null,
    val schedule: List<ScheduledCard>? = null,
    val reviewLoadError: Boolean = false,
    val deckLoadError: Boolean = false,
    val links: List<CardLink> = emptyList(),
    val reviewSessions: List<ReviewSession> = emptyList(),
    val profile: StudyProfile = StudyProfile(),
    val goals: Map<Long, Long> = emptyMap(),
    val now: Instant = Instant.now(),
    val zone: ZoneId = ZoneId.systemDefault()
) {
    fun reviewsOn(date: LocalDate): List<ScheduledCard> {
        val active = activeDecks.map(Deck::id).toSet()
        return schedule.orEmpty().filter { card ->
            card.key.deckId in active && card.inPlan(date, now, zone)
        }
    }

    fun at(instant: Instant, timeZone: ZoneId): HomeState {
        val date = instant.atZone(timeZone).toLocalDate()
        return copy(now = instant, zone = timeZone, today = date,
            selectedDate = if (date != today) date else selectedDate)
    }

    val selectedReviews get() = reviewsOn(selectedDate)

    val activeDecks get() = home.decks.filterNot(Deck::archived)

    val visibleDecks get() = activeDecks.filter { deck ->
        selectedSubject == null || deck.subject == selectedSubject
    }

    fun studiedCount(deckId: Long): Int = schedule.orEmpty().count {
        it.key.deckId == deckId && it.grade?.isLearned == true
    }
}

class HomeViewModel(
    loadStudyHome: LoadStudyHome,
    private val reviews: ReviewRepository,
    private val decks: DeckRepository,
    private val profiles: ProfileRepository
) : ViewModel() {
    private val today = LocalDate.now()
    private val mutableState = MutableStateFlow(HomeState(today, today, loadStudyHome(today)))
    val state = mutableState.asStateFlow()
    private val localOperations = Mutex()

    init {
        loadDecks()
        viewModelScope.launch {
            val profile = profiles.load()
            localOperations.withLock {
                val goals = profiles.loadGoals()
                val sessions = reviews.readSessions()
                mutableState.update { it.copy(profile = profile, reviewSessions = sessions, goals = goals) }
            }
        }
    }

    fun refreshClock() {
        mutableState.update { it.at(Instant.now(), ZoneId.systemDefault()) }
    }

    suspend fun saveGoal(id: Long, epochDay: Long?) {
        localOperations.withLock {
            profiles.saveGoal(id, epochDay)
            mutableState.update {
                it.copy(goals = if (epochDay == null) it.goals - id else it.goals + (id to epochDay))
            }
        }
    }

    fun selectDate(date: LocalDate) {
        mutableState.update { it.copy(selectedDate = date) }
    }

    fun selectSubject(subject: Subject?) {
        mutableState.update { it.copy(selectedSubject = subject) }
    }

    fun loadReviews() {
        viewModelScope.launch {
            localOperations.withLock { refreshSchedule() }
        }
    }

    fun loadDecks() {
        viewModelScope.launch {
            localOperations.withLock {
                try {
                    refreshDecks()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    mutableState.update { it.copy(deckLoadError = true) }
                }
                refreshSchedule()
            }
        }
    }

    suspend fun saveDeck(id: Long?, operationId: String, draft: DeckDraft): Deck = withContext(NonCancellable) {
        localOperations.withLock {
            val saved = decks.saveDeck(id, operationId, draft)
            publishDeck(saved)
            refreshSchedule()
            saved
        }
    }

    suspend fun saveCard(
        deckId: Long, index: Int?, operationId: String, draft: Flashcard, attachment: AttachmentChange
    ): SavedDeckItem =
        withContext(NonCancellable) {
            localOperations.withLock {
                val saved = decks.saveCard(deckId, index, operationId, draft, attachment)
                publishDeck(saved.deck)
                refreshSchedule()
                saved
            }
        }

    suspend fun saveQuestion(
        deckId: Long, index: Int?, operationId: String, draft: TestQuestion, attachment: AttachmentChange
    ): SavedDeckItem =
        withContext(NonCancellable) {
            localOperations.withLock {
                decks.saveQuestion(deckId, index, operationId, draft, attachment).also { publishDeck(it.deck) }
            }
        }

    suspend fun archive(id: Long, archived: Boolean) = changeLibrary { decks.archiveDeck(id, archived) }

    suspend fun deleteDeck(id: Long) = changeLibrary {
        decks.deleteDeck(id)
        profiles.saveGoal(id, null)
        mutableState.update { it.copy(goals = it.goals - id) }
    }

    suspend fun deleteItem(id: Long, position: Int, question: Boolean) =
        changeLibrary { decks.deleteItem(id, position, question) }

    suspend fun favorite(key: ReviewKey, selected: Boolean) = changeLibrary { decks.setFavorite(key, selected) }

    suspend fun link(link: CardLink, linked: Boolean) = changeLibrary { decks.setLink(link, linked) }

    suspend fun saveProfile(profile: StudyProfile) {
        val saved = profiles.save(profile)
        mutableState.update { it.copy(profile = saved) }
    }

    suspend fun saveReviewSession(session: ReviewSession) = withContext(NonCancellable) {
        localOperations.withLock {
            reviews.saveSession(session)
            val sessions = reviews.readSessions()
            mutableState.update { it.copy(reviewSessions = sessions) }
        }
    }

    private suspend fun changeLibrary(change: suspend () -> Unit) = withContext(NonCancellable) {
        localOperations.withLock {
            change()
            refreshDecks()
            refreshSchedule()
        }
    }

    private suspend fun refreshDecks() {
        val saved = decks.loadDecks()
        val links = decks.loadLinks()
        mutableState.update {
            it.copy(
                home = it.home.copy(decks = saved + it.home.decks.filterNot(Deck::isLocal)),
                links = links, deckLoadError = false
            )
        }
    }

    private fun publishDeck(saved: Deck) {
        mutableState.update { state ->
            state.copy(
                home = state.home.copy(decks = listOf(saved) + state.home.decks.filterNot { it.id == saved.id }),
                selectedSubject = null
            )
        }
    }

    suspend fun recordReview(event: CardReview): ScheduledCard = withContext(NonCancellable) {
        localOperations.withLock {
            val card = reviews.record(event)
            mutableState.update { home ->
                home.copy(schedule = home.schedule?.map { if (it.key == card.key) card else it })
            }
            card
        }
    }

    private suspend fun refreshSchedule() {
        mutableState.update { it.copy(reviewLoadError = false) }
        val home = state.value.home
        val now = System.currentTimeMillis()
        val allCards = home.decks.flatMap { deck ->
            deck.preview.cards.indices.map { index -> ScheduledCard(ReviewKey(deck.id, deck.cardPosition(index)), now) }
        }
        val initial = (seedReviewSchedule(home, ZoneId.systemDefault()) + allCards).distinctBy(ScheduledCard::key)
        val available = initial.map(ScheduledCard::key).toSet()
        try {
            val schedule = reviews.loadSchedule(initial).filter { it.key in available }
            mutableState.update { it.copy(schedule = schedule) }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            mutableState.update { it.copy(reviewLoadError = true) }
        }
    }
}
