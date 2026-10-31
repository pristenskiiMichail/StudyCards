package ru.uk01.studycards.presentation.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch
import ru.uk01.studycards.R
import ru.uk01.studycards.presentation.components.mascot.CatAction
import ru.uk01.studycards.domain.library.Deck
import ru.uk01.studycards.domain.library.Subject
import ru.uk01.studycards.domain.review.reviewCounts
import ru.uk01.studycards.presentation.components.StudyFrame
import ru.uk01.studycards.presentation.components.AnimatedStudyFace
import ru.uk01.studycards.presentation.components.StudyMotionDuration
import ru.uk01.studycards.presentation.components.cards
import ru.uk01.studycards.presentation.components.decks
import ru.uk01.studycards.presentation.components.studyEntrance
import ru.uk01.studycards.presentation.components.studyPress
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Mist
import ru.uk01.studycards.presentation.theme.Muted
import ru.uk01.studycards.presentation.theme.Outline
import ru.uk01.studycards.presentation.theme.Paper
import ru.uk01.studycards.presentation.theme.Peach
import ru.uk01.studycards.presentation.theme.Surface
import ru.uk01.studycards.presentation.theme.adaptiveTint
import ru.uk01.studycards.presentation.components.mascot.ContentCat

private val Russian = Locale.forLanguageTag("ru-RU")
private val MonthDay = DateTimeFormatter.ofPattern("d MMMM", Russian)
private val WeekDay = DateTimeFormatter.ofPattern("EE", Russian)

private enum class HomeSection(val label: String, val icon: Int) {
    HOME("Главная", R.drawable.ic_home),
    PLAN("План", R.drawable.ic_calendar_month),
    DECKS("Наборы", R.drawable.ic_folder_open),
    PROGRESS("Прогресс", R.drawable.ic_progress)
}

@Composable
fun HomeScreen(
    state: HomeState,
    onDateSelected: (LocalDate) -> Unit,
    onSubjectSelected: (Subject?) -> Unit,
    onStartReview: () -> Unit,
    onReloadReviews: () -> Unit,
    onOpenMaterial: (Long, StudyMaterial) -> Unit,
    onOpenProgress: () -> Unit,
    onNewDeck: () -> Unit,
    onEditDeck: (Long) -> Unit,
    onReloadDecks: () -> Unit,
    onBrowse: () -> Unit,
    onProfile: () -> Unit,
    resumableTest: String?,
    onResumeTest: () -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var section by rememberSaveable { mutableStateOf(HomeSection.HOME) }
    val navigate: (HomeSection) -> Unit = { destination ->
        when (destination) {
            HomeSection.HOME -> {
                if (section == HomeSection.HOME) scope.launch { listState.animateScrollToItem(0) }
                section = destination
            }
            HomeSection.PLAN -> section = destination
            HomeSection.DECKS -> onBrowse()
            HomeSection.PROGRESS -> onOpenProgress()
        }
    }
    val planOpen = section == HomeSection.PLAN
    BackHandler(enabled = planOpen) { section = HomeSection.HOME }

    StudyFrame(
        title = if (planOpen) "План повторения" else "Учебные карточки",
        subtitle = null,
        headerCat = if (planOpen) null else CatAction.HOME
    ) {
        Scaffold(
            containerColor = Paper,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = { HomeBar(section, navigate) }
        ) { padding ->
            key(section) {
                Box(Modifier.fillMaxWidth().padding(padding).studyEntrance(6.dp), contentAlignment = Alignment.TopCenter) {
                    if (planOpen) {
                        PlanContent(state, onDateSelected, onStartReview, onReloadReviews)
                    } else {
                        LazyColumn(state = listState, modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth()) {
                            item("review") {
                                ReviewHero(state, onStartReview, onReloadReviews)
                            }
                            item("plan") { ReviewCalendar(state, onDateSelected) }
                            item("decks") {
                                DeckHeading(onNewDeck)
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    TextButton(onClick = onBrowse) { Text("Поиск и архив") }
                                    TextButton(onClick = onProfile) { Text("Профиль") }
                                }
                                if (resumableTest != null) {
                                    OutlinedButton(onClick = onResumeTest, modifier = Modifier.padding(horizontal = 18.dp)) {
                                        Text("Продолжить тест · $resumableTest")
                                    }
                                }
                                SubjectPicker(state.selectedSubject, state.home.decks.any(Deck::isLocal), onSubjectSelected)
                            }
                            if (state.deckLoadError) {
                                item("deckError") {
                                    Row(
                                        Modifier.fillMaxWidth().padding(horizontal = 22.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Не удалось загрузить свои наборы", color = Muted, modifier = Modifier.weight(1f))
                                        TextButton(onClick = onReloadDecks) { Text("Повторить") }
                                    }
                                }
                            }
                            if (state.visibleDecks.isEmpty()) {
                                item("empty") {
                                    Text(
                                        "В этой категории пока нет наборов",
                                        color = Muted,
                                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp)
                                    )
                                }
                            }
                            items(state.visibleDecks.size, key = { state.visibleDecks[it].id }) { index ->
                                val deck = state.visibleDecks[index]
                                DeckRow(
                                    deck = deck, onOpen = { onOpenMaterial(deck.id, it) },
                                    onEdit = { onEditDeck(deck.id) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                            item("footer") { Spacer(Modifier.height(12.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReviewHero(state: HomeState, onStartReview: () -> Unit, onReload: () -> Unit) {
    val reviews = state.selectedReviews
    val reviewCount = reviews.size
    val zone = java.time.ZoneId.systemDefault()
    val activeIds = state.activeDecks.map(Deck::id).toSet()
    val activeSchedule = state.schedule.orEmpty().filter { it.key.deckId in activeIds }
    val counts = reviewCounts(activeSchedule, state.today, zone)
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 15.dp, bottom = 12.dp)
            .background(Peach, RoundedCornerShape(23.dp)).padding(horizontal = 14.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Повторение", color = Ink, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
            val summary = when {
                state.reviewLoadError -> "План не загрузился"
                state.schedule == null -> "Загрузка плана…"
                reviewCount > 0 -> reviewCount.cards()
                else -> "Повторений нет"
            }
            AnimatedStudyFace(summary) { label ->
                Text(label, color = Ink, fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold)
            }
            if (reviewCount > 0) {
                val deckCount = reviews.distinctBy { it.key.deckId }.size
                Text(deckCount.decks(), color = Ink, fontSize = 12.sp, lineHeight = 16.sp)
            }
            if (state.schedule != null) Text(
                "Новые ${counts.new} · Сегодня ${counts.dueToday} · Просрочено ${counts.overdue}",
                color = Ink, fontSize = 11.sp, lineHeight = 14.sp
            )
        }
        if (state.reviewLoadError) {
            Button(onClick = onReload) { Text("Повторить") }
        } else if (state.schedule != null) {
            Button(
                onClick = onStartReview,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text("К повторению", fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun ReviewCalendar(
    state: HomeState,
    onDateSelected: (LocalDate) -> Unit,
    title: String = "План повторения",
    showCat: Boolean = false
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)
            .background(Surface, shape).border(1.dp, Outline, shape).padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showCat) {
                ContentCat(CatAction.PLAN, size = 66.dp, actionKey = state.selectedDate)
            } else {
                Icon(
                    painterResource(R.drawable.ic_calendar_month), null,
                    tint = Ink, modifier = Modifier.size(22.dp)
                )
            }
            Text(
                title, fontSize = 16.sp, lineHeight = 20.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
            )
            AnimatedStudyFace(state.selectedDate) { date ->
                Text(date.format(MonthDay), color = Muted, fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(7) { index ->
                val date = state.today.plusDays(index.toLong() - 2)
                val active = date == state.selectedDate
                val hasReviews = state.reviewsOn(date).isNotEmpty()
                val background by animateColorAsState(if (active) Ink else Paper, tween(StudyMotionDuration), label = "day selection")
                val numberColor by animateColorAsState(if (active) Surface else Ink, tween(StudyMotionDuration), label = "day number")
                Column(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                        .background(background)
                        .selectable(active, role = Role.Tab, onClick = { onDateSelected(date) })
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(date.format(WeekDay), color = if (active) Mist else Muted, fontSize = 10.sp, lineHeight = 13.sp)
                    Text(
                        date.dayOfMonth.toString(),
                        color = numberColor,
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        Modifier.padding(top = 2.dp).size(4.dp).background(
                            when {
                                !hasReviews -> Color.Transparent
                                active -> Peach
                                else -> Color(0xFFBA7052)
                            },
                            CircleShape
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SubjectPicker(selected: Subject?, hasLocalDecks: Boolean, onSelect: (Subject?) -> Unit) {
    val subjects = listOf(null) + Subject.entries.filter { hasLocalDecks || it != Subject.OTHER }
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp).selectableGroup(),
        contentPadding = PaddingValues(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(subjects.size) { index ->
            val subject = subjects[index]
            val active = selected == subject
            val background by animateColorAsState(if (active) Ink else Surface, tween(StudyMotionDuration), label = "subject filter")
            val foreground by animateColorAsState(if (active) Surface else Muted, tween(StudyMotionDuration), label = "subject label")
            Text(
                subject?.appearance()?.label ?: "Все",
                color = foreground,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clip(CircleShape)
                    .background(background)
                    .border(1.dp, if (active) Ink else Outline, CircleShape)
                    .selectable(active, role = Role.Tab, onClick = { onSelect(subject) })
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            )
        }
    }
}

@Composable
private fun DeckHeading(onNewDeck: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 22.dp, end = 18.dp, top = 20.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Мои наборы",
            fontSize = 23.sp,
            letterSpacing = (-.5).sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        OutlinedButton(onClick = onNewDeck, contentPadding = PaddingValues(horizontal = 11.dp)) {
            Text("+ Новый набор", fontSize = 12.sp)
        }
    }
}

@Composable
private fun DeckRow(deck: Deck, onOpen: (StudyMaterial) -> Unit, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    val appearance = deck.subject.appearance()
    val shape = RoundedCornerShape(19.dp)
    Column(
        modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 9.dp)
            .background(Surface, shape).border(1.dp, Outline, shape).padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(40.dp).background(adaptiveTint(appearance.tint), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(appearance.icon), null, tint = Ink, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    deck.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                val subtitle = if (deck.isLocal) {
                    listOf(deck.subjectName, deck.topic).filter(String::isNotBlank).joinToString(" · ")
                } else appearance.fullLabel
                if (subtitle.isNotEmpty()) {
                    Text(subtitle, fontSize = 12.sp, color = Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (deck.isLocal) {
                IconButton(onClick = onEdit) {
                    Icon(
                        painterResource(R.drawable.ic_edit),
                        contentDescription = "Редактировать набор ${deck.title}",
                        tint = Ink, modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DeckAction(
                StudyMaterial.CARDS, deck.cardCount, deck.isLocal || deck.cardCount > 0,
                Modifier.weight(1f), onOpen
            )
            DeckAction(StudyMaterial.TESTS, deck.questionCount, deck.isLocal || deck.questionCount > 0, Modifier.weight(1f), onOpen)
        }
    }
}

@Composable
private fun DeckAction(
    material: StudyMaterial,
    count: Int,
    enabled: Boolean,
    modifier: Modifier,
    onOpen: (StudyMaterial) -> Unit
) {
    val cards = material == StudyMaterial.CARDS
    Button(
        onClick = { onOpen(material) },
        enabled = enabled,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (cards) Peach else Ink,
            contentColor = if (cards) Ink else Surface
        ),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Icon(
            painterResource(if (cards) R.drawable.ic_layers else R.drawable.ic_test),
            null, modifier = Modifier.padding(end = 5.dp).size(18.dp)
        )
        Text(if (cards) "Карточки · $count" else "Тесты", fontSize = 12.sp)
    }
}

@Composable
private fun HomeBar(selected: HomeSection, navigate: (HomeSection) -> Unit) {
    Box(
        Modifier.fillMaxWidth().background(Paper)
            .padding(horizontal = 18.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            Modifier.widthIn(max = 480.dp).fillMaxWidth().clip(CircleShape).background(Ink)
                .padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            val tabWidth = maxWidth / HomeSection.entries.size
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
                HomeSection.entries.forEach { section ->
                    val active = section == selected
                    val input = remember(section) { MutableInteractionSource() }
                    val pressed by input.collectIsPressedAsState()
                    val tint by animateColorAsState(if (active) Ink else Surface, tween(160), label = "tab icon")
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
                            modifier = Modifier.size(19.dp).studyPress(pressed)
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

private data class SubjectAppearance(
    val label: String,
    val fullLabel: String,
    val icon: Int,
    val tint: Color
)

private fun Subject.appearance(): SubjectAppearance = when (this) {
    Subject.PROGRAMMING -> SubjectAppearance("Код", "Программирование", R.drawable.ic_code, Color(0xFFFFE3D2))
    Subject.DATABASES -> SubjectAppearance("Базы", "Базы данных", R.drawable.ic_dns, Color(0xFFEEE7F7))
    Subject.ARCHITECTURE -> SubjectAppearance("Архитектура", "Проектирование ПО", R.drawable.ic_layers, Color(0xFFFFEDCE))
    Subject.ENGLISH -> SubjectAppearance("Английский", "Иностранный язык", R.drawable.ic_translate, Color(0xFFE4EFE9))
    Subject.OTHER -> SubjectAppearance("Другие", "", R.drawable.ic_folder_open, Color(0xFFF0E8F5))
}
