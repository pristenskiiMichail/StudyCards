package ru.uk01.studycards.presentation.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.uk01.studycards.R
import ru.uk01.studycards.data.media.LocalStudyPhotos
import ru.uk01.studycards.data.media.PhotoTooLarge
import ru.uk01.studycards.data.media.StudyPhotoSlot
import ru.uk01.studycards.data.media.studyPhotoTypes
import ru.uk01.studycards.domain.library.AttachmentChange
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Muted
import ru.uk01.studycards.presentation.theme.Outline
import ru.uk01.studycards.presentation.theme.Paper
import ru.uk01.studycards.presentation.theme.Peach
import ru.uk01.studycards.presentation.theme.Surface
import ru.uk01.studycards.presentation.components.mascot.ContentCat
import ru.uk01.studycards.presentation.components.mascot.CatAction

internal data class EditorPhotoDraft(
    val preview: ImageBitmap?,
    val busy: Boolean,
    val change: AttachmentChange,
    val error: String?,
    val pick: () -> Unit,
    val remove: () -> Unit,
    val discard: suspend () -> Unit
) {
    val changed get() = change != AttachmentChange.KEEP
}

@Composable
internal fun rememberEditorPhotoDraft(operation: String, originalSlot: StudyPhotoSlot?): EditorPhotoDraft {
    val context = LocalContext.current.applicationContext
    val photos = remember(context) { LocalStudyPhotos(context) }
    val scope = rememberCoroutineScope()
    var photoChange by rememberSaveable { mutableStateOf(AttachmentChange.KEEP) }
    var preview by remember { mutableStateOf<ImageBitmap?>(null) }
    var photoBusy by remember { mutableStateOf(true) }
    var photoError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(operation) {
        try {
            preview = withContext(Dispatchers.IO) {
                when (photoChange) {
                    AttachmentChange.KEEP -> originalSlot?.let(photos::read)
                    AttachmentChange.REPLACE -> photos.readDraft(operation)
                    AttachmentChange.REMOVE -> null
                }?.asImageBitmap()
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            photoError = "Не удалось открыть сохранённое фото"
        } finally {
            photoBusy = false
        }
    }

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                photoBusy = true
                photoError = null
                try {
                    preview = withContext(Dispatchers.IO) { photos.stageDraft(operation, uri).asImageBitmap() }
                    photoChange = AttachmentChange.REPLACE
                } catch (error: CancellationException) {
                    throw error
                } catch (_: PhotoTooLarge) {
                    photoError = "Фото должно быть не больше 10 МБ"
                } catch (_: Exception) {
                    photoError = "Не удалось открыть фото. Выбери JPEG, PNG или WebP."
                } finally {
                    photoBusy = false
                }
            }
        }
    }

    return EditorPhotoDraft(
        preview = preview,
        busy = photoBusy,
        change = photoChange,
        error = photoError,
        pick = { pickPhoto.launch(studyPhotoTypes) },
        remove = {
            preview = null
            photoChange = AttachmentChange.REMOVE
            photoError = null
        },
        discard = {
            withContext(Dispatchers.IO + NonCancellable) {
                runCatching { photos.discardDraft(operation) }
            }
        }
    )
}

@Composable
internal fun EditorPhotoField(
    draft: EditorPhotoDraft,
    enabled: Boolean,
    description: String,
    mascot: CatAction? = null
) {
    val shape = RoundedCornerShape(17.dp)
    val preview = draft.preview
    val canEdit = enabled && !draft.busy
    Column(Modifier.fillMaxWidth().animateContentSize(tween(StudyMotionDuration))) {
        if (preview == null) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(shape).background(Peach.copy(alpha = .34f))
                    .border(1.dp, Peach, shape).padding(end = if (mascot != null) 6.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier.weight(1f).clickable(enabled = canEdit, role = Role.Button, onClick = draft.pick)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(painterResource(R.drawable.ic_photo), null, tint = Ink, modifier = Modifier.size(25.dp))
                    Column {
                        Text("Добавить фото", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("JPEG, PNG или WebP до 10 МБ", color = Muted, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                }
                if (mascot != null) ContentCat(mascot, size = 60.dp)
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth().clip(shape).background(Surface)
                    .border(1.dp, Outline, shape).padding(7.dp)
            ) {
                Image(
                    bitmap = preview, contentDescription = description,
                    modifier = Modifier.fillMaxWidth().aspectRatio(2.1f)
                        .clip(RoundedCornerShape(13.dp)).background(Paper),
                    contentScale = ContentScale.Fit
                )
                Row(
                    Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = draft.pick, enabled = canEdit) { Text("Заменить фото") }
                    if (mascot != null) ContentCat(mascot, size = 48.dp)
                    TextButton(onClick = draft.remove, enabled = canEdit) { Text("Убрать фото") }
                }
            }
        }
        draft.error?.let { Text(it, color = Muted, fontSize = 13.sp) }
    }
}
