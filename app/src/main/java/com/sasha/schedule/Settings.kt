package com.sasha.schedule

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface

/** Внешний вид виджета. Все поля меняются в приложении. */
data class Style(
    var color1: Int,
    var color2: Int,
    var textColor: Int,
    var accentColor: Int,
    var glassAlpha: Int, // 10..95, насколько «плотное» стекло
    var radiusDp: Int,   // скругление углов
    var font: String,
    var textScale: Int,  // 80..140, %
)

data class Preset(val name: String, val style: Style)

data class FontOption(val key: String, val title: String, val family: String)

object Settings {
    private const val PREFS = "style"

    private fun c(hex: String) = Color.parseColor(hex)

    val PRESETS: List<Preset> = listOf(
        Preset("Лёд", Style(c("#6FB1FC"), c("#4364F7"), c("#FFFFFF"), c("#E3EEFF"), 45, 28, "normal", 100)),
        Preset("Закат", Style(c("#FF9966"), c("#FF5E62"), c("#FFFFFF"), c("#FFE3D0"), 45, 28, "normal", 100)),
        Preset("Янтарь", Style(c("#C98A2B"), c("#8A5A12"), c("#FFFFFF"), c("#FFE9A8"), 85, 26, "normal", 100)),
        Preset("Мята", Style(c("#11998E"), c("#38EF7D"), c("#FFFFFF"), c("#E0FFF0"), 50, 28, "normal", 100)),
        Preset("Сирень", Style(c("#8E6BDB"), c("#D45EC1"), c("#FFFFFF"), c("#F6E0FF"), 50, 28, "normal", 100)),
        Preset("Графит", Style(c("#3A3F4B"), c("#14161B"), c("#FFFFFF"), c("#9AA3B5"), 70, 24, "normal", 100)),
    )

    val FONTS: List<FontOption> = listOf(
        FontOption("normal", "Обычный", "sans-serif"),
        FontOption("medium", "Средний", "sans-serif-medium"),
        FontOption("light", "Тонкий", "sans-serif-light"),
        FontOption("condensed", "Узкий", "sans-serif-condensed"),
        FontOption("black", "Чёрный", "sans-serif-black"),
        FontOption("serif", "С засечками", "serif"),
        FontOption("casual", "Casual", "casual"),
        FontOption("cursive", "Курсив", "cursive"),
        FontOption("mono", "Моно", "monospace"),
    )

    fun typeface(key: String, bold: Boolean): Typeface {
        val f = FONTS.firstOrNull { it.key == key } ?: FONTS[0]
        return Typeface.create(f.family, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(ctx: Context): Style {
        val d = PRESETS[0].style
        val p = prefs(ctx)
        return Style(
            p.getInt("color1", d.color1),
            p.getInt("color2", d.color2),
            p.getInt("textColor", d.textColor),
            p.getInt("accentColor", d.accentColor),
            p.getInt("glassAlpha", d.glassAlpha),
            p.getInt("radiusDp", d.radiusDp),
            p.getString("font", d.font) ?: d.font,
            p.getInt("textScale", d.textScale),
        )
    }

    fun save(ctx: Context, s: Style) {
        prefs(ctx).edit()
            .putInt("color1", s.color1)
            .putInt("color2", s.color2)
            .putInt("textColor", s.textColor)
            .putInt("accentColor", s.accentColor)
            .putInt("glassAlpha", s.glassAlpha)
            .putInt("radiusDp", s.radiusDp)
            .putString("font", s.font)
            .putInt("textScale", s.textScale)
            .apply()
    }

    fun resetStyle(ctx: Context) = save(ctx, PRESETS[0].style.copy())

    // ---------- Расписание звонков ----------

    const val DEFAULT_BELLS =
        "8:00-8:40\n8:45-9:25\n9:35-10:15\n10:25-11:05\n11:10-11:50\n11:55-12:35\n12:50-13:30"

    fun bellsText(ctx: Context): String = prefs(ctx).getString("bells", DEFAULT_BELLS) ?: DEFAULT_BELLS

    fun saveBellsText(ctx: Context, text: String) {
        prefs(ctx).edit().putString("bells", text).apply()
    }

    fun resetBells(ctx: Context) {
        prefs(ctx).edit().remove("bells").apply()
    }

    private val BELL_REGEX = Regex("""(\d{1,2})[:.](\d{2})\s*[-–—]\s*(\d{1,2})[:.](\d{2})""")

    /** Каждая строка вида «8:00-8:40». Непонятные строки пропускаются. */
    fun parseBells(text: String): List<Pair<Int, Int>> {
        val result = mutableListOf<Pair<Int, Int>>()
        for (line in text.lines()) {
            val m = BELL_REGEX.find(line) ?: continue
            val h1 = m.groupValues[1].toInt()
            val m1 = m.groupValues[2].toInt()
            val h2 = m.groupValues[3].toInt()
            val m2 = m.groupValues[4].toInt()
            if (h1 > 23 || h2 > 23 || m1 > 59 || m2 > 59) continue
            val start = h1 * 60 + m1
            val end = h2 * 60 + m2
            if (end <= start) continue
            result.add(start to end)
        }
        return result
    }

    fun bells(ctx: Context): List<Pair<Int, Int>> =
        parseBells(bellsText(ctx)).ifEmpty { parseBells(DEFAULT_BELLS) }
}
