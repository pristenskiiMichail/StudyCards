package ru.uk01.studycards.data.reminders

import ru.uk01.studycards.domain.review.reminderAt
import ru.uk01.studycards.StudyApplication
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.uk01.studycards.MainActivity
import ru.uk01.studycards.R
import ru.uk01.studycards.data.demo.DemoStudyHomeRepository
import ru.uk01.studycards.data.library.LocalDeckRepository
import ru.uk01.studycards.data.profile.LocalStudyProfile
import ru.uk01.studycards.data.review.LocalReviewRepository
import ru.uk01.studycards.data.test.LocalTestHistory
import ru.uk01.studycards.domain.library.Deck

private const val StudyAlarm = "ru.uk01.studycards.REMINDER"
private const val StudyChannel = "study-reminders"

internal object StudyReminders {
    private val lock = Mutex()

    fun allowed(context: Context): Boolean =
        context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()

    fun exact(context: Context): Boolean = Build.VERSION.SDK_INT < 31 ||
        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    suspend fun refresh(context: Context, deliver: Boolean = false) = withContext(Dispatchers.IO) {
        lock.withLock {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val preferences = context.getSharedPreferences("delivered-reminders", Context.MODE_PRIVATE)
            val operation = PendingIntent.getBroadcast(
                context, 0, Intent(context, StudyReminderReceiver::class.java).setAction(StudyAlarm),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val graph = (context.applicationContext as StudyApplication).graph
            val profile = graph.get<LocalStudyProfile>().load()
            val enabled = profile.reminders && allowed(context)
            if (!enabled) {
                alarms.cancel(operation)
                preferences.edit().remove("scheduledAt").apply()
                return@withLock
            }
            val now = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val decks = (graph.get<LocalDeckRepository>().loadDecks() + DemoStudyHomeRepository().load(today).decks)
                .filterNot(Deck::archived).associateBy(Deck::id)
            val reviews = graph.get<LocalReviewRepository>()
            val reminders = reviews.loadSchedule(emptyList()).asSequence().filter {
                val deck = decks[it.key.deckId]
                it.grade != null && deck != null && deck.cardIndex(it.key.cardIndex) >= 0
            }.groupBy { it.reminderAt(zone, profile.minuteOfDay) }.map { (time, cards) ->
                Reminder("due", time, "Пора повторять", "Карточек к повторению · ${cards.size}")
            }
            val latest = reviews.latestReviews().toMutableMap()
            graph.get<LocalTestHistory>().readAttempts().forEach { attempt ->
                attempt.deckId?.let { id -> latest[id] = maxOf(latest[id] ?: 0L, attempt.finishedAtMillis) }
            }
            val breaks = decks.values.filter { it.id in latest }
                .groupBy { it.topic.ifBlank { it.title } }.map { (topic, materials) ->
                    val last = materials.maxOf { latest.getValue(it.id) }
                    val date = Instant.ofEpochMilli(last).atZone(zone).toLocalDate().plusDays(7L)
                    val trigger = date.atTime(profile.minuteOfDay / 60, profile.minuteOfDay % 60).atZone(zone)
                    Reminder("break/$topic", trigger.toInstant().toEpochMilli(), "Давно не повторяли", "Вернись к теме «$topic»")
                }
            val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
            val candidates = (reminders + breaks).filter {
                it.time >= start && it.time > preferences.getLong(it.key, -1L)
            }
            val edit = preferences.edit()
            val lastSchedule = preferences.getLong("scheduledAt", 0L)
            if (deliver || lastSchedule in start..now) {
                candidates.filter { it.time in lastSchedule.coerceAtLeast(start)..now }
                    .groupBy(Reminder::key).forEach { (key, batch) ->
                        val latestReminder = batch.maxBy { it.time }
                        show(context, latestReminder)
                        edit.putLong(key, latestReminder.time)
                    }
            }
            val next = candidates.map { it.time }.filter { it > now }.minOrNull()
            edit.putLong("scheduledAt", next ?: 0L).apply()
            alarms.cancel(operation)
            if (next != null) {
                if (exact(context)) {
                    try {
                        alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, operation)
                    } catch (_: SecurityException) {
                        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, operation)
                    }
                } else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, operation)
            }
        }
    }

    private fun show(context: Context, reminder: Reminder) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(StudyChannel, "Учебные напоминания", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(context, StudyChannel)
            .setSmallIcon(R.drawable.ic_layers).setContentTitle(reminder.title).setContentText(reminder.body)
            .setContentIntent(open).setAutoCancel(true).build()
        manager.notify(reminder.key.hashCode(), notification)
    }

    private data class Reminder(val key: String, val time: Long, val title: String, val body: String)
}

class StudyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                StudyReminders.refresh(context.applicationContext, deliver = intent.action == StudyAlarm)
            } catch (error: Exception) {
                android.util.Log.w("StudyReminder", "Unable to refresh local reminders", error)
            } finally {
                result.finish()
            }
        }
    }
}
