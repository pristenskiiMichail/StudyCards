package ru.uk01.studycards.presentation.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.uk01.studycards.R
import ru.uk01.studycards.presentation.components.studyPress
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Paper
import ru.uk01.studycards.presentation.theme.Peach
import ru.uk01.studycards.presentation.theme.Surface

internal enum class StudyTab(val label: String, val icon: Int, val tilt: Float, val lift: Float) {
    HOME("Главная", R.drawable.ic_home, 0f, 1f),
    PLAN("План", R.drawable.ic_calendar_month, -9f, 0f),
    DECKS("Наборы", R.drawable.ic_folder_open, 10f, 1f),
    PROGRESS("Прогресс", R.drawable.ic_progress, 0f, 3f)
}

@Composable
internal fun StudyNavigationBar(selected: StudyTab, navigate: (StudyTab) -> Unit) {
    Box(
        Modifier.fillMaxWidth().background(Paper)
            .padding(horizontal = 18.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            Modifier.widthIn(max = 480.dp).fillMaxWidth().clip(CircleShape).background(Ink)
                .padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            val tabWidth = maxWidth / StudyTab.entries.size
            val indicator = animateDpAsState(
                tabWidth * selected.ordinal, spring(dampingRatio = .82f, stiffness = 490f), label = "tab indicator"
            )
            Box(Modifier.matchParentSize()) {
                Box(
                    Modifier.offset { IntOffset(indicator.value.roundToPx(), 0) }
                        .width(tabWidth).fillMaxHeight().background(Peach, CircleShape)
                )
            }
            Row(Modifier.fillMaxWidth().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                StudyTab.entries.forEach { section ->
                    val active = section == selected
                    val input = remember(section) { MutableInteractionSource() }
                    val pressed by input.collectIsPressedAsState()
                    val tint by animateColorAsState(if (active) Ink else Surface, tween(205), label = "tab icon")
                    val motion = animateFloatAsState(
                        if (pressed) 1f else if (active) .30f else 0f,
                        spring(dampingRatio = .68f, stiffness = 420f), label = "tab gesture"
                    )
                    Column(
                        modifier = Modifier.weight(1f).clip(CircleShape)
                            .selectable(
                                selected = active, role = Role.Tab, interactionSource = input,
                                indication = LocalIndication.current, onClick = { navigate(section) }
                            )
                            .padding(vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                    ) {
                        Icon(
                            painterResource(section.icon), null, tint = tint,
                            modifier = Modifier.size(22.dp).studyPress(pressed).graphicsLayer {
                                rotationZ = section.tilt * motion.value
                                translationY = -section.lift.dp.toPx() * motion.value
                            }
                        )
                        Text(
                            section.label, color = tint, fontSize = 11.sp, lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
