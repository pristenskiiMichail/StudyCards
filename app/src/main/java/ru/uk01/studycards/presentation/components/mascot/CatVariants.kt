package ru.uk01.studycards.presentation.components.mascot

internal enum class CatGesture(val duration: Int) {
    PRESS(1170), PULL(1370), LIFT(1420), TOSS(1510), PEEK(1510), TAP(1270),
    TRACE(1540), TURN(1450), HUG(1380), INSPECT(1540), WAVE(1530), ALIGN(1420), SWEEP(1490)
}

internal enum class CatProp {
    PIN, CARD, PHOTO, BOOK, THREAD, BOX, STAR, BADGE, TIMER, PENCIL,
    FLAG, ERASER, LENS, REPORT, CHART, ENVELOPE, BELL, LAMP, TABS, CALENDAR, CLIP, PAW
}

internal data class CatVariant(
    val description: String,
    val gesture: CatGesture,
    val prop: CatProp
)

private val alternatives = mapOf(
    CatAction.PLAN to listOf(
        CatVariant("Кот отмечает дату кнопкой", CatGesture.PRESS, CatProp.PIN),
        CatVariant("Кот перелистывает день в календаре", CatGesture.TURN, CatProp.CALENDAR),
        CatVariant("Кот поднимает флажок над выбранным днём", CatGesture.LIFT, CatProp.FLAG)
    ),
    CatAction.CARDS to listOf(
        CatVariant("Кот вытягивает карточку за угол", CatGesture.PULL, CatProp.CARD),
        CatVariant("Кот выравнивает стопку карточек обеими лапами", CatGesture.ALIGN, CatProp.TABS),
        CatVariant("Кот показывает закладку в наборе", CatGesture.LIFT, CatProp.BOOK)
    ),
    CatAction.CARD_EDITOR to listOf(
        CatVariant("Кот прижимает угол фотографии", CatGesture.PRESS, CatProp.PHOTO),
        CatVariant("Кот выравнивает фотографию обеими лапами", CatGesture.ALIGN, CatProp.PHOTO),
        CatVariant("Кот рассматривает рисунок под лупой", CatGesture.INSPECT, CatProp.LENS)
    ),
    CatAction.LIBRARY to listOf(
        CatVariant("Кот вытягивает книгу с полки", CatGesture.PULL, CatProp.BOOK),
        CatVariant("Кот заглядывает в коробку с наборами", CatGesture.PEEK, CatProp.BOX),
        CatVariant("Кот пролистывает каталог", CatGesture.TURN, CatProp.TABS)
    ),
    CatAction.LINKS to listOf(
        CatVariant("Кот протягивает нить между карточками", CatGesture.TRACE, CatProp.THREAD),
        CatVariant("Кот соединяет края двух карточек", CatGesture.ALIGN, CatProp.CARD),
        CatVariant("Кот закрепляет карточки скрепкой", CatGesture.PRESS, CatProp.CLIP)
    ),
    CatAction.DECK_EDITOR to listOf(
        CatVariant("Кот выдвигает коробку с карточками", CatGesture.PULL, CatProp.BOX),
        CatVariant("Кот раскладывает вкладки набора", CatGesture.ALIGN, CatProp.TABS),
        CatVariant("Кот ставит на коробку отметку", CatGesture.PRESS, CatProp.BADGE)
    ),
    CatAction.PROFILE to listOf(
        CatVariant("Кот приветствует взмахом лапы", CatGesture.WAVE, CatProp.PAW),
        CatVariant("Кот подбрасывает звёздочку", CatGesture.TOSS, CatProp.STAR),
        CatVariant("Кот обнимает круглый значок", CatGesture.HUG, CatProp.BADGE)
    ),
    CatAction.REVIEW to listOf(
        CatVariant("Кот раскрывает карточку", CatGesture.TURN, CatProp.CARD),
        CatVariant("Кот вытягивает закладку", CatGesture.PULL, CatProp.TABS),
        CatVariant("Кот подносит лампу к слову", CatGesture.LIFT, CatProp.LAMP)
    ),
    CatAction.REVIEW_DONE to listOf(
        CatVariant("Кот машет флажком после повторения", CatGesture.WAVE, CatProp.FLAG),
        CatVariant("Кот показывает значок завершённого занятия", CatGesture.HUG, CatProp.BADGE),
        CatVariant("Кот звонит в колокольчик", CatGesture.TAP, CatProp.BELL)
    ),
    CatAction.TEST_LIBRARY to listOf(
        CatVariant("Кот проводит лапой по списку вопросов", CatGesture.TRACE, CatProp.REPORT),
        CatVariant("Кот вытягивает билет с вопросом", CatGesture.PULL, CatProp.CARD),
        CatVariant("Кот прикрепляет ярлык к тесту", CatGesture.PRESS, CatProp.PIN)
    ),
    CatAction.TEST_SETUP to listOf(
        CatVariant("Кот запускает таймер двумя касаниями", CatGesture.TAP, CatProp.TIMER),
        CatVariant("Кот переворачивает карточку с настройками", CatGesture.TURN, CatProp.CARD),
        CatVariant("Кот закрепляет заметку о тесте", CatGesture.PRESS, CatProp.PIN)
    ),
    CatAction.TEST_QUESTION to listOf(
        CatVariant("Кот рассматривает строку под лупой", CatGesture.INSPECT, CatProp.LENS),
        CatVariant("Кот помечает нужную строку", CatGesture.PRESS, CatProp.PIN),
        CatVariant("Кот открывает черновик", CatGesture.TURN, CatProp.BOOK)
    ),
    CatAction.TEST_CORRECT to listOf(
        CatVariant("Кот ставит лапой отметку верного ответа", CatGesture.PRESS, CatProp.BADGE),
        CatVariant("Кот машет флажком за верный ответ", CatGesture.WAVE, CatProp.FLAG),
        CatVariant("Кот звонит в колокольчик за верный ответ", CatGesture.TAP, CatProp.BELL)
    ),
    CatAction.TEST_INCORRECT to listOf(
        CatVariant("Кот стирает запись на черновике", CatGesture.SWEEP, CatProp.ERASER),
        CatVariant("Кот разглядывает исправление под лупой", CatGesture.INSPECT, CatProp.LENS),
        CatVariant("Кот поднимает лампу и подсвечивает подсказку", CatGesture.LIFT, CatProp.LAMP)
    ),
    CatAction.TEST_RESULT to listOf(
        CatVariant("Кот показывает заработанный значок", CatGesture.HUG, CatProp.BADGE),
        CatVariant("Кот поднимает диаграмму с итогами", CatGesture.LIFT, CatProp.CHART),
        CatVariant("Кот прикрепляет отчёт", CatGesture.PRESS, CatProp.REPORT)
    ),
    CatAction.QUESTION_EDITOR to listOf(
        CatVariant("Кот стирает запись в вопросе", CatGesture.SWEEP, CatProp.ERASER),
        CatVariant("Кот вытягивает карточку с вариантом ответа", CatGesture.PULL, CatProp.CARD),
        CatVariant("Кот обводит вариант ответа карандашом", CatGesture.TRACE, CatProp.PENCIL)
    ),
    CatAction.PROGRESS to listOf(
        CatVariant("Кот отмечает занятие в календаре", CatGesture.PRESS, CatProp.CALENDAR),
        CatVariant("Кот ведёт лапой по линии прогресса", CatGesture.TRACE, CatProp.CHART),
        CatVariant("Кот поднимает значок достижения", CatGesture.LIFT, CatProp.BADGE)
    ),
    CatAction.EXCHANGE to listOf(
        CatVariant("Кот прижимает печать к конверту", CatGesture.PRESS, CatProp.ENVELOPE),
        CatVariant("Кот подаёт папку обеими лапами", CatGesture.ALIGN, CatProp.BOX),
        CatVariant("Кот вытягивает лист из посылки", CatGesture.PULL, CatProp.REPORT)
    )
)

internal fun CatAction.variantAt(index: Int): CatVariant? {
    val variants = alternatives[this] ?: return null
    val slot = Math.floorMod(index, variants.size + 1)
    return if (slot == 0) null else variants[slot - 1]
}
