package ru.uk01.studycards.data.demo

import ru.uk01.studycards.domain.library.DeckPreview
import ru.uk01.studycards.domain.library.Flashcard
import ru.uk01.studycards.domain.library.SamplePhoto
import ru.uk01.studycards.domain.test.TestQuestion

internal val kotlinPreview = DeckPreview(
    cards = listOf(
        Flashcard("val и var", "val объявляет переменную, которой нельзя присвоить новое значение. var допускает повторное присваивание."),
        Flashcard("Nullable-тип", "Тип со знаком ? допускает null. Например, String? может хранить строку или null."),
        Flashcard("Безопасный вызов", "Оператор ?. выполняет вызов, если значение слева не равно null. Иначе результатом становится null."),
        Flashcard("data class", "Класс для хранения данных. Kotlin автоматически создаёт для него equals, hashCode, toString и copy.")
    ),
    questions = listOf(
        TestQuestion(
            "Как объявить переменную, которой потом можно присвоить другое значение?",
            listOf("val", "var", "fun"),
            correctIndex = 1,
            explanation = "Переменную, объявленную через var, можно переназначить."
        ),
        TestQuestion(
            "Как записать тип строки, допускающий null?",
            listOf("String?", "String!", "null<String>"),
            correctIndex = 0,
            explanation = "Знак вопроса после имени типа означает, что допустимо значение null."
        ),
        TestQuestion(
            "Что вернёт name?.length, если name равен null?",
            listOf("0", "Пустую строку", "null"),
            correctIndex = 2,
            explanation = "Безопасный вызов пропускает обращение к length и возвращает null."
        )
    )
)

internal val databasesPreview = DeckPreview(
    cards = listOf(
        Flashcard("Первичный ключ", "Столбец или набор столбцов, который однозначно идентифицирует каждую строку таблицы."),
        Flashcard("Внешний ключ", "Ограничение, связывающее значения в одной таблице с ключом другой таблицы."),
        Flashcard("INNER JOIN", "Соединение, которое возвращает строки с совпадением по заданному условию.")
    ),
    questions = listOf(
        TestQuestion(
            "Какое предложение SQL фильтрует строки перед группировкой?",
            listOf("ORDER BY", "HAVING", "WHERE"),
            correctIndex = 2,
            explanation = "WHERE отбирает отдельные строки, а HAVING отбирает уже сформированные группы."
        ),
        TestQuestion(
            "Какое соединение сохраняет все строки левой таблицы?",
            listOf("LEFT JOIN", "INNER JOIN", "CROSS JOIN"),
            correctIndex = 0,
            explanation = "LEFT JOIN сохраняет строку слева, даже если совпадение справа отсутствует."
        )
    )
)

internal val architecturePreview = DeckPreview(
    cards = listOf(
        Flashcard("Предметный слой", "Содержит модели предметной области и правила, по которым приложение выполняет действия."),
        Flashcard("Use case", "Операция предметного слоя, которая выполняет отдельный сценарий, например загрузку учебного набора."),
        Flashcard("Репозиторий", "Интерфейс доступа к данным, за которым могут находиться база, сеть или демонстрационные данные.")
    ),
    questions = listOf(
        TestQuestion(
            "Где определяется правило расчёта даты следующего повторения?",
            listOf("В Compose-компоненте", "В предметном слое", "В ресурсах Android"),
            correctIndex = 1,
            explanation = "Правило повторения относится к предметной логике и может работать без интерфейса."
        ),
        TestQuestion(
            "Что связывает предметную логику с источником данных?",
            listOf("Интерфейс репозитория", "Иконка приложения", "Тема Compose"),
            correctIndex = 0,
            explanation = "Реализация репозитория предоставляет данные через интерфейс предметного слоя."
        )
    )
)

internal val englishPreview = DeckPreview(
    cards = listOf(
        Flashcard("Keyboard", "Клавиатура. Устройство для ввода текста и команд.", SamplePhoto.KEYBOARD),
        Flashcard("Requirement", "Требование. Например, a functional requirement — функциональное требование."),
        Flashcard("Release", "Выпуск новой версии программы. Как глагол — выпускать или публиковать версию."),
        Flashcard("Dependency", "Зависимость. Например, библиотека, которая нужна проекту для сборки или работы.")
    ),
    questions = listOf(
        TestQuestion(
            "Как называется предмет на фотографии?",
            listOf("Mouse", "Keyboard", "Monitor"),
            correctIndex = 1,
            explanation = "Keyboard — клавиатура. Слово key означает «клавиша».",
            photo = SamplePhoto.KEYBOARD
        ),
        TestQuestion(
            "Как переводится выражение to reproduce a bug?",
            listOf("Воспроизвести ошибку", "Исправить ошибку", "Скрыть ошибку"),
            correctIndex = 0,
            explanation = "To reproduce a bug означает повторить действия, которые приводят к ошибке."
        ),
        TestQuestion(
            "Какое слово означает «требование»?",
            listOf("Release", "Requirement", "Repository"),
            correctIndex = 1,
            explanation = "Requirement — требование. Release означает выпуск, repository — репозиторий."
        )
    )
)
