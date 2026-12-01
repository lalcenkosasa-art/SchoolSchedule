package com.sasha.schedule

import android.content.Context
import java.util.Calendar

data class Lesson(val subject: String, val room: String, val start: Int, val end: Int) {
    fun timeText(): String = "${fmt(start)} – ${fmt(end)}"
    private fun fmt(m: Int) = "${m / 60}:${(m % 60).toString().padStart(2, '0')}"
}

object Schedule {
    private const val PREFS = "schedule"

    // Начало и конец уроков в минутах от полуночи
    val BELLS = listOf(
        8 * 60 to 8 * 60 + 40,
        8 * 60 + 45 to 9 * 60 + 25,
        9 * 60 + 35 to 10 * 60 + 15,
        10 * 60 + 25 to 11 * 60 + 5,
        11 * 60 + 10 to 11 * 60 + 50,
        11 * 60 + 55 to 12 * 60 + 35,
        12 * 60 + 50 to 13 * 60 + 30,
    )

    val DAY_NAMES = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница")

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
        val lines = getText(ctx, day).lines().map { it.trim() }.filter { it.isNotEmpty() }
        return lines.take(BELLS.size).mapIndexed { i, line ->
            Lesson(line, "", BELLS[i].first, BELLS[i].second)
        }
    }

    /** Calendar.DAY_OF_WEEK -> 0..6 (пн..вс) */
    fun dayIndex(cal: Calendar): Int = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7

    class State(
        val label: String,
        val current: Lesson?,
        val dayLabel: String,
        val following: List<Lesson>,
        val nextEventMinutes: Int?, // минуты от полуночи сегодня, когда стоит обновить виджет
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
                return State(
                    if (started) "СЕЙЧАС УРОК" else "СЛЕДУЮЩИЙ УРОК",
                    l, "Сегодня", lessons.drop(idx + 1).take(3), next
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
                    return State("СЛЕДУЮЩИЙ УРОК", lessons[0], label, lessons.drop(1).take(3), null)
                }
            }
            offset++
        }
        return State("СЛЕДУЮЩИЙ УРОК", null, "", emptyList(), null)
    }
}
