# Study Cards

[![Android](https://github.com/pristenskiiMichail/StudyCards/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/pristenskiiMichail/StudyCards/actions/workflows/android.yml)
[**Скачать APK 1.0**](https://github.com/pristenskiiMichail/StudyCards/releases/download/v1.0/StudyCards-1.0.apk) · [Что изменилось](https://github.com/pristenskiiMichail/StudyCards/releases/tag/v1.0) · [Сборка](#сборка)

Android-приложение для подготовки к экзаменам и собеседованиям. Оно рассчитывает дату следующего повторения для каждой карточки, собирает тест по ошибкам и показывает, сколько материала осталось до экзамена. Учиться можно офлайн и без регистрации.

**Kotlin · Jetpack Compose · Material 3 · Room · Coroutines · StateFlow · Koin**

| Повторение | Экзамен | Календарь занятий |
| :---: | :---: | :---: |
| <img src="docs/screenshots/review.png" width="240" alt="Карточка по Kotlin и варианты оценки"> | <img src="docs/screenshots/quiz.png" width="240" alt="Вопрос экзамена без подсказок"> | <img src="docs/screenshots/progress.png" width="240" alt="Статистика и активность за четыре недели"> |

<details>
<summary>Посмотреть, как проходит экзамен и разбор ошибок</summary>

![Экзамен по Kotlin, разбор ошибки и календарь занятий](docs/demo.gif)

</details>

## Первое занятие

Встроенный набор **«Основы Kotlin»** содержит четыре карточки и три вопроса. В библиотеке также есть SQL, чистая архитектура и английский для IT.

1. На главной странице нажмите **«Выбрать набор»** или **«К повторению»**. Выберите «Из выбранного набора» → «Основы Kotlin» → «Начать повторение». Вспомните, чем `val` отличается от `var`, и откройте ответ.
2. Оцените, как легко дался ответ. После **«Не знаю»** карточка вернётся в план через час. Последовательные оценки **«Знаю»** увеличивают интервал до 3, 7, 14 и 30 дней.
3. На главной странице нажмите **«Тесты»** у того же набора. В тренировке можно проверить ответ сразу, а в режиме **«Экзамен»** разбор открывается только в конце. После теста можно повторить вопросы, в которых были ошибки.

## Возможности

- Создавайте наборы с фотографиями и пояснениями. Связывайте карточки друг с другом и добавляйте их в избранное.
- Выбирайте один или несколько вариантов, вводите ответ текстом или отвечайте «верно / неверно». Можно включить таймер, перемешать вопросы и продолжить прерванный тест.
- В разделе **«Прогресс»** задайте отдельную дату экзамена для каждого набора. Приложение рассчитает дневную цель. Календарь за 7 или 28 дней фильтрует историю занятий, а список сложных карточек показывает, какие темы стоит повторить.
- В профиле доступны светлая, тёмная и системная темы. Можно выбрать время повторения и включить уведомления.
- Обмен наборами поддерживает импорт JSON и ZIP. При экспорте приложение упаковывает набор и фотографии в ZIP. Архив набора не включает личную историю занятий.

## Архитектура

```mermaid
flowchart LR
    UI["app · Compose и ViewModel"] --> D["domain · Правила обучения"]
    UI --> R["data · Репозитории"]
    R --> D
    R --> DB[("Room")]
    R --> F["Файлы и настройки"]
```

[Модуль domain](domain/src/main/kotlin/ru/uk01/studycards/domain) работает на JVM без Android. [Модуль data](data/src/main/kotlin/ru/uk01/studycards/data) содержит реализации репозиториев и миграции. [Модуль app](app/src/main/java/ru/uk01/studycards) отвечает за экраны, системные уведомления и [связывание зависимостей через Koin](app/src/main/java/ru/uk01/studycards/StudyApplication.kt).

| Задача | Как устроено |
| --- | --- |
| Не показать карточку раньше срока | [Планировщик](domain/src/main/kotlin/ru/uk01/studycards/domain/review/CardReview.kt) различает прогноз на выбранный день и подборку, готовую к повторению сейчас. [Репозиторий](data/src/main/kotlin/ru/uk01/studycards/data/review/LocalReviewRepository.kt) сохраняет оценку и расписание в одной транзакции. |
| Восстановить тест | [ViewModel](app/src/main/java/ru/uk01/studycards/presentation/test/ActiveTestViewModel.kt) публикует состояние через `StateFlow`. [Хранилище](data/src/main/kotlin/ru/uk01/studycards/data/test/TestStorage.kt) записывает в `AtomicFile` режим, ответы, позицию, время и порядок вариантов. |
| Быстро открыть историю | [Room](data/src/main/kotlin/ru/uk01/studycards/data/test/HistoryDatabase.kt) отдаёт сводку без содержимого вопросов. Подробные ответы читаются при открытии попытки. [Схемы баз](data/schemas) хранятся в Git. |
| Проверить импорт | [DeckExchange](data/src/main/kotlin/ru/uk01/studycards/data/exchange/DeckExchange.kt) проверяет формат файла, идентификаторы, связи карточек и вложенные изображения. |

## Сборка

Нужны **JDK 17**, **Android SDK Platform 36** и устройство либо эмулятор с **Android 10 (API 29)** или новее. Проект можно открыть в Android Studio и запустить конфигурацию `app`. Сервер и ключи API не нужны.

```bash
git clone https://github.com/pristenskiiMichail/StudyCards.git
cd StudyCards
```

Для запуска из терминала укажите `ANDROID_HOME` или `sdk.dir` в `local.properties`. В PowerShell используйте `.\gradlew.bat` вместо `./gradlew`.

```bash
./gradlew :app:assembleDebug
./gradlew :domain:test :app:testDebugUnitTest :app:lintDebug
# Для следующей команды подключите тестовое устройство или эмулятор
./gradlew :data:connectedDebugAndroidTest :app:connectedDebugAndroidTest
```

Отладочный APK появится в `app/build/outputs/apk/debug/app-debug.apk`. У него отдельный идентификатор `ru.uk01.studycards.debug`, поэтому его можно установить рядом с релизом.

[Тесты правил обучения](domain/src/test/kotlin/ru/uk01/studycards/domain/StudyRulesTest.kt) · [Проверки Room и настроек](data/src/androidTest/java/ru/uk01/studycards/data/test/StorageTest.kt) · [Тесты интерфейса](app/src/androidTest/java/ru/uk01/studycards/StudyScreensTest.kt) · [Автоматическая проверка на GitHub](.github/workflows/android.yml)

## Обновление с версии 0.1

Релиз 1.0 подписан отдельным ключом. Android может отклонить установку поверх старой отладочной версии с тем же идентификатором. Сначала экспортируйте свои наборы в ZIP и убедитесь, что копии доступны за пределами приложения. Удаление прежней версии сотрёт локальные данные, включая историю и расписание.

[Источники изображений](ASSET-CREDITS.md) · [Лицензия Material Icons](MATERIAL-ICONS-LICENSE.txt)
