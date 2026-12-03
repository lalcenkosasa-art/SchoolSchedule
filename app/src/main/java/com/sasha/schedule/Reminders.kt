package com.sasha.schedule

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/** Напоминание на перемену: приходит в момент, когда заканчивается урок №afterLesson. */
data class Reminder(
    val id: Int,
    val days: Int,         // маска дней: пн = 1, вт = 2, ср = 4, чт = 8, пт = 16
    val afterLesson: Int,  // перемена после урока с этим номером
    val text: String,
    val enabled: Boolean,
)

object Reminders {
    private const val PREFS = "reminders"
    private const val CHANNEL = "break_reminders"
    const val ACTION_FIRE = "com.sasha.schedule.REMINDER_FIRE"
    const val ALL_DAYS = 31

    private val DAY_SHORT = listOf("Пн", "Вт", "Ср", "Чт", "Пт")

    fun fmt(m: Int): String = "${m / 60}:${(m % 60).toString().padStart(2, '0')}"

    fun daysText(mask: Int): String {
        if (mask == ALL_DAYS) return "Пн–Пт"
        return DAY_SHORT.filterIndexed { i, _ -> (mask and (1 shl i)) != 0 }.joinToString(" ")
    }

    fun load(ctx: Context): List<Reminder> {
        val s = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("list", "[]") ?: "[]"
        val result = mutableListOf<Reminder>()
        try {
            val arr = JSONArray(s)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                result.add(
                    Reminder(
                        o.getInt("id"), o.getInt("days"), o.getInt("after"),
                        o.getString("text"), o.optBoolean("on", true)
                    )
                )
            }
        } catch (e: Exception) {
            // повреждённые данные: начинаем с пустого списка
        }
        return result
    }

    fun save(ctx: Context, list: List<Reminder>) {
        val arr = JSONArray()
        for (r in list) {
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("days", r.days)
                    .put("after", r.afterLesson)
                    .put("text", r.text)
                    .put("on", r.enabled)
            )
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("list", arr.toString()).apply()
    }

    fun newId(list: List<Reminder>): Int = (list.maxOfOrNull { it.id } ?: 1000) + 1

    /** Ближайший момент (мс), когда напоминание должно сработать, или null. */
    fun nextTrigger(ctx: Context, r: Reminder, now: Long = System.currentTimeMillis()): Long? {
        val bells = Settings.bells(ctx)
        val idx = r.afterLesson - 1
        if (idx < 0 || idx >= bells.size) return null
        val minutes = bells[idx].second
        for (offset in 0..60) {
            val c = Calendar.getInstance()
            c.timeInMillis = now
            c.add(Calendar.DAY_OF_YEAR, offset)
            c.set(Calendar.HOUR_OF_DAY, minutes / 60)
            c.set(Calendar.MINUTE, minutes % 60)
            c.set(Calendar.SECOND, 0)
            c.set(Calendar.MILLISECOND, 0)
            val d = Schedule.dayIndex(c)
            if (c.timeInMillis > now && d <= 4 && (r.days and (1 shl d)) != 0 &&
                Schedule.lessonsOn(ctx, Schedule.toDate(c)).size >= r.afterLesson
            ) {
                return c.timeInMillis
            }
        }
        return null
    }

    private fun pending(ctx: Context, id: Int): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java)
        i.action = ACTION_FIRE
        i.putExtra("id", id)
        return PendingIntent.getBroadcast(
            ctx, id, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun cancel(ctx: Context, id: Int) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(ctx, id))
    }

    /** Ставит будильник на следующее срабатывание (или снимает, если напоминание выключено). */
    fun schedule(ctx: Context, r: Reminder) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pending(ctx, r.id)
        am.cancel(pi)
        if (!r.enabled) return
        val t = nextTrigger(ctx, r) ?: return
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            if (exact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        }
    }

    fun scheduleAll(ctx: Context) {
        for (r in load(ctx)) schedule(ctx, r)
        Evening.schedule(ctx)
    }

    /** Ставит будильник: точный, если разрешено, иначе обычный. */
    fun arm(ctx: Context, t: Long, pi: PendingIntent) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        }
    }

    fun post(ctx: Context, id: Int, title: String, text: String) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) == null) {
            val ch = NotificationChannel(CHANNEL, "Напоминания", NotificationManager.IMPORTANCE_HIGH)
            ch.description = "Перемены и вечерняя сводка домашки"
            nm.createNotificationChannel(ch)
        }
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = Notification.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(id, n)
    }

    fun notifyReminder(ctx: Context, r: Reminder) {
        post(ctx, r.id, "Перемена после ${r.afterLesson}-го урока", r.text)
    }

    fun notifyTest(ctx: Context) {
        post(ctx, 1, "Напоминания работают", "Так будет выглядеть сообщение на перемене")
    }
}

/** Вечернее сообщение: домашка на ближайший учебный день. */
object Evening {
    const val ACTION = "com.sasha.schedule.EVENING_FIRE"
    private const val PREFS = "evening"
    private const val REQ = 9001

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun enabled(ctx: Context): Boolean = prefs(ctx).getBoolean("on", false)

    fun minutes(ctx: Context): Int = prefs(ctx).getInt("min", 19 * 60)

    fun setEnabled(ctx: Context, on: Boolean) {
        prefs(ctx).edit().putBoolean("on", on).apply()
        schedule(ctx)
    }

    fun setTime(ctx: Context, minutes: Int) {
        prefs(ctx).edit().putInt("min", minutes).apply()
        schedule(ctx)
    }

    private fun pending(ctx: Context): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java)
        i.action = ACTION
        return PendingIntent.getBroadcast(
            ctx, REQ, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pending(ctx)
        am.cancel(pi)
        if (!enabled(ctx)) return
        val m = minutes(ctx)
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, m / 60)
        c.set(Calendar.MINUTE, m % 60)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_YEAR, 1)
        Reminders.arm(ctx, c.timeInMillis, pi)
    }

    fun fire(ctx: Context) {
        val today = java.time.LocalDate.now()
        for (i in 1..30) {
            val d = today.plusDays(i.toLong())
            if (Schedule.lessonsOn(ctx, d).isEmpty()) continue
            val items = Homework.forDate(ctx, d)
            val exams = Exams.on(ctx, d)
            if (items.isNotEmpty() || exams.isNotEmpty()) {
                val when_ = if (i == 1) "завтра" else Schedule.WEEK_NAMES[d.dayOfWeek.value - 1].lowercase()
                val lines = mutableListOf<String>()
                for (e in exams) lines.add("Контрольная: " + e.subject)
                for (h in items) lines.add(h.first + ": " + h.second)
                Reminders.post(
                    ctx, 2,
                    if (items.isEmpty()) "На " + when_ + ": контрольная" else "Домашка на " + when_,
                    lines.joinToString("\n")
                )
            }
            break
        }
        schedule(ctx)
    }
}

/** Принимает срабатывание будильника, показывает уведомление и ставит следующее; после перезагрузки ставит все заново. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Evening.ACTION) {
            Evening.fire(context)
        } else if (intent.action == Reminders.ACTION_FIRE) {
            val id = intent.getIntExtra("id", -1)
            val r = Reminders.load(context).firstOrNull { it.id == id }
            if (r != null && r.enabled) {
                Reminders.notifyReminder(context, r)
                Reminders.schedule(context, r)
            }
        } else {
            // загрузка телефона, смена времени или пояса, обновление приложения
            Reminders.scheduleAll(context)
        }
    }
}
