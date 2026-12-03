package com.sasha.schedule

import android.content.Context

/** Домашнее задание по предмету: пишется вручную, хранится на телефоне. */
object Homework {
    private const val PREFS = "homework"

    private fun key(subject: String) = subject.trim().lowercase()

    fun get(ctx: Context, subject: String): String =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key(subject), "") ?: ""

    /** Пустой текст удаляет запись. */
    fun set(ctx: Context, subject: String, text: String) {
        val e = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (text.isBlank()) e.remove(key(subject)) else e.putString(key(subject), text.trim())
        e.apply()
    }
}
