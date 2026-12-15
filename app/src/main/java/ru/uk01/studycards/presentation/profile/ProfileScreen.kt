package ru.uk01.studycards.presentation.profile

import android.app.TimePickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.FilterChip
import ru.uk01.studycards.domain.profile.ThemeMode
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ru.uk01.studycards.data.reminders.StudyReminders
import ru.uk01.studycards.domain.profile.StudyProfile
import ru.uk01.studycards.presentation.components.EditorField
import ru.uk01.studycards.presentation.components.LearningBody
import ru.uk01.studycards.presentation.components.StudyButton
import ru.uk01.studycards.presentation.components.StudyFrame
import ru.uk01.studycards.presentation.components.ToggleField
import ru.uk01.studycards.presentation.components.mascot.CatAction
import ru.uk01.studycards.presentation.components.mascot.ContentCat
import ru.uk01.studycards.presentation.theme.Ink
import ru.uk01.studycards.presentation.theme.Muted

@Composable
internal fun ProfileScreen(
    profile: StudyProfile,
    onBack: () -> Unit,
    onSave: suspend (StudyProfile) -> Unit,
    onExchange: () -> Unit
) {
    var name by rememberSaveable(profile.name) { mutableStateOf(profile.name) }
    var group by rememberSaveable(profile.group) { mutableStateOf(profile.group) }
    var enabled by rememberSaveable(profile.reminders) { mutableStateOf(profile.reminders) }
    var theme by rememberSaveable(profile.theme) { mutableStateOf(profile.theme) }
    var minute by rememberSaveable(profile.minuteOfDay) { androidx.compose.runtime.mutableIntStateOf(profile.minuteOfDay) }
    val time = java.time.LocalTime.of(minute / 60, minute % 60).toString()
    var requested by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val stage by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    val permission = StudyReminders.allowed(context)
    val exact = StudyReminders.exact(context)
    val requestNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) message = "Android не разрешил показывать уведомления."
    }
    val valid = name.trim().length <= 100 && group.trim().length <= 50
    StudyFrame("Профиль", null, onBack) {
        LearningBody {
            EditorField("Имя", name, { name = it }, !busy, error = if (name.length > 100) "До 100 символов" else null)
            EditorField("Группа", group, { group = it }, !busy, error = if (group.length > 50) "До 50 символов" else null)
            Text("Тема", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemeMode.entries.forEach { option ->
                    FilterChip(theme == option, { theme = option }, { Text(option.title) }, enabled = !busy)
                }
            }
            TextButton(onClick = {
                TimePickerDialog(context, { _, h, m -> minute = h * 60 + m }, minute / 60, minute % 60, true).show()
            }, enabled = !busy) { Text("Время повторения · $time") }
            Text("Для новых оценок. После «Не знаю» карточка вернётся через час.", color = Muted, fontSize = 13.sp)
            Text("Напоминания", color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            ToggleField("Напоминать о занятиях", enabled) { value ->
                if (!busy) {
                    enabled = value
                    if (value && !permission && !requested && Build.VERSION.SDK_INT >= 33) {
                        requested = true
                        requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
            if (enabled && stage.isAtLeast(Lifecycle.State.STARTED)) {
                when {
                    !permission -> {
                        Text("Показ уведомлений выключен в Android.", color = Muted)
                        TextButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                        }) { Text("Настройки уведомлений") }
                    }
                    !exact -> {
                        Text("Android может доставлять напоминания с задержкой.", color = Muted)
                        TextButton(onClick = {
                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:${context.packageName}")))
                        }) { Text("Разрешить точное время") }
                    }
                    else -> Text("Уведомления приходят к сроку повторения.", color = Muted)
                }
            }
            if (message.isNotEmpty()) Text(message, color = if (message == "Профиль сохранён") Muted else MaterialTheme.colorScheme.error)
            StudyButton(
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            onSave(StudyProfile(name, group, enabled, theme, minute))
                            message = "Профиль сохранён"
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            message = "Не удалось сохранить профиль."
                        } finally {
                            busy = false
                        }
                    }
                }, enabled = valid && !busy, modifier = Modifier.fillMaxWidth()
            ) { Text("Сохранить профиль") }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ContentCat(CatAction.PROFILE, size = 65.dp)
                TextButton(onClick = onExchange) { Text("Импорт и экспорт наборов") }
            }
        }
    }
}
