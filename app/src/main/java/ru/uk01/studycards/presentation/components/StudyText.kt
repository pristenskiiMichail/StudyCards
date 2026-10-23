package ru.uk01.studycards.presentation.components

import java.util.Locale

internal fun Int.cards() = quantity("карточка", "карточки", "карточек")

internal fun Int.decks() = quantity("набор", "набора", "наборов")

private fun Int.quantity(one: String, few: String, many: String): String {
    val noun = when {
        this % 100 in 11..14 -> many
        this % 10 == 1 -> one
        this % 10 in 2..4 -> few
        else -> many
    }
    return "$this $noun"
}

internal fun timeLabel(seconds: Long): String = String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
