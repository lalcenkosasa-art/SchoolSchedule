package com.sasha.schedule

import android.content.Context
import java.time.LocalDate
import java.time.YearMonth

/** Домашнее задание по дате и предмету: пишется вручную, хранится на телефоне. */
object Homework {
    private const val PREFS = "homework_v2"
    private const val SEP = '\u0001'

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun key(date: LocalDate, subject: String) = "$date|${subject.trim().lowercase()}"

    fun get(ctx: Context, date: LocalDate, subject: String): String {
        val v = prefs(ctx).getString(key(date, subject), null) ?: return ""
        val i = v.indexOf(SEP)
        return if (i < 0) v else v.substring(i + 1)
    }

    /** Пустой текст удаляет запись. */
    fun set(ctx: Context, date: LocalDate, subject: String, text: String) {
        val e = prefs(ctx).edit()
        if (text.isBlank()) {
            e.remove(key(date, subject))
        } else {
            e.putString(key(date, subject), subject.trim() + SEP + text.trim())
        }
        e.apply()
    }

    /** Домашка на дату в порядке уроков: пары (предмет, задание). */
    fun forDate(ctx: Context, date: LocalDate): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        for (subject in Schedule.lessonsOn(ctx, date).map { it.subject }.distinct()) {
            val t = get(ctx, date, subject)
            if (t.isNotEmpty()) result.add(Pair(subject, t))
        }
        return result
    }

    /** Числа месяца, на которые есть домашка. */
    fun daysWithHomework(ctx: Context, month: YearMonth): Set<Int> {
        val days = HashSet<Int>()
        for (k in prefs(ctx).all.keys) {
            try {
                val d = LocalDate.parse(k.substringBefore('|'))
                if (YearMonth.from(d) == month) days.add(d.dayOfMonth)
            } catch (e: Exception) {
                // чужой ключ: пропускаем
            }
        }
        return days
    }
}
