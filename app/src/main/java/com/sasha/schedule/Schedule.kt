package com.sasha.schedule

import android.content.Context
import java.util.Calendar

data class Lesson(val subject: String, val start: Int, val end: Int) {
    fun timeText(): String = "${fmt(start)} – ${fmt(end)}"
    fun timeCompact(): String = "${fmt(start)}–${fmt(end)}"
    fun startText(): String = fmt(start)
    private fun fmt(m: Int) = "${m / 60}:${(m % 60).toString().padStart(2, '0')}"
}

object Schedule {
    private const val PREFS = "schedule"

    val DAY_NAMES = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница")
    val WEEK_NAMES = listOf(
        "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"
    )

    // Один урок на строку
    val DEFAULT = listOf(
        "Разговор о важном\nИстория\nРусский язык\nТруды\nФизика\nАлгебра\nХимия",
        "Биология\nАнглийский\nФизкультура\nОбществознание\nЛитература\nГеометрия",
        "Русский\nФизика\nГеография\nАнглийский\nЛитература\nАлгебра\nВероятность и статистика",
        "Литература\nКурс по русскому языку\nИнформатика\nГеография\nГеометрия\nАнглийский\nФизкультура",
        "Русский\nФизика\nХимия\nБиология\nИстория\nАлгебра\nОБЗР",
    )

    fun getText(ctx: Context, day: Int): String =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("day$day", DEFAULT[day]) ?: DEFAULT[day]

    fun saveText(ctx: Context, day: Int, text: String) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString("day$day", text).apply()
    }

    fun resetAll(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    /** day: 0 = понедельник ... 4 = пятница */
    fun lessonsFor(ctx: Context, day: Int): List<Lesson> {
        val bells = Settings.bells(ctx)
        val lines = getText(ctx, day).lines().map { it.trim() }.filter { it.isNotEmpty() }
        return lines.take(bells.size).mapIndexed { i, line ->
            Lesson(line, bells[i].first, bells[i].second)
        }
    }

    /** Calendar.DAY_OF_WEEK -> 0..6 (пн..вс) */
    fun dayIndex(cal: Calendar): Int = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7

    /**
     * Какой день показывать на главном экране приложения: сегодняшний, пока уроки не закончились,
     * иначе ближайший учебный. Возвращает пару (номер дня 0..4, через сколько дней).
     */
    fun focusDay(ctx: Context, cal: Calendar = Calendar.getInstance()): Pair<Int, Int> {
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val today = dayIndex(cal)
        if (today <= 4) {
            val l = lessonsFor(ctx, today)
            if (l.isNotEmpty() && l.last().end > nowMin) return Pair(today, 0)
        }
        for (offset in 1..7) {
            val d = (today + offset) % 7
            if (d <= 4 && lessonsFor(ctx, d).isNotEmpty()) return Pair(d, offset)
        }
        return Pair(if (today <= 4) today else 0, 0)
    }

    class State(
        val label: String,
        val current: Lesson?,
        val dayLabel: String,
        val following: List<Lesson>,
        val nextEventMinutes: Int?, // минуты от полуночи сегодня, когда стоит обновить виджет
        val dayLessons: List<Lesson> = emptyList(), // все уроки показанного дня
        val currentIndex: Int = -1,                 // номер текущего/ближайшего урока в этом списке
        val dayName: String = "",                   // «Вторник»
        val started: Boolean = false,               // урок уже идёт
        val minutesLeft: Int = -1,                  // минут до конца урока (или до начала)
        val fraction: Float = 1f,                   // сколько урока осталось, 0..1
    )

    fun compute(ctx: Context, cal: Calendar = Calendar.getInstance()): State {
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val today = dayIndex(cal)

        if (today <= 4) {
            val lessons = lessonsFor(ctx, today)
            val idx = lessons.indexOfFirst { it.end > nowMin }
            if (idx >= 0) {
                val l = lessons[idx]
                val started = l.start <= nowMin
                val next = if (started) l.end else l.start
                val total = (l.end - l.start).coerceAtLeast(1)
                return State(
                    if (started) "СЕЙЧАС УРОК" else "СЛЕДУЮЩИЙ УРОК",
                    l, "Сегодня", lessons.drop(idx + 1), next,
                    lessons, idx, WEEK_NAMES[today], started,
                    if (started) l.end - nowMin else l.start - nowMin,
                    if (started) ((l.end - nowMin).toFloat() / total).coerceIn(0f, 1f) else 1f
                )
            }
        }

        // Уроки на сегодня закончились (или выходной) — ищем ближайший учебный день
        var offset = 1
        while (offset <= 7) {
            val d = (today + offset) % 7
            if (d <= 4) {
                val lessons = lessonsFor(ctx, d)
                if (lessons.isNotEmpty()) {
                    val label = when {
                        offset == 1 -> "Завтра"
                        d == 0 -> "В понедельник"
                        else -> DAY_NAMES[d]
                    }
                    return State(
                        "СЛЕДУЮЩИЙ УРОК", lessons[0], label, lessons.drop(1), null,
                        lessons, 0, WEEK_NAMES[d]
                    )
                }
            }
            offset++
        }
        return State("СЛЕДУЮЩИЙ УРОК", null, "", emptyList(), null)
    }
}
