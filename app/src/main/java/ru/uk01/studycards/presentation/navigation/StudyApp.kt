package ru.uk01.studycards.presentation.navigation

import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableIntStateOf
import ru.uk01.studycards.domain.test.TestResult
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.io.Serializable
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.library.Subject
import ru.uk01.studycards.domain.review.ReviewKey
import ru.uk01.studycards.domain.test.TestSettings
import ru.uk01.studycards.presentation.cards.CardEditorScreen
import ru.uk01.studycards.presentation.cards.CardsScreen
import ru.uk01.studycards.presentation.components.DeckEditorLoading
import ru.uk01.studycards.presentation.components.StudyFrame
import ru.uk01.studycards.presentation.components.StudyPageTransition
import ru.uk01.studycards.presentation.exchange.ExchangeScreen
import ru.uk01.studycards.presentation.exchange.ExchangeViewModel
import ru.uk01.studycards.presentation.home.HomeScreen
import ru.uk01.studycards.presentation.home.HomeViewModel
import ru.uk01.studycards.presentation.home.PlanContent
import ru.uk01.studycards.presentation.home.StudyMaterial
import ru.uk01.studycards.presentation.library.CardLinksScreen
import ru.uk01.studycards.presentation.library.ConfirmDelete
import ru.uk01.studycards.presentation.library.DeckEditorScreen
import ru.uk01.studycards.presentation.library.LibraryScreen
import ru.uk01.studycards.presentation.profile.ProfileScreen
import ru.uk01.studycards.presentation.progress.ProgressScreen
import ru.uk01.studycards.presentation.progress.ProgressState
import ru.uk01.studycards.presentation.progress.ProgressViewModel
import ru.uk01.studycards.presentation.review.ReviewScreen
import ru.uk01.studycards.presentation.test.ActiveTestViewModel
import ru.uk01.studycards.presentation.test.QuestionEditorScreen
import ru.uk01.studycards.presentation.test.TestFlow
import ru.uk01.studycards.presentation.test.TestResultScreen
import ru.uk01.studycards.presentation.theme.Paper
import ru.uk01.studycards.presentation.theme.StudyTheme

private enum class Page(val tab: StudyTab? = null) {
    HOME(StudyTab.HOME), PLAN(StudyTab.PLAN), LIBRARY(StudyTab.DECKS), PROGRESS(StudyTab.PROGRESS),
    CARDS, TESTS, DECK_EDITOR, CARD_EDITOR, QUESTION_EDITOR, REVIEW, HISTORY, PROFILE, LINKS, EXCHANGE;

    val tabKey get() = tab?.let { "tab/$name" }
}

private data class Destination(
    val page: Page,
    val deckId: Long? = null,
    val index: Int? = null,
    val attempt: String? = null,
    val key: String = UUID.randomUUID().toString()
) : Serializable

private data class DeleteRequest(val label: String, val action: suspend () -> Unit)
private data class ScreenEntry(val destination: Destination, val depth: Int)

@Composable
internal fun StudyApp(
    home: HomeViewModel,
    progress: ProgressViewModel,
    tests: ActiveTestViewModel,
    exchange: ExchangeViewModel,
    refreshReminders: () -> Unit
) {
    val state by home.state.collectAsStateWithLifecycle()
    val history by progress.state.collectAsStateWithLifecycle()
    val activeIdFlow = remember(tests) {
        tests.state.map { state -> state.test?.takeIf { it.finishedAt == null }?.deckId }.distinctUntilChanged()
    }
    val activeId by activeIdFlow.collectAsStateWithLifecycle(initialValue = null)
    val active = state.home.decks.firstOrNull { it.id == activeId }
    var stack by rememberSaveable { mutableStateOf<List<Destination>>(arrayListOf(Destination(Page.HOME))) }
    // Keep the result while Back can still return to it. Never discard an unsaved attempt.
    val hasTestPage = stack.any { it.page == Page.TESTS }
    LaunchedEffect(hasTestPage, history, tests) {
        if (!hasTestPage) {
            val attempts = (history as? ProgressState.Ready)?.attempts.orEmpty()
            tests.state.collect { current ->
                val finished = current.test?.takeIf { it.finishedAt != null }
                if (finished != null && attempts.any { it.id == finished.id }) tests.clear()
            }
        }
    }
    val holder = rememberSaveableStateHolder()
    val homeListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var pendingDelete by remember { mutableStateOf<DeleteRequest?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun push(next: Destination) {
        focus.clearFocus(force = true)
        stack = ArrayList(stack + next)
    }
    fun discardScreenState(screen: Destination) {
        if (screen.key != screen.page.tabKey) holder.removeState(screen.key)
    }
    fun pop() {
        if (stack.size > 1) {
            focus.clearFocus(force = true)
            discardScreenState(stack.last())
            stack = ArrayList(stack.dropLast(1))
        }
    }
    fun selectTab(tab: StudyTab) {
        if (busy) return
        val page = Page.entries.first { it.tab == tab }
        if (stack.last().page == page) {
            if (page == Page.HOME) scope.launch { homeListState.animateScrollToItem(0) }
            return
        }
        focus.clearFocus(force = true)
        stack.drop(1).forEach(::discardScreenState)
        val tabs = stack.filter { it.page == Page.HOME || it.key == it.page.tabKey }
        val previous = tabs.indexOfFirst { it.page == page }
        stack = ArrayList(
            if (previous >= 0) tabs.take(previous + 1)
            else tabs + Destination(page, key = checkNotNull(page.tabKey))
        )
    }
    fun setCardIndex(value: Int) {
        if (stack.last().page == Page.CARDS) stack = ArrayList(stack.dropLast(1) + stack.last().copy(index = value))
    }
    fun openMaterial(id: Long, material: StudyMaterial, index: Int = 0) {
        push(Destination(if (material == StudyMaterial.CARDS) Page.CARDS else Page.TESTS, id, index))
    }
    fun change(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                actionError = "Не удалось выполнить действие. Попробуй ещё раз."
            } finally {
                busy = false
            }
        }
    }
    val back: () -> Unit = { if (!busy) pop() }
    BackHandler(enabled = stack.size > 1, onBack = back)
    LaunchedEffect(state.profile.reminders, state.profile.minuteOfDay, state.schedule, state.activeDecks.map(Deck::id), history) {
        refreshReminders()
    }

    StudyTheme(state.profile.theme) {
        val selectedTab = stack.last().page.tab
        val navigationInsets = if (selectedTab != null) Modifier.navigationBarsPadding() else Modifier
        Column(Modifier.fillMaxSize().background(Paper).then(navigationInsets)) {
            StudyPageTransition(
                page = ScreenEntry(stack.last(), stack.size),
                modifier = Modifier.weight(1f),
                pageKey = { it.destination.key },
                animateHeader = true,
                direction = { from, to ->
                    val fromTab = from.destination.page.tab
                    val toTab = to.destination.page.tab
                    if (fromTab != null && toTab != null) toTab.compareTo(fromTab)
                    else if (to.depth >= from.depth) 1 else -1
                }
            ) { entry ->
                val screen = entry.destination
                val deck = state.home.decks.firstOrNull { it.id == screen.deckId }
                holder.SaveableStateProvider(screen.key) {
                    when (screen.page) {
                        Page.HOME -> HomeScreen(
                            state, homeListState, home::selectDate, home::selectSubject, { push(Destination(Page.REVIEW)) },
                            home::loadReviews, { id, mode -> openMaterial(id, mode) },
                            { push(Destination(Page.DECK_EDITOR)) }, { push(Destination(Page.DECK_EDITOR, it)) }, home::loadDecks,
                            onBrowse = { selectTab(StudyTab.DECKS) }, onProfile = { push(Destination(Page.PROFILE)) },
                            resumableTest = active?.title, onResumeTest = { active?.let { openMaterial(it.id, StudyMaterial.TESTS) } }
                        )

                        Page.PLAN -> StudyFrame("План повторения", null) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                                PlanContent(state, home::selectDate, { push(Destination(Page.REVIEW)) }, home::loadReviews)
                            }
                        }

                        Page.LIBRARY -> LibraryScreen(
                            state, back, { push(Destination(Page.DECK_EDITOR)) }, ::openMaterial,
                            onArchive = { material, archived -> change { home.archive(material.id, archived) } },
                            onDelete = { material -> pendingDelete = DeleteRequest(material.title) {
                                home.deleteDeck(material.id)
                                if (tests.state.value.test?.deckId == material.id) tests.clear()
                            } },
                            onExport = { push(Destination(Page.EXCHANGE, it.id)) }
                        )

                        Page.REVIEW -> ReviewScreen(state, back, home::recordReview, home::saveReviewSession)

                        Page.PROFILE -> ProfileScreen(state.profile, back, home::saveProfile) { push(Destination(Page.EXCHANGE)) }

                        Page.EXCHANGE -> ExchangeScreen(state, screen.deckId, exchange, back, home::loadDecks) { id ->
                            home.deleteDeck(id)
                            if (tests.state.value.test?.deckId == id) tests.clear()
                        }

                        Page.PROGRESS -> ProgressScreen(history, state, progress::reload, back, { id, day -> change { home.saveGoal(id, day) } }) {
                            push(Destination(Page.HISTORY, it.deckId, attempt = it.id))
                        }

                        Page.HISTORY -> {
                            val selected = (history as? ProgressState.Ready)?.attempts?.firstOrNull { it.id == screen.attempt }
                            var retryCount by remember(screen.attempt) { mutableIntStateOf(0) }
                            val detail by produceState<Result<TestResult>?>(null, selected?.id, retryCount) {
                                value = null
                                if (selected != null) {
                                    value = try {
                                        Result.success(checkNotNull(progress.result(selected.id)))
                                    } catch (cancel: CancellationException) {
                                        throw cancel
                                    } catch (error: Exception) {
                                        Result.failure(error)
                                    }
                                }
                            }
                            val result = detail?.getOrNull()
                            if (selected != null && result != null) {
                                val source = deck ?: Deck(0L, selected.deckTitle, Subject.OTHER, 0, 0)
                                val missed = result.mistakes.map { it.questionIndex }.filter { source.questionIndex(it) >= 0 }.toSet()
                                val retry: (() -> Unit)? = if (!source.archived && missed.isNotEmpty() && activeId == null) {
                                    {
                                        tests.start(source, TestSettings(missed.size), missed)
                                        pop()
                                        openMaterial(source.id, StudyMaterial.TESTS)
                                    }
                                } else null
                                TestResultScreen(
                                    deck = source.copy(title = selected.deckTitle), result = result, onBack = back,
                                    onRetryMistakes = retry, noRetryQuestions = missed.isEmpty(),
                                    onRestart = null, onOpenProgress = back, onRetrySave = null, showPhotos = false
                                )
                            } else if (history == ProgressState.ReadError || detail?.isFailure == true ||
                                (history is ProgressState.Ready && selected == null)) {
                                AlertDialog(onDismissRequest = back, title = { Text("Не удалось открыть результат") },
                                    confirmButton = { TextButton(onClick = {
                                        if (selected == null) progress.reload() else retryCount++
                                    }) { Text("Повторить") } },
                                    dismissButton = { TextButton(onClick = back) { Text("Назад") } })
                            } else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                androidx.compose.material3.CircularProgressIndicator()
                            }
                        }

                        Page.LINKS -> {
                            val key = ReviewKey(checkNotNull(screen.deckId), checkNotNull(screen.index))
                            CardLinksScreen(state, key, back, { id, index -> openMaterial(id, StudyMaterial.CARDS, index) }) { link, linked ->
                                change { home.link(link, linked) }
                            }
                        }

                        Page.DECK_EDITOR -> if (screen.deckId != null && deck == null) {
                            DeckEditorLoading(state.deckLoadError, home::loadDecks, back)
                        } else DeckEditorScreen(deck, back, home::saveDeck) { id ->
                            pop()
                            if (stack.last().page != Page.CARDS) openMaterial(id, StudyMaterial.CARDS)
                        }

                        else -> if (deck == null) DeckEditorLoading(state.deckLoadError, home::loadDecks, back) else {
                            when (screen.page) {
                                Page.CARDS -> CardsScreen(
                                    deck, screen.index ?: 0, ::setCardIndex, back,
                                    onEdit = if (deck.isLocal) ({ push(Destination(Page.DECK_EDITOR, deck.id)) }) else null,
                                    onEditCard = if (deck.isLocal) ({ index -> push(Destination(Page.CARD_EDITOR, deck.id, index)) }) else null,
                                    onFavorite = if (deck.isLocal) ({ key, favorite -> change { home.favorite(key, favorite) } }) else null,
                                    onLinks = if (deck.isLocal) ({ key -> push(Destination(Page.LINKS, key.deckId, key.cardIndex)) }) else null,
                                    onDelete = if (deck.isLocal) ({ index ->
                                        pendingDelete = DeleteRequest(deck.preview.cards[index].term) {
                                            home.deleteItem(deck.id, deck.cardPosition(index), question = false)
                                            setCardIndex(index.coerceAtMost((deck.cardCount - 2).coerceAtLeast(0)))
                                        }
                                    }) else null
                                )

                                Page.CARD_EDITOR -> CardEditorScreen(deck, screen.index, back, home::saveCard) { index ->
                                    pop()
                                    setCardIndex(index)
                                }
                                Page.QUESTION_EDITOR -> QuestionEditorScreen(deck, screen.index, back, home::saveQuestion)
                                Page.TESTS -> TestFlow(
                                    deck, tests, back, { push(Destination(Page.PROGRESS)) },
                                    onEditQuestion = { index -> push(Destination(Page.QUESTION_EDITOR, deck.id, index)) },
                                    onDeleteQuestion = { index ->
                                        pendingDelete = DeleteRequest(deck.preview.questions[index].prompt) {
                                            home.deleteItem(deck.id, deck.questionPosition(index), question = true)
                                        }
                                    },
                                    recordAttempt = progress::record
                                )
                                else -> Unit
                            }
                        }
                    }
                }
            }
            if (selectedTab != null) StudyNavigationBar(selectedTab, ::selectTab)
        }
        pendingDelete?.let { request ->
            ConfirmDelete(request.label, { pendingDelete = null }) {
                pendingDelete = null
                change(request.action)
            }
        }
        actionError?.let { error ->
            AlertDialog(
                onDismissRequest = { actionError = null }, text = { Text(error) },
                confirmButton = { TextButton(onClick = { actionError = null }) { Text("Закрыть") } }
            )
        }
    }
}
