package ru.uk01.studycards.presentation.library

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.uk01.studycards.R
import ru.uk01.studycards.domain.library.DeckIcon
import ru.uk01.studycards.presentation.components.AnimatedStudyFace
import ru.uk01.studycards.presentation.components.DeckIconBadge
import ru.uk01.studycards.presentation.components.DeckIconCategory
import ru.uk01.studycards.presentation.components.deckIconsByCategory
import ru.uk01.studycards.presentation.components.style
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Muted
import ru.uk01.studycards.presentation.theme.Outline
import ru.uk01.studycards.presentation.theme.Paper
import ru.uk01.studycards.presentation.theme.Peach
import ru.uk01.studycards.presentation.theme.Surface as StudySurface

@Composable
internal fun DeckIconPicker(selected: DeckIcon, enabled: Boolean, onSelect: (DeckIcon) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(StudySurface).border(1.dp, Outline, shape)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = "Выбрать иконку") {
                focus.clearFocus()
                choosing = true
            }.padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedStudyFace(selected) { DeckIconBadge(it) }
        Column(Modifier.weight(1f)) {
            Text("Иконка набора", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            AnimatedStudyFace(selected) { Text(it.style().label, color = Muted, fontSize = 13.sp) }
        }
        Icon(painterResource(R.drawable.ic_arrow_forward), null, tint = Muted, modifier = Modifier.size(20.dp))
    }
    if (choosing && enabled) {
        DeckIconDialog(selected, onClose = { choosing = false }) {
            onSelect(it)
            choosing = false
        }
    }
}

@Composable
private fun DeckIconDialog(selected: DeckIcon, onClose: () -> Unit, onSelect: (DeckIcon) -> Unit) {
    var filter by rememberSaveable { mutableStateOf<DeckIconCategory?>(null) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.widthIn(max = 570.dp).fillMaxWidth(.94f).heightIn(max = 700.dp).fillMaxHeight(.9f),
            color = Paper,
            shape = RoundedCornerShape(26.dp)
        ) {
            Column {
                Row(
                    Modifier.fillMaxWidth().padding(start = 17.dp, end = 8.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Выбери иконку", modifier = Modifier.weight(1f).semantics { heading() },
                        color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onClose) { Text("Отмена") }
                }
                LazyRow(
                    modifier = Modifier.selectableGroup(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    item("all") { FilterChip(filter == null, onClick = { filter = null }, label = { Text("Все") }) }
                    items(DeckIconCategory.entries, key = { it.name }) { category ->
                        FilterChip(
                            filter == category, onClick = { filter = category },
                            label = { Text(category.label) }
                        )
                    }
                }
                key(filter) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 92.dp),
                        modifier = Modifier.weight(1f).selectableGroup(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 5.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for ((category, icons) in deckIconsByCategory) {
                            if (filter != null && filter != category) continue
                            if (filter == null) {
                                item(key = category.name, span = { GridItemSpan(maxLineSpan) }) {
                                    Text(
                                        category.label, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(top = 4.dp).semantics { heading() }
                                    )
                                }
                            }
                            items(icons, key = { it.id }) { icon ->
                                DeckIconTile(icon, selected = selected == icon, onClick = { onSelect(icon) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckIconTile(icon: DeckIcon, selected: Boolean, onClick: () -> Unit) {
    val tint by animateColorAsState(
        if (selected) Peach.copy(alpha = .32f) else StudySurface, tween(180), label = "deck icon"
    )
    val shape = RoundedCornerShape(15.dp)
    Column(
        Modifier.fillMaxWidth().heightIn(min = 88.dp).clip(shape).background(tint)
            .border(1.dp, if (selected) Ink else Outline, shape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        DeckIconBadge(icon, size = 38.dp)
        Text(icon.style().label, color = Ink, fontSize = 12.sp, lineHeight = 15.sp, textAlign = TextAlign.Center)
    }
}
