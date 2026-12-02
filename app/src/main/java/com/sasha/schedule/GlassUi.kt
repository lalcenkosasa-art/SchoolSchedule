package com.sasha.schedule

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** Фон приложения: тёмный градиент из цветов темы и мягкие светящиеся пятна, чтобы стекло было видно. */
class BackdropView(context: Context, private val styleOf: () -> Style) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun dark(c: Int, f: Float): Int = Color.rgb(
        (Color.red(c) * f).toInt(),
        (Color.green(c) * f).toInt(),
        (Color.blue(c) * f).toInt()
    )

    override fun onDraw(canvas: Canvas) {
        val st = styleOf()
        val w = width.toFloat()
        val h = height.toFloat()
        paint.shader = LinearGradient(
            0f, 0f, w, h, dark(st.color1, 0.45f), dark(st.color2, 0.22f), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        blob(canvas, w * 0.85f, h * 0.12f, w * 0.75f, st.color1, 120)
        blob(canvas, w * 0.05f, h * 0.55f, w * 0.7f, st.color2, 110)
        blob(canvas, w * 0.7f, h * 0.95f, w * 0.8f, st.accentColor, 60)
    }

    private fun blob(c: Canvas, cx: Float, cy: Float, r: Float, color: Int, alpha: Int) {
        val core = (color and 0x00FFFFFF) or (alpha shl 24)
        val edge = color and 0x00FFFFFF
        paint.shader = RadialGradient(cx, cy, r, core, edge, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, paint)
    }
}

/** Иконки вкладок, нарисованные кодом: 0 — сегодня, 1 — неделя, 2 — вид, 3 — уроки. */
class TabIconView(context: Context, private val kind: Int) : View(context) {

    var tint: Int = Color.WHITE
        set(value) {
            field = value
            invalidate()
        }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(c: Canvas) {
        val s = min(width, height).toFloat()
        c.save()
        c.translate((width - s) / 2f, (height - s) / 2f)
        p.color = tint
        p.strokeWidth = s * 0.085f
        p.strokeCap = Paint.Cap.ROUND
        p.style = Paint.Style.STROKE

        when (kind) {
            0 -> {
                val r = RectF(s * 0.16f, s * 0.22f, s * 0.84f, s * 0.82f)
                c.drawRoundRect(r, s * 0.14f, s * 0.14f, p)
                c.drawLine(s * 0.16f, s * 0.42f, s * 0.84f, s * 0.42f, p)
                c.drawLine(s * 0.34f, s * 0.12f, s * 0.34f, s * 0.28f, p)
                c.drawLine(s * 0.66f, s * 0.12f, s * 0.66f, s * 0.28f, p)
                p.style = Paint.Style.FILL
                c.drawCircle(s * 0.5f, s * 0.64f, s * 0.07f, p)
            }
            1 -> {
                for (i in 0..2) {
                    val x = s * (0.2f + i * 0.24f)
                    val r = RectF(x, s * 0.2f, x + s * 0.16f, s * 0.8f)
                    c.drawRoundRect(r, s * 0.06f, s * 0.06f, p)
                }
            }
            2 -> {
                c.drawLine(s * 0.16f, s * 0.32f, s * 0.84f, s * 0.32f, p)
                c.drawLine(s * 0.16f, s * 0.68f, s * 0.84f, s * 0.68f, p)
                p.style = Paint.Style.FILL
                c.drawCircle(s * 0.62f, s * 0.32f, s * 0.11f, p)
                c.drawCircle(s * 0.36f, s * 0.68f, s * 0.11f, p)
            }
            else -> {
                for (i in 0..2) {
                    val y = s * (0.28f + i * 0.22f)
                    p.style = Paint.Style.FILL
                    c.drawCircle(s * 0.2f, y, s * 0.05f, p)
                    p.style = Paint.Style.STROKE
                    c.drawLine(s * 0.36f, y, s * 0.84f, y, p)
                }
            }
        }
        c.restore()
    }
}

/** «Линза» — стеклянный индикатор выбранной вкладки. Края могут двигаться по-разному, поэтому она тянется как капля. */
class LensView(context: Context) : View(context) {

    private val d = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shine = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.4f * resources.displayMetrics.density
    }
    private val rect = RectF()
    private var left0 = 0f
    private var right0 = 0f
    private var bump = 0f

    fun setRange(l: Float, r: Float, b: Float) {
        left0 = l
        right0 = r
        bump = b
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        if (right0 <= left0) return
        val inset = 6f * d
        val grow = bump * 3f * d
        rect.set(left0 - grow, inset - grow, right0 + grow, height - inset + grow)
        val rad = rect.height() / 2f

        fill.shader = LinearGradient(
            0f, rect.top, 0f, rect.bottom,
            Color.argb(125, 255, 255, 255), Color.argb(55, 255, 255, 255), Shader.TileMode.CLAMP
        )
        c.drawRoundRect(rect, rad, rad, fill)

        shine.shader = LinearGradient(
            0f, rect.top, 0f, rect.top + rect.height() * 0.55f,
            Color.argb(110, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP
        )
        c.drawRoundRect(rect, rad, rad, shine)

        edge.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            Color.argb(235, 255, 255, 255), Color.argb(70, 255, 255, 255), Shader.TileMode.CLAMP
        )
        c.drawRoundRect(rect, rad, rad, edge)
    }
}

/**
 * Нижняя панель вкладок в стиле «жидкого стекла»: матовая капсула, внутри стеклянная линза.
 * При переключении линза перетекает к новой вкладке: передний край бежит быстрее заднего и чуть
 * «перелетает», поэтому она растягивается и пружинит, как капля. Можно просто тапнуть по вкладке
 * или провести пальцем по панели.
 */
class GlassTabBar(
    context: Context,
    private val titles: List<String>,
    private val onSelect: (Int) -> Unit
) : FrameLayout(context) {

    private val d = resources.displayMetrics.density
    private val n = titles.size
    private val inset = 6f * d

    private val lens = LensView(context)
    private val row = LinearLayout(context)
    private val icons = mutableListOf<TabIconView>()
    private val labels = mutableListOf<TextView>()
    private val items = mutableListOf<View>()

    private var selectedIndex = 0

    private var lensL = 0f
    private var lensR = 0f
    private var anim: ValueAnimator? = null

    init {
        background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.argb(85, 255, 255, 255), Color.argb(34, 255, 255, 255))
        ).apply {
            cornerRadius = 34f * d
            setStroke((1.2f * d).toInt().coerceAtLeast(1), Color.argb(130, 255, 255, 255))
        }

        addView(
            lens,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        row.orientation = LinearLayout.HORIZONTAL
        row.setPadding(inset.toInt(), inset.toInt(), inset.toInt(), inset.toInt())
        for (i in 0 until n) {
            val item = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
            }
            val ic = TabIconView(context, i)
            val tv = TextView(context).apply {
                text = titles[i]
                textSize = 11f
                gravity = Gravity.CENTER
                maxLines = 1
                setTypeface(typeface, Typeface.BOLD)
            }
            item.addView(ic, LinearLayout.LayoutParams((24 * d).toInt(), (24 * d).toInt()))
            item.addView(
                tv,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = (2 * d).toInt() }
            )
            row.addView(item, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
            icons.add(ic)
            labels.add(tv)
            items.add(item)
        }
        addView(
            row,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        updateItems(false)
    }

    private fun tabWidth(): Float = (width - 2f * inset) / n

    private fun rangeOf(i: Int): Pair<Float, Float> {
        val tw = tabWidth()
        val gap = 3f * d
        return Pair(inset + i * tw + gap, inset + (i + 1) * tw - gap)
    }

    private fun updateItems(animate: Boolean) {
        for (i in 0 until n) {
            val sel = i == selectedIndex
            val c = if (sel) Color.WHITE else Color.argb(175, 255, 255, 255)
            icons[i].tint = c
            labels[i].setTextColor(c)
            val sc = if (sel) 1.1f else 1f
            if (animate) {
                items[i].animate().scaleX(sc).scaleY(sc).setDuration(260).start()
            } else {
                items[i].scaleX = sc
                items[i].scaleY = sc
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val r = rangeOf(selectedIndex)
        lensL = r.first
        lensR = r.second
        lens.setRange(lensL, lensR, 0f)
    }

    fun select(index: Int, animate: Boolean) {
        if (index == selectedIndex && lensR > lensL) return
        selectedIndex = index
        updateItems(animate)

        val target = rangeOf(index)
        val tl = target.first
        val tr = target.second
        anim?.cancel()

        if (!animate || width == 0) {
            lensL = tl
            lensR = tr
            lens.setRange(tl, tr, 0f)
            return
        }

        val fl = lensL
        val fr = lensR
        val movingRight = tl > fl
        val overshoot = OvershootInterpolator(1.5f)

        val a = ValueAnimator.ofFloat(0f, 1f)
        a.duration = 540
        a.addUpdateListener { va ->
            val f = va.animatedFraction
            val lead = overshoot.getInterpolation(f)       // передний край: быстро и с «перелётом»
            val lag = f * f * (3f - 2f * f)                // задний край: плавно, отстаёт
            val nl: Float
            val nr: Float
            if (movingRight) {
                nr = fr + (tr - fr) * lead
                nl = fl + (tl - fl) * lag
            } else {
                nl = fl + (tl - fl) * lead
                nr = fr + (tr - fr) * lag
            }
            lensL = nl
            lensR = nr
            lens.setRange(nl, nr, sin(PI.toFloat() * f))
        }
        anim = a
        a.start()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN || e.actionMasked == MotionEvent.ACTION_MOVE) {
            parent?.requestDisallowInterceptTouchEvent(true)
            val tw = tabWidth()
            if (tw > 0f) {
                val i = ((e.x - inset) / tw).toInt().coerceIn(0, n - 1)
                if (i != selectedIndex) {
                    select(i, true)
                    onSelect(i)
                }
            }
        }
        return true
    }
}
