package com.sasha.schedule

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import kotlin.math.max
import kotlin.math.min

/**
 * Виджет-конструктор: каждый блок стоит там, где его поставил пользователь.
 * Координаты блока — доли ширины и высоты виджета, поэтому раскладка одинаково работает в любом размере.
 */
object BlockRenderer {
    private val MULT = floatArrayOf(0.8f, 1f, 1.35f)

    // примерная высота блока в dp при размере «средний»
    private val NOM = mapOf(
        "day" to 14f, "num" to 16f, "subject" to 34f, "time" to 26f,
        "ring" to 54f, "next" to 18f, "list" to 60f, "hw" to 40f, "exam" to 32f
    )

    private fun dayText(s: Schedule.State): String {
        val name = if (s.dayName.isNotEmpty()) s.dayName else s.dayLabel
        if (name.isEmpty()) return s.label
        val extra = s.dayLabel
        val showExtra = extra.isNotEmpty() && extra != "Сегодня" &&
            !extra.lowercase().contains(name.lowercase())
        return if (showExtra) name.uppercase() + " · " + extra.uppercase() else name.uppercase()
    }

    fun render(
        c: Canvas, w: Float, h: Float, d: Float, st: Style, s: Schedule.State,
        bounds: MutableMap<String, RectF>?
    ) {
        bounds?.clear()
        val cfg = if (st.blocks.isEmpty()) Blocks.preset(Blocks.LAYOUTS[0]) else st.blocks
        val base = min(w / d / 330f, h / d / 120f).coerceIn(0.7f, 1.8f) * (st.textScale / 100f)
        val pad = 12f * d
        val soft = GlassRenderer.withAlpha(st.textColor, 150)
        val l = s.current

        fun mul(b: BlockCfg) = MULT[b.size.coerceIn(0, 2)] * base

        for (id in Blocks.IDS) {
            val b = cfg[id] ?: continue
            if (!b.on) continue
            val m = mul(b)
            val left = b.x * w
            val top = b.y * h
            val nomBottom = top + (NOM[id] ?: 20f) * m * d

            // справа не заезжаем на соседние блоки, которые стоят правее на той же высоте
            var right = w - pad
            for (oid in Blocks.IDS) {
                if (oid == id) continue
                val o = cfg[oid] ?: continue
                if (!o.on) continue
                val ox = o.x * w
                val oTop = o.y * h
                val oBottom = oTop + (NOM[oid] ?: 20f) * mul(o) * d
                if (ox > left + 24f * d && oTop < nomBottom && oBottom > top) {
                    right = min(right, ox - 8f * d)
                }
            }
            val maxW = max(20f * d, right - left)
            val own = if (b.color != 0) b.color else 0

            when (id) {
                "day" -> {
                    val p = GlassRenderer.paint(st, d, if (own != 0) own else st.accentColor, 11f * m * d, true)
                    val t = dayText(s)
                    GlassRenderer.drawFit(c, t, left, top + p.textSize, p, maxW)
                    bounds?.put(id, RectF(left, top, left + min(maxW, p.measureText(t)), top + p.textSize * 1.3f))
                }
                "num" -> {
                    val p = GlassRenderer.paint(st, d, if (own != 0) own else st.accentColor, 13f * m * d, true)
                    val t = if (l != null && s.currentIndex >= 0) "УРОК " + (s.currentIndex + 1) else ""
                    if (t.isNotEmpty()) GlassRenderer.drawFit(c, t, left, top + p.textSize, p, maxW)
                    bounds?.put(id, RectF(left, top, left + max(30f * d, min(maxW, p.measureText(t))), top + p.textSize * 1.3f))
                }
                "subject" -> {
                    val p = GlassRenderer.paint(st, d, if (own != 0) own else st.textColor, 28f * m * d, true)
                    val t = l?.subject ?: "Нет уроков"
                    GlassRenderer.drawFit(c, t, left, top + p.textSize, p, maxW)
                    bounds?.put(id, RectF(left, top, left + min(maxW, p.measureText(t)), top + p.textSize * 1.25f))
                }
                "time" -> {
                    val p = GlassRenderer.paint(st, d, if (own != 0) own else st.textColor, 20f * m * d, true)
                    val t = l?.timeText() ?: "—"
                    GlassRenderer.drawFit(c, t, left, top + p.textSize, p, maxW)
                    bounds?.put(id, RectF(left, top, left + min(maxW, p.measureText(t)), top + p.textSize * 1.25f))
                }
                "ring" -> drawRing(c, st, s, d, m, left, top, if (own != 0) own else st.accentColor, bounds)
                "next" -> {
                    val p = GlassRenderer.paint(st, d, if (own != 0) own else soft, 13f * m * d, true)
                    val t = when {
                        s.following.isNotEmpty() -> "Далее: " + s.following[0].subject
                        l != null -> "Это последний урок"
                        else -> ""
                    }
                    if (t.isNotEmpty()) GlassRenderer.drawFit(c, t, left, top + p.textSize, p, maxW)
                    bounds?.put(id, RectF(left, top, left + max(40f * d, min(maxW, p.measureText(t))), top + p.textSize * 1.3f))
                }
                "list" -> drawList(c, st, s, d, m, left, top, maxW, h, pad, own, bounds)
                "exam" -> {
                    val head = GlassRenderer.paint(st, d, if (own != 0) own else st.accentColor, 10f * m * d, true)
                    c.drawText("КОНТРОЛЬНАЯ", left, top + head.textSize, head)
                    val bp = GlassRenderer.paint(st, d, if (own != 0) own else st.textColor, 14f * m * d, true)
                    val t = if (s.examLine.isEmpty()) "Контрольных нет" else s.examLine
                    val by = top + head.textSize + 3f * d + bp.textSize
                    GlassRenderer.drawFit(c, t, left, by, bp, maxW)
                    bounds?.put(id, RectF(left, top, left + max(60f * d, min(maxW, bp.measureText(t))), by + bp.textSize * 0.3f))
                }
                "hw" -> {
                    val head = GlassRenderer.paint(st, d, if (own != 0) own else st.accentColor, 10f * m * d, true)
                    c.drawText("ДОМАШКА", left, top + head.textSize, head)
                    val body = TextPaint(GlassRenderer.paint(st, d, if (own != 0) own else st.textColor, 13f * m * d, false))
                    val txt = if (s.homeworkLine.isEmpty()) "Домашки нет" else s.homeworkLine
                    val width = maxW.toInt().coerceAtLeast(10)
                    val sl = StaticLayout.Builder.obtain(txt, 0, txt.length, body, width)
                        .setMaxLines(2)
                        .setEllipsize(TextUtils.TruncateAt.END)
                        .build()
                    val ty = top + head.textSize + 3f * d
                    c.save()
                    c.translate(left, ty)
                    sl.draw(c)
                    c.restore()
                    bounds?.put(id, RectF(left, top, left + maxW, ty + sl.height))
                }
            }
        }
    }

    private fun drawRing(
        c: Canvas, st: Style, s: Schedule.State, d: Float, m: Float,
        left: Float, top: Float, color: Int, bounds: MutableMap<String, RectF>?
    ) {
        val dia = 54f * m * d
        val cx = left + dia / 2f
        val cy = top + dia / 2f
        val stroke = 4f * m * d
        val r = dia / 2f - stroke / 2f

        val track = Paint(Paint.ANTI_ALIAS_FLAG)
        track.style = Paint.Style.STROKE
        track.strokeWidth = stroke
        track.color = GlassRenderer.withAlpha(color, 70)
        c.drawCircle(cx, cy, r, track)

        val arc = Paint(Paint.ANTI_ALIAS_FLAG)
        arc.style = Paint.Style.STROKE
        arc.strokeWidth = stroke
        arc.strokeCap = Paint.Cap.ROUND
        arc.color = color
        val frac = if (s.current == null) 0f else s.fraction.coerceIn(0.02f, 1f)
        c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -90f, 360f * frac, false, arc)

        val num = if (s.current != null && s.minutesLeft >= 0) s.minutesLeft.toString() else "—"
        val np = GlassRenderer.paint(st, d, st.textColor, 17f * m * d, true, Paint.Align.CENTER)
        c.drawText(num, cx, cy + np.textSize * 0.2f, np)
        if (s.current != null && s.minutesLeft >= 0) {
            val mp = GlassRenderer.paint(st, d, GlassRenderer.withAlpha(st.textColor, 150), 8f * m * d, false, Paint.Align.CENTER)
            c.drawText("мин", cx, cy + np.textSize * 0.2f + mp.textSize + 1f * d, mp)
        }
        bounds?.put("ring", RectF(left, top, left + dia, top + dia))
    }

    private fun drawList(
        c: Canvas, st: Style, s: Schedule.State, d: Float, m: Float,
        left: Float, top: Float, maxW: Float, h: Float, pad: Float, own: Int,
        bounds: MutableMap<String, RectF>?
    ) {
        val rowH = 15f * m * d
        val avail = h - top - pad * 0.5f
        val n = min(s.dayLessons.size, max(1, (avail / rowH).toInt()))
        val wide = maxW > 130f * d
        for (i in 0 until n) {
            val cur = i == s.currentIndex
            val col = when {
                cur -> if (own != 0) own else st.accentColor
                own != 0 -> own
                else -> GlassRenderer.withAlpha(st.textColor, 205)
            }
            val p = GlassRenderer.paint(st, d, col, 11f * m * d, cur)
            val base = top + rowH * (i + 1) - rowH * 0.28f
            val ls = s.dayLessons[i]
            val timeW = if (wide) 44f * m * d else 0f
            GlassRenderer.drawFit(c, (i + 1).toString() + "  " + ls.subject, left, base, p, maxW - timeW - 6f * d)
            if (wide) {
                val tp = GlassRenderer.paint(st, d, col, 10f * m * d, false, Paint.Align.RIGHT)
                c.drawText(ls.startText(), left + maxW, base, tp)
            }
        }
        bounds?.put("list", RectF(left, top, left + maxW, top + rowH * max(1, n)))
    }
}
