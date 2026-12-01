package com.sasha.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.util.Calendar

class ScheduleWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) manager.updateAppWidget(id, build(context))
        scheduleNext(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
                if (intent.action == Intent.ACTION_TIME_CHANGED || intent.action == Intent.ACTION_TIMEZONE_CHANGED) {
            refresh(context)
        }
    }

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ScheduleWidget::class.java))
            for (id in ids) manager.updateAppWidget(id, build(context))
            scheduleNext(context)
        }

        private fun build(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_schedule)
            val s = Schedule.compute(context)

            views.setTextViewText(R.id.label, s.label)
            val l = s.current
            if (l == null) {
                views.setTextViewText(R.id.subject, "Нет уроков")
                views.setTextViewText(R.id.room, "")
                views.setTextViewText(R.id.time, "—")
                views.setTextViewText(R.id.day, "")
            } else {
                views.setTextViewText(R.id.subject, l.subject)
                views.setTextViewText(R.id.room, if (l.room.isNotEmpty()) "каб. ${l.room}" else "")
                views.setTextViewText(R.id.time, l.timeText())
                views.setTextViewText(R.id.day, s.dayLabel)
            }

            val names = listOf(R.id.n1, R.id.n2, R.id.n3)
            val times = listOf(R.id.n1t, R.id.n2t, R.id.n3t)
            for (i in 0..2) {
                val n = s.following.getOrNull(i)
                views.setTextViewText(names[i], n?.subject ?: "")
                views.setTextViewText(times[i], n?.timeText() ?: "")
            }

            // Нажатие на виджет открывает приложение для редактирования расписания
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.root, open)
            return views
        }

        private fun scheduleNext(context: Context) {
            val cal = Calendar.getInstance()
            val s = Schedule.compute(context, cal)
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

            val target = Calendar.getInstance().apply {
                set(Calendar.SECOND, 5)
                set(Calendar.MILLISECOND, 0)
                val m = s.nextEventMinutes
                if (m != null) {
                    set(Calendar.HOUR_OF_DAY, m / 60)
                    set(Calendar.MINUTE, m % 60)
                } else {
                    // Следующее обновление — в полночь, чтобы сменить «Сегодня/Завтра»
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 1)
                }
            }

            val intent = Intent(context, ScheduleWidget::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                val ids = AppWidgetManager.getInstance(context)
                    .getAppWidgetIds(ComponentName(context, ScheduleWidget::class.java))
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            val pi = PendingIntent.getBroadcast(
                context, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            // Неточный будильник не требует специальных разрешений
            am.set(AlarmManager.RTC, target.timeInMillis, pi)
        }
    }
}
