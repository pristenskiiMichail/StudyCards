package ru.uk01.studycards

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudyScreensTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun tap(text: String) {
        ui.waitUntil(10000) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        ui.onAllNodesWithText(text).onFirst().performClick()
    }

    @Test fun profileOffersPersistentThemeChoice() {
        tap("Профиль")
        tap("Тёмная")
        tap("Сохранить профиль")
        ui.onNodeWithText("Профиль сохранён").assertExists()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Тёмная").assertIsSelected()
        tap("Как в системе")
        tap("Сохранить профиль")
    }

    @Test fun calendarTogglesBetweenWeekAndMonth() {
        tap("Прогресс")
        tap("Календарь за 28 дней")
        ui.onNodeWithText("Активность за 28 дней").assertExists()
        tap("Показать неделю")
        ui.onNodeWithText("За 7 дней").assertExists()
    }

    @Test fun examDoesNotRevealTheAnswer() {
        tap("Тесты")
        tap("Экзамен")
        tap("Начать тест")
        tap("var")
        ui.onNodeWithText("Проверить ответ").assertDoesNotExist()
        tap("Завершить тест")
        tap("Завершить")
        ui.onNodeWithText("Результат теста").assertExists()
        tap("Прогресс")
        tap("Главная")
        ui.onNodeWithText("Продолжить тест", substring = true).assertDoesNotExist()
        tap("Тесты")
        ui.onNodeWithText("Начать тест").assertExists()
    }
}
