package ru.uk01.studycards

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.launch
import ru.uk01.studycards.data.reminders.StudyReminders
import ru.uk01.studycards.presentation.exchange.ExchangeViewModel
import ru.uk01.studycards.presentation.home.HomeViewModel
import ru.uk01.studycards.presentation.navigation.StudyApp
import ru.uk01.studycards.presentation.progress.ProgressViewModel
import ru.uk01.studycards.presentation.test.ActiveTestViewModel

class MainActivity : ComponentActivity() {
    private val graph get() = (application as StudyApplication).graph
    private inline fun <reified T : androidx.lifecycle.ViewModel> studyModel() = viewModels<T> {
        viewModelFactory { initializer { graph.get<T>() } }
    }
    private val home by studyModel<HomeViewModel>()
    private val progress by studyModel<ProgressViewModel>()
    private val tests by studyModel<ActiveTestViewModel>()
    private val exchange by studyModel<ExchangeViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT
            )
        )
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    home.refreshClock()
                    val state = home.state.value
                    val now = state.now.toEpochMilli()
                    val nextDue = state.schedule.orEmpty().asSequence().filter { it.grade != null && it.dueAtMillis > now }
                        .minOfOrNull { it.dueAtMillis } ?: Long.MAX_VALUE
                    val nextMinute = 60_000L - now % 60_000L
                    delay(minOf(nextMinute, nextDue - now).coerceAtLeast(50L))
                }
            }
        }
        setContent { StudyApp(home, progress, tests, exchange, ::refreshReminders) }
    }

    override fun onResume() {
        super.onResume()
        refreshReminders()
    }

    private fun refreshReminders() {
        lifecycleScope.launch {
            runCatching { StudyReminders.refresh(applicationContext) }
        }
    }
}
