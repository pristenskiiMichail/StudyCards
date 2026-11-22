package ru.uk01.studycards.presentation.components

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.uk01.studycards.R
import ru.uk01.studycards.data.media.LocalStudyPhotos
import ru.uk01.studycards.data.media.PhotoTooLarge
import ru.uk01.studycards.data.media.StudyPhotoSlot
import ru.uk01.studycards.data.media.studyPhotoTypes
import ru.uk01.studycards.domain.library.SamplePhoto
import ru.uk01.studycards.presentation.theme.Muted
import ru.uk01.studycards.presentation.theme.Paper

@Composable
internal fun StudyPhotoPanel(slot: StudyPhotoSlot, sample: SamplePhoto?, editable: Boolean = true) {
    key(slot) {
        val context = LocalContext.current.applicationContext
        val store = remember(context) { LocalStudyPhotos(context) }
        val scope = rememberCoroutineScope()
        var photo by remember { mutableStateOf<ImageBitmap?>(null) }
        var example by remember { mutableStateOf<ImageBitmap?>(null) }
        var busy by remember { mutableStateOf(true) }
        var error by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(sample) {
            example = if (sample == SamplePhoto.KEYBOARD) withContext(Dispatchers.IO) {
                context.resources.openRawResource(R.raw.sample_keyboard).use { input ->
                    BitmapFactory.decodeStream(input)?.asImageBitmap()
                }
            } else null
        }

        LaunchedEffect(Unit) {
            try {
                photo = withContext(Dispatchers.IO) { store.read(slot)?.asImageBitmap() }
            } catch (_: IOException) {
                error = "Сохранённое фото не удалось открыть"
            } catch (_: IllegalArgumentException) {
                error = "Сохранённое фото не удалось открыть"
            } finally {
                busy = false
            }
        }

        val pickPhoto = if (editable) rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                scope.launch {
                    busy = true
                    error = null
                    try {
                        photo = withContext(Dispatchers.IO) { store.replace(slot, uri).asImageBitmap() }
                    } catch (_: PhotoTooLarge) {
                        error = "Фото должно быть не больше 10 МБ"
                    } catch (_: IOException) {
                        error = "Не удалось сохранить фото. Выбери JPEG, PNG или WebP"
                    } catch (_: IllegalArgumentException) {
                        error = "Выбери изображение JPEG, PNG или WebP"
                    } catch (_: SecurityException) {
                        error = "Нет доступа к выбранному файлу"
                    } finally {
                        busy = false
                    }
                }
            }
        } else null

        Column(Modifier.fillMaxWidth()) {
            val imageModifier = Modifier.fillMaxWidth().aspectRatio(1.95f)
                .clip(RoundedCornerShape(15.dp)).background(Paper)
            val attached = photo
            val sampleImage = example
            when {
                attached != null -> Image(
                    bitmap = attached, contentDescription = "Прикреплённое фото",
                    modifier = imageModifier, contentScale = ContentScale.Fit
                )
                sampleImage != null -> Image(
                    bitmap = sampleImage,
                    contentDescription = "Устройство с несколькими рядами клавиш",
                    modifier = imageModifier, contentScale = ContentScale.Fit
                )
            }
            if (pickPhoto != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { pickPhoto.launch(studyPhotoTypes) }, enabled = !busy) {
                    Text(if (attached != null || sample != null) "Заменить фото" else "Добавить фото")
                }
                if (attached != null) {
                    TextButton(
                        enabled = !busy,
                        onClick = {
                            scope.launch {
                                busy = true
                                error = null
                                try {
                                    withContext(Dispatchers.IO) { store.remove(slot) }
                                    photo = null
                                } catch (_: IOException) {
                                    error = "Не удалось удалить фото"
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    ) {
                        Text("Убрать фото")
                    }
                }
            }
            error?.let { Text(it, color = Muted, fontSize = 13.sp) }
        }
    }
}
