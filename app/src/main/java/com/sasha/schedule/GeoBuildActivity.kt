package com.sasha.schedule

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.text.method.DigitsKeyListener
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Конструктор треугольника: выбираешь вид, вписываешь известные числа в поля, выбираешь, что найти. */
class GeoBuildActivity : Activity() {

    private val names = arrayOf("A", "B", "C")
    private val vals = Array(6) { "" }
    private var prop = 0
    private var vertex = 2
    private var tsel = 0
    private lateinit var style: Style
    private lateinit var formBox: LinearLayout
    private lateinit var resultBox: LinearLayout
    private lateinit var scrollRef: ScrollView
    private val soft = Color.argb(190, 255, 255, 255)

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

    private fun sideName(i: Int): String {
        val j = (i + 1) % 3
        val k = (i + 2) % 3
        return if (j < k) names[j] + names[k] else names[k] + names[j]
    }

    private fun chips(title: String, options: List<String>, sel: Int, onPick: (Int) -> Unit): View {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(label(title, 13f, soft), lp())
        val sv = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((i, o) in options.withIndex()) {
            val on = i == sel
            val chip = TextView(this).apply {
                text = o
                textSize = 15f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(dp(14), dp(10), dp(14), dp(10))
                background = GradientDrawable().apply {
                    setColor(Color.argb(if (on) 170 else 40, if (on) 60 else 255, if (on) 130 else 255, 255))
                    cornerRadius = dp(12).toFloat()
                }
                isClickable = true
                setOnClickListener { onPick(i) }
            }
            row.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(8) })
        }
        sv.addView(row)
        wrap.addView(sv, lp(6))
        return wrap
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

        col.addView(button("← Назад", Color.argb(40, 255, 255, 255)) { finish() }, lp())
        col.addView(label("Геометрия: треугольник", 24f, Color.WHITE, true), lp(16))
        col.addView(
            label("Выбери вид, впиши известные числа и выбери, что найти. Получишь решение и страницу тетради с чертежом.", 13f, soft),
            lp(4)
        )

        val nc = card()
        nc.addView(label("Вершины (латинские буквы)", 13f, soft), lp())
        val nrow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (i in 0..2) {
            val et = EditText(this).apply {
                setText(names[i])
                setTextColor(Color.WHITE)
                textSize = 22f
                gravity = Gravity.CENTER
                setSingleLine()
                filters = arrayOf(
                    InputFilter { src, _, _, _, _, _ -> if (src.all { it in 'A'..'Z' || it in 'a'..'z' }) null else "" },
                    InputFilter.AllCaps(),
                    InputFilter.LengthFilter(1)
                )
                background = glass(12, 30)
                addTextChangedListener(object : TextWatcher {
                    override fun afterTextChanged(s: Editable?) {
                        val t = s?.toString() ?: ""
                        if (t.length == 1) {
                            names[i] = t
                            rebuild()
                        }
                    }
                    override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                    override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                })
            }
            nrow.addView(et, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) })
        }
        nc.addView(nrow, lp(6))
        col.addView(nc, lp(14))

        formBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(formBox, lp(0))
        resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(resultBox, lp(14))
        col.addView(button("✍ Вписать условие текстом", Color.argb(60, 255, 255, 255)) {
            startActivity(Intent(this, GeoActivity::class.java))
        }, lp(14))
        rebuild()
    }

    private fun fixedOf(idx: Int): String? {
        if (idx >= 3 && prop == 1 && idx - 3 == vertex) return "90"
        if (idx >= 3 && prop == 3) return "60"
        return null
    }

    private fun masterOf(idx: Int): Int {
        if (prop == 2) {
            val others = (0..2).filter { it != vertex }
            val i = others[0]
            val j = others[1]
            if (idx == j) return i
            if (idx == 3 + j) return 3 + i
        }
        if (prop == 3 && (idx == 1 || idx == 2)) return 0
        return -1
    }

    private fun rebuild() {
        formBox.removeAllViews()
        formBox.addView(chips("Вид треугольника", listOf("Любой", "Прямоугольный", "Равнобедренный", "Равносторонний"), prop) {
            prop = it
            rebuild()
        }, lp(14))
        if (prop == 1) {
            formBox.addView(chips("Прямой угол при вершине", names.toList(), vertex) {
                vertex = it
                rebuild()
            }, lp(12))
        }
        if (prop == 2) {
            formBox.addView(chips("Равные стороны сходятся в вершине", names.toList(), vertex) {
                vertex = it
                rebuild()
            }, lp(12))
        }

        val c = card()
        c.addView(label("Что известно (пустое поле — неизвестно)", 14f, Color.WHITE, true), lp())
        val slaves = HashMap<Int, ArrayList<EditText>>()
        val rows = ArrayList<Triple<Int, String, EditText>>()
        for (idx in 0..5) {
            val name = if (idx < 3) "сторона " + sideName(idx) else "угол ∠" + names[idx - 3] + ", °"
            val fx = fixedOf(idx)
            val mst = masterOf(idx)
            val et = EditText(this).apply {
                setTextColor(Color.WHITE)
                textSize = 18f
                setSingleLine()
                keyListener = DigitsKeyListener.getInstance("0123456789.,")
                setPadding(dp(10), dp(8), dp(10), dp(8))
                background = glass(12, 30)
                hint = "?"
                setHintTextColor(Color.argb(110, 255, 255, 255))
            }
            if (fx != null) {
                et.setText(fx)
                et.isEnabled = false
            } else if (mst >= 0) {
                et.setText(vals[mst])
                et.isEnabled = false
                slaves.getOrPut(mst) { ArrayList() }.add(et)
            } else {
                et.setText(vals[idx])
            }
            rows.add(Triple(idx, name, et))
        }
        for ((idx, name, et) in rows) {
            if (fixedOf(idx) == null && masterOf(idx) < 0) {
                et.addTextChangedListener(object : TextWatcher {
                    override fun afterTextChanged(s: Editable?) {
                        vals[idx] = s?.toString() ?: ""
                        slaves[idx]?.forEach { it.setText(vals[idx]) }
                    }
                    override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                    override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                })
            }
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            row.addView(label(name, 15f, Color.WHITE), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(et, LinearLayout.LayoutParams(dp(130), ViewGroup.LayoutParams.WRAP_CONTENT))
            c.addView(row, lp(if (idx == 3) 14 else 8))
        }
        if (prop == 2) {
            val others = (0..2).filter { it != vertex }
            c.addView(
                label("Равны: " + sideName(others[0]) + " = " + sideName(others[1]) + ", ∠" + names[others[0]] + " = ∠" + names[others[1]] + " (второе поле подставится само).", 12f, soft),
                lp(10)
            )
        }
        formBox.addView(c, lp(12))

        val labels = listOf(sideName(0), sideName(1), sideName(2), "∠" + names[0], "∠" + names[1], "∠" + names[2], "Площадь", "Периметр", "R описанной", "r вписанной", "Высота из " + names[0], "Высота из " + names[1], "Высота из " + names[2], "Медиана из " + names[0], "Медиана из " + names[1], "Медиана из " + names[2], "Биссектриса из " + names[0], "Биссектриса из " + names[1], "Биссектриса из " + names[2])
        formBox.addView(chips("Что найти", labels, tsel) {
            tsel = it
            rebuild()
        }, lp(14))
        formBox.addView(button("Решить и нарисовать", Color.argb(200, 60, 130, 255)) { solve() }, lp(14))
    }

    private fun valueOf(idx: Int): String {
        val fx = fixedOf(idx)
        if (fx != null) return fx
        val m = masterOf(idx)
        return if (m >= 0) vals[m] else vals[idx]
    }

    private fun solve() {
        if (names.toSet().size < 3) {
            Toast.makeText(this, "Буквы вершин должны быть разными", Toast.LENGTH_SHORT).show()
            return
        }
        val s = DoubleArray(3) { Double.NaN }
        val a = DoubleArray(3) { Double.NaN }
        for (idx in 0..5) {
            val t = valueOf(idx).trim().replace(',', '.')
            if (t.isEmpty()) continue
            val v = t.toDoubleOrNull()
            if (v == null || v <= 0.0) {
                Toast.makeText(this, "Проверь число в поле «" + (if (idx < 3) sideName(idx) else "∠" + names[idx - 3]) + "»", Toast.LENGTH_LONG).show()
                return
            }
            if (idx < 3) s[idx] = v else a[idx - 3] = v
        }
        var target = "side"
        var tIdx = 0
        when {
            tsel < 3 -> { target = "side"; tIdx = tsel }
            tsel < 6 -> { target = "angle"; tIdx = tsel - 3 }
            tsel == 6 -> target = "area"
            tsel == 7 -> target = "perim"
            tsel == 8 -> target = "R"
            tsel == 9 -> target = "r"
            tsel < 13 -> { target = "h"; tIdx = tsel - 10 }
            tsel < 16 -> { target = "m"; tIdx = tsel - 13 }
            else -> { target = "l"; tIdx = tsel - 16 }
        }
        val rightIdx = if (prop == 1) vertex else -1
        var task = "Треугольник " + names[0] + names[1] + names[2]
        if (prop == 1) task += ", прямоугольный (∠" + names[vertex] + " = 90°)"
        if (prop == 2) {
            val o = (0..2).filter { it != vertex }
            task += ", равнобедренный (" + sideName(o[0]) + " = " + sideName(o[1]) + ")"
        }
        if (prop == 3) task += ", равносторонний"
        val my = ++token
        resultBox.removeAllViews()
        resultBox.addView(label("Решаю…", 14f, Color.WHITE), lp())
        val nm = names.copyOf()
        val tg = target
        val ti = tIdx
        val tk = task
        Thread(null, {
            var out: Geo.Out? = null
            var err = ""
            try { out = Geo.solveData(nm, s, a, rightIdx, tg, ti, tk) } catch (t: Throwable) { err = t.toString() }
            runOnUiThread {
                if (my != token || isFinishing) return@runOnUiThread
                show(tk, out, err)
            }
        }, "geobuild", 32L * 1024 * 1024).start()
    }

    private var token = 0

    private fun show(task: String, out: Geo.Out?, err: String) {
        resultBox.removeAllViews()
        val c = card()
        if (out == null) {
            c.addView(label("Не получилось решить." + (if (err.isNotEmpty()) "\n" + err.take(200) else ""), 15f, Color.WHITE), lp())
            resultBox.addView(c, lp())
            return
        }
        if (out.error) {
            c.addView(label("Дано: " + out.dado.joinToString("; "), 13f, soft), lp())
            c.addView(label(out.answer, 17f, Color.WHITE, true), lp(8))
            resultBox.addView(c, lp())
            return
        }
        val nb = NotebookData(task, out.dado, ArrayList(), out.find, out.steps, out.answer, out.fig)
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
        scrollRef.post { scrollRef.smoothScrollTo(0, resultBox.top) }
    }
}
