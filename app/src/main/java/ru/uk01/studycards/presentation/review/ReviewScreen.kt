package ru.uk01.studycards.presentation.review

import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import ru.uk01.studycards.data.media.PhotoTarget
import ru.uk01.studycards.data.media.StudyPhotoSlot
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.library.Flashcard
import ru.uk01.studycards.domain.review.CardReview
import ru.uk01.studycards.domain.review.RecallGrade
import ru.uk01.studycards.domain.review.ReviewKey
import ru.uk01.studycards.domain.review.ReviewSession
import ru.uk01.studycards.domain.review.ScheduledCard
import ru.uk01.studycards.domain.review.reschedule
import ru.uk01.studycards.presentation.components.LearningPages
import ru.uk01.studycards.presentation.components.LocalStudyPageActive
import ru.uk01.studycards.presentation.components.StudyBackHandler
import ru.uk01.studycards.presentation.components.StudyButton
import ru.uk01.studycards.presentation.components.StudyCardTurn
import ru.uk01.studycards.presentation.components.StudyFrame
import ru.uk01.studycards.presentation.components.StudyMotionDuration
import ru.uk01.studycards.presentation.components.StudyPhotoPanel
import ru.uk01.studycards.presentation.components.StudyProgress
import ru.uk01.studycards.presentation.components.StudyReveal
import ru.uk01.studycards.presentation.components.cards
import ru.uk01.studycards.presentation.components.mascot.CatAction
import ru.uk01.studycards.presentation.components.mascot.ContentCat
import ru.uk01.studycards.presentation.components.timeLabel
import ru.uk01.studycards.presentation.home.HomeState
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Muted
import ru.uk01.studycards.presentation.theme.Outline
import ru.uk01.studycards.presentation.theme.Paper
import ru.uk01.studycards.presentation.theme.Peach
import ru.uk01.studycards.presentation.theme.Surface
import ru.uk01.studycards.presentation.theme.adaptiveTint

private enum class ReviewDirection(val label: String) {
    TERM_FIRST("Термин → определение"),
    DEFINITION_FIRST("Определение → термин")
}

private data class ReviewItem(val deck: Deck, val key: ReviewKey, val card: Flashcard)

private data class ReviewStep(
    val started: Boolean,
    val finished: Boolean,
    val index: Int,
    val revealed: Boolean
) {
    val pageIndex get() = when {
        !started -> 0
        finished -> Int.MAX_VALUE
        else -> index + 1
    }
}

private enum class ReviewSource(val title: String) {
    PLAN("По плану"), DECK("Из выбранного набора"), FAVORITE("Избранные"), HARD("Сложные")
}

private val ReviewRussian = Locale.forLanguageTag("ru-RU")
private val ReviewDay = DateTimeFormatter.ofPattern("d MMMM", ReviewRussian)
private val ReviewTime = DateTimeFormatter.ofPattern("d MMMM, HH:mm", ReviewRussian)

@Composable
internal fun ReviewScreen(
    state: HomeState,
    onBack: () -> Unit,
    onGrade: suspend (CardReview) -> ScheduledCard,
    onSession: suspend (ReviewSession) -> Unit
) {
    var keys by rememberSaveable { mutableStateOf<List<ReviewKey>>(arrayListOf()) }
    val sessionId = rememberSaveable { UUID.randomUUID().toString() }
    val scheduledDay = rememberSaveable { state.selectedDate.toEpochDay() }
    val decks = state.activeDecks
    var source by rememberSaveable {
        mutableStateOf(if (state.selectedReviews.isEmpty()) ReviewSource.DECK else ReviewSource.PLAN)
    }
    var sourceDeck by rememberSaveable { mutableStateOf(decks.firstOrNull { it.cardCount > 0 }?.id) }
    var limit by rememberSaveable { mutableStateOf("Без лимита") }
    var openMenu by rememberSaveable { mutableStateOf("") }
    val all = remember(decks, state.schedule, state.selectedDate) {
        val schedule = state.schedule.orEmpty().associateBy(ScheduledCard::key)
        decks.flatMap { deck ->
            deck.preview.cards.mapIndexed { index, card ->
                val key = ReviewKey(deck.id, deck.cardPosition(index))
                ReviewItem(deck, key, card) to schedule[key]
            }
        }
    }
    val picked = remember(all, source, sourceDeck, state.selectedDate, state.now, state.zone) {
        val plan = state.selectedReviews.map(ScheduledCard::key).toSet()
        all.filter { (item, scheduled) ->
            when (source) {
                ReviewSource.PLAN -> item.key in plan
                ReviewSource.DECK -> item.deck.id == sourceDeck
                ReviewSource.FAVORITE -> item.card.favorite
                ReviewSource.HARD -> scheduled?.grade in setOf(RecallGrade.AGAIN, RecallGrade.HARD)
            }
        }.map { it.first.key }
    }
    val cards = remember(decks, keys) {
        val byId = decks.associateBy(Deck::id)
        keys.mapNotNull { key ->
            val deck = byId[key.deckId] ?: return@mapNotNull null
            deck.preview.cards.getOrNull(deck.cardIndex(key.cardIndex))?.let { ReviewItem(deck, key, it) }
        }
    }
    var direction by rememberSaveable { mutableStateOf(ReviewDirection.TERM_FIRST) }
    var started by rememberSaveable { mutableStateOf(false) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var revealed by rememberSaveable { mutableStateOf(false) }
    var pending by rememberSaveable { mutableStateOf<RecallGrade?>(null) }
    var lastDue by rememberSaveable { mutableStateOf<Long?>(null) }
    var failed by rememberSaveable { mutableStateOf(false) }
    var elapsed by rememberSaveable { mutableLongStateOf(0L) }
    val card = cards.getOrNull(index)
    val progress = animateFloatAsState(
        index.toFloat() / cards.size.coerceAtLeast(1), tween(StudyMotionDuration), label = "review progress"
    )
    val zone = ZoneId.systemDefault()
    val timeLimit = limit.substringBefore(' ').toLongOrNull()?.takeIf { limit.endsWith("мин") }?.times(60_000L)
    val finished = started && (card == null || timeLimit != null && elapsed >= timeLimit && pending == null)
    val stage by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val active = LocalStudyPageActive.current
    LaunchedEffect(active, stage, started, finished) {
        if (active && stage == Lifecycle.State.RESUMED && started && !finished) {
            var previous = SystemClock.elapsedRealtime()
            while (true) {
                delay(500)
                val next = SystemClock.elapsedRealtime()
                elapsed += next - previous
                previous = next
            }
        }
    }
    val leave: () -> Unit = { if (pending == null) onBack() }
    StudyBackHandler(onBack = leave)

    LaunchedEffect(pending, card?.key) {
        val grade = pending ?: return@LaunchedEffect
        val item = card ?: return@LaunchedEffect
        try {
            val saved = onGrade(
                CardReview(
                    id = "$sessionId/$index", key = item.key, grade = grade,
                    reviewedAtMillis = System.currentTimeMillis(), zone = zone,
                    reversed = direction == ReviewDirection.DEFINITION_FIRST, minuteOfDay = state.profile.minuteOfDay
                )
            )
            onSession(ReviewSession(sessionId, System.currentTimeMillis(), elapsed, index + 1))
            lastDue = saved.dueAtMillis
            index += 1
            revealed = false
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            failed = true
        }
        pending = null
    }

    val step = ReviewStep(started, finished, index, revealed)
    StudyFrame(
        title = "Повторение",
        subtitle = when {
            finished -> "Подборка завершена"
            started -> card?.deck?.title
            else -> java.time.LocalDate.ofEpochDay(scheduledDay).format(ReviewDay)
        },
        onBack = leave,
        backDescription = "Назад на главную",
        headerPageIndex = step.pageIndex
    ) {
        LearningPages(step, ReviewStep::pageIndex) { visibleStep ->
            val visibleCard = cards.getOrNull(visibleStep.index)
            when {
                !visibleStep.started -> {
                    Box {
                        TextButton(onClick = { openMenu = "source" }) { Text("Подборка · ${source.title} ▾") }
                        DropdownMenu(openMenu == "source", onDismissRequest = { openMenu = "" }) {
                            ReviewSource.entries.forEach { next ->
                                DropdownMenuItem(text = { Text(next.title) }, onClick = {
                                    source = next
                                    if (next == ReviewSource.DECK && sourceDeck == null) {
                                        sourceDeck = decks.firstOrNull { it.cardCount > 0 }?.id
                                    }
                                    openMenu = ""
                                })
                            }
                        }
                    }
                    if (source == ReviewSource.DECK) {
                        Box {
                            TextButton(onClick = { openMenu = "deck" }) {
                                Text(decks.firstOrNull { it.id == sourceDeck }?.title ?: "Выбрать набор")
                            }
                            DropdownMenu(openMenu == "deck", onDismissRequest = { openMenu = "" }) {
                                decks.forEach { deck ->
                                    DropdownMenuItem(text = { Text(deck.title) }, onClick = {
                                        sourceDeck = deck.id
                                        openMenu = ""
                                    })
                                }
                            }
                        }
                    }
                    Box {
                        TextButton(onClick = { openMenu = "limit" }) { Text("Лимит · $limit ▾") }
                        DropdownMenu(openMenu == "limit", onDismissRequest = { openMenu = "" }) {
                            listOf("Без лимита", "5 карточек", "10 карточек", "20 карточек", "5 мин", "10 мин").forEach { next ->
                                DropdownMenuItem(text = { Text(next) }, onClick = {
                                    limit = next
                                    openMenu = ""
                                })
                            }
                        }
                    }
                    ReviewSetup(
                        count = picked.size, direction = direction, onDirection = { direction = it },
                        onStart = {
                            val count = if (timeLimit == null) limit.substringBefore(' ').toIntOrNull() else null
                            keys = ArrayList(picked.take(count ?: picked.size))
                            started = true
                        }
                    )
                }
                !visibleStep.finished && visibleCard != null -> {
                    StudyProgress("Карточка", visibleStep.index, cards.size) {
                        ContentCat(CatAction.REVIEW, size = 65.dp)
                    }
                    timeLimit?.let { Text("Осталось ${timeLabel(((it - elapsed).coerceAtLeast(0) + 999) / 1000)}", color = Muted) }
                    LinearProgressIndicator(
                        progress = { progress.value },
                        color = Ink, trackColor = Outline,
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape)
                    )
                    val definition = (direction == ReviewDirection.DEFINITION_FIRST) != visibleStep.revealed
                    ReviewFace(visibleCard, definition, visibleStep.revealed) { revealed = true }
                    StudyReveal(visibleStep.revealed, Modifier.fillMaxWidth()) {
                        val schedule = state.schedule?.firstOrNull { it.key == visibleCard.key }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            GradeOptions(schedule, zone, state.profile.minuteOfDay, enabled = pending == null && visibleStep.revealed) {
                                failed = false
                                pending = it
                            }
                        }
                    }
                    if (failed) {
                        Text("Не удалось сохранить оценку. Попробуй ещё раз.", color = Muted, fontSize = 13.sp)
                    } else if (lastDue != null && !visibleStep.revealed) {
                        Text(
                            "Предыдущая карточка снова ${formatReviewTime(lastDue, zone)}",
                            color = Muted, fontSize = 13.sp, lineHeight = 18.sp
                        )
                    }
                }
                else -> {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        ContentCat(CatAction.REVIEW_DONE, size = 88.dp)
                        Column(Modifier.weight(1f)) {
                            Text("Оценено ${visibleStep.index.cards()}", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                            lastDue?.let {
                                Text("Последняя карточка снова ${formatReviewTime(it, zone)}", color = Muted, fontSize = 15.sp)
                            }
                        }
                    }
                    StudyButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("На главную") }
                }
            }
        }
    }
}

@Composable
private fun ReviewSetup(
    count: Int,
    direction: ReviewDirection,
    onDirection: (ReviewDirection) -> Unit,
    onStart: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = Modifier.fillMaxWidth().background(Peach.copy(alpha = .45f), shape).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("В подборке", color = Muted, fontSize = 13.sp)
            Text(count.cards(), color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        }
        ContentCat(CatAction.REVIEW, size = 66.dp)
    }
    Text("Направление", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ReviewDirection.entries.forEach { candidate ->
            val selected = direction == candidate
            val optionShape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier.fillMaxWidth().clip(optionShape)
                    .background(if (selected) Peach.copy(alpha = .42f) else Surface)
                    .border(1.dp, if (selected) Peach else Outline, optionShape)
                    .selectable(selected, role = Role.RadioButton) { onDirection(candidate) }
                    .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = selected, onClick = null)
                Text(candidate.label, color = Ink, fontSize = 15.sp, lineHeight = 19.sp)
            }
        }
    }
    if (count == 0) Text("В этой подборке пока нет карточек.", color = Muted)
    StudyButton(onClick = onStart, enabled = count > 0, modifier = Modifier.fillMaxWidth()) { Text("Начать повторение") }
}

@Composable
private fun ReviewFace(item: ReviewItem, definition: Boolean, revealed: Boolean, onReveal: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Box(Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 5.dp)) {
        Box(Modifier.matchParentSize().offset(4.dp, 5.dp).background(Peach, shape))
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = 167.dp)
                .background(Surface, shape).border(1.dp, Ink, shape)
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
        ) {
            StudyCardTurn(definition to revealed, Modifier.fillMaxWidth()) { face ->
                val (showDefinition, showAnswer) = face
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text(
                        if (showDefinition) "Определение" else "Термин",
                        color = Muted, fontSize = 12.sp, lineHeight = 16.sp,
                        modifier = Modifier.background(Paper, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    Text(
                        if (showDefinition) item.card.definition else item.card.term,
                        color = Ink, textAlign = TextAlign.Center,
                        fontSize = if (showDefinition) 19.sp else 28.sp,
                        lineHeight = if (showDefinition) 25.sp else 31.sp,
                        fontWeight = if (showDefinition) FontWeight.Medium else FontWeight.Bold
                    )
                    if (showAnswer && item.card.explanation.isNotBlank()) {
                        Text(item.card.explanation, color = Muted, textAlign = TextAlign.Center, fontSize = 14.sp, lineHeight = 19.sp)
                    }
                }
            }
            StudyPhotoPanel(
                StudyPhotoSlot(item.key.deckId, PhotoTarget.CARD, item.key.cardIndex),
                item.card.photo, editable = false
            )
            if (!revealed) {
                StudyButton(
                    onClick = onReveal,
                    colors = ButtonDefaults.buttonColors(containerColor = Peach, contentColor = Ink)
                ) { Text("Показать ответ") }
            }
        }
    }
}

@Composable
private fun GradeOptions(schedule: ScheduledCard?, zone: ZoneId, minuteOfDay: Int, enabled: Boolean, onGrade: (RecallGrade) -> Unit) {
    val now = Instant.now()
    Text("Как хорошо ты вспомнил?", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        RecallGrade.entries.chunked(2).forEach { grades ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                grades.forEach { grade ->
                    val tint = when (grade) {
                        RecallGrade.AGAIN -> Color(0xFFFFE4DE)
                        RecallGrade.HARD -> Color(0xFFFFE3D1)
                        RecallGrade.GOOD -> Color(0xFFE5EFE7)
                        RecallGrade.EASY -> Color(0xFFF0E8F5)
                    }
                    val due = schedule?.let { reschedule(it, grade, now, zone, minuteOfDay).dueAtMillis }
                    val caption = if (grade == RecallGrade.AGAIN) "Через 1 час" else formatReviewTime(due, zone)
                    StudyButton(
                        onClick = { onGrade(grade) }, enabled = enabled,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = adaptiveTint(tint), contentColor = Ink)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(grade.label, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
                            Text(caption, fontSize = 11.sp, lineHeight = 15.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

private fun formatReviewTime(due: Long?, zone: ZoneId): String =
    due?.let { Instant.ofEpochMilli(it).atZone(zone).format(ReviewTime) }.orEmpty()
