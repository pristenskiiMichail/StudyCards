package ru.uk01.studycards.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Outline
import ru.uk01.studycards.presentation.theme.Surface

@Composable
internal fun StudyList(content: LazyListScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(18.dp), content = content
        )
    }
}

@Composable
internal fun LearningBody(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
internal fun <T> LearningPages(
    page: T,
    index: (T) -> Int,
    content: @Composable ColumnScope.(T) -> Unit
) {
    StudyPageTransition(
        page, distance = 22.dp, pageKey = index,
        direction = { from, to -> if (index(to) >= index(from)) 1 else -1 }
    ) { current ->
        LearningBody { content(current) }
    }
}

@Composable
internal fun StudyProgress(title: String, index: Int, count: Int, mascot: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text(
            title, color = Ink, fontSize = 21.sp, lineHeight = 24.sp,
            fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
        )
        Text(
            "${index + 1} из $count", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.background(Surface, CircleShape)
                .border(1.dp, Outline, CircleShape).padding(horizontal = 10.dp, vertical = 5.dp)
        )
        mascot?.invoke()
    }
}
