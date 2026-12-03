package com.sasha.schedule

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

/**
 * Превью виджета, в котором блоки можно двигать пальцем. Тот же код рисует и настоящий виджет.
 * У каждого блока видна рамка, при перетаскивании показывается сетка, блоки прилипают к ней
 * и к краям соседних блоков. Выбранный блок можно сдвинуть стрелками.
 */
class BlockEditor(
    context: Context,
    private val styleOf: () -> Style,
    private val onChange: (Boolean) -> Unit
) : View(context) {

    var selected: String? = null
    var onSelect: ((String?) -> Unit)? = null

    private val bounds = LinkedHashMap<String, RectF>()
    private var drag: String? = null
    private var offX = 0f
    private var offY = 0f
    private val line = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(w, (w * 150f / 330f).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val d = resources.displayMetrics.density
        val st = styleOf().copy(look = 2)
        GlassRenderer.render(canvas, width.toFloat(), height.toFloat(), d, st, Schedule.compute(context), bounds)
        drawOverlay(canvas, d)
    }

    private fun drawOverlay(c: Canvas, d: Float) {
        line.style = Paint.Style.STROKE
        line.pathEffect = null

        if (drag != null) {
            line.strokeWidth = 1f
            for (i in 1 until 20) {
                line.color = Color.argb(if (i % 5 == 0) 70 else 28, 255, 255, 255)
                val x = width * i / 20f
                c.drawLine(x, 0f, x, height.toFloat(), line)
                val y = height * i / 20f
                c.drawLine(0f, y, width.toFloat(), y, line)
            }
        }

        val dash = DashPathEffect(floatArrayOf(4f * d, 3f * d), 0f)
        for (entry in bounds.entries) {
            val r = RectF(entry.value)
            r.inset(-3f * d, -3f * d)
            if (entry.key == selected) {
                line.pathEffect = null
                line.strokeWidth = 1.8f * d
                line.color = Color.argb(240, 255, 255, 255)
            } else {
                line.pathEffect = dash
                line.strokeWidth = 1f * d
                line.color = Color.argb(95, 255, 255, 255)
            }
            c.drawRoundRect(r, 5f * d, 5f * d, line)
        }
        line.pathEffect = null
    }

    private fun hit(x: Float, y: Float): String? {
        val slop = 8f * resources.displayMetrics.density
        val ids = bounds.keys.toList().reversed()
        for (id in ids) {
            val r = bounds[id] ?: continue
            if (x >= r.left - slop && x <= r.right + slop && y >= r.top - slop && y <= r.bottom + slop) return id
        }
        return null
    }

    private fun select(id: String?) {
        if (selected == id) return
        selected = id
        onSelect?.invoke(id)
        invalidate()
    }

    /** Прилипание: к сетке 2,5% и к положению других блоков. */
    private fun snap(v: Float, id: String, horizontal: Boolean): Float {
        var best = Math.round(v / 0.025f) * 0.025f
        for (entry in styleOf().blocks.entries) {
            if (entry.key == id || !entry.value.on) continue
            val other = if (horizontal) entry.value.x else entry.value.y
            if (abs(v - other) < 0.015f) best = other
        }
        return best.coerceIn(0f, 0.92f)
    }

    /** Сдвиг выбранного блока на долю ширины и высоты. Возвращает false, если блок не выбран. */
    fun nudge(dx: Float, dy: Float): Boolean {
        val id = selected ?: return false
        val b = styleOf().blocks[id] ?: return false
        b.x = (b.x + dx).coerceIn(0f, 0.92f)
        b.y = (b.y + dy).coerceIn(0f, 0.92f)
        invalidate()
        onChange(true)
        return true
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val id = hit(e.x, e.y) ?: return false
                val r = bounds[id] ?: return false
                drag = id
                offX = e.x - r.left
                offY = e.y - r.top
                select(id)
                parent?.requestDisallowInterceptTouchEvent(true)
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val id = drag ?: return false
                val b = styleOf().blocks[id] ?: return false
                if (width > 0 && height > 0) {
                    b.x = snap((e.x - offX) / width, id, true)
                    b.y = snap((e.y - offY) / height, id, false)
                    invalidate()
                    onChange(false)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (drag != null) {
                    drag = null
                    onChange(true)
                    invalidate()
                    performClick()
                }
                return true
            }
        }
        return super.onTouchEvent(e)
    }

    override fun performClick(): Boolean = super.performClick()
}
