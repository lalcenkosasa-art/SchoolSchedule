package com.sasha.schedule

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions

/** Английский: слово или предложение на русском → английский (и обратно). Порядок: переводчик Google на телефоне → свой словарь → кнопки ИИ. */
class TranslateActivity : Activity() {

    private var dir = 0 // 0: русский → английский, 1: английский → русский
    private var token = 0
    private lateinit var style: Style
    private lateinit var input: EditText
    private lateinit var dirRow: LinearLayout
    private lateinit var resultBox: LinearLayout
    private val soft = Color.argb(190, 255, 255, 255)
    private val accent = Color.argb(200, 60, 130, 255)
    private val handler = Handler(Looper.getMainLooper())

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
        root.addView(scroll, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)

        col.addView(button("← Назад", Color.argb(40, 255, 255, 255)) { finish() }, lp())
        col.addView(label("Английский: перевод", 24f, Color.WHITE, true), lp(16))
        col.addView(
            label("Впиши слово или целое предложение. Сначала пробую переводчик Google на телефоне, если его нет — свой словарь, а ещё можно спросить ИИ.", 13f, soft),
            lp(4)
        )

        val c = card()
        dirRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        c.addView(dirRow, lp())
        drawDir()
        input = EditText(this).apply {
            setTextColor(Color.WHITE)
            setHintTextColor(Color.argb(110, 255, 255, 255))
            hint = "Например: Я люблю собак"
            textSize = 18f
            minLines = 3
            gravity = Gravity.TOP or Gravity.START
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = glass(14, 30)
        }
        c.addView(input, lp(10))
        c.addView(button("Перевести", accent) { translate() }, lp(12))
        col.addView(c, lp(14))

        resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(resultBox, lp(14))

        val ai = card()
        ai.addView(label("Спросить у ИИ", 15f, Color.WHITE, true), lp())
        ai.addView(
            label("Нажми на сервис: текст скопируется с просьбой перевести, сервис откроется — останется нажать «вставить».", 12f, soft),
            lp(4)
        )
        ai.addView(button("Алиса", accent) { askService("https://alice.yandex.ru") }, lp(8))
        ai.addView(button("GigaChat", accent) { askService("https://giga.chat") }, lp(8))
        ai.addView(button("ChatGPT", accent) { askService("https://chatgpt.com") }, lp(8))
        col.addView(ai, lp(14))
    }

    private fun drawDir() {
        dirRow.removeAllViews()
        val names = listOf("Русский → English", "English → Русский")
        for ((i, n) in names.withIndex()) {
            val on = i == dir
            val chip = TextView(this).apply {
                text = n
                textSize = 15f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(dp(14), dp(10), dp(14), dp(10))
                background = GradientDrawable().apply {
                    setColor(Color.argb(if (on) 170 else 40, if (on) 60 else 255, if (on) 130 else 255, 255))
                    cornerRadius = dp(12).toFloat()
                }
                isClickable = true
                setOnClickListener {
                    dir = i
                    drawDir()
                    input.hint = if (i == 0) "Например: Я люблю собак" else "For example: I like dogs"
                }
            }
            dirRow.addView(chip, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
        }
    }

    private fun translate() {
        val text = input.text.toString().trim()
        if (text.isEmpty()) {
            Toast.makeText(this, "Впиши слово или предложение", Toast.LENGTH_SHORT).show()
            return
        }
        val my = ++token
        resultBox.removeAllViews()
        resultBox.addView(label("Перевожу…", 14f, soft), lp())
        val src = if (dir == 0) TranslateLanguage.RUSSIAN else TranslateLanguage.ENGLISH
        val dst = if (dir == 0) TranslateLanguage.ENGLISH else TranslateLanguage.RUSSIAN
        val tr = try {
            Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(src).setTargetLanguage(dst).build())
        } catch (e: Throwable) {
            null
        }
        if (tr == null) {
            fallback(text, my)
            return
        }
        var finished = false
        handler.postDelayed({
            if (!finished && my == token) {
                finished = true
                fallback(text, my)
            }
        }, 12000)
        tr.downloadModelIfNeeded(DownloadConditions.Builder().build())
            .addOnSuccessListener {
                tr.translate(text)
                    .addOnSuccessListener { out ->
                        if (!finished && my == token) {
                            finished = true
                            show(out, "Переводчик Google (на телефоне)", "")
                        }
                        tr.close()
                    }
                    .addOnFailureListener {
                        if (!finished && my == token) {
                            finished = true
                            fallback(text, my)
                        }
                        tr.close()
                    }
            }
            .addOnFailureListener {
                if (!finished && my == token) {
                    finished = true
                    fallback(text, my)
                }
                tr.close()
            }
    }

    private fun fallback(text: String, my: Int) {
        if (my != token) return
        val r = Dict.translate(text, dir == 0)
        if (!r.any) {
            resultBox.removeAllViews()
            val c = card()
            c.addView(label("Перевод не найден", 16f, Color.WHITE, true), lp())
            c.addView(
                label(
                    "Переводчик Google пока недоступен (ему нужен интернет один раз, чтобы скачать язык, потом он работает без сети), а этих слов нет в моём словаре. Нажми на сервис ниже.",
                    13f, soft
                ), lp(6)
            )
            resultBox.addView(c, lp())
            return
        }
        val note = if (r.full) "Словарь приложения (без интернета). Перевод по словам — приблизительный."
        else "Словарь приложения (без интернета). Слова в [скобках] в словаре не нашлись. Перевод по словам — приблизительный."
        show(r.text, "Словарь приложения", note)
    }

    private fun show(out: String, source: String, note: String) {
        resultBox.removeAllViews()
        val c = card()
        c.addView(label("Перевод", 13f, soft), lp())
        c.addView(label(out, 22f, Color.WHITE, true), lp(6))
        c.addView(label("Источник: $source", 12f, soft), lp(8))
        if (note.isNotEmpty()) c.addView(label(note, 12f, soft), lp(4))
        c.addView(button("Скопировать", Color.argb(60, 255, 255, 255)) {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("перевод", out))
            Toast.makeText(this, "Скопировано", Toast.LENGTH_SHORT).show()
        }, lp(10))
        resultBox.addView(c, lp())
    }

    private fun askService(url: String) {
        val q = input.text.toString().trim()
        if (q.isNotEmpty()) {
            val to = if (dir == 0) "английский" else "русский"
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("перевод", "Переведи на $to и коротко объясни:\n$q"))
            Toast.makeText(this, "Текст скопирован — нажми «вставить»", Toast.LENGTH_LONG).show()
        }
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось открыть сервис", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        token++
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
