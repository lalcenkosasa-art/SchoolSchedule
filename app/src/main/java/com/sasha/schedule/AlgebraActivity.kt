package com.sasha.schedule

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Алгебра по шаблонам: выбираешь тип задачи и вписываешь числа в поля. */
class AlgebraActivity : Activity() {

    private class Fld(val label: String, val text: Boolean = false)

    private class Tpl(
        val group: String,
        val title: String,
        val shape: String,
        val fields: List<Fld>,
        val choices: List<String>? = null,
        val build: (List<String>, String) -> String
    )

    private companion object {
        /** Одно слагаемое со знаком; null, если поле пустое или ноль. */
        fun term(c: String, v: String): String? {
            var s = c.trim().replace(',', '.').replace(" ", "")
            if (s.isEmpty()) return null
            var neg = false
            if (s.startsWith("-")) { neg = true; s = s.substring(1) } else if (s.startsWith("+")) s = s.substring(1)
            if (s.isEmpty() || s == "0") return null
            val body = when {
                v.isEmpty() -> s
                s == "1" -> v
                s.contains('/') -> "(" + s + ")*" + v
                else -> s + "*" + v
            }
            return (if (neg) " - " else " + ") + body
        }

        fun poly(vararg t: Pair<String, String>): String {
            val sb = StringBuilder()
            for ((c, v) in t) sb.append(term(c, v) ?: "")
            var s = sb.toString()
            if (s.isEmpty()) return "0"
            s = if (s.startsWith(" - ")) "-" + s.substring(3) else s.substring(3)
            return s
        }

        fun num(s: String) = s.trim().replace(',', '.').replace(" ", "")

        /** Число для прогрессий и логарифмов: дробь a/b превращается в десятичную. */
        fun dec(s: String): String {
            val n = num(s)
            val i = n.indexOf('/')
            if (i <= 0) return n
            return try {
                val d = java.math.BigDecimal(n.substring(i + 1))
                if (d.signum() == 0) n
                else java.math.BigDecimal(n.substring(0, i)).divide(d, 12, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
            } catch (e: Throwable) { n }
        }
    }

    private val tpls: List<Tpl> = listOf(
        Tpl("Уравнения", "Квадратное уравнение", "ax² + bx + c = 0",
            listOf(Fld("a"), Fld("b"), Fld("c"))) { v, _ ->
            poly(v[0] to "x^2", v[1] to "x", v[2] to "") + " = 0"
        },
        Tpl("Уравнения", "Линейное уравнение", "ax + b = cx + d",
            listOf(Fld("a"), Fld("b"), Fld("c"), Fld("d"))) { v, _ ->
            poly(v[0] to "x", v[1] to "") + " = " + poly(v[2] to "x", v[3] to "")
        },
        Tpl("Уравнения", "Дискриминант", "D = b² − 4ac",
            listOf(Fld("a"), Fld("b"), Fld("c"))) { v, _ ->
            "дискриминант " + poly(v[0] to "x^2", v[1] to "x", v[2] to "")
        },
        Tpl("Уравнения", "Система двух уравнений", "a₁x + b₁y = c₁\na₂x + b₂y = c₂",
            listOf(Fld("a₁"), Fld("b₁"), Fld("c₁"), Fld("a₂"), Fld("b₂"), Fld("c₂"))) { v, _ ->
            poly(v[0] to "x", v[1] to "y") + " = " + poly(v[2] to "") + ", " +
                poly(v[3] to "x", v[4] to "y") + " = " + poly(v[5] to "")
        },
        Tpl("Неравенства", "Квадратное неравенство", "ax² + bx + c  ⋛  0",
            listOf(Fld("a"), Fld("b"), Fld("c")), listOf(">", "<", ">=", "<=")) { v, ch ->
            poly(v[0] to "x^2", v[1] to "x", v[2] to "") + ch + "0"
        },
        Tpl("Неравенства", "Линейное неравенство", "ax + b  ⋛  c",
            listOf(Fld("a"), Fld("b"), Fld("c")), listOf(">", "<", ">=", "<=")) { v, ch ->
            poly(v[0] to "x", v[1] to "") + ch + poly(v[2] to "")
        },
        Tpl("Прогрессии", "Арифметическая прогрессия", "a₁, d, n → aₙ и Sₙ",
            listOf(Fld("a₁"), Fld("d"), Fld("n"))) { v, _ ->
            "a1=" + dec(v[0]) + ", d=" + dec(v[1]) + ", n=" + num(v[2]) + " арифметическая прогрессия"
        },
        Tpl("Прогрессии", "Геометрическая прогрессия", "b₁, q, n → bₙ и Sₙ",
            listOf(Fld("b₁"), Fld("q"), Fld("n"))) { v, _ ->
            "b1=" + dec(v[0]) + ", q=" + dec(v[1]) + ", n=" + num(v[2]) + " геометрическая прогрессия"
        },
        Tpl("Функции", "Логарифм", "log_a b",
            listOf(Fld("основание a"), Fld("число b"))) { v, _ ->
            "log" + dec(v[0]) + " " + dec(v[1])
        },
        Tpl("Функции", "Производная", "f′(x), где f(x) = …",
            listOf(Fld("f(x)", true))) { v, _ -> "производная " + v[0].trim() },
        Tpl("Функции", "Интеграл", "∫ f(x) dx, где f(x) = …",
            listOf(Fld("f(x)", true))) { v, _ -> "интеграл " + v[0].trim() },
        Tpl("Дроби и проценты", "Действия с дробями", "a/b  ⊕  c/d",
            listOf(Fld("a"), Fld("b"), Fld("c"), Fld("d")), listOf("+", "-", "*", ":")) { v, ch ->
            num(v[0]) + "/" + num(v[1]) + " " + ch + " " + num(v[2]) + "/" + num(v[3])
        },
        Tpl("Дроби и проценты", "Процент от числа", "p% от N",
            listOf(Fld("p (%)"), Fld("N"))) { v, _ ->
            num(v[0]) + "% от " + num(v[1])
        }
    )

    private lateinit var style: Style
    private lateinit var listBox: LinearLayout
    private lateinit var formBox: LinearLayout
    private lateinit var scrollRef: ScrollView
    private var cur: Tpl? = null
    private val edits = ArrayList<EditText>()
    private var choice = ""
    private var preview: TextView? = null
    private var resultBox: LinearLayout? = null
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

        col.addView(button("← Назад", Color.argb(40, 255, 255, 255)) { onBackPressed() }, lp())
        col.addView(label("Алгебра по шаблону", 24f, Color.WHITE, true), lp(16))
        col.addView(
            label("Выбери тип задачи, впиши числа в поля — решение получится по шагам. Без интернета.", 13f, Color.argb(190, 255, 255, 255)),
            lp(4)
        )
        listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(listBox, lp(12))
        formBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(formBox, lp(0))
        showList()
    }

    override fun onBackPressed() {
        if (cur != null) showList() else finish()
    }

    private fun showList() {
        cur = null
        formBox.removeAllViews()
        listBox.visibility = View.VISIBLE
        listBox.removeAllViews()
        var lastGroup = ""
        for (t in tpls) {
            if (t.group != lastGroup) {
                lastGroup = t.group
                listBox.addView(label(t.group, 14f, Color.WHITE, true), lp(12))
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(11), dp(14), dp(11))
                background = glass(14, 30)
                isClickable = true
                setOnClickListener { openTpl(t) }
            }
            row.addView(label(t.title, 16f, Color.WHITE, true), lp())
            row.addView(label(t.shape, 13f, Color.argb(190, 255, 255, 255)), lp(2))
            listBox.addView(row, lp(8))
        }
        scrollRef.scrollTo(0, 0)
    }

    private fun values(): List<String> = edits.map { it.text.toString() }

    private fun expr(): String? {
        val t = cur ?: return null
        val v = values()
        if (v.any { it.trim().isEmpty() }) return null
        return try { t.build(v, choice) } catch (e: Throwable) { null }
    }

    private fun openTpl(t: Tpl) {
        cur = t
        listBox.visibility = View.GONE
        formBox.removeAllViews()
        edits.clear()
        choice = t.choices?.firstOrNull() ?: ""
        val c = card()
        c.addView(label(t.title, 18f, Color.WHITE, true), lp())
        c.addView(label(t.shape, 15f, Color.argb(220, 255, 255, 255)), lp(4))
        if (t.choices != null) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val chips = ArrayList<TextView>()
            for (ch in t.choices) {
                val chip = TextView(this).apply {
                    text = ch.replace(">=", "≥").replace("<=", "≤").replace("*", "×")
                    textSize = 20f
                    gravity = Gravity.CENTER
                    setTextColor(Color.WHITE)
                    setPadding(dp(8), dp(10), dp(8), dp(10))
                    isClickable = true
                }
                chip.tag = ch
                chips.add(chip)
                row.addView(chip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) })
            }
            val paint = {
                for (chip in chips) {
                    val on = chip.tag == choice
                    chip.background = GradientDrawable().apply {
                        setColor(Color.argb(if (on) 150 else 40, if (on) 60 else 255, if (on) 130 else 255, 255))
                        cornerRadius = dp(12).toFloat()
                    }
                }
            }
            paint()
            for (chip in chips) chip.setOnClickListener {
                choice = chip.tag as String
                paint()
                updatePreview()
            }
            c.addView(label("Знак", 12f, Color.argb(190, 255, 255, 255)), lp(10))
            c.addView(row, lp(4))
        }
        var rowView = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        var inRow = 0
        val perRow = if (t.fields.size == 1) 1 else if (t.fields.size == 2 || t.fields.size == 4) 2 else 3
        for (f in t.fields) {
            if (inRow == perRow) {
                c.addView(rowView, lp(8))
                rowView = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                inRow = 0
            }
            val cell = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            cell.addView(label(f.label, 12f, Color.argb(190, 255, 255, 255)), lp())
            val et = EditText(this).apply {
                setTextColor(Color.WHITE)
                textSize = 18f
                setHintTextColor(Color.argb(110, 255, 255, 255))
                hint = if (f.text) "например x^3*sin(x)" else "число"
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                setSingleLine()
                setPadding(dp(10), dp(8), dp(10), dp(8))
                background = glass(12, 30)
                addTextChangedListener(object : TextWatcher {
                    override fun afterTextChanged(s: Editable?) { updatePreview() }
                    override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                    override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                })
            }
            edits.add(et)
            cell.addView(et, lp(2))
            rowView.addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) })
            inRow++
        }
        c.addView(rowView, lp(8))
        c.addView(
            label(if (t.fields.any { it.text }) "Пиши как на клавиатуре: ^ степень, * умножить, / дробь, sqrt(x), sin(x)." else "Числа: целые, десятичные (0.5) или дроби (1/2), можно с минусом.", 12f, Color.argb(170, 255, 255, 255)),
            lp(8)
        )
        preview = label("", 15f, Color.argb(230, 255, 255, 255))
        c.addView(preview, lp(10))
        c.addView(button("Решить", Color.argb(200, 60, 130, 255)) { solve() }, lp(12))
        formBox.addView(c, lp(10))
        resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        formBox.addView(resultBox, lp(12))
        updatePreview()
        scrollRef.scrollTo(0, 0)
        edits.firstOrNull()?.requestFocus()
    }

    private fun updatePreview() {
        val e = expr()
        preview?.text = if (e == null) "" else "Задача: " + e
    }

    private fun solve() {
        val e = expr()
        if (e == null) {
            Toast.makeText(this, "Заполни все поля", Toast.LENGTH_SHORT).show()
            return
        }
        val my = ++token
        resultBox?.removeAllViews()
        resultBox?.addView(label("Решаю…", 14f, Color.WHITE), lp())
        Thread(null, {
            var r: Result? = null
            var err = ""
            try { r = Solver.solve(e) } catch (t: Throwable) { err = t.toString() }
            runOnUiThread {
                if (my != token || isFinishing) return@runOnUiThread
                showResult(e, r, err)
            }
        }, "algebra", 32L * 1024 * 1024).start()
    }

    private fun showResult(e: String, r: Result?, err: String) {
        val box = resultBox ?: return
        box.removeAllViews()
        val c = card()
        c.addView(label(e, 13f, Color.argb(170, 255, 255, 255)), lp())
        if (r == null) {
            c.addView(
                label("Не получилось решить: проверь числа." + (if (err.isNotEmpty()) "\n" + err.take(200) else ""), 15f, Color.WHITE),
                lp(6)
            )
        } else {
            if (r.steps.isNotEmpty()) c.addView(label(r.steps.joinToString("\n"), 15f, Color.WHITE), lp(8))
            if (r.answer.isNotEmpty()) {
                val ans = TextView(this).apply {
                    text = if (r.error) r.answer else "Ответ: " + r.answer
                    textSize = 20f
                    setTypeface(typeface, Typeface.BOLD)
                    setTextColor(Color.WHITE)
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    background = GradientDrawable().apply {
                        setColor(Color.argb(if (r.error) 70 else 90, if (r.error) 255 else 60, if (r.error) 90 else 200, 90))
                        cornerRadius = dp(14).toFloat()
                    }
                }
                c.addView(ans, lp(10))
            }
            c.addView(button("Скопировать", Color.argb(90, 255, 255, 255)) {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("решение", e + "\n" + r.text()))
                Toast.makeText(this, "Скопировано", Toast.LENGTH_SHORT).show()
            }, lp(10))
        }
        box.addView(c, lp())
    }
}
