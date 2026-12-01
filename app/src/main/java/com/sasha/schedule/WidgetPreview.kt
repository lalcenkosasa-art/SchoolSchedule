package com.sasha.schedule

import android.content.Context
import android.graphics.Canvas
import android.view.View

/** Превью виджета в приложении: рисуется тем же кодом, что и настоящий виджет. */
class WidgetPreview(
    context: Context,
    private val wDp: Int,
    private val hDp: Int,
    private val styleOf: () -> Style
) : View(context) {

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val d = resources.displayMetrics.density
        val avail = MeasureSpec.getSize(widthMeasureSpec)
        var w = (wDp * d).toInt()
        if (avail > 0 && w > avail) w = avail
        setMeasuredDimension(w, (hDp * d).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val d = resources.displayMetrics.density
        GlassRenderer.render(
            canvas, width.toFloat(), height.toFloat(), d,
            styleOf(), Schedule.compute(context)
        )
    }
}
