package com.sasha.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import java.util.Calendar
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Виджет 4×2. Любой из трёх виджетов можно растягивать — раскладка подстроится. */
open class ScheduleWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) update(context, manager, id)
        scheduleNext(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle
    ) {
        update(context, manager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            TICK, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> refresh(context)
        }
    }

    companion object {
        const val TICK = "com.sasha.schedule.TICK"

        private val PROVIDERS = listOf(
            ScheduleWidget::class.java,
            ScheduleWidgetSmall::class.java,
            ScheduleWidgetLarge::class.java
        )

        /** Перерисовать все виджеты (после смены настроек). */
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            for (cls in PROVIDERS) {
                val ids = manager.getAppWidgetIds(ComponentName(context, cls))
                for (id in ids) update(context, manager, id)
            }
            scheduleNext(context)
        }

        private fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val opts = manager.getAppWidgetOptions(id)
            val land = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            var wDp = if (land) opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
            else opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            var hDp = if (land) opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            else opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
            if (wDp <= 0) wDp = 250
            if (hDp <= 0) hDp = 110

            var d = context.resources.displayMetrics.density
            var wPx = wDp * d
            var hPx = hDp * d
            // у картинки в виджете есть лимит по памяти — при необходимости уменьшаем
            val maxPx = 900_000f
            if (wPx * hPx > maxPx) {
                val f = sqrt(maxPx / (wPx * hPx))
                d *= f
                wPx *= f
                hPx *= f
            }

            val bmp = Bitmap.createBitmap(max(1, wPx.toInt()), max(1, hPx.toInt()), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            GlassRenderer.render(
                canvas, bmp.width.toFloat(), bmp.height.toFloat(), d,
                Settings.load(context), Schedule.compute(context)
            )

            val views = RemoteViews(context.packageName, R.layout.widget_image)
            views.setImageViewBitmap(R.id.img, bmp)
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.root, open)
            manager.updateAppWidget(id, views)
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

            val intent = Intent(context, ScheduleWidget::class.java).setAction(TICK)
            val pi = PendingIntent.getBroadcast(
                context, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            // В тёмном виде кружок показывает минуты, поэтому во время урока обновляем раз в минуту
            val perMinute = Settings.load(context).look >= 1 && s.started
            var at = target.timeInMillis
            if (perMinute) {
                val nextMinute = Calendar.getInstance().apply {
                    add(Calendar.MINUTE, 1)
                    set(Calendar.SECOND, 2)
                    set(Calendar.MILLISECOND, 0)
                }
                at = min(at, nextMinute.timeInMillis)
            }
            val exact = perMinute &&
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms())
            try {
                if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC, at, pi)
                else am.set(AlarmManager.RTC, at, pi)
            } catch (e: SecurityException) {
                am.set(AlarmManager.RTC, at, pi)
            }
        }
    }
}

/** Маленький виджет 2×2. */
class ScheduleWidgetSmall : ScheduleWidget()

/** Большой виджет 4×4. */
class ScheduleWidgetLarge : ScheduleWidget()
package com.sasha.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import java.util.Calendar
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Виджет 4×2. Любой из трёх виджетов можно растягивать — раскладка подстроится. */
open class ScheduleWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) update(context, manager, id)
        scheduleNext(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle
    ) {
        update(context, manager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            TICK, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> refresh(context)
        }
    }

    companion object {
        const val TICK = "com.sasha.schedule.TICK"

        private val PROVIDERS = listOf(
            ScheduleWidget::class.java,
            ScheduleWidgetSmall::class.java,
            ScheduleWidgetLarge::class.java
        )

        /** Перерисовать все виджеты (после смены настроек). */
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            for (cls in PROVIDERS) {
                val ids = manager.getAppWidgetIds(ComponentName(context, cls))
                for (id in ids) update(context, manager, id)
            }
            scheduleNext(context)
        }

        private fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val opts = manager.getAppWidgetOptions(id)
            val land = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            var wDp = if (land) opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
            else opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            var hDp = if (land) opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            else opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
            if (wDp <= 0) wDp = 250
            if (hDp <= 0) hDp = 110

            var d = context.resources.displayMetrics.density
            var wPx = wDp * d
            var hPx = hDp * d
            // у картинки в виджете есть лимит по памяти — при необходимости уменьшаем
            val maxPx = 900_000f
            if (wPx * hPx > maxPx) {
                val f = sqrt(maxPx / (wPx * hPx))
                d *= f
                wPx *= f
                hPx *= f
            }

            val bmp = Bitmap.createBitmap(max(1, wPx.toInt()), max(1, hPx.toInt()), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            GlassRenderer.render(
                canvas, bmp.width.toFloat(), bmp.height.toFloat(), d,
                Settings.load(context), Schedule.compute(context)
            )

            val views = RemoteViews(context.packageName, R.layout.widget_image)
            views.setImageViewBitmap(R.id.img, bmp)
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.root, open)
            manager.updateAppWidget(id, views)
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

            val intent = Intent(context, ScheduleWidget::class.java).setAction(TICK)
            val pi = PendingIntent.getBroadcast(
                context, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            // В тёмном виде кружок показывает минуты, поэтому во время урока обновляем раз в минуту
            val perMinute = Settings.load(context).look == 1 && s.started
            var at = target.timeInMillis
            if (perMinute) {
                val nextMinute = Calendar.getInstance().apply {
                    add(Calendar.MINUTE, 1)
                    set(Calendar.SECOND, 2)
                    set(Calendar.MILLISECOND, 0)
                }
                at = min(at, nextMinute.timeInMillis)
            }
            val exact = perMinute &&
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms())
            try {
                if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC, at, pi)
                else am.set(AlarmManager.RTC, at, pi)
            } catch (e: SecurityException) {
                am.set(AlarmManager.RTC, at, pi)
            }
        }
    }
}

/** Маленький виджет 2×2. */
class ScheduleWidgetSmall : ScheduleWidget()

/** Большой виджет 4×4. */
class ScheduleWidgetLarge : ScheduleWidget()
