package com.sasha.schedule

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import java.time.LocalDate
import java.time.YearMonth

/** Сетка месяца. marks[число]: 1 — есть уроки, 2 — есть домашка, 4 — день изменён вручную. */
class MonthView(
    context: Context,
    private val styleOf: () -> Style,
    private val onPick: (LocalDate) -> Unit
) : View(context) {

    var month: YearMonth = YearMonth.now()
    var selected: LocalDate = LocalDate.now()
    var marks: IntArray = IntArray(32)

    private val d = resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val names = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    private val headH = 26f * d
    private val cellH = 46f * d

    private fun offset(): Int = month.atDay(1).dayOfWeek.value - 1

    private fun rows(): Int = (offset() + month.lengthOfMonth() + 6) / 7

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(w, (headH + rows() * cellH).toInt())
    }

    override fun onDraw(c: Canvas) {
        val st = styleOf()
        val cw = width / 7f
        val today = LocalDate.now()
        val off = offset()

        p.textAlign = Paint.Align.CENTER
        p.style = Paint.Style.FILL
        p.typeface = Typeface.DEFAULT_BOLD
        p.textSize = 12f * d
        p.color = Color.argb(150, 255, 255, 255)
        for (i in 0..6) c.drawText(names[i], cw * i + cw / 2f, headH * 0.72f, p)

        for (day in 1..month.lengthOfMonth()) {
            val idx = off + day - 1
            val r = idx / 7
            val col = idx % 7
            val cx = cw * col + cw / 2f
            val top = headH + r * cellH
            val cy = top + cellH * 0.45f
            val date = month.atDay(day)
            val m = if (day < marks.size) marks[day] else 0
            val school = (m and 1) != 0
            val isSel = date == selected
            val isToday = date == today

            if (isSel) {
                p.style = Paint.Style.FILL
                p.color = Color.argb(70, 255, 255, 255)
                c.drawCircle(cx, cy, 18f * d, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 1.5f * d
                p.color = Color.argb(210, 255, 255, 255)
                c.drawCircle(cx, cy, 18f * d, p)
            } else if (isToday) {
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2f * d
                p.color = st.accentColor
                c.drawCircle(cx, cy, 18f * d, p)
            }

            p.style = Paint.Style.FILL
            p.textSize = 16f * d
            p.color = when {
                isToday -> st.accentColor
                school -> Color.WHITE
                else -> Color.argb(105, 255, 255, 255)
            }
            c.drawText(day.toString(), cx, cy + p.textSize * 0.35f, p)

            if ((m and 2) != 0) {
                p.color = st.accentColor
                c.drawCircle(cx, top + cellH * 0.88f, 3f * d, p)
            }
            if ((m and 4) != 0) {
                p.color = Color.argb(230, 255, 255, 255)
                c.drawCircle(cx + 14f * d, cy - 13f * d, 2.4f * d, p)
            }
            if ((m and 8) != 0) {
                p.color = Color.argb(240, 255, 107, 107)
                c.drawCircle(cx - 14f * d, cy - 13f * d, 3f * d, p)
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> return true
            MotionEvent.ACTION_UP -> {
                if (e.y < headH) return true
                val r = ((e.y - headH) / cellH).toInt()
                val col = (e.x / (width / 7f)).toInt().coerceIn(0, 6)
                val day = r * 7 + col - offset() + 1
                if (day in 1..month.lengthOfMonth()) {
                    selected = month.atDay(day)
                    invalidate()
                    performClick()
                    onPick(selected)
                }
                return true
            }
        }
        return super.onTouchEvent(e)
    }

    override fun performClick(): Boolean = super.performClick()
}
