package com.sasha.schedule

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.text.TextPaint
import android.text.TextUtils
import kotlin.math.max
import kotlin.math.min

/**
 * Рисует виджет «стеклом» на Canvas. Один и тот же код рисует и виджет на рабочем столе,
 * и превью в приложении, поэтому они выглядят одинаково. Раскладка подстраивается под размер.
 */
object GlassRenderer {

    private fun withAlpha(color: Int, a: Int): Int = (color and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)

    private fun paint(
        st: Style, d: Float, color: Int, size: Float, bold: Boolean,
        align: Paint.Align = Paint.Align.LEFT
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = Settings.typeface(st.font, bold)
        textAlign = align
        setShadowLayer(2f * d, 0f, 1f * d, Color.argb(100, 0, 0, 0))
    }

    /** Рисует текст, при нехватке места сначала уменьшает шрифт (до 70%), потом обрезает «…». */
    private fun drawFit(c: Canvas, t: String, x: Float, y: Float, p: Paint, maxW: Float) {
        val orig = p.textSize
        var size = orig
        val minSize = orig * 0.7f
        while (p.measureText(t) > maxW && size > minSize) {
            size -= 1f
            p.textSize = size
        }
        val out = TextUtils.ellipsize(t, TextPaint(p), maxW, TextUtils.TruncateAt.END)
        c.drawText(out, 0, out.length, x, y, p)
        p.textSize = orig
    }

    private fun drawGlass(c: Canvas, w: Float, h: Float, d: Float, st: Style) {
        val inset = 1f * d
        val rect = RectF(inset, inset, w - inset, h - inset)
        val r = st.radiusDp * d
        val a = st.glassAlpha * 255 / 100

        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        fill.shader = LinearGradient(
            0f, 0f, w, h,
            withAlpha(st.color1, a), withAlpha(st.color2, a), Shader.TileMode.CLAMP
        )
        c.drawRoundRect(rect, r, r, fill)

        // блик сверху — даёт эффект стекла
        val shine = Paint(Paint.ANTI_ALIAS_FLAG)
        shine.shader = LinearGradient(
            0f, 0f, 0f, h * 0.65f,
            Color.argb(80, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP
        )
        c.drawRoundRect(rect, r, r, shine)

        // светлая кромка
        val border = Paint(Paint.ANTI_ALIAS_FLAG)
        border.style = Paint.Style.STROKE
        border.strokeWidth = 1.3f * d
        border.shader = LinearGradient(
            0f, 0f, w, h,
            Color.argb(190, 255, 255, 255), Color.argb(40, 255, 255, 255), Shader.TileMode.CLAMP
        )
        c.drawRoundRect(rect, r, r, border)
    }

    fun render(c: Canvas, w: Float, h: Float, d: Float, st: Style, s: Schedule.State) {
        drawGlass(c, w, h, d, st)

        val wdp = w / d
        val hdp = h / d
        val wide = wdp >= 230f
        val tall = hdp >= 200f

        if (wide && hdp < 95f) {
            drawStrip(c, w, h, d, st, s)
            return
        }
        if (wide && !tall) {
            drawMedium(c, w, h, d, st, s)
            return
        }

        val base = if (tall) {
            min(wdp / (if (wide) 300f else 170f), hdp / 300f)
        } else {
            min(wdp / 150f, hdp / 150f)
        }
        val k = base.coerceIn(0.7f, 1.6f) * (st.textScale / 100f)
        val pad = 14f * d * base.coerceIn(0.8f, 1.3f)
        val mainH = 83f * d * k

        if (tall) {
            // Большой: сверху «следующий урок», ниже список всех остальных
            val bottom = drawMain(c, st, s, d, k, pad, pad, w - 2 * pad)
            val panel = RectF(pad, bottom + 12f * d * k, w - pad, h - pad)
            if (panel.height() > 40f * d) drawPanel(c, st, s, d, k, panel, wdp >= 240f, false)
        } else {
            // Маленький: только «следующий урок»
            val top = ((h - mainH) / 2f).coerceAtLeast(pad)
            drawMain(c, st, s, d, k, pad, top, w - 2 * pad)
        }
    }

    /**
     * Средний виджет 4×2. Крупный предмет и время слева, справа компактный список «Дальше».
     * Размер шрифта подбирается так, чтобы текст занимал всю высоту и при этом влезал по ширине.
     */
    private fun drawMedium(c: Canvas, w: Float, h: Float, d: Float, st: Style, s: Schedule.State) {
        val pad = 12f * d
        val leftW = w * 0.60f - pad
        val availH = h - 2f * pad
        val l = s.current
        val timeStr = l?.timeCompact() ?: "—"

        val probe = paint(st, d, st.textColor, 30f * d, true)
        val kW = leftW / max(1f, probe.measureText(timeStr))
        val kH = availH / (73f * d)
        val k = min(kW, kH).coerceIn(0.75f, 2.2f) * (st.textScale / 100f)

        val labelP = paint(st, d, st.accentColor, 11f * d * k, true)
        val subjP = paint(st, d, st.textColor, 22f * d * k, true)
        val timeP = paint(st, d, st.textColor, 30f * d * k, true)
        val blockH = labelP.textSize + subjP.textSize + timeP.textSize + 10f * d * k
        var y = ((h - blockH) / 2f).coerceAtLeast(pad * 0.5f) + labelP.textSize

        val label = if (s.dayLabel.isNotEmpty() && l != null) {
            s.label + " · " + s.dayLabel.uppercase()
        } else {
            s.label
        }
        drawFit(c, label, pad, y, labelP, leftW)
        y += 5f * d * k + subjP.textSize
        drawFit(c, l?.subject ?: "Нет уроков", pad, y, subjP, leftW)
        y += 5f * d * k + timeP.textSize
        drawFit(c, timeStr, pad, y, timeP, leftW)

        val panel = RectF(w * 0.62f, pad, w - pad, h - pad)
        drawPanel(c, st, s, d, (k * 0.9f).coerceIn(0.8f, 1.5f), panel, true, true)
    }

    private fun drawStrip(c: Canvas, w: Float, h: Float, d: Float, st: Style, s: Schedule.State) {
        val ts = st.textScale / 100f
        val hdp = h / d
        val pad = 14f * d
        val l = s.current
        val subP = paint(st, d, st.textColor, min(hdp * 0.27f, 20f) * d * ts, true)
        val dayP = paint(st, d, st.accentColor, min(hdp * 0.2f, 13f) * d * ts, true)
        val timeP = paint(st, d, st.textColor, min(hdp * 0.32f, 24f) * d * ts, true, Paint.Align.RIGHT)
        val inner = w - 2 * pad
        drawFit(c, l?.subject ?: "Нет уроков", pad, h * 0.48f, subP, inner * 0.56f)
        val line2 = if (s.dayLabel.isNotEmpty()) s.dayLabel else s.label
        drawFit(c, line2, pad, h * 0.78f, dayP, inner * 0.56f)
        drawFit(c, l?.timeText() ?: "—", w - pad, h * 0.58f, timeP, inner * 0.42f)
    }

    /** Блок «следующий урок». Возвращает нижнюю границу текста. */
    private fun drawMain(
        c: Canvas, st: Style, s: Schedule.State, d: Float, k: Float,
        x: Float, top: Float, maxW: Float
    ): Float {
        val labelP = paint(st, d, st.accentColor, 10f * d * k, true)
        val subjP = paint(st, d, st.textColor, 18f * d * k, true)
        val timeP = paint(st, d, st.textColor, 26f * d * k, true)
        val dayP = paint(st, d, st.accentColor, 13f * d * k, true)
        val l = s.current

        var y = top + labelP.textSize
        drawFit(c, s.label, x, y, labelP, maxW)
        y += 6f * d * k + subjP.textSize
        drawFit(c, l?.subject ?: "Нет уроков", x, y, subjP, maxW)
        y += 6f * d * k + timeP.textSize
        drawFit(c, l?.timeText() ?: "—", x, y, timeP, maxW)
        if (l != null && s.dayLabel.isNotEmpty()) {
            y += 4f * d * k + dayP.textSize
            drawFit(c, s.dayLabel, x, y, dayP, maxW)
        }
        return y
    }

    /**
     * Стеклянная панель «ДАЛЬШЕ» со списком следующих уроков.
     * inline — название слева, время справа в одной строке; startOnly — вместо «8:45 – 9:25» только «8:45».
     */
    private fun drawPanel(
        c: Canvas, st: Style, s: Schedule.State, d: Float, k: Float,
        rect: RectF, inline: Boolean, startOnly: Boolean
    ) {
        val rr = min(st.radiusDp * 0.65f, 20f) * d

        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        fill.color = Color.argb(48, 255, 255, 255)
        c.drawRoundRect(rect, rr, rr, fill)
        val border = Paint(Paint.ANTI_ALIAS_FLAG)
        border.style = Paint.Style.STROKE
        border.strokeWidth = 1f * d
        border.color = Color.argb(90, 255, 255, 255)
        c.drawRoundRect(rect, rr, rr, border)

        val ip = 10f * d * k.coerceAtMost(1.3f)
        val x = rect.left + ip
        val maxW = rect.width() - 2 * ip

        val titleP = paint(st, d, st.accentColor, 10f * d * k, true)
        var y = rect.top + ip + titleP.textSize
        drawFit(c, "ДАЛЬШЕ", x, y, titleP, maxW)
        y += 6f * d * k

        val items = s.following
        if (items.isEmpty()) {
            val p = paint(st, d, st.accentColor, 12f * d * k, false)
            drawFit(c, "Больше нет уроков", x, y + p.textSize + 2f * d, p, maxW)
            return
        }

        val subjP = paint(st, d, st.textColor, 13f * d * k, true)
        val timeP = paint(st, d, st.accentColor, 10f * d * k, false)
        val timeRight = paint(st, d, st.accentColor, 11f * d * k, false, Paint.Align.RIGHT)
        val rowH = if (inline) 22f * d * k else 31f * d * k

        var i = 0
        while (i < items.size) {
            if (i > 0 && y + rowH > rect.bottom - ip * 0.5f) break
            val it = items[i]
            if (inline) {
                val base = y + 15f * d * k
                if (startOnly) {
                    drawFit(c, it.subject, x, base, subjP, maxW * 0.70f)
                    drawFit(c, it.startText(), rect.right - ip, base, timeRight, maxW * 0.28f)
                } else {
                    drawFit(c, it.subject, x, base, subjP, maxW * 0.62f)
                    drawFit(c, it.timeText(), rect.right - ip, base, timeRight, maxW * 0.36f)
                }
            } else {
                drawFit(c, it.subject, x, y + 13f * d * k, subjP, maxW)
                drawFit(c, it.timeText(), x, y + 13f * d * k + 3f * d * k + 10f * d * k, timeP, maxW)
            }
            y += rowH
            i++
        }
    }
}
