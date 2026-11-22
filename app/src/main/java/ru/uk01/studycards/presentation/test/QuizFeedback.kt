package ru.uk01.studycards.presentation.test

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.uk01.studycards.domain.test.AnswerOutcome
import ru.uk01.studycards.presentation.components.StudyMotionDuration
import ru.uk01.studycards.presentation.components.mascot.CatAction
import ru.uk01.studycards.presentation.components.mascot.ContentCat
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Outline
import ru.uk01.studycards.presentation.theme.Surface
import ru.uk01.studycards.presentation.theme.adaptiveTint

@Composable
internal fun QuizFeedback(
    outcome: AnswerOutcome?,
    answerLabel: String,
    answerReady: Boolean,
    onCheck: () -> Unit
) {
    val mascot = when (outcome) {
        null -> CatAction.TEST_QUESTION
        AnswerOutcome.CORRECT -> CatAction.TEST_CORRECT
        else -> CatAction.TEST_INCORRECT
    }
    val targetTint = when (outcome) {
        null -> Surface
        AnswerOutcome.CORRECT -> adaptiveTint(Color(0xFFE0EDE3))
        else -> adaptiveTint(Color(0xFFFFE3DE))
    }
    val background by animateColorAsState(targetTint, tween(StudyMotionDuration), label = "quiz feedback")
    val shape = RoundedCornerShape(21.dp)
    Row(
        Modifier.fillMaxWidth().background(background, shape).border(1.dp, Outline, shape)
            .padding(start = 14.dp, end = 7.dp, top = 5.dp, bottom = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (outcome == null) {
                Button(onClick = onCheck, enabled = answerReady, modifier = Modifier.fillMaxWidth()) {
                    Text("Проверить ответ")
                }
            } else {
                Text(
                    if (outcome == AnswerOutcome.CORRECT) "Верно" else "Неверно",
                    color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp
                )
                Text("Правильный ответ · $answerLabel", color = Ink, fontWeight = FontWeight.Medium, fontSize = 13.sp)
            }
        }
        ContentCat(mascot, modifier = Modifier.align(Alignment.Top), size = 90.dp)
    }
}
