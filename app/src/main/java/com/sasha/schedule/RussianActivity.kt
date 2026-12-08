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
import android.view.ViewGroup
import android.view.textservice.SentenceSuggestionsInfo
import android.view.textservice.SpellCheckerSession
import android.view.textservice.SuggestionsInfo
import android.view.textservice.TextInfo
import android.view.textservice.TextServicesManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

/** Русский язык: проверка текста по правилам и подстановка пропущенных букв и знаков. */
class RussianActivity : Activity() {

    private var mode = 0 // 0: проверить текст, 1: вставить букву или знак
    private var token = 0
    private lateinit var style: Style
    private lateinit var input: EditText
    private lateinit var modeRow: LinearLayout
    private lateinit var hintView: TextView
    private lateinit var goBtn: TextView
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

    private fun button(text: String, fill: Int, onClick: () -> Unit): TextView = TextView(this).apply {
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
        col.addView(label("Русский язык", 24f, Color.WHITE, true), lp(16))
        col.addView(
            label("Проверю текст по правилам и подставлю пропущенные буквы и знаки. Умею не всё, поэтому внизу есть «Спросить ИИ».", 13f, soft),
            lp(4)
        )

        val c = card()
        modeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        c.addView(modeRow, lp())
        drawModes()
        hintView = label("", 12f, soft)
        c.addView(hintView, lp(8))
        input = EditText(this).apply {
            setTextColor(Color.WHITE)
            setHintTextColor(Color.argb(110, 255, 255, 255))
            textSize = 18f
            minLines = 4
            gravity = Gravity.TOP or Gravity.START
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = glass(14, 30)
        }
        c.addView(input, lp(8))
        goBtn = button("", accent) { doRun() }
        c.addView(goBtn, lp(12))
        col.addView(c, lp(14))
        applyMode()

        resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(resultBox, lp(14))

        val ai = card()
        ai.addView(label("Спросить у ИИ", 15f, Color.WHITE, true), lp())
        ai.addView(
            label("Для смысловых ошибок и сложной пунктуации: текст скопируется с просьбой, сервис откроется — останется нажать «вставить».", 12f, soft),
            lp(4)
        )
        ai.addView(button("Алиса", accent) { askService("https://alice.yandex.ru") }, lp(8))
        ai.addView(button("GigaChat", accent) { askService("https://giga.chat") }, lp(8))
        ai.addView(button("ChatGPT", accent) { askService("https://chatgpt.com") }, lp(8))
        col.addView(ai, lp(14))
    }

    private fun drawModes() {
        modeRow.removeAllViews()
        val names = listOf("Проверить текст", "Вставить букву/знак")
        for ((i, n) in names.withIndex()) {
            val on = i == mode
            val chip = TextView(this).apply {
                text = n
                textSize = 15f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(10), dp(10), dp(10))
                background = GradientDrawable().apply {
                    setColor(Color.argb(if (on) 170 else 40, if (on) 60 else 255, if (on) 130 else 255, 255))
                    cornerRadius = dp(12).toFloat()
                }
                isClickable = true
                setOnClickListener {
                    mode = i
                    drawModes()
                    applyMode()
                    resultBox.removeAllViews()
                }
            }
            modeRow.addView(chip, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
        }
    }

    private fun applyMode() {
        if (mode == 0) {
            hintView.text = "Вставь свой текст: найду пробелы, заглавные буквы, -тся/-ться, жи-ши, частые ошибки и возможные запятые."
            input.hint = "Например: я знаю что он любит учится в школе"
            goBtn.text = "Проверить"
        } else {
            hintView.text = "Пропущенную букву пиши как … или _ (например: к…рова), а знак — как (,) прямо в тексте."
            input.hint = "Например: В шк…ле мы ели к…ровы м…локо. Я знаю(,) что он пришёл."
            goBtn.text = "Вставить"
        }
    }

    private fun doRun() {
        val text = input.text.toString()
        if (text.trim().isEmpty()) {
            Toast.makeText(this, "Впиши текст", Toast.LENGTH_SHORT).show()
            return
        }
        token++
        if (mode == 0) runCheck(text) else runFill(text)
    }

    private fun runCheck(text: String) {
        val issues = Rus.check(text)
        var fixed = text
        for (k in 0 until 3) {
            val nt = Rus.applySafe(fixed, Rus.check(fixed))
            if (nt == fixed) break
            fixed = nt
        }
        resultBox.removeAllViews()
        val c = card()
        if (issues.isEmpty()) {
            c.addView(label("По моим правилам ошибок не нашёл", 16f, Color.WHITE, true), lp())
            c.addView(label("Но смысл и сложную пунктуацию я не проверяю. Спроси ИИ ниже, если сомневаешься.", 13f, soft), lp(6))
        } else {
            c.addView(label("Нашёл замечаний: " + issues.size, 16f, Color.WHITE, true), lp())
            for (i in issues) {
                val r = i.repl
                val line = when {
                    i.start == i.end && r != null -> "• Нужен знак «" + r + "» (" + i.found + ")"
                    r != null && r.isEmpty() -> "• Убрать: «" + i.found.trim() + "»"
                    r != null -> "• «" + i.found + "» → «" + r + "»"
                    else -> "• " + i.found
                }
                c.addView(label(line, 15f, Color.WHITE, true), lp(10))
                c.addView(label(i.rule, 12f, soft), lp(2))
            }
        }
        resultBox.addView(c, lp())
        if (fixed != text) {
            val f = card()
            f.addView(label("Исправленный текст (только уверенные правки)", 13f, soft), lp())
            f.addView(label(fixed, 17f, Color.WHITE, true), lp(6))
            f.addView(button("Скопировать", Color.argb(60, 255, 255, 255)) { copy(fixed) }, lp(10))
            f.addView(button("Подставить в поле", Color.argb(60, 255, 255, 255)) { input.setText(fixed) }, lp(8))
            resultBox.addView(f, lp(12))
        }
        val spellBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        resultBox.addView(spellBox, lp(12))
        val my = token
        val known = issues.map { it.found.trim().lowercase(Locale.ROOT) }.toSet()
        spell(text) { list ->
            if (my != token) return@spell
            if (list == null) return@spell
            val extra = list.filter { it.substringBefore(" → ").trim('«', '»').lowercase(Locale.ROOT) !in known }
            if (extra.isEmpty()) return@spell
            val sc = card()
            sc.addView(label("Возможные опечатки (проверка слов на телефоне)", 14f, Color.WHITE, true), lp())
            for (e in extra) sc.addView(label("• " + e, 14f, Color.WHITE), lp(6))
            sc.addView(label("Это подсказки словаря телефона: имена и редкие слова он тоже может отметить.", 12f, soft), lp(8))
            spellBox.addView(sc, lp())
        }
    }

    private fun spell(text: String, done: (List<String>?) -> Unit) {
        try {
            val tsm = getSystemService(Context.TEXT_SERVICES_MANAGER_SERVICE) as TextServicesManager
            var finished = false
            var ref: SpellCheckerSession? = null
            val session = tsm.newSpellCheckerSession(null, Locale("ru"), object : SpellCheckerSession.SpellCheckerSessionListener {
                override fun onGetSuggestions(results: Array<out SuggestionsInfo>?) {}
                override fun onGetSentenceSuggestions(results: Array<out SentenceSuggestionsInfo>?) {
                    if (finished) return
                    finished = true
                    val out = ArrayList<String>()
                    if (results != null) {
                        for (r in results) {
                            for (i in 0 until r.suggestionsCount) {
                                val si = r.getSuggestionsInfoAt(i)
                                if ((si.suggestionsAttributes and SuggestionsInfo.RESULT_ATTR_LOOKS_LIKE_TYPO) == 0) continue
                                val off = r.getOffsetAt(i)
                                val len = r.getLengthAt(i)
                                if (off < 0 || off >= text.length) continue
                                val word = text.substring(off, minOf(text.length, off + len))
                                val sug = ArrayList<String>()
                                for (j in 0 until minOf(si.suggestionsCount, 3)) sug.add(si.getSuggestionAt(j))
                                out.add("«" + word + "»" + (if (sug.isEmpty()) "" else " → " + sug.joinToString(", ") { "«" + it + "»" }))
                            }
                        }
                    }
                    runOnUiThread {
                        try { ref?.close() } catch (e: Throwable) {}
                        done(out)
                    }
                }
            }, false)
            ref = session
            if (session == null) {
                done(null)
                return
            }
            session.getSentenceSuggestions(arrayOf(TextInfo(text)), 3)
            handler.postDelayed({
                if (!finished) {
                    finished = true
                    try { session.close() } catch (e: Throwable) {}
                    done(null)
                }
            }, 5000)
        } catch (e: Throwable) {
            done(null)
        }
    }

    private fun runFill(text: String) {
        val r = Rus.fill(text)
        resultBox.removeAllViews()
        if (r.gaps == 0) {
            val c = card()
            c.addView(label("Пропусков не нашёл", 16f, Color.WHITE, true), lp())
            c.addView(label("Пиши пропущенную букву как … или _ (к…рова), а знак — как (,) прямо в тексте.", 13f, soft), lp(6))
            resultBox.addView(c, lp())
            return
        }
        val c = card()
        c.addView(label("Готовый текст", 13f, soft), lp())
        val resText = label(r.text, 18f, Color.WHITE, true)
        c.addView(resText, lp(6))
        c.addView(label("Решено пропусков: " + r.solved + " из " + r.gaps, 12f, soft), lp(8))
        c.addView(button("Скопировать", Color.argb(60, 255, 255, 255)) { copy(resText.text.toString()) }, lp(10))
        resultBox.addView(c, lp())
        val n = card()
        n.addView(label("Объяснения", 14f, Color.WHITE, true), lp())
        for (line in r.notes) n.addView(label("• " + line, 13f, Color.WHITE).apply { tag = line }, lp(8))
        n.addView(label("Мой словарь небольшой (около 300 слов). Если слова нет, подберу по словарю телефона, а если и его нет — спроси ИИ.", 12f, soft), lp(10))
        resultBox.addView(n, lp(12))
        val extra = Rus.check(r.text).filter { it.rule.isNotEmpty() && it.found != "конец текста" }
        if (extra.isNotEmpty()) {
            val x = card()
            x.addView(label("Ещё заметил в тексте", 14f, Color.WHITE, true), lp())
            for (i in extra) x.addView(label("• " + i.rule, 13f, Color.WHITE), lp(8))
            x.addView(button("Поставить запятые и заглавные", accent) {
                var s = resText.text.toString()
                for (k in 0 until 4) {
                    val nt = Rus.applyAll(s, Rus.check(s))
                    if (nt == s) break
                    s = nt
                }
                resText.text = s
            }, lp(10))
            x.addView(label("Запятые — по правилам, а не по смыслу: проверь глазами. Имена с заглавной буквы я не угадываю.", 12f, soft), lp(8))
            resultBox.addView(x, lp(12))
        }
        if (r.unsolved.isNotEmpty()) solveBySpell(r.unsolved.distinct(), resText, n, token)
    }

    /** Для слов, которых нет в моём словаре: перебираем буквы и спрашиваем словарь проверки слов на телефоне. */
    private fun solveBySpell(tokens: List<String>, resText: TextView, notes: LinearLayout, my: Int) {
        val letters = "абвгдеёжзийклмнопрстуфхцчшщъыьэюя"
        val gapRe = Regex("[…_]|\\.{2,}")
        val cands = ArrayList<Triple<String, Int, String>>() // слово с пропуском, номер, вариант
        for (tok in tokens) {
            val ms = gapRe.findAll(tok).toList()
            if (ms.size != 1) continue
            val m = ms[0]
            for (ch in letters) cands.add(Triple(tok, 0, tok.substring(0, m.range.first) + ch + tok.substring(m.range.last + 1)))
        }
        if (cands.isEmpty()) return
        spellWords(cands.map { it.third.lowercase(Locale.ROOT) }) { ok ->
            if (my != token || ok == null) return@spellWords
            for (tok in tokens) {
                val good = ArrayList<String>()
                for ((i, c) in cands.withIndex()) if (c.first == tok && ok[i]) good.add(c.third)
                if (good.isEmpty()) continue
                val old = "«" + tok + "» — такого слова нет в моём словаре, спроси ИИ ниже"
                val view = (0 until notes.childCount).map { notes.getChildAt(it) }.firstOrNull { it.tag == old } as? TextView
                if (good.size == 1) {
                    var w = good[0]
                    if (tok[0].isUpperCase()) w = w.substring(0, 1).uppercase(Locale.ROOT) + w.substring(1)
                    resText.text = resText.text.toString().replaceFirst(tok, w)
                    view?.text = "• «" + tok + "» → «" + w + "»: подобрал по словарю телефона. Правило (проверочное слово) подумай сам или спроси ИИ"
                } else {
                    view?.text = "• «" + tok + "» — по словарю телефона подходят: " + good.joinToString(", ") + ". Выбери по смыслу"
                }
            }
        }
    }

    private fun spellWords(words: List<String>, done: (BooleanArray?) -> Unit) {
        try {
            val tsm = getSystemService(Context.TEXT_SERVICES_MANAGER_SERVICE) as TextServicesManager
            var finished = false
            var ref: SpellCheckerSession? = null
            val session = tsm.newSpellCheckerSession(null, Locale("ru"), object : SpellCheckerSession.SpellCheckerSessionListener {
                override fun onGetSuggestions(results: Array<out SuggestionsInfo>?) {
                    if (finished) return
                    finished = true
                    var any = false
                    val ok = BooleanArray(words.size)
                    if (results != null) {
                        for (i in 0 until minOf(results.size, words.size)) {
                            val a = results[i].suggestionsAttributes
                            if (a != 0) any = true
                            ok[i] = (a and SuggestionsInfo.RESULT_ATTR_IN_THE_DICTIONARY) != 0
                        }
                    }
                    runOnUiThread {
                        try { ref?.close() } catch (e: Throwable) {}
                        done(if (any) ok else null)
                    }
                }
                override fun onGetSentenceSuggestions(results: Array<out SentenceSuggestionsInfo>?) {}
            }, false)
            ref = session
            if (session == null) {
                done(null)
                return
            }
            session.getSuggestions(Array(words.size) { TextInfo(words[it]) }, 1, false)
            handler.postDelayed({
                if (!finished) {
                    finished = true
                    try { session.close() } catch (e: Throwable) {}
                    done(null)
                }
            }, 6000)
        } catch (e: Throwable) {
            done(null)
        }
    }

    private fun copy(text: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("текст", text))
        Toast.makeText(this, "Скопировано", Toast.LENGTH_SHORT).show()
    }

    private fun askService(url: String) {
        val q = input.text.toString().trim()
        if (q.isNotEmpty()) {
            val ask = if (mode == 0) "Проверь текст на орфографические, пунктуационные и смысловые ошибки и объясни каждую ошибку по правилам:\n" else "Вставь пропущенные буквы и знаки препинания и к каждому объясни правило:\n"
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("текст", ask + q))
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
