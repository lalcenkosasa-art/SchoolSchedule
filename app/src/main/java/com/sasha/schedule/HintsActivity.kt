package com.sasha.schedule

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Справочник-подсказки: обозначения, тригонометрия, теоремы и формулы. */
class HintsActivity : Activity() {

    private class Sec(val group: String, val title: String, val text: String)

    private val secs: List<Sec> = listOf(
        Sec("Геометрия", "Обозначения",
            "△ABC — треугольник с вершинами A, B, C.\n" +
            "AB, BC, AC — стороны. Часто a = BC, b = AC, c = AB (сторона a лежит против вершины A, b — против B, c — против C).\n" +
            "∠A, ∠B, ∠C — углы; их же обозначают α, β, γ.\n" +
            "⊥ — перпендикулярно (угол 90°), ∥ — параллельно, ≈ — примерно равно.\n" +
            "h — высота, m — медиана, l — биссектриса.\n" +
            "R — радиус описанной окружности, r — радиус вписанной (или просто радиус окружности).\n" +
            "S — площадь, P — периметр, p — полупериметр (p = P/2).\n" +
            "d — диагональ (или диаметр), π ≈ 3,14.\n" +
            "∪AB — дуга AB, ∠ — угол, ° — градусы."),
        Sec("Геометрия", "Синус, косинус, тангенс, котангенс",
            "В прямоугольном треугольнике для острого угла α:\n\n" +
            "sin α (синус) = противолежащий катет : гипотенуза\n" +
            "cos α (косинус) = прилежащий катет : гипотенуза\n" +
            "tg α (тангенс) = противолежащий катет : прилежащий катет\n" +
            "ctg α (котангенс) = прилежащий катет : противолежащий катет\n\n" +
            "Связи:\n" +
            "tg α = sin α : cos α\n" +
            "ctg α = cos α : sin α = 1 : tg α\n" +
            "tg α · ctg α = 1\n" +
            "sin²α + cos²α = 1 (основное тождество)\n" +
            "1 + tg²α = 1 : cos²α\n" +
            "sin(90° − α) = cos α, cos(90° − α) = sin α\n\n" +
            "Противолежащий катет — тот, что напротив угла; прилежащий — тот, что рядом с углом (кроме гипотенузы)."),
        Sec("Геометрия", "Таблица значений",
            "Углы:  0°,  30°,  45°,  60°,  90°\n\n" +
            "sin:  0;  1/2;  √2/2;  √3/2;  1\n" +
            "cos:  1;  √3/2;  √2/2;  1/2;  0\n" +
            "tg:  0;  √3/3;  1;  √3;  нет\n" +
            "ctg:  нет;  √3;  1;  √3/3;  0\n\n" +
            "√2 ≈ 1,414;  √3 ≈ 1,732.\n" +
            "«нет» — значения не существует (деление на ноль)."),
        Sec("Геометрия", "Теоремы о треугольнике",
            "Сумма углов треугольника: ∠A + ∠B + ∠C = 180°.\n" +
            "Внешний угол равен сумме двух внутренних, не смежных с ним.\n" +
            "Неравенство треугольника: каждая сторона меньше суммы двух других.\n" +
            "Против большей стороны лежит больший угол.\n" +
            "Равнобедренный: углы при основании равны.\n" +
            "Равносторонний: все стороны равны, все углы по 60°.\n\n" +
            "Теорема Пифагора (прямоугольный): a² + b² = c², где c — гипотенуза, a и b — катеты.\n" +
            "Теорема синусов: a : sin α = b : sin β = c : sin γ = 2R.\n" +
            "Теорема косинусов: c² = a² + b² − 2ab·cos γ.\n" +
            "(для γ = 90° получается теорема Пифагора)."),
        Sec("Геометрия", "Площадь треугольника",
            "S = ½ · a · h (основание на высоту, пополам)\n" +
            "S = ½ · a · b · sin γ (две стороны и угол между ними)\n" +
            "Формула Герона: S = √(p(p−a)(p−b)(p−c)), p = (a+b+c)/2\n" +
            "S = p · r (r — радиус вписанной окружности)\n" +
            "S = a·b·c : (4R) (R — радиус описанной)\n\n" +
            "Прямоугольный треугольник: S = ½ · a · b (катеты); высота к гипотенузе h = a·b : c; " +
            "медиана к гипотенузе равна c : 2; R = c : 2; r = (a + b − c) : 2.\n" +
            "Равносторонний: S = a²·√3 : 4, h = a·√3 : 2."),
        Sec("Геометрия", "Четырёхугольники",
            "Прямоугольник: S = a·b, P = 2(a + b), диагональ d² = a² + b².\n" +
            "Квадрат: S = a², P = 4a, d = a·√2.\n" +
            "Параллелограмм: S = a·h = a·b·sin α, P = 2(a + b); противоположные стороны и углы равны.\n" +
            "Ромб: S = d₁·d₂ : 2 = a²·sin α, P = 4a; диагонали перпендикулярны и делят углы пополам.\n" +
            "Трапеция: S = (a + b) : 2 · h, средняя линия = (a + b) : 2.\n" +
            "Сумма углов выпуклого четырёхугольника 360°."),
        Sec("Геометрия", "Окружность и круг",
            "Длина окружности: C = 2πr = πd.\n" +
            "Площадь круга: S = πr².\n" +
            "Длина дуги в n°: l = πr·n : 180.\n" +
            "Площадь сектора в n°: S = πr²·n : 360.\n" +
            "Вписанный угол равен половине дуги, на которую опирается.\n" +
            "Центральный угол равен дуге, на которую опирается.\n" +
            "Касательная перпендикулярна радиусу, проведённому в точку касания."),
        Sec("Геометрия", "Объёмы и поверхности",
            "Куб: V = a³, S полная = 6a².\n" +
            "Параллелепипед: V = a·b·c, S полная = 2(ab + bc + ac).\n" +
            "Цилиндр: V = πr²h, S боковая = 2πrh.\n" +
            "Конус: V = ⅓πr²h, S боковая = πrl (l — образующая, l² = r² + h²).\n" +
            "Шар: V = 4/3 πr³, S поверхности = 4πr².\n" +
            "Призма и цилиндр: V = S основания · h. Пирамида и конус: V = ⅓ · S основания · h."),
        Sec("Алгебра", "Квадратное уравнение",
            "ax² + bx + c = 0, a ≠ 0.\n" +
            "D = b² − 4ac.\n" +
            "D > 0: два корня x = (−b ± √D) : (2a).\n" +
            "D = 0: один корень x = −b : (2a).\n" +
            "D < 0: действительных корней нет.\n" +
            "Теорема Виета (при a = 1): x₁ + x₂ = −b, x₁ · x₂ = c.\n" +
            "Разложение: ax² + bx + c = a(x − x₁)(x − x₂)."),
        Sec("Алгебра", "Формулы сокращённого умножения",
            "(a + b)² = a² + 2ab + b²\n" +
            "(a − b)² = a² − 2ab + b²\n" +
            "a² − b² = (a − b)(a + b)\n" +
            "(a + b)³ = a³ + 3a²b + 3ab² + b³\n" +
            "(a − b)³ = a³ − 3a²b + 3ab² − b³\n" +
            "a³ + b³ = (a + b)(a² − ab + b²)\n" +
            "a³ − b³ = (a − b)(a² + ab + b²)"),
        Sec("Алгебра", "Прогрессии и логарифмы",
            "Арифметическая: aₙ = a₁ + (n − 1)d, Sₙ = (a₁ + aₙ) : 2 · n.\n" +
            "Геометрическая: bₙ = b₁ · qⁿ⁻¹, Sₙ = b₁(qⁿ − 1) : (q − 1).\n\n" +
            "log_a b = x означает aˣ = b (a > 0, a ≠ 1, b > 0).\n" +
            "log_a(bc) = log_a b + log_a c\n" +
            "log_a(b : c) = log_a b − log_a c\n" +
            "log_a bᵏ = k · log_a b\n" +
            "lg — логарифм по основанию 10, ln — по основанию e ≈ 2,718.")
    )

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun lp(top: Int = 0) =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(top) }

    private fun glass(radius: Int, alpha: Int = 38) = GradientDrawable().apply {
        setColor(Color.argb(alpha, 255, 255, 255))
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), Color.argb(70, 255, 255, 255))
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val style = Settings.load(this)
        val root = FrameLayout(this)
        root.addView(BackdropView(this) { style }, FrameLayout.LayoutParams(-1, -1))
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(28), dp(16), dp(40))
        }
        root.addView(ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            addView(col)
        }, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)

        col.addView(TextView(this).apply {
            text = "← Назад"
            textSize = 15f
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(13), dp(12), dp(13))
            background = GradientDrawable().apply {
                setColor(Color.argb(40, 255, 255, 255))
                cornerRadius = dp(16).toFloat()
            }
            isClickable = true
            setOnClickListener { finish() }
        }, lp())
        col.addView(label("Подсказки", 24f, Color.WHITE, true), lp(16))
        col.addView(label("Обозначения и формулы. Нажми на раздел, чтобы открыть.", 13f, Color.argb(190, 255, 255, 255)), lp(4))

        val open = intent.getStringExtra("group") ?: ""
        var last = ""
        for (sec in secs) {
            if (sec.group != last) {
                last = sec.group
                col.addView(label(sec.group, 15f, Color.WHITE, true), lp(16))
            }
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = glass(16, 30)
            }
            val head = label("▸  " + sec.title, 16f, Color.WHITE, true)
            val body = label(sec.text, 14f, Color.argb(235, 255, 255, 255)).apply {
                setTextIsSelectable(true)
                visibility = View.GONE
            }
            card.addView(head, lp())
            card.addView(body, lp(8))
            val toggle = {
                val on = body.visibility == View.GONE
                body.visibility = if (on) View.VISIBLE else View.GONE
                head.text = (if (on) "▾  " else "▸  ") + sec.title
            }
            card.isClickable = true
            card.setOnClickListener { toggle() }
            if (open == sec.group && sec.title == secs.first { it.group == open }.title) toggle()
            col.addView(card, lp(8))
        }
    }
}
