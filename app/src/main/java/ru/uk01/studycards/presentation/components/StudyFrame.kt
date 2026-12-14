package ru.uk01.studycards.presentation.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.uk01.studycards.R
import ru.uk01.studycards.presentation.components.mascot.CatAction
import ru.uk01.studycards.presentation.components.mascot.StudyCat
import ru.uk01.studycards.presentation.theme.HeaderInk
import ru.uk01.studycards.presentation.theme.HeaderPeach
import ru.uk01.studycards.presentation.theme.HeaderText
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Outline
import ru.uk01.studycards.presentation.theme.Paper

@Composable
internal fun StudyFrame(
    title: String,
    subtitle: String?,
    onBack: (() -> Unit)? = null,
    backDescription: String = "Назад к наборам",
    status: String? = null,
    headerCat: CatAction? = null,
    progress: Float? = null,
    headerPageIndex: Int? = null,
    content: @Composable () -> Unit
) {
    val wave = if (headerPageIndex == null) LocalStudyHeaderWave.current else {
        rememberStudyHeaderWave(headerPageIndex, strength = .84f) { from, to -> to.compareTo(from) }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Paper)) {
        val compact = maxWidth < 360.dp || maxHeight < 540.dp
        val artSize = if (compact) 78.dp else 104.dp
        Column(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.fillMaxWidth().studyHeaderBackground(wave)
                    .animateContentSize(tween(265, easing = StudyEaseOut), alignment = Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 6.dp, bottom = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth()
                        .padding(horizontal = if (compact) 12.dp else 18.dp)
                        .heightIn(min = if (compact) 54.dp else 68.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onBack != null) {
                            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                                Box(
                                    Modifier.size(36.dp).background(HeaderText.copy(alpha = .10f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_arrow_forward),
                                        contentDescription = backDescription,
                                        tint = HeaderText,
                                        modifier = Modifier.size(19.dp).rotate(180f)
                                    )
                                }
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AnimatedStudyFace(title) { label ->
                                Text(
                                    label, color = HeaderText, fontWeight = FontWeight.Bold,
                                    fontSize = if (compact) 21.sp else 27.sp,
                                    lineHeight = if (compact) 24.sp else 29.sp,
                                    letterSpacing = (-.5).sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (subtitle != null) {
                                AnimatedStudyFace(subtitle) { detail ->
                                    Text(
                                        detail, color = HeaderPeach, fontSize = 13.sp, lineHeight = 17.sp,
                                        fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (status != null) {
                                Text(
                                    status, color = HeaderInk, fontSize = 11.sp, lineHeight = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.background(HeaderPeach, CircleShape)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    if (headerCat != null) {
                        Box(
                            modifier = Modifier.size(artSize).border(1.dp, HeaderPeach.copy(alpha = .59f), CircleShape)
                                .padding(4.dp).background(HeaderPeach, CircleShape).padding(3.dp)
                        ) {
                            StudyCat(headerCat, Modifier.fillMaxSize())
                        }
                    }
                }
            }
            if (progress != null) {
                val position = animateFloatAsState(
                    progress, tween(StudyMotionDuration, easing = StudyEaseOut), label = "study position"
                )
                LinearProgressIndicator(
                    progress = { position.value }, color = Ink, trackColor = Outline,
                    modifier = Modifier.align(Alignment.CenterHorizontally).widthIn(max = 490.dp).fillMaxWidth()
                        .padding(horizontal = 20.dp).height(4.dp).clip(CircleShape)
                )
            }
            Box(Modifier.weight(1f).fillMaxWidth().navigationBarsPadding()) {
                content()
            }
        }
    }
}
