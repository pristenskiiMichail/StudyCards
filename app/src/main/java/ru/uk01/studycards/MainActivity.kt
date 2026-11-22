package ru.uk01.studycards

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
import ru.uk01.studycards.data.demo.DemoStudyHomeRepository
import ru.uk01.studycards.data.library.LocalDeckRepository
import ru.uk01.studycards.data.profile.LocalStudyProfile
import ru.uk01.studycards.data.reminders.StudyReminders
import ru.uk01.studycards.data.review.LocalReviewRepository
import ru.uk01.studycards.data.test.LocalActiveTest
import ru.uk01.studycards.data.test.LocalTestHistory
import ru.uk01.studycards.domain.library.LoadStudyHome
import ru.uk01.studycards.presentation.exchange.ExchangeViewModel
import ru.uk01.studycards.presentation.home.HomeViewModel
import ru.uk01.studycards.presentation.navigation.StudyApp
import ru.uk01.studycards.presentation.progress.ProgressViewModel
import ru.uk01.studycards.presentation.test.ActiveTestViewModel

class MainActivity : ComponentActivity() {
    private val decks by lazy { LocalDeckRepository(applicationContext) }
    private val home: HomeViewModel by viewModels {
        viewModelFactory {
            initializer {
                HomeViewModel(
                    LoadStudyHome(DemoStudyHomeRepository()), LocalReviewRepository(applicationContext),
                    decks, LocalStudyProfile(applicationContext)
                )
            }
        }
    }
    private val progress: ProgressViewModel by viewModels {
        viewModelFactory { initializer { ProgressViewModel(LocalTestHistory(applicationContext)) } }
    }
    private val tests: ActiveTestViewModel by viewModels {
        viewModelFactory { initializer { ActiveTestViewModel(LocalActiveTest(applicationContext)) } }
    }
    private val exchange: ExchangeViewModel by viewModels {
        viewModelFactory { initializer { ExchangeViewModel(applicationContext, decks) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT
            )
        )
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
