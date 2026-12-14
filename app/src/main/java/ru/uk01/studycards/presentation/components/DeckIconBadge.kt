package ru.uk01.studycards.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.library.DeckIcon
import ru.uk01.studycards.domain.library.Subject
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.adaptiveTint

internal val Deck.displayIcon: DeckIcon
    get() = icon ?: when (subject) {
        Subject.OTHER -> DeckIcon.FOLDER
        Subject.PROGRAMMING -> DeckIcon.CODE
        Subject.DATABASES -> DeckIcon.DATABASE
        Subject.ARCHITECTURE -> DeckIcon.ARCHITECTURE
        Subject.ENGLISH -> DeckIcon.LANGUAGE
    }

@Composable
internal fun DeckIconBadge(
    icon: DeckIcon,
    size: Dp = 40.dp,
    describe: Boolean = false
) {
    val style = icon.style()
    Box(
        Modifier.size(size).background(adaptiveTint(style.tint), RoundedCornerShape(13.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(style.drawable),
            contentDescription = if (describe) "Иконка набора · ${style.label}" else null,
            tint = Ink,
            modifier = Modifier.size(size * .58f)
        )
    }
}
