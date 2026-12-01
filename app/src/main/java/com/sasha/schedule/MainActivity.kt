package com.sasha.schedule

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var style: Style
    private lateinit var scroll: ScrollView
    private lateinit var bellsField: EditText
    private val previews = mutableListOf<View>()
    private val dayFields = mutableListOf<EditText>()

    private val soft = Color.parseColor("#C9CFE0")
    private val palette = listOf(
        "#FFFFFF", "#FFE9A8", "#FFC95C", "#FF9966", "#FF5E62", "#F06292", "#D45EC1", "#A18CD1",
        "#6FB1FC", "#4364F7", "#38F9D7", "#43E97B", "#11998E", "#3A3F4B", "#14161B", "#000000"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        style = Settings.load(this)
        buildUi()
    }

    override fun onPause() {
        saveTexts()
        super.onPause()
    }

    // ---------- вспомогательные функции ----------

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun lp(top: Int = 0) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(top) }

    private fun centered(top: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.WRAP_CONTENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply {
        topMargin = dp(top)
        gravity = Gravity.CENTER_HORIZONTAL
    }

    private fun glass(radiusDp: Int, alpha: Int = 38) = GradientDrawable().apply {
        setColor(Color.argb(alpha, 255, 255, 255))
        cornerRadius = dp(radiusDp).toFloat()
        setStroke(dp(1), Color.argb(70, 255, 255, 255))
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(16))
        background = glass(22)
    }

    private fun dark(c: Int, f: Float) = Color.rgb(
        (Color.red(c) * f).toInt(),
        (Color.green(c) * f).toInt(),
        (Color.blue(c) * f).toInt()
    )

    private fun pageBg() = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(dark(style.color1, 0.5f), dark(style.color2, 0.28f))
    )

    private fun hexOf(c: Int) = String.format("#%06X", c and 0xFFFFFF)

    private fun changed(syncWidgets: Boolean) {
        Settings.save(this, style)
        scroll.background = pageBg()
        previews.forEach { it.invalidate() }
        if (syncWidgets) ScheduleWidget.refresh(this)
    }

    /** Сохраняет тексты уроков и звонки. Возвращает число распознанных звонков. */
    private fun saveTexts(): Int {
        if (!::bellsField.isInitialized) return 0
        for (d in 0..4) Schedule.saveText(this, d, dayFields[d].text.toString())
        Settings.saveBellsText(this, bellsField.text.toString())
        ScheduleWidget.refresh(this)
        return Settings.parseBells(bellsField.text.toString()).size
    }

    private fun rebuild(save: Boolean = true) {
        if (save) saveTexts()
        val y = scroll.scrollY
        buildUi()
        scroll.post { scroll.scrollTo(0, y) }
    }

    // ---------- интерфейс ----------

    private fun buildUi() {
        previews.clear()
        dayFields.clear()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(28), dp(16), dp(40))
        }
        root.addView(label("Расписание", 30f, Color.WHITE, true))
        root.addView(label("Внешний вид и уроки для виджета на рабочем столе", 13f, soft), lp(4))

        // --- предпросмотр на «обоях» ---
        val stage = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(14), dp(10), dp(14), dp(16))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor("#355C7D"),
                    Color.parseColor("#6C5B7B"),
                    Color.parseColor("#C06C84")
                )
            ).apply { cornerRadius = dp(26).toFloat() }
        }
        fun addPreview(caption: String, w: Int, h: Int) {
            stage.addView(label(caption, 11f, Color.argb(210, 255, 255, 255), true), centered(10))
            val v = WidgetPreview(this, w, h) { style }
            previews.add(v)
            stage.addView(v, centered(4))
        }
        addPreview("МАЛЕНЬКИЙ  2×2", 150, 150)
        addPreview("СРЕДНИЙ  4×2", 320, 130)
        addPreview("ПОЛОСКА  4×1", 320, 70)
        addPreview("БОЛЬШОЙ  4×4", 320, 280)
        root.addView(stage, lp(20))
        root.addView(
            label("Виджет можно растягивать на рабочем столе — раскладка подстроится сама.", 12f, soft),
            lp(8)
        )

        // --- оформление ---
        val look = card()
        look.addView(label("Оформление", 18f, Color.WHITE, true))

        look.addView(label("Готовые темы", 13f, soft), lp(12))
        val presetRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (p in Settings.PRESETS) {
            val chip = TextView(this).apply {
                text = p.name
                textSize = 14f
                setTextColor(Color.WHITE)
                setTypeface(typeface, Typeface.BOLD)
                setPadding(dp(16), dp(10), dp(16), dp(10))
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(p.style.color1, p.style.color2)
                ).apply {
                    cornerRadius = dp(18).toFloat()
                    setStroke(dp(1), Color.argb(120, 255, 255, 255))
                }
                setOnClickListener {
                    style = p.style.copy()
                    changed(true)
                    rebuild()
                }
            }
            presetRow.addView(
                chip,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { rightMargin = dp(8) }
            )
        }
        look.addView(
            HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                addView(presetRow)
            },
            lp(6)
        )

        look.addView(colorRow("Цвет стекла (начало)", { style.color1 }, { style.color1 = it }))
        look.addView(colorRow("Цвет стекла (конец)", { style.color2 }, { style.color2 = it }))
        look.addView(colorRow("Цвет текста", { style.textColor }, { style.textColor = it }))
        look.addView(colorRow("Цвет подписей и времени", { style.accentColor }, { style.accentColor = it }))

        look.addView(slider("Плотность стекла", 10, 95, style.glassAlpha, "%") { style.glassAlpha = it }, lp(14))
        look.addView(slider("Скругление углов", 8, 40, style.radiusDp, "") { style.radiusDp = it }, lp(10))
        look.addView(slider("Размер текста", 80, 140, style.textScale, "%") { style.textScale = it }, lp(10))

        look.addView(label("Шрифт", 13f, soft), lp(14))
        look.addView(fontChips(), lp(6))

        look.addView(
            button("Сбросить оформление", Color.TRANSPARENT, soft) {
                Settings.resetStyle(this)
                style = Settings.load(this)
                changed(true)
                rebuild()
            },
            lp(10)
        )
        root.addView(look, lp(18))

        // --- звонки ---
        val bellsCard = card()
        bellsCard.addView(label("Расписание звонков", 18f, Color.WHITE, true))
        bellsCard.addView(
            label("Одна строка — один урок, в формате 8:00-8:40. Первая строка — 1-й урок.", 12f, soft),
            lp(4)
        )
        bellsField = EditText(this).apply {
            setText(Settings.bellsText(this@MainActivity))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            gravity = Gravity.TOP
            minLines = 5
            textSize = 15f
            setTextColor(Color.WHITE)
            background = glass(14, 30)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        bellsCard.addView(bellsField, lp(10))
        root.addView(bellsCard, lp(14))

        // --- уроки по дням ---
        for (d in 0..4) {
            val box = card()
            box.addView(label(Schedule.DAY_NAMES[d], 16f, style.accentColor, true))
            val et = EditText(this).apply {
                setText(Schedule.getText(this@MainActivity, d))
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                gravity = Gravity.TOP
                minLines = 4
                textSize = 15f
                setTextColor(Color.WHITE)
                background = glass(14, 30)
                setPadding(dp(14), dp(12), dp(14), dp(12))
            }
            dayFields.add(et)
            box.addView(et, lp(10))
            root.addView(box, lp(12))
        }

        root.addView(
            button("Сохранить расписание и звонки", Color.argb(235, 255, 255, 255), Color.parseColor("#1B1F3B")) {
                val n = saveTexts()
                Toast.makeText(this, "Сохранено. Звонков: $n", Toast.LENGTH_SHORT).show()
            },
            lp(22)
        )
        root.addView(
            button("Вернуть уроки и звонки по умолчанию", Color.TRANSPARENT, soft) {
                Schedule.resetAll(this)
                Settings.resetBells(this)
                ScheduleWidget.refresh(this)
                rebuild(false)
            },
            lp(8)
        )

        scroll = ScrollView(this).apply {
            background = pageBg()
            isFillViewport = true
            addView(root)
        }
        setContentView(scroll)
    }

    private fun button(text: String, fill: Int, textColor: Int, onClick: () -> Unit): View =
        TextView(this).apply {
            this.text = text
            textSize = 16f
            setTextColor(textColor)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                setColor(fill)
                cornerRadius = dp(18).toFloat()
            }
            isClickable = true
            setOnClickListener { onClick() }
        }

    private fun slider(
        title: String, lo: Int, hi: Int, value: Int, suffix: String, onValue: (Int) -> Unit
    ): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val tv = label("$title: $value$suffix", 13f, soft)
        val sb = SeekBar(this)
        sb.max = hi - lo
        sb.progress = value - lo
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                val v = progress + lo
                tv.text = "$title: $v$suffix"
                onValue(v)
                changed(false)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                changed(true)
            }
        })
        box.addView(tv)
        box.addView(sb)
        return box
    }

    private fun colorRow(title: String, get: () -> Int, set: (Int) -> Unit): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(12), 0, 0)
        }
        box.addView(label(title, 13f, soft))

        val hex = EditText(this).apply {
            setText(hexOf(get()))
            textSize = 14f
            setTextColor(Color.WHITE)
            setSingleLine(true)
            filters = arrayOf(InputFilter.LengthFilter(7))
            background = glass(10, 30)
            setPadding(dp(10), dp(6), dp(10), dp(6))
        }
        var silent = false

        val swatches = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        for (code in palette) {
            val col = Color.parseColor(code)
            val sw = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(col)
                    setStroke(dp(1), Color.argb(150, 255, 255, 255))
                }
                setOnClickListener {
                    set(col)
                    silent = true
                    hex.setText(hexOf(col))
                    silent = false
                    changed(true)
                }
            }
            swatches.addView(
                sw,
                LinearLayout.LayoutParams(dp(32), dp(32)).apply { rightMargin = dp(8) }
            )
        }
        box.addView(
            HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                addView(swatches)
            },
            lp(6)
        )

        hex.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(e: Editable?) {
                if (silent) return
                val t = e?.toString().orEmpty()
                if (t.length == 7 && t[0] == '#') {
                    try {
                        set(Color.parseColor(t))
                        changed(true)
                    } catch (ex: IllegalArgumentException) {
                        // неполный или неверный код — просто ждём дальше
                    }
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        box.addView(
            hex,
            LinearLayout.LayoutParams(dp(120), LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) }
        )
        return box
    }

    private fun fontChips(): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val chips = mutableListOf<Pair<TextView, FontOption>>()

        fun chipBg(selected: Boolean) = GradientDrawable().apply {
            setColor(Color.argb(if (selected) 120 else 36, 255, 255, 255))
            cornerRadius = dp(16).toFloat()
            setStroke(dp(1), Color.argb(if (selected) 200 else 70, 255, 255, 255))
        }

        fun paintSelection() {
            for ((tv, f) in chips) tv.background = chipBg(f.key == style.font)
        }

        for (f in Settings.FONTS) {
            val tv = TextView(this).apply {
                text = f.title
                textSize = 15f
                setTextColor(Color.WHITE)
                typeface = Typeface.create(f.family, Typeface.NORMAL)
                setPadding(dp(14), dp(9), dp(14), dp(9))
                setOnClickListener {
                    style.font = f.key
                    paintSelection()
                    changed(true)
                }
            }
            chips.add(tv to f)
            row.addView(
                tv,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { rightMargin = dp(8) }
            )
        }
        paintSelection()
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        }
    }
}
