package com.sasha.schedule

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val fields = mutableListOf<EditText>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        fields.clear()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }

        root.addView(TextView(this).apply {
            text = "Расписание"
            textSize = 26f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text = "Один урок на строку, по порядку (1-й урок в 8:00).\n" +
                "Потом добавь виджет «Расписание» на рабочий стол: долгое нажатие → Виджеты."
            textSize = 13f
            setPadding(0, dp(6), 0, dp(12))
        })

        for (d in 0..4) {
            root.addView(TextView(this).apply {
                text = Schedule.DAY_NAMES[d]
                textSize = 16f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, dp(12), 0, dp(4))
            })
            val et = EditText(this).apply {
                setText(Schedule.getText(this@MainActivity, d))
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                gravity = Gravity.TOP
                minLines = 3
            }
            fields.add(et)
            root.addView(et)
        }

        root.addView(Button(this).apply {
            text = "Сохранить"
            setOnClickListener {
                for (d in 0..4) Schedule.saveText(this@MainActivity, d, fields[d].text.toString())
                ScheduleWidget.refresh(this@MainActivity)
                Toast.makeText(this@MainActivity, "Сохранено", Toast.LENGTH_SHORT).show()
            }
        })
        root.addView(Button(this).apply {
            text = "Вернуть расписание по умолчанию"
            setOnClickListener {
                Schedule.resetAll(this@MainActivity)
                ScheduleWidget.refresh(this@MainActivity)
                buildUi()
            }
        })

        setContentView(ScrollView(this).apply { addView(root) })
    }
}
