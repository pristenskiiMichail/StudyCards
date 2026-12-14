package ru.uk01.studycards.presentation.test

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.uk01.studycards.R
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.presentation.components.StudyButton
import ru.uk01.studycards.presentation.components.StudyFrame
import ru.uk01.studycards.presentation.components.StudyList
import ru.uk01.studycards.presentation.components.StudyOutlinedButton
import ru.uk01.studycards.presentation.components.mascot.CatAction
import ru.uk01.studycards.presentation.components.mascot.ContentCat
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Muted
import ru.uk01.studycards.presentation.theme.Outline
import ru.uk01.studycards.presentation.theme.Surface

@Composable
internal fun TestLibrary(
    deck: Deck,
    onBack: () -> Unit,
    onEditQuestion: (Int?) -> Unit,
    onDeleteQuestion: (Int) -> Unit,
    onStart: () -> Unit
) {
    val questions = deck.preview.questions
    val shape = RoundedCornerShape(17.dp)
    StudyFrame(
        title = "Тесты",
        subtitle = deck.title,
        onBack = onBack
    ) {
        StudyList {
            item("controls") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Вопросы", color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        ContentCat(CatAction.TEST_LIBRARY, size = 56.dp)
                        StudyOutlinedButton(onClick = { onEditQuestion(null) }) { Text("+ Вопрос") }
                    }
                    if (questions.isEmpty()) {
                        Text(
                            "Добавь первый вопрос, чтобы пройти тест.",
                            color = Muted,
                            modifier = Modifier.fillMaxWidth().background(Surface, shape)
                                .border(1.dp, Outline, shape).padding(16.dp)
                        )
                    } else {
                        StudyButton(onClick = onStart, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text("Настроить тест")
                        }
                    }
                }
            }
            itemsIndexed(questions, key = { index, _ -> deck.questionPosition(index) }) { index, question ->
                Row(
                    modifier = Modifier.animateItem().fillMaxWidth().clip(shape).background(Surface)
                        .border(1.dp, Outline, shape)
                        .clickable(role = Role.Button, onClickLabel = "Изменить вопрос") { onEditQuestion(index) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            question.prompt, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                        Text("${question.type.label} · ${question.difficulty.label} · ${question.points} б.", color = Muted, fontSize = 13.sp)
                    }
                    Icon(painterResource(R.drawable.ic_edit), contentDescription = null, modifier = Modifier.size(20.dp))
                    TextButton(onClick = { onDeleteQuestion(index) }) { Text("Удалить") }
                }
            }
        }
    }
}
