package com.sasha.schedule

import android.content.Context
import android.graphics.Canvas
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

/** Превью виджета, в котором блоки можно двигать пальцем. Тот же код рисует и настоящий виджет. */
class BlockEditor(
    context: Context,
    private val styleOf: () -> Style,
    private val onChange: (Boolean) -> Unit
) : View(context) {

    private val bounds = LinkedHashMap<String, RectF>()
    private var drag: String? = null
    private var offX = 0f
    private var offY = 0f

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(w, (w * 150f / 330f).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val d = resources.displayMetrics.density
        val st = styleOf().copy(look = 2)
        GlassRenderer.render(canvas, width.toFloat(), height.toFloat(), d, st, Schedule.compute(context), bounds)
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

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val st = styleOf()
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val id = hit(e.x, e.y) ?: return false
                val r = bounds[id] ?: return false
                drag = id
                offX = e.x - r.left
                offY = e.y - r.top
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val id = drag ?: return false
                val b = st.blocks[id] ?: return false
                if (width > 0 && height > 0) {
                    b.x = ((e.x - offX) / width).coerceIn(0f, 0.92f)
                    b.y = ((e.y - offY) / height).coerceIn(0f, 0.92f)
                    invalidate()
                    onChange(false)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (drag != null) {
                    drag = null
                    onChange(true)
                    performClick()
                }
                return true
            }
        }
        return super.onTouchEvent(e)
    }

    override fun performClick(): Boolean = super.performClick()
}
