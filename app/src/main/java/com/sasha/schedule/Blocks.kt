package com.sasha.schedule

import android.content.Context

/** Один блок конструктора: включён ли, где стоит (доли ширины и высоты), размер 0..2 и цвет (0 — авто). */
class BlockCfg(var on: Boolean, var x: Float, var y: Float, var size: Int = 1, var color: Int = 0)

/** Набор блоков виджета-конструктора и готовые макеты. */
object Blocks {
    val IDS = listOf("day", "num", "subject", "time", "ring", "next", "list", "hw", "exam")

    val TITLES = mapOf(
        "day" to "День недели",
        "num" to "Номер урока",
        "subject" to "Предмет",
        "time" to "Время урока",
        "ring" to "Кружок с минутами",
        "next" to "Что дальше",
        "list" to "Список уроков дня",
        "hw" to "Домашка",
        "exam" to "Ближайшая контрольная"
    )

    val LAYOUTS = listOf("Минимал", "Кружок", "Список", "Полный")

    private const val PREFS = "blocks"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun currentLayout(ctx: Context): String = prefs(ctx).getString("layout", LAYOUTS[0]) ?: LAYOUTS[0]

    /** Выбрать готовый макет: личные правки сбрасываются. */
    fun setLayout(ctx: Context, name: String) {
        prefs(ctx).edit().clear().putString("layout", name).apply()
    }

    /** Расстановка блоков готового макета. */
    fun preset(name: String): MutableMap<String, BlockCfg> {
        val m = LinkedHashMap<String, BlockCfg>()
        for (id in IDS) m[id] = BlockCfg(false, 0.05f, 0.10f)
        fun put(id: String, x: Float, y: Float, size: Int = 1) {
            m[id] = BlockCfg(true, x, y, size)
        }
        when (name) {
            "Кружок" -> {
                put("day", 0.05f, 0.10f)
                put("subject", 0.05f, 0.26f)
                put("time", 0.05f, 0.62f)
                put("ring", 0.76f, 0.22f)
            }
            "Список" -> {
                put("day", 0.05f, 0.10f)
                put("subject", 0.05f, 0.26f)
                put("time", 0.05f, 0.62f)
                put("list", 0.56f, 0.10f)
            }
            "Полный" -> {
                put("day", 0.05f, 0.06f)
                put("subject", 0.05f, 0.18f)
                put("time", 0.05f, 0.44f)
                put("next", 0.05f, 0.62f)
                put("hw", 0.05f, 0.78f)
                put("ring", 0.46f, 0.20f)
                put("list", 0.70f, 0.06f)
            }
            else -> {
                put("day", 0.05f, 0.10f)
                put("subject", 0.05f, 0.26f)
                put("time", 0.05f, 0.62f)
            }
        }
        return m
    }

    fun load(ctx: Context): MutableMap<String, BlockCfg> {
        val p = prefs(ctx)
        val m = preset(currentLayout(ctx))
        for (id in IDS) {
            if (!p.contains(id + "_x")) continue
            val b = m[id] ?: continue
            b.on = p.getBoolean(id + "_on", b.on)
            b.x = p.getFloat(id + "_x", b.x)
            b.y = p.getFloat(id + "_y", b.y)
            b.size = p.getInt(id + "_size", b.size)
            b.color = p.getInt(id + "_color", b.color)
        }
        return m
    }

    fun save(ctx: Context, m: Map<String, BlockCfg>) {
        if (m.isEmpty()) return
        val e = prefs(ctx).edit()
        for (id in IDS) {
            val b = m[id] ?: continue
            e.putBoolean(id + "_on", b.on)
            e.putFloat(id + "_x", b.x)
            e.putFloat(id + "_y", b.y)
            e.putInt(id + "_size", b.size)
            e.putInt(id + "_color", b.color)
        }
        e.apply()
    }
}
