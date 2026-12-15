package ru.uk01.studycards.presentation.progress

import android.app.DatePickerDialog
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import ru.uk01.studycards.R
import ru.uk01.studycards.domain.review.ReviewSession
import ru.uk01.studycards.domain.review.dailyStudyTarget
import ru.uk01.studycards.domain.review.learnedPercent
import ru.uk01.studycards.domain.test.StudyDay
import ru.uk01.studycards.domain.test.TestAttempt
import ru.uk01.studycards.domain.test.TestProgress
import ru.uk01.studycards.domain.test.summarizeTestProgress
import ru.uk01.studycards.presentation.components.StudyButton
import ru.uk01.studycards.presentation.components.StudyFrame
import ru.uk01.studycards.presentation.components.StudyMotionDuration
import ru.uk01.studycards.presentation.components.cards
import ru.uk01.studycards.presentation.components.mascot.CatAction
import ru.uk01.studycards.presentation.components.mascot.CatStory
import ru.uk01.studycards.presentation.components.mascot.ContentCat
import ru.uk01.studycards.presentation.components.mascot.StoryCat
import ru.uk01.studycards.presentation.components.timeLabel
import ru.uk01.studycards.presentation.home.HomeState
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Muted
import ru.uk01.studycards.presentation.theme.Outline
import ru.uk01.studycards.presentation.theme.Paper
import ru.uk01.studycards.presentation.theme.Surface
import ru.uk01.studycards.presentation.theme.adaptiveTint

private val ProgressRussian = Locale.forLanguageTag("ru-RU")
private val ProgressDayName = DateTimeFormatter.ofPattern("EE", ProgressRussian)
private val ProgressDate = DateTimeFormatter.ofPattern("d MMMM", ProgressRussian)
private val AttemptDate = DateTimeFormatter.ofPattern("d MMMM · HH:mm", ProgressRussian)
private val MetricPeach = Color(0xFFFFE3D1)
private val MetricLilac = Color(0xFFF0E8F5)
private val MetricGreen = Color(0xFFE5EFE7)

@Composable
internal fun ProgressScreen(
    state: ProgressState, home: HomeState, onRetry: () -> Unit, onBack: () -> Unit,
    onGoal: (Long, Long?) -> Unit, onOpen: (TestAttempt) -> Unit
) {
    StudyFrame(
        title = "Прогресс",
        subtitle = "Тесты и повторение",
        onBack = onBack,
        backDescription = "Назад"
    ) {
        when (state) {
            ProgressState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Ink)
            }
            ProgressState.ReadError -> Column(
                Modifier.fillMaxWidth().padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Не удалось открыть историю тестов", color = Ink)
                StudyButton(onClick = onRetry) { Text("Повторить") }
            }
            is ProgressState.Ready -> ProgressContent(state.attempts, home, onGoal, onOpen)
        }
    }
}

@Composable
private fun ProgressContent(attempts: List<TestAttempt>, home: HomeState, onGoal: (Long, Long?) -> Unit, onOpen: (TestAttempt) -> Unit) {
    val zone = home.zone
    val today = home.today
    val progress = remember(attempts, today, zone, home.reviewSessions) {
        summarizeTestProgress(attempts, today, zone, home.reviewSessions)
    }
    var month by rememberSaveable { mutableStateOf(false) }
    var selectedDate by rememberSaveable { mutableStateOf<Long?>(null) }
    val date = selectedDate?.let(LocalDate::ofEpochDay)
    val history = remember(attempts, home.reviewSessions, date, zone) {
        val entries = attempts.map { TimelineEntry(it.finishedAtMillis, test = it) } +
            home.reviewSessions.map { TimelineEntry(it.finishedAt, review = it) }
        entries.filter {
            date == null || Instant.ofEpochMilli(it.whenMillis).atZone(zone).toLocalDate() == date
        }.sortedByDescending(TimelineEntry::whenMillis)
    }
    val totalMillis = attempts.sumOf { it.durationMillis ?: 0L } + home.reviewSessions.sumOf { it.durationMillis }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            item("summary") { Metrics(progress) }
            item("totals") {
                Text("Ошибок в тестах · ${attempts.sumOf { it.errorCount }}   Время · ${timeLabel(totalMillis / 1_000L)}",
                    color = Muted, fontSize = 13.sp)
            }
            item("week") {
                val select: (LocalDate) -> Unit = { day ->
                    selectedDate = if (date == day) null else day.toEpochDay()
                }
                if (month) ActivityMonth(progress.month, date, select)
                else ActivityWeek(progress.week, date, select)
                TextButton(onClick = { month = !month; selectedDate = null }) {
                    Text(if (month) "Показать неделю" else "Календарь за 28 дней")
                }
            }
            item("planner") { PreparationPlanner(home, today, onGoal) }
            item("difficult") { DifficultCards(home) }
            item("topics") {
                Text("Изучено по темам", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                home.activeDecks.groupBy { it.topic.ifBlank { it.title } }.forEach { (topic, decks) ->
                    val total = decks.sumOf { it.cardCount }
                    val studied = decks.sumOf { home.studiedCount(it.id) }
                    Text("$topic · $studied из $total · ${learnedPercent(studied, total)}%",
                        color = Muted, modifier = Modifier.padding(vertical = 3.dp))
                }
            }
            item("history") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("История занятий", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        if (date != null) {
                            Text(date.format(ProgressDate), color = Muted, fontSize = 13.sp)
                        }
                    }
                    if (date != null) {
                        TextButton(onClick = { selectedDate = null }) { Text("Все даты") }
                    }
                }
            }
            if (history.isEmpty()) {
                item("empty") {
                    Text(
                        if (date == null) "Заверши тест или оцени карточку, чтобы увидеть занятие здесь."
                        else "За этот день нет завершённых занятий.",
                        color = Muted, fontSize = 14.sp, lineHeight = 20.sp,
                        modifier = Modifier.fillMaxWidth().background(Surface, RoundedCornerShape(16.dp))
                            .border(1.dp, Outline, RoundedCornerShape(16.dp)).padding(13.dp)
                    )
                }
            }
            items(history, key = { it.test?.let { test -> "test/${test.id}" } ?: "review/${it.review?.id}" }) { entry ->
                entry.test?.let { AttemptRow(it, zone, onOpen) }
                entry.review?.let {
                    Text("Повторение · ${it.grades.cards()} · ${timeLabel(it.durationMillis / 1_000L)}\n" +
                        Instant.ofEpochMilli(it.finishedAt).atZone(zone).format(AttemptDate),
                        color = Ink, modifier = Modifier.fillMaxWidth().background(Surface, RoundedCornerShape(16.dp)).padding(12.dp))
                }
            }
        }
    }
}

private data class TimelineEntry(val whenMillis: Long, val test: TestAttempt? = null, val review: ReviewSession? = null)

@Composable
private fun PreparationPlanner(home: HomeState, today: LocalDate, onGoal: (Long, Long?) -> Unit) {
    val context = LocalContext.current
    var deckId by rememberSaveable { mutableStateOf<Long?>(null) }
    var chooseDeck by rememberSaveable { mutableStateOf(false) }
    val deck = home.activeDecks.firstOrNull { it.id == deckId } ?: home.activeDecks.firstOrNull()
    val date = deck?.let { home.goals[it.id] }?.let(LocalDate::ofEpochDay)
    val shape = RoundedCornerShape(17.dp)
    Column(
        Modifier.fillMaxWidth().background(Surface, shape).border(1.dp, Outline, shape).padding(12.dp)
    ) {
        Text("План подготовки", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        if (deck == null) {
            Text("Нет активных наборов.", color = Muted)
            return@Column
        }
        Box {
            TextButton(onClick = { chooseDeck = true }) { Text("${deck.title} ▾") }
            DropdownMenu(chooseDeck, onDismissRequest = { chooseDeck = false }) {
                home.activeDecks.forEach { option ->
                    DropdownMenuItem(text = { Text(option.title) }, onClick = {
                        deckId = option.id
                        chooseDeck = false
                    })
                }
            }
        }
        TextButton(onClick = {
            val initial = date ?: today
            DatePickerDialog(context, { _, year, month, day ->
                onGoal(deck.id, LocalDate.of(year, month + 1, day).toEpochDay())
            }, initial.year, initial.monthValue - 1, initial.dayOfMonth).show()
        }) { Text(date?.format(ProgressDate) ?: "Выбрать дату") }
        if (date != null) {
            TextButton(onClick = { onGoal(deck.id, null) }) { Text("Сбросить дату") }
            val remaining = (deck.cardCount - home.studiedCount(deck.id)).coerceAtLeast(0)
            val daily = dailyStudyTarget(remaining, today, date)
            Text(
                if (daily == null) "Выбери сегодняшнюю или будущую дату."
                else "${daily.cards()} в день · осталось ${remaining.cards()}",
                color = Ink, modifier = Modifier.padding(6.dp)
            )
        }
    }
}

@Composable
private fun Metrics(progress: TestProgress) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Metric(progress.attempts.size.toString(), "Тестов пройдено", MetricPeach, Modifier.weight(1f))
            Metric(
                if (progress.attempts.isEmpty()) "—" else "${progress.correctPercent}%",
                "Верные ответы", MetricGreen, Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().background(adaptiveTint(MetricLilac), RoundedCornerShape(18.dp))
                .padding(start = 15.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(progress.streak.toString(), color = Ink, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text("Дней подряд", color = Ink, fontSize = 13.sp)
            }
            StoryCat(CatStory.STREAK, Modifier.width(132.dp), playOnEntry = progress.streak > 0)
        }
    }
}

@Composable
private fun Metric(value: String, label: String, tint: Color, modifier: Modifier) {
    Column(
        modifier = modifier.heightIn(min = 75.dp).background(adaptiveTint(tint), RoundedCornerShape(18.dp))
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = Ink, fontSize = 25.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Ink, fontSize = 11.sp, lineHeight = 14.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ActivityWeek(days: List<StudyDay>, selected: LocalDate?, onSelect: (LocalDate) -> Unit) {
    val shape = RoundedCornerShape(21.dp)
    val peak = days.maxOf { it.attemptCount }.coerceAtLeast(1)
    Column(
        modifier = Modifier.fillMaxWidth().background(Surface, shape).border(1.dp, Outline, shape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("За 7 дней", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(
                "${days.first().date.format(ProgressDate)} – ${days.last().date.format(ProgressDate)}",
                color = Muted, fontSize = 11.sp, textAlign = TextAlign.End
            )
            ContentCat(CatAction.PROGRESS, size = 66.dp)
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            days.forEach { day ->
                val active = selected == day.date
                val last = day == days.last()
                val dayShape = RoundedCornerShape(12.dp)
                val dayBackground by animateColorAsState(
                    if (active) adaptiveTint(MetricPeach) else Paper, tween(StudyMotionDuration), label = "activity day"
                )
                val fraction = day.attemptCount.toFloat() / peak
                val barHeight by animateDpAsState(
                    (4 + fraction * if (active) 35 else 30).dp, tween(StudyMotionDuration), label = "activity bar"
                )
                Column(
                    modifier = Modifier.weight(1f).clip(dayShape)
                        .background(dayBackground)
                        .border(1.dp, if (active) Ink else if (last) Outline else Color.Transparent, dayShape)
                        .selectable(active, role = Role.Tab) { onSelect(day.date) }
                        .padding(horizontal = 3.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(day.attemptCount.toString(), color = if (day.attemptCount == 0) Muted else Ink, fontSize = 11.sp)
                    Box(Modifier.fillMaxWidth().height(39.dp), contentAlignment = Alignment.BottomCenter) {
                        Box(
                            Modifier.fillMaxWidth(.72f).height(barHeight)
                                .background(if (day.attemptCount == 0) Outline else Ink, CircleShape)
                        )
                    }
                    Text(day.date.format(ProgressDayName), color = Muted, fontSize = 10.sp, lineHeight = 13.sp)
                    Text(day.date.dayOfMonth.toString(), color = Ink, fontSize = 12.sp, lineHeight = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun AttemptRow(attempt: TestAttempt, zone: ZoneId, onOpen: (TestAttempt) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier.fillMaxWidth().clip(shape).background(Surface, shape).border(1.dp, Outline, shape)
            .clickable(enabled = attempt.durationMillis != null, onClick = { onOpen(attempt) }).padding(11.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(37.dp).background(adaptiveTint(MetricPeach), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(R.drawable.ic_test), null, tint = Ink, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(attempt.deckTitle, color = Ink, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                Instant.ofEpochMilli(attempt.finishedAtMillis).atZone(zone).format(AttemptDate),
                color = Muted, fontSize = 11.sp, lineHeight = 15.sp
            )
            Text(
                "${if (attempt.mistakesOnly) "По ошибкам" else "Весь тест"} · ${attempt.correctCount} из ${attempt.questionCount} верно",
                color = Muted, fontSize = 11.sp, lineHeight = 15.sp
            )
            attempt.durationMillis?.let { Text("Время · ${timeLabel(it / 1_000L)}", color = Muted, fontSize = 11.sp) }
        }
        Text(
            "${attempt.percentage}%", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp,
            modifier = Modifier.background(Paper, CircleShape).padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ActivityMonth(days: List<StudyDay>, selected: LocalDate?, onSelect: (LocalDate) -> Unit) {
    val peak = days.maxOf { it.attemptCount }.coerceAtLeast(1)
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().background(Surface, shape).border(1.dp, Outline, shape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Активность за 28 дней", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("${days.count { it.attemptCount > 0 }} дн. с занятиями · ${days.sumOf { it.attemptCount }} занятий",
            color = Muted, fontSize = 13.sp)
        Row(Modifier.fillMaxWidth()) {
            days.take(7).forEach {
                Text(it.date.format(ProgressDayName), Modifier.weight(1f), color = Muted,
                    textAlign = TextAlign.Center, fontSize = 12.sp)
            }
        }
        days.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { day ->
                    val active = day.date == selected
                    val fill = if (day.attemptCount == 0) Paper else
                        androidx.compose.ui.graphics.lerp(Surface, adaptiveTint(Color(0xFFFFAD75)),
                            .35f + .65f * day.attemptCount / peak)
                    val cell = RoundedCornerShape(10.dp)
                    Column(Modifier.weight(1f).clip(cell).background(fill)
                        .border(1.dp, if (active) Ink else Outline, cell)
                        .selectable(active, role = Role.Tab) { onSelect(day.date) }.heightIn(min = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(day.date.dayOfMonth.toString(), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(if (day.attemptCount == 0) "·" else day.attemptCount.toString(), color = Ink, fontSize = 11.sp)
                    }
                }
            }
        }
        Text(selected?.format(ProgressDate)?.let { "История ниже · $it" } ?: "Выберите день, чтобы отфильтровать историю",
            color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun DifficultCards(home: HomeState) {
    val counts = remember(home.schedule, home.home.decks) {
        val byDeck = home.schedule.orEmpty().filter {
            it.grade == ru.uk01.studycards.domain.review.RecallGrade.AGAIN ||
                it.grade == ru.uk01.studycards.domain.review.RecallGrade.HARD
        }.groupingBy { it.key.deckId }.eachCount()
        home.activeDecks.mapNotNull { deck -> byDeck[deck.id]?.let { deck.title to it } }.sortedByDescending { it.second }
    }
    if (counts.isEmpty()) return
    Column(Modifier.fillMaxWidth().background(adaptiveTint(MetricPeach), RoundedCornerShape(16.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("Сложные карточки", color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text("Последняя оценка «Не знаю» или «Сложно»", color = Muted, fontSize = 12.sp)
        counts.take(5).forEach { (title, count) ->
            Row(Modifier.fillMaxWidth()) {
                Text(title, color = Ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text(count.cards(), color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}
