package com.sasha.schedule

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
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

    internal fun withAlpha(color: Int, a: Int): Int = (color and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)

    internal fun paint(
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
    internal fun drawFit(c: Canvas, t: String, x: Float, y: Float, p: Paint, maxW: Float) {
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

    /** Рисует картинку так, чтобы она закрыла весь прямоугольник (обрезая лишнее по краям). */
    fun drawCover(c: Canvas, b: Bitmap, rect: RectF) {
        val sc = max(rect.width() / b.width, rect.height() / b.height)
        val dx = rect.left + (rect.width() - b.width * sc) / 2f
        val dy = rect.top + (rect.height() - b.height * sc) / 2f
        val m = Matrix()
        m.setScale(sc, sc)
        m.postTranslate(dx, dy)
        c.drawBitmap(b, m, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
    }

    /** Основа виджета: фото (если выбрано), затем стекло или тёмная заливка. */
    private fun drawBase(c: Canvas, w: Float, h: Float, d: Float, st: Style) {
        val inset = 1f * d
        val rect = RectF(inset, inset, w - inset, h - inset)
        val r = st.radiusDp * d
        val photo = if (st.useBg) Settings.bgBitmap else null

        if (photo != null) {
            c.save()
            val clip = Path()
            clip.addRoundRect(rect, r, r, Path.Direction.CW)
            c.clipPath(clip)
            drawCover(c, photo, rect)
            c.drawColor(Color.argb((st.bgDim * 255 / 100).coerceIn(0, 255), 0, 0, 0))
            c.restore()
        }

        if (st.look >= 1) {
            if (photo == null) {
                val a = st.glassAlpha * 255 / 100
                val fill = Paint(Paint.ANTI_ALIAS_FLAG)
                fill.shader = LinearGradient(
                    0f, 0f, w, h,
                    withAlpha(st.color1, a), withAlpha(st.color2, a), Shader.TileMode.CLAMP
                )
                c.drawRoundRect(rect, r, r, fill)
            }
            val border = Paint(Paint.ANTI_ALIAS_FLAG)
            border.style = Paint.Style.STROKE
            border.strokeWidth = 1f * d
            border.color = Color.argb(50, 255, 255, 255)
            c.drawRoundRect(rect, r, r, border)
        } else {
            drawGlass(c, w, h, d, st)
        }
    }

    fun render(
        c: Canvas, w: Float, h: Float, d: Float, st: Style, s: Schedule.State,
        bounds: MutableMap<String, RectF>? = null
    ) {
        drawBase(c, w, h, d, st)
        if (st.look == 2) {
            BlockRenderer.render(c, w, h, d, st, s, bounds)
            return
        }

        val wdp = w / d
        val hdp = h / d
        val wide = wdp >= 230f
        val tall = hdp >= 200f

        if (wide && hdp < 95f) {
            drawStrip(c, w, h, d, st, s)
            return
        }
        if (wide && !tall) {
            if (st.look == 1) drawDarkWide(c, w, h, d, st, s) else drawMedium(c, w, h, d, st, s)
            return
        }

        val base = if (tall) {
            min(wdp / (if (wide) 300f else 170f), hdp / 300f)
        } else {
            min(wdp / 150f, hdp / 150f)
        }
        var k = base.coerceIn(0.7f, 1.6f) * (st.textScale / 100f)
        // маленький виджет: текст не должен вылезать за высоту
        if (!tall) k = min(k, (h - 2f * 10f * d) / (83f * d))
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
        var k = min(kW, kH).coerceIn(0.75f, 2.2f) * (st.textScale / 100f)
        k = min(k, (h - pad) / (73f * d)).coerceAtLeast(0.6f)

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

    /**
     * Тёмный вид для 4×2: слева день, номер и название урока, кружок с минутами и «Далее»,
     * справа список всех уроков дня с подсветкой текущего.
     */
    private fun drawDarkWide(c: Canvas, w: Float, h: Float, d: Float, st: Style, s: Schedule.State) {
        val pad = 14f * d
        val k0 = min(w / d / 330f, h / d / 120f)
        val k = (k0.coerceIn(0.75f, 1.8f) * (st.textScale / 100f)).coerceAtMost(k0 * 1.1f).coerceAtLeast(0.6f)
        val leftW = w * 0.58f - pad
        val l = s.current
        val soft = withAlpha(st.textColor, 150)

        val dayP = paint(st, d, soft, 11f * d * k, true)
        val lblP = paint(st, d, st.accentColor, 13f * d * k, true)
        val subjP = paint(st, d, st.textColor, 28f * d * k, true)

        var y = pad + lblP.textSize
        val dayText = (if (s.dayName.isNotEmpty()) s.dayName else s.dayLabel).uppercase()
        val num = s.currentIndex + 1
        val today = s.dayLabel == "Сегодня"
        val lbl = when {
            l == null -> s.label
            today && s.started -> "УРОК $num"
            today -> "ДАЛЕЕ · УРОК $num"
            else -> "УРОК $num"
        }
        val dayW = min(dayP.measureText(dayText), leftW * 0.55f)
        drawFit(c, dayText, pad, y, dayP, leftW * 0.55f)
        drawFit(c, lbl, pad + dayW + 8f * d * k, y, lblP, leftW - dayW - 8f * d * k)

        y += 4f * d * k + subjP.textSize
        drawFit(c, l?.subject ?: "Нет уроков", pad, y, subjP, leftW)

        // кружок: сколько осталось до конца урока (или до начала)
        val ringTop = y + 7f * d * k
        val dia = min(h - ringTop - pad, 54f * d * k)
        var textX = pad
        if (dia >= 20f * d) {
            val sw = dia * 0.13f
            val rad = (dia - sw) / 2f
            val cx = pad + dia / 2f
            val cy = ringTop + dia / 2f
            val track = Paint(Paint.ANTI_ALIAS_FLAG)
            track.style = Paint.Style.STROKE
            track.strokeWidth = sw
            track.color = withAlpha(st.accentColor, 70)
            c.drawCircle(cx, cy, rad, track)
            if (s.fraction > 0.01f && l != null) {
                val arc = Paint(Paint.ANTI_ALIAS_FLAG)
                arc.style = Paint.Style.STROKE
                arc.strokeWidth = sw
                arc.strokeCap = Paint.Cap.ROUND
                arc.color = st.accentColor
                c.drawArc(RectF(cx - rad, cy - rad, cx + rad, cy + rad), -90f, 360f * s.fraction, false, arc)
            }
            val centerText = if (s.minutesLeft >= 0) s.minutesLeft.toString() else (l?.startText() ?: "—")
            val numP = paint(st, d, st.textColor, dia * 0.38f, true, Paint.Align.CENTER)
            drawFit(c, centerText, cx, cy + numP.textSize * 0.35f, numP, dia - sw * 2.4f)
            textX = pad + dia + 10f * d * k
        }

        val textW = leftW - (textX - pad)
        if (textW > 20f * d) {
            val next = s.following.firstOrNull()
            val cyText = ringTop + (if (dia > 0f) dia else 30f * d) / 2f
            val smallP = paint(st, d, soft, 11f * d * k, false)
            val nameP = paint(st, d, st.textColor, 16f * d * k, true)
            if (next != null) {
                drawFit(c, "Далее:", textX, cyText - 3f * d * k, smallP, textW)
                drawFit(c, next.subject, textX, cyText + nameP.textSize * 0.95f, nameP, textW)
            } else if (l != null) {
                drawFit(c, "Последний урок", textX, cyText + 4f * d * k, smallP, textW)
            }
        }

        // правая колонка: все уроки дня
        val items = s.dayLessons
        if (items.isNotEmpty()) {
            val lx = w * 0.63f
            val lw = w - pad - lx
            val n = items.size
            val rowH = ((h - 2f * pad) / max(n, 6)).coerceAtMost(26f * d * k)
            var ry = (h - rowH * n) / 2f
            val fs = min(rowH * 0.62f, 15f * d * k)
            val numW = fs * 1.35f
            for (i in items.indices) {
                val current = i == s.currentIndex
                val past = today && i < s.currentIndex
                val dim = if (past) 0.45f else 1f
                val base = ry + rowH / 2f + fs * 0.35f
                val numP = paint(st, d, withAlpha(soft, (150 * dim).toInt()), fs, false)
                val nameColor = when {
                    current -> st.accentColor
                    else -> withAlpha(st.textColor, (255 * dim).toInt())
                }
                val nameP = paint(st, d, nameColor, fs, current)
                drawFit(c, "${i + 1}.", lx, base, numP, numW)
                drawFit(c, items[i].subject, lx + numW, base, nameP, lw - numW)
                ry += rowH
            }
        }
    }

    private fun drawStrip(c: Canvas, w: Float, h: Float, d: Float, st: Style, s: Schedule.State) {
        val ts = (st.textScale / 100f).coerceAtMost(1.1f)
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
