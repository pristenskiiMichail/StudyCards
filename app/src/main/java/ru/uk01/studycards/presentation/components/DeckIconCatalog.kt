package ru.uk01.studycards.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import ru.uk01.studycards.R
import ru.uk01.studycards.domain.library.DeckIcon

internal enum class DeckIconCategory(val label: String, val tint: Color) {
    CATS("Коты", Color(0xFFFFE3D2)),
    STUDY("Учёба", Color(0xFFFFEDCE)),
    TECH("Технологии", Color(0xFFEEE7F7)),
    SCIENCE("Наука", Color(0xFFE1EFE7)),
    ARTS("Творчество", Color(0xFFF9E2E9)),
    PLANNING("Планирование", Color(0xFFE3ECF9)),
    EVERYDAY("Разное", Color(0xFFF3E5D8))
}

internal data class DeckIconStyle(
    val label: String,
    @DrawableRes val drawable: Int,
    val category: DeckIconCategory,
    val tint: Color = category.tint
)

private val deckIconStyles = DeckIcon.entries.associateWith { icon ->
    when (icon) {
        DeckIcon.CAT -> DeckIconStyle("Кот", R.drawable.ic_home, DeckIconCategory.CATS)
        DeckIcon.PAW -> DeckIconStyle("Лапка", R.drawable.deck_icon_paw, DeckIconCategory.CATS)
        DeckIcon.CAT_SLEEP -> DeckIconStyle("Спящий кот", R.drawable.deck_icon_cat_sleep, DeckIconCategory.CATS)
        DeckIcon.CAT_WAVE -> DeckIconStyle("Приветствие", R.drawable.deck_icon_cat_wave, DeckIconCategory.CATS)
        DeckIcon.CAT_LEAP -> DeckIconStyle("Прыжок", R.drawable.deck_icon_cat_leap, DeckIconCategory.CATS)
        DeckIcon.CAT_LOAF -> DeckIconStyle("Кот-буханка", R.drawable.deck_icon_cat_loaf, DeckIconCategory.CATS)
        DeckIcon.CAT_BOX -> DeckIconStyle("Кот в коробке", R.drawable.deck_icon_cat_box, DeckIconCategory.CATS)
        DeckIcon.CAT_CURIOUS -> DeckIconStyle("Любопытный кот", R.drawable.deck_icon_cat_curious, DeckIconCategory.CATS)
        DeckIcon.YARN -> DeckIconStyle("Клубок", R.drawable.deck_icon_yarn, DeckIconCategory.CATS)

        DeckIcon.CARDS -> DeckIconStyle("Карточки", R.drawable.ic_layers, DeckIconCategory.STUDY)
        DeckIcon.BOOK -> DeckIconStyle("Книга", R.drawable.deck_icon_book, DeckIconCategory.STUDY)
        DeckIcon.NOTEBOOK -> DeckIconStyle("Тетрадь", R.drawable.deck_icon_notebook, DeckIconCategory.STUDY)
        DeckIcon.PENCIL -> DeckIconStyle("Карандаш", R.drawable.deck_icon_pencil, DeckIconCategory.STUDY)
        DeckIcon.GRADUATION -> DeckIconStyle("Выпуск", R.drawable.deck_icon_graduation, DeckIconCategory.STUDY)
        DeckIcon.LANGUAGE -> DeckIconStyle("Языки", R.drawable.ic_translate, DeckIconCategory.STUDY, Color(0xFFE4EFE9))
        DeckIcon.CHECKLIST -> DeckIconStyle("Задания", R.drawable.deck_icon_checklist, DeckIconCategory.STUDY)
        DeckIcon.BOOKMARK -> DeckIconStyle("Закладка", R.drawable.deck_icon_bookmark, DeckIconCategory.STUDY)
        DeckIcon.HEADPHONES -> DeckIconStyle("Наушники", R.drawable.deck_icon_headphones, DeckIconCategory.STUDY)
        DeckIcon.LIGHTBULB -> DeckIconStyle("Идея", R.drawable.deck_icon_lightbulb, DeckIconCategory.STUDY)
        DeckIcon.QUOTE -> DeckIconStyle("Цитата", R.drawable.deck_icon_quote, DeckIconCategory.STUDY)
        DeckIcon.PUZZLE -> DeckIconStyle("Пазл", R.drawable.deck_icon_puzzle, DeckIconCategory.STUDY)

        DeckIcon.CODE -> DeckIconStyle("Код", R.drawable.ic_code, DeckIconCategory.TECH, Color(0xFFFFE3D2))
        DeckIcon.DATABASE -> DeckIconStyle("Базы данных", R.drawable.ic_dns, DeckIconCategory.TECH)
        DeckIcon.ARCHITECTURE -> DeckIconStyle("Схема", R.drawable.ic_architecture, DeckIconCategory.TECH, Color(0xFFFFEDCE))
        DeckIcon.TERMINAL -> DeckIconStyle("Терминал", R.drawable.deck_icon_terminal, DeckIconCategory.TECH)
        DeckIcon.CHIP -> DeckIconStyle("Микросхема", R.drawable.deck_icon_chip, DeckIconCategory.TECH)
        DeckIcon.NETWORK -> DeckIconStyle("Сеть", R.drawable.deck_icon_network, DeckIconCategory.TECH)
        DeckIcon.CLOUD -> DeckIconStyle("Облако", R.drawable.deck_icon_cloud, DeckIconCategory.TECH)
        DeckIcon.KEYBOARD -> DeckIconStyle("Клавиатура", R.drawable.deck_icon_keyboard, DeckIconCategory.TECH)
        DeckIcon.ROBOT -> DeckIconStyle("Робот", R.drawable.deck_icon_robot, DeckIconCategory.TECH)

        DeckIcon.ATOM -> DeckIconStyle("Атом", R.drawable.deck_icon_atom, DeckIconCategory.SCIENCE)
        DeckIcon.FLASK -> DeckIconStyle("Колба", R.drawable.deck_icon_flask, DeckIconCategory.SCIENCE)
        DeckIcon.MICROSCOPE -> DeckIconStyle("Микроскоп", R.drawable.deck_icon_microscope, DeckIconCategory.SCIENCE)
        DeckIcon.DNA -> DeckIconStyle("ДНК", R.drawable.deck_icon_dna, DeckIconCategory.SCIENCE)
        DeckIcon.PLANET -> DeckIconStyle("Планета", R.drawable.deck_icon_planet, DeckIconCategory.SCIENCE)
        DeckIcon.TELESCOPE -> DeckIconStyle("Телескоп", R.drawable.deck_icon_telescope, DeckIconCategory.SCIENCE)
        DeckIcon.PI -> DeckIconStyle("Число π", R.drawable.deck_icon_pi, DeckIconCategory.SCIENCE)
        DeckIcon.COMPASS -> DeckIconStyle("Компас", R.drawable.deck_icon_compass, DeckIconCategory.SCIENCE)
        DeckIcon.MAGNET -> DeckIconStyle("Магнит", R.drawable.deck_icon_magnet, DeckIconCategory.SCIENCE)

        DeckIcon.PALETTE -> DeckIconStyle("Палитра", R.drawable.deck_icon_palette, DeckIconCategory.ARTS)
        DeckIcon.BRUSH -> DeckIconStyle("Кисть", R.drawable.deck_icon_brush, DeckIconCategory.ARTS)
        DeckIcon.MUSIC -> DeckIconStyle("Музыка", R.drawable.deck_icon_music, DeckIconCategory.ARTS)
        DeckIcon.CAMERA -> DeckIconStyle("Камера", R.drawable.deck_icon_camera, DeckIconCategory.ARTS)
        DeckIcon.FILM -> DeckIconStyle("Кино", R.drawable.deck_icon_film, DeckIconCategory.ARTS)
        DeckIcon.MASK -> DeckIconStyle("Театр", R.drawable.deck_icon_mask, DeckIconCategory.ARTS)
        DeckIcon.PEN -> DeckIconStyle("Перо", R.drawable.deck_icon_pen, DeckIconCategory.ARTS)
        DeckIcon.DESIGN -> DeckIconStyle("Геометрия", R.drawable.deck_icon_design, DeckIconCategory.ARTS)
        DeckIcon.ORIGAMI -> DeckIconStyle("Оригами", R.drawable.deck_icon_origami, DeckIconCategory.ARTS)

        DeckIcon.FOLDER -> DeckIconStyle("Папка", R.drawable.ic_folder_open, DeckIconCategory.PLANNING, Color(0xFFF0E8F5))
        DeckIcon.CALENDAR -> DeckIconStyle("Календарь", R.drawable.ic_calendar_month, DeckIconCategory.PLANNING, Color(0xFFFFE1E8))
        DeckIcon.PROGRESS -> DeckIconStyle("График", R.drawable.ic_progress, DeckIconCategory.PLANNING)
        DeckIcon.CLOCK -> DeckIconStyle("Часы", R.drawable.deck_icon_clock, DeckIconCategory.PLANNING)
        DeckIcon.TIMER -> DeckIconStyle("Таймер", R.drawable.deck_icon_timer, DeckIconCategory.PLANNING)
        DeckIcon.TARGET -> DeckIconStyle("Цель", R.drawable.deck_icon_target, DeckIconCategory.PLANNING)
        DeckIcon.FLAG -> DeckIconStyle("Флажок", R.drawable.deck_icon_flag, DeckIconCategory.PLANNING)
        DeckIcon.STAR -> DeckIconStyle("Звезда", R.drawable.deck_icon_star, DeckIconCategory.PLANNING)
        DeckIcon.TROPHY -> DeckIconStyle("Кубок", R.drawable.deck_icon_trophy, DeckIconCategory.PLANNING)

        DeckIcon.COFFEE -> DeckIconStyle("Кофе", R.drawable.deck_icon_coffee, DeckIconCategory.EVERYDAY)
        DeckIcon.MOON -> DeckIconStyle("Луна", R.drawable.deck_icon_moon, DeckIconCategory.EVERYDAY)
        DeckIcon.SUN -> DeckIconStyle("Солнце", R.drawable.deck_icon_sun, DeckIconCategory.EVERYDAY)
        DeckIcon.PLANT -> DeckIconStyle("Росток", R.drawable.deck_icon_plant, DeckIconCategory.EVERYDAY)
        DeckIcon.HEART -> DeckIconStyle("Сердце", R.drawable.deck_icon_heart, DeckIconCategory.EVERYDAY)
        DeckIcon.MOUNTAIN -> DeckIconStyle("Горы", R.drawable.deck_icon_mountain, DeckIconCategory.EVERYDAY)
        DeckIcon.UMBRELLA -> DeckIconStyle("Зонт", R.drawable.deck_icon_umbrella, DeckIconCategory.EVERYDAY)
        DeckIcon.GIFT -> DeckIconStyle("Подарок", R.drawable.deck_icon_gift, DeckIconCategory.EVERYDAY)
        DeckIcon.ROCKET -> DeckIconStyle("Ракета", R.drawable.deck_icon_rocket, DeckIconCategory.EVERYDAY)
    }
}

internal fun DeckIcon.style(): DeckIconStyle = deckIconStyles.getValue(this)

internal val deckIconsByCategory: Map<DeckIconCategory, List<DeckIcon>> =
    DeckIcon.entries.groupBy { it.style().category }
