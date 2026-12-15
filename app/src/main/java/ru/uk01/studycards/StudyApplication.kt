package ru.uk01.studycards

import android.app.Application
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import ru.uk01.studycards.data.demo.DemoStudyHomeRepository
import ru.uk01.studycards.data.library.LocalDeckRepository
import ru.uk01.studycards.data.profile.LocalStudyProfile
import ru.uk01.studycards.data.review.LocalReviewRepository
import ru.uk01.studycards.data.test.LocalActiveTest
import ru.uk01.studycards.data.test.LocalTestHistory
import ru.uk01.studycards.domain.library.LoadStudyHome
import ru.uk01.studycards.presentation.exchange.ExchangeViewModel
import ru.uk01.studycards.presentation.home.HomeViewModel
import ru.uk01.studycards.presentation.progress.ProgressViewModel
import ru.uk01.studycards.presentation.test.ActiveTestViewModel

class StudyApplication : Application() {
    internal val graph by lazy {
        val context = this
        koinApplication {
            modules(module {
                single { LocalDeckRepository(context) }
                single { LocalReviewRepository(context) }
                single { LocalStudyProfile(context) }
                single { LocalTestHistory(context) }
                single { LocalActiveTest(context) }
                single { LoadStudyHome(DemoStudyHomeRepository()) }
                factory { HomeViewModel(get(), get<LocalReviewRepository>(), get<LocalDeckRepository>(), get<LocalStudyProfile>()) }
                factory { ProgressViewModel(get<LocalTestHistory>()) }
                factory { ActiveTestViewModel(get<LocalActiveTest>()) }
                factory { ExchangeViewModel(context, get()) }
            })
        }.koin
    }
}
