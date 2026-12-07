package com.sasha.schedule

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Геометрия по условию: вписываешь задачу про треугольник, получаешь решение и чертёж в тетради. */
class GeoActivity : Activity() {

    private val examples = listOf(
        "В треугольнике ABC AB = 6, BC = 2, угол B = 40°. Найти AC",
        "Прямоугольный треугольник ABC, катеты 3 и 4. Найти гипотенузу",
        "В прямоугольном треугольнике ABC угол C = 90°, AB = 10, угол A = 30°. Найти BC",
        "Треугольник ABC: AB = 5, BC = 6, AC = 7. Найти площадь",
        "В треугольнике ABC угол A = 50°, угол B = 60°, BC = 8. Найти AC",
        "В треугольнике ABC AB = BC = 5, AC = 6. Найти угол B",
        "Равносторонний треугольник со стороной 4. Найти площадь"
    )

    private lateinit var style: Style
    private lateinit var input: EditText
    private lateinit var resultBox: LinearLayout
    private lateinit var scrollRef: ScrollView
    private var token = 0

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun lp(top: Int = 0) =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(top) }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun glass(radius: Int, alpha: Int = 38) = GradientDrawable().apply {
        setColor(Color.argb(alpha, 255, 255, 255))
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), Color.argb(70, 255, 255, 255))
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(16))
        background = glass(22)
    }

    private fun button(text: String, fill: Int, onClick: () -> Unit): View = TextView(this).apply {
        this.text = text
        textSize = 15f
        setTextColor(Color.WHITE)
        setTypeface(typeface, Typeface.BOLD)
        gravity = Gravity.CENTER
        setPadding(dp(12), dp(13), dp(12), dp(13))
        background = GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(16).toFloat()
        }
        isClickable = true
        setOnClickListener { onClick() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        style = Settings.load(this)
        val root = FrameLayout(this)
        root.addView(BackdropView(this) { style }, FrameLayout.LayoutParams(-1, -1))
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(28), dp(16), dp(40))
        }
        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(col)
        }
        scrollRef = scroll
        root.addView(scroll, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)

        val soft = Color.argb(190, 255, 255, 255)
        col.addView(button("← Назад", Color.argb(40, 255, 255, 255)) { finish() }, lp())
        col.addView(label("Геометрия по условию", 24f, Color.WHITE, true), lp(16))
        col.addView(
            label(
                "Впиши задачу про треугольник — получишь решение по шагам и страницу тетради: слева чертёж с данными, справа Дано, Найти, Решение.",
                13f, soft
            ), lp(4)
        )

        val c = card()
        input = EditText(this).apply {
            hint = "Например: В треугольнике ABC AB = 6, BC = 2, угол B = 40°. Найти AC"
            setHintTextColor(Color.argb(120, 255, 255, 255))
            setTextColor(Color.WHITE)
            textSize = 17f
            minLines = 3
            gravity = Gravity.TOP
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = glass(14, 30)
        }
        c.addView(input, lp())
        val sym = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (s in listOf("△", "∠", "°", "=", "√", "π")) {
            val chip = TextView(this).apply {
                text = s
                textSize = 20f
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                setPadding(dp(6), dp(8), dp(6), dp(8))
                background = glass(12, 36)
                isClickable = true
                setOnClickListener {
                    val st = input.selectionStart.coerceAtLeast(0)
                    input.text.insert(st, s)
                }
            }
            sym.addView(chip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) })
        }
        c.addView(sym, lp(8))
        c.addView(button("Решить и нарисовать", Color.argb(200, 60, 130, 255)) { solve() }, lp(12))
        col.addView(c, lp(14))

        resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(resultBox, lp(14))

        val ex = card()
        ex.addView(label("Примеры (нажми — подставится в поле)", 14f, Color.WHITE, true), lp())
        for (e in examples) {
            val chip = TextView(this).apply {
                text = e
                textSize = 14f
                setTextColor(Color.WHITE)
                setPadding(dp(12), dp(9), dp(12), dp(9))
                background = glass(12, 28)
                isClickable = true
                setOnClickListener {
                    input.setText(e)
                    input.setSelection(e.length)
                    scrollRef.smoothScrollTo(0, 0)
                }
            }
            ex.addView(chip, lp(8))
        }
        ex.addView(
            label(
                "Понимаю: стороны (AB = 6), углы (угол B = 40° или ∠B = 40°), «прямоугольный», «катеты 3 и 4», «гипотенуза», «равносторонний». " +
                    "Найти можно сторону, угол, площадь, периметр, радиус описанной или вписанной окружности. " +
                    "Не умею: высоты, медианы, биссектрисы, доказательства.",
                12f, soft
            ), lp(10)
        )
        col.addView(ex, lp(14))
    }

    private fun solve() {
        val q = input.text.toString().trim()
        if (q.isEmpty()) {
            Toast.makeText(this, "Впиши условие задачи", Toast.LENGTH_SHORT).show()
            return
        }
        val my = ++token
        resultBox.removeAllViews()
        resultBox.addView(label("Решаю…", 14f, Color.WHITE), lp())
        Thread(null, {
            var out: Geo.Out? = null
            var err = ""
            try { out = Geo.solve(q) } catch (t: Throwable) { err = t.toString() }
            runOnUiThread {
                if (my != token || isFinishing) return@runOnUiThread
                show(q, out, err)
            }
        }, "geo", 32L * 1024 * 1024).start()
    }

    private fun show(q: String, out: Geo.Out?, err: String) {
        resultBox.removeAllViews()
        val c = card()
        if (out == null) {
            c.addView(
                label(
                    "Не понял, что это за задача. Пока умею задачи про треугольник: напиши, например, «В треугольнике ABC AB = 6, BC = 2, угол B = 40°. Найти AC»." +
                        (if (err.isNotEmpty()) "\n\n" + err.take(200) else ""),
                    15f, Color.WHITE
                ), lp()
            )
            resultBox.addView(c, lp())
            return
        }
        if (out.error) {
            c.addView(label("Дано: " + out.dado.joinToString("; "), 13f, Color.argb(190, 255, 255, 255)), lp())
            c.addView(label(out.answer, 17f, Color.WHITE, true), lp(8))
            resultBox.addView(c, lp())
            return
        }
        val nb = NotebookData(q, out.dado, ArrayList(), out.find, out.steps, out.answer, out.fig)
        c.addView(NotebookView(this, nb), lp())
        c.addView(button("📓 Открыть на весь экран (в галерею, копировать)", Color.argb(110, 255, 255, 255)) {
            val it = Intent(this, NotebookActivity::class.java)
            it.putExtra("task", nb.task)
            it.putStringArrayListExtra("dado", ArrayList(nb.dado))
            it.putStringArrayListExtra("si", ArrayList<String>())
            it.putExtra("find", nb.find)
            it.putStringArrayListExtra("steps", ArrayList(nb.steps))
            it.putExtra("answer", nb.answer)
            it.putExtra("fig", nb.fig)
            startActivity(it)
        }, lp(12))
        resultBox.addView(c, lp())
    }
}
