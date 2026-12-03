package com.sasha.schedule

import android.content.Context
import java.time.LocalDate
import java.util.Calendar

data class Lesson(val subject: String, val start: Int, val end: Int) {
    fun timeText(): String = "${fmt(start)} – ${fmt(end)}"
    fun timeCompact(): String = "${fmt(start)}–${fmt(end)}"
    fun startText(): String = fmt(start)
    private fun fmt(m: Int) = "${m / 60}:${(m % 60).toString().padStart(2, '0')}"
}

object Schedule {
    private const val PREFS = "schedule"
    private const val CAL = "calendar"

    val DAY_NAMES = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница")
    val WEEK_NAMES = listOf(
        "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"
    )
    val MONTHS_GEN = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря"
    )
    val MONTHS_NOM = listOf(
        "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
        "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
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

    private fun parse(ctx: Context, text: String): List<Lesson> {
        val bells = Settings.bells(ctx)
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        return lines.take(bells.size).mapIndexed { i, line ->
            Lesson(line, bells[i].first, bells[i].second)
        }
    }

    /** Уроки по недельному шаблону. day: 0 = понедельник ... 4 = пятница */
    fun lessonsFor(ctx: Context, day: Int): List<Lesson> = parse(ctx, getText(ctx, day))

    /** Уроки на конкретную дату с учётом замен, выходных и каникул. */
    fun lessonsOn(ctx: Context, date: LocalDate): List<Lesson> {
        val ovr = getOverride(ctx, date)
        if (ovr != null) return parse(ctx, ovr)
        if (isOff(ctx, date)) return emptyList()
        val dow = date.dayOfWeek.value - 1
        return if (dow <= 4) lessonsFor(ctx, dow) else emptyList()
    }

    // ---------- Календарь: замены, выходные, каникулы ----------

    private fun cal(ctx: Context) = ctx.getSharedPreferences(CAL, Context.MODE_PRIVATE)

    fun getOverride(ctx: Context, date: LocalDate): String? = cal(ctx).getString("ovr_$date", null)

    fun setOverride(ctx: Context, date: LocalDate, text: String?) {
        val e = cal(ctx).edit()
        if (text == null) e.remove("ovr_$date") else e.putString("ovr_$date", text)
        e.apply()
    }

    private fun offDates(ctx: Context): Set<String> = cal(ctx).getStringSet("off", emptySet()) ?: emptySet()

    fun setOff(ctx: Context, date: LocalDate, off: Boolean) {
        val s = HashSet(offDates(ctx))
        if (off) s.add(date.toString()) else s.remove(date.toString())
        cal(ctx).edit().putStringSet("off", s).apply()
    }

    fun vacations(ctx: Context): List<Pair<LocalDate, LocalDate>> {
        val set = cal(ctx).getStringSet("vac", emptySet()) ?: emptySet()
        val result = mutableListOf<Pair<LocalDate, LocalDate>>()
        for (item in set) {
            val parts = item.split("|")
            if (parts.size != 2) continue
            try {
                result.add(Pair(LocalDate.parse(parts[0]), LocalDate.parse(parts[1])))
            } catch (e: Exception) {
                // повреждённая запись: пропускаем
            }
        }
        return result.sortedBy { it.first }
    }

    fun addVacation(ctx: Context, a: LocalDate, b: LocalDate) {
        val from = if (b.isBefore(a)) b else a
        val to = if (b.isBefore(a)) a else b
        val s = HashSet(cal(ctx).getStringSet("vac", emptySet()) ?: emptySet())
        s.add("$from|$to")
        cal(ctx).edit().putStringSet("vac", s).apply()
    }

    fun removeVacation(ctx: Context, a: LocalDate, b: LocalDate) {
        val s = HashSet(cal(ctx).getStringSet("vac", emptySet()) ?: emptySet())
        s.remove("$a|$b")
        cal(ctx).edit().putStringSet("vac", s).apply()
    }

    fun isOff(ctx: Context, date: LocalDate): Boolean {
        if (date.toString() in offDates(ctx)) return true
        return vacations(ctx).any { !date.isBefore(it.first) && !date.isAfter(it.second) }
    }

    /** День изменён вручную (замена уроков или выходной). */
    fun hasChange(ctx: Context, date: LocalDate): Boolean =
        getOverride(ctx, date) != null || date.toString() in offDates(ctx)

    // ---------- Даты ----------

    /** Calendar.DAY_OF_WEEK -> 0..6 (пн..вс) */
    fun dayIndex(cal: Calendar): Int = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7

    fun toDate(cal: Calendar): LocalDate =
        LocalDate.of(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))

    fun dateLabel(date: LocalDate): String = "${date.dayOfMonth} ${MONTHS_GEN[date.monthValue - 1]}"

    /**
     * Какой день показывать на главном экране приложения: сегодняшний, пока уроки не закончились,
     * иначе ближайший день с уроками. Возвращает пару (дата, через сколько дней).
     */
    fun focusDate(ctx: Context, cal: Calendar = Calendar.getInstance()): Pair<LocalDate, Int> {
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val today = toDate(cal)
        val l = lessonsOn(ctx, today)
        if (l.isNotEmpty() && l.last().end > nowMin) return Pair(today, 0)
        for (offset in 1..90) {
            val d = today.plusDays(offset.toLong())
            if (lessonsOn(ctx, d).isNotEmpty()) return Pair(d, offset)
        }
        return Pair(today, 0)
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
        val homeworkLine: String = "",              // домашка на показанный день одной строкой
        val examLine: String = "",                  // ближайшая контрольная одной строкой
    )

    private fun homeworkLine(ctx: Context, date: LocalDate): String =
        Homework.forDate(ctx, date).joinToString("  ·  ") { it.first + ": " + it.second }

    fun compute(ctx: Context, cal: Calendar = Calendar.getInstance()): State {
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val today = toDate(cal)

        val lessons = lessonsOn(ctx, today)
        val idx = lessons.indexOfFirst { it.end > nowMin }
        if (idx >= 0) {
            val l = lessons[idx]
            val started = l.start <= nowMin
            val next = if (started) l.end else l.start
            val total = (l.end - l.start).coerceAtLeast(1)
            return State(
                if (started) "СЕЙЧАС УРОК" else "СЛЕДУЮЩИЙ УРОК",
                l, "Сегодня", lessons.drop(idx + 1), next,
                lessons, idx, WEEK_NAMES[today.dayOfWeek.value - 1], started,
                if (started) l.end - nowMin else l.start - nowMin,
                if (started) ((l.end - nowMin).toFloat() / total).coerceIn(0f, 1f) else 1f,
                homeworkLine(ctx, today),
                examLine = Exams.line(ctx, today)
            )
        }

        // Уроки на сегодня закончились (или выходной) — ищем ближайший день с уроками
        for (offset in 1..90) {
            val d = today.plusDays(offset.toLong())
            val ls = lessonsOn(ctx, d)
            if (ls.isNotEmpty()) {
                val dow = d.dayOfWeek.value - 1
                val label = when {
                    offset == 1 -> "Завтра"
                    offset <= 6 -> if (dow == 0) "В понедельник" else WEEK_NAMES[dow]
                    else -> dateLabel(d)
                }
                return State(
                    "СЛЕДУЮЩИЙ УРОК", ls[0], label, ls.drop(1), null,
                    ls, 0, WEEK_NAMES[dow],
                    homeworkLine = homeworkLine(ctx, d),
                    examLine = Exams.line(ctx, today)
                )
            }
        }
        return State("СЛЕДУЮЩИЙ УРОК", null, "", emptyList(), null)
    }
}
