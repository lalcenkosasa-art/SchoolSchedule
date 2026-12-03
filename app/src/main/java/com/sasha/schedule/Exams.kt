package com.sasha.schedule

import android.content.Context
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Контрольные: дата и предмет. Хранятся на телефоне. */
object Exams {
    private const val PREFS = "exams"

    class Exam(val date: LocalDate, val subject: String)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun raw(ctx: Context): Set<String> = prefs(ctx).getStringSet("list", emptySet()) ?: emptySet()

    fun all(ctx: Context): List<Exam> {
        val result = mutableListOf<Exam>()
        for (item in raw(ctx)) {
            val i = item.indexOf('|')
            if (i <= 0) continue
            try {
                result.add(Exam(LocalDate.parse(item.substring(0, i)), item.substring(i + 1)))
            } catch (e: Exception) {
                // повреждённая запись: пропускаем
            }
        }
        return result.sortedBy { it.date }
    }

    fun add(ctx: Context, date: LocalDate, subject: String) {
        val s = HashSet(raw(ctx))
        s.add(date.toString() + "|" + subject.trim())
        prefs(ctx).edit().putStringSet("list", s).apply()
    }

    fun remove(ctx: Context, e: Exam) {
        val s = HashSet(raw(ctx))
        s.remove(e.date.toString() + "|" + e.subject)
        prefs(ctx).edit().putStringSet("list", s).apply()
    }

    fun on(ctx: Context, date: LocalDate): List<Exam> = all(ctx).filter { it.date == date }

    private fun daysWord(n: Int): String {
        val m10 = n % 10
        val m100 = n % 100
        return when {
            m10 == 1 && m100 != 11 -> "день"
            m10 in 2..4 && (m100 < 12 || m100 > 14) -> "дня"
            else -> "дней"
        }
    }

    /** Ближайшая контрольная одной строкой: «Алгебра · через 3 дня». Пусто, если контрольных нет. */
    fun line(ctx: Context, today: LocalDate): String {
        val e = all(ctx).firstOrNull { !it.date.isBefore(today) } ?: return ""
        val n = ChronoUnit.DAYS.between(today, e.date).toInt()
        val whenText = when (n) {
            0 -> "сегодня"
            1 -> "завтра"
            else -> "через " + n + " " + daysWord(n)
        }
        return e.subject + " · " + whenText
    }
}
