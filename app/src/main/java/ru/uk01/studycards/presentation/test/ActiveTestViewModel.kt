package ru.uk01.studycards.presentation.test

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.test.ActiveTestRepository
import ru.uk01.studycards.domain.test.QuestionAnswer
import ru.uk01.studycards.domain.test.TestSession
import ru.uk01.studycards.domain.test.TestSettings

internal data class ActiveTestState(
    val test: TestSession? = null,
    val loading: Boolean = true,
    val storageError: Boolean = false
)

internal class ActiveTestViewModel(private val repository: ActiveTestRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(ActiveTestState())
    val state = mutableState.asStateFlow()
    private val writes = Channel<TestSession?>(Channel.CONFLATED)

    init {
        viewModelScope.launch {
            try {
                mutableState.value = ActiveTestState(repository.load(), loading = false)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                mutableState.value = ActiveTestState(loading = false, storageError = true)
            }
            for (snapshot in writes) {
                try {
                    repository.save(snapshot)
                    if (mutableState.value.storageError) mutableState.value = mutableState.value.copy(storageError = false)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    mutableState.value = mutableState.value.copy(storageError = true)
                }
            }
        }
    }

    fun start(deck: Deck, settings: TestSettings, mistakes: Set<Int>? = null) =
        publish(TestSession.start(deck, settings, mistakes))

    fun clear() = publish(null)

    fun checkpoint() {
        if (!mutableState.value.loading) writes.trySend(mutableState.value.test)
    }

    fun answer(value: QuestionAnswer) = update { test ->
        val answers = test.answers.toMutableList().apply { set(test.position, value) }
        test.copy(answers = answers, checked = false)
    }

    fun check() = update { it.copy(checked = !it.settings.exam) }

    fun move(by: Int) = update {
        it.copy(position = (it.position + by).coerceIn(it.questions.indices), checked = false)
    }

    fun finish() = update { it.copy(finishedAt = System.currentTimeMillis()) }

    fun tick(millis: Long) {
        val previous = mutableState.value.test ?: return
        if (previous.finishedAt != null) return
        val elapsed = previous.elapsedMillis + millis
        val limit = previous.settings.minutes?.let { it * 60_000L }
        if (limit != null && elapsed >= limit) {
            publish(previous.copy(elapsedMillis = limit, finishedAt = System.currentTimeMillis()))
        } else {
            publish(
                previous.copy(elapsedMillis = elapsed),
                persist = elapsed / 30_000L != previous.elapsedMillis / 30_000L
            )
        }
    }

    private fun update(change: (TestSession) -> TestSession) {
        val test = mutableState.value.test ?: return
        if (test.finishedAt == null) publish(change(test))
    }

    private fun publish(test: TestSession?, persist: Boolean = true) {
        mutableState.value = mutableState.value.copy(test = test)
        if (persist) writes.trySend(test)
    }
}
