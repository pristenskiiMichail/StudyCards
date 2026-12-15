package ru.uk01.studycards.presentation.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.uk01.studycards.domain.test.TestAttempt
import ru.uk01.studycards.domain.test.TestHistoryRepository

internal sealed interface ProgressState {
    data object Loading : ProgressState
    data object ReadError : ProgressState
    data class Ready(val attempts: List<TestAttempt>) : ProgressState
}

internal class ProgressViewModel(private val repository: TestHistoryRepository) : ViewModel() {
    private val mutableState = MutableStateFlow<ProgressState>(ProgressState.Loading)
    val state = mutableState.asStateFlow()
    private val lock = Mutex()

    init {
        reload()
    }

    suspend fun result(id: String) = repository.readResult(id)

    fun reload() {
        viewModelScope.launch {
            lock.withLock {
                mutableState.value = ProgressState.Loading
                readHistory()
            }
        }
    }

    suspend fun record(attempt: TestAttempt) = withContext(NonCancellable) {
        lock.withLock {
            repository.save(attempt)
            readHistory()
        }
    }

    private suspend fun readHistory() {
        mutableState.value = try {
            ProgressState.Ready(repository.readAttempts())
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            ProgressState.ReadError
        }
    }
}
