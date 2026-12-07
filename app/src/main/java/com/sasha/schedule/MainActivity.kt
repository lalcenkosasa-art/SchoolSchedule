package com.sasha.schedule

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.graphics.Color
import android.graphics.Rect
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import java.time.LocalDate
import java.time.YearMonth
import java.util.Calendar

class MainActivity : Activity() {

    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    private lateinit var style: Style
    private lateinit var backdrop: BackdropView
    private lateinit var host: FrameLayout
    private lateinit var tabBar: GlassTabBar
    private lateinit var homeBox: LinearLayout
    private lateinit var monthBox: LinearLayout

    private val pages = arrayOfNulls<ScrollView>(5)
    private var current = 0
    private var shownMonth: YearMonth = YearMonth.now()
    private var selDate: LocalDate = LocalDate.now()
    private var transition: ValueAnimator? = null

    private var remAfter = 1
    private var remDays = Reminders.ALL_DAYS
    private var remDraft = ""
    private lateinit var remBox: LinearLayout

    private val previews = mutableListOf<View>()
    private val dayFields = mutableListOf<EditText>()
    private var bellsField: EditText? = null

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            if (current == 0) fillHome()
            handler.postDelayed(this, 20_000)
        }
    }

    private val REQ_BG = 201
    private val REQ_FONT = 202
    private val REQ_EXPORT = 203
    private val REQ_IMPORT = 204

    private val soft = Color.parseColor("#C9CFE0")
    private val palette = listOf(
        "#FFFFFF", "#FFE9A8", "#FFC95C", "#FF9966", "#FF5E62", "#F06292", "#D45EC1", "#A18CD1",
        "#6FB1FC", "#4364F7", "#38F9D7", "#43E97B", "#11998E", "#3A3F4B", "#14161B", "#000000"
    )
    private val months = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        style = Settings.load(this)
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        if (current == 0) fillHome()
        if (current == 2) fillReminders()
        Reminders.scheduleAll(this)
        handler.removeCallbacks(tick)
        handler.postDelayed(tick, 20_000)
    }

    override fun onPause() {
        saveTexts()
        handler.removeCallbacks(tick)
        super.onPause()
    }

    // ---------- вспомогательные функции ----------

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun withAlpha(c: Int, a: Int): Int = (c and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)

    private fun dark(c: Int, f: Float) = Color.rgb(
        (Color.red(c) * f).toInt(),
        (Color.green(c) * f).toInt(),
        (Color.blue(c) * f).toInt()
    )

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    /** Текст выбранным пользователем шрифтом (для главного экрана). */
    private fun styled(value: String, size: Float, color: Int, lines: Int = 1) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            typeface = Settings.typeface(style.font, true)
            maxLines = lines
        }

    private fun lp(top: Int = 0) = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(top) }

    private fun centered(top: Int) = LinearLayout.LayoutParams(WRAP, WRAP).apply {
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

    private fun pageContent(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(18), dp(16), dp(120))
    }

    private fun scrollOf(content: View): ScrollView = ScrollView(this).apply {
        isVerticalScrollBarEnabled = false
        setOnScrollChangeListener { _, _, _, _, _ -> refreshFrostNow() }
        addView(content)
    }

    private fun refreshFrostNow() {
        if (::tabBar.isInitialized) tabBar.refreshFrost()
    }

    private fun refreshFrostLater() {
        if (::tabBar.isInitialized) host.post { tabBar.refreshFrost() }
    }

    private fun hexOf(c: Int) = String.format("#%06X", c and 0xFFFFFF)

    private fun applyBars() {
        window.statusBarColor = dark(style.color1, 0.45f)
        window.navigationBarColor = dark(style.color2, 0.22f)
    }

    private fun changed(syncWidgets: Boolean) {
        Settings.save(this, style)
        backdrop.invalidate()
        applyBars()
        refreshFrostLater()
        previews.forEach { it.invalidate() }
        if (syncWidgets) ScheduleWidget.refresh(this)
    }

    /** Сохраняет тексты уроков и звонки. Возвращает число распознанных звонков. */
    private fun saveTexts(): Int {
        val bf = bellsField ?: return 0
        if (dayFields.size < 5) return 0
        for (d in 0..4) Schedule.saveText(this, d, dayFields[d].text.toString())
        Settings.saveBellsText(this, bf.text.toString())
        ScheduleWidget.refresh(this)
        Reminders.scheduleAll(this)
        return Settings.parseBells(bf.text.toString()).size
    }

    private fun minsText(m: Int): String {
        val h = m / 60
        val mm = m % 60
        return when {
            h > 0 && mm > 0 -> "$h ч $mm мин"
            h > 0 -> "$h ч"
            else -> "$mm мин"
        }
    }

    // ---------- каркас и переключение вкладок ----------

    private fun buildUi() {
        val rootFrame = FrameLayout(this)

        backdrop = BackdropView(this) { style }
        rootFrame.addView(backdrop, FrameLayout.LayoutParams(MATCH, MATCH))

        host = FrameLayout(this)
        rootFrame.addView(host, FrameLayout.LayoutParams(MATCH, MATCH))

        pages[0] = buildHomePage()
        pages[1] = buildMonthPage()
        pages[2] = buildRemindersPage()
        pages[3] = buildStylePage()
        pages[4] = buildEditPage()
        for (i in 0..4) {
            val p = pages[i]!!
            p.visibility = if (i == current) View.VISIBLE else View.GONE
            host.addView(p, FrameLayout.LayoutParams(MATCH, MATCH))
        }

        tabBar = GlassTabBar(
            this,
            listOf("Сегодня", "Месяц", "Перемены", "Вид", "Уроки"),
            listOf(backdrop, host),
            { dark(style.color2, 0.45f) }
        ) { switchTo(it) }
        val barLp = FrameLayout.LayoutParams(MATCH, dp(66)).apply {
            gravity = Gravity.BOTTOM
            setMargins(dp(18), 0, dp(18), dp(16))
        }
        rootFrame.addView(tabBar, barLp)

        // Когда открыта клавиатура, панель вкладок прячем, чтобы не закрывала поля ввода
        rootFrame.viewTreeObserver.addOnGlobalLayoutListener {
            val r = Rect()
            rootFrame.getWindowVisibleDisplayFrame(r)
            val screenH = rootFrame.rootView.height
            val keyboard = screenH > 0 && (screenH - r.bottom) > screenH * 0.15f
            tabBar.visibility = if (keyboard) View.GONE else View.VISIBLE
        }

        setContentView(rootFrame)
        applyBars()
    }

    private fun blur(v: View, radius: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (radius < 0.5f) {
                v.setRenderEffect(null)
            } else {
                v.setRenderEffect(RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP))
            }
        }
    }

    private fun resetPage(v: View) {
        v.alpha = 1f
        v.translationX = 0f
        v.scaleX = 1f
        v.scaleY = 1f
        blur(v, 0f)
    }

    /** Переключение вкладки: старая страница уходит с размытием, новая «проявляется» из размытия. */
    private fun switchTo(i: Int) {
        if (i == current) return
        transition?.end()
        if (current == 4) saveTexts()

        val from = pages[current]!!
        val to = pages[i]!!
        val dir = if (i > current) 1f else -1f
        current = i
        when (i) {
            0 -> fillHome()
            1 -> fillMonth()
            2 -> fillReminders()
        }

        val shift = 36f * resources.displayMetrics.density
        to.visibility = View.VISIBLE
        to.alpha = 0f

        val a = ValueAnimator.ofFloat(0f, 1f)
        a.duration = 440
        a.interpolator = DecelerateInterpolator(1.3f)
        a.addUpdateListener { va ->
            val f = va.animatedValue as Float
            from.alpha = (1f - f * 1.7f).coerceAtLeast(0f)
            from.translationX = -dir * shift * f
            from.scaleX = 1f - 0.05f * f
            from.scaleY = 1f - 0.05f * f
            blur(from, 24f * f)

            to.alpha = ((f - 0.1f) / 0.9f).coerceIn(0f, 1f)
            to.translationX = dir * shift * (1f - f)
            to.scaleX = 0.95f + 0.05f * f
            to.scaleY = 0.95f + 0.05f * f
            blur(to, 24f * (1f - f))
            refreshFrostNow()
        }
        a.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                from.visibility = View.GONE
                resetPage(from)
                resetPage(to)
                transition = null
                refreshFrostNow()
            }
        })
        transition = a
        a.start()
    }

    private fun rebuildPage(index: Int, builder: () -> ScrollView) {
        val old = pages[index]!!
        val y = old.scrollY
        val pos = host.indexOfChild(old)
        val fresh = builder()
        fresh.visibility = old.visibility
        host.removeViewAt(pos)
        host.addView(fresh, pos, FrameLayout.LayoutParams(MATCH, MATCH))
        pages[index] = fresh
        fresh.post { fresh.scrollTo(0, y) }
        refreshFrostLater()
    }

    // ---------- страница 1: сегодня ----------

    private fun buildHomePage(): ScrollView {
        homeBox = pageContent()
        fillHome()
        return scrollOf(homeBox)
    }

    private fun dateText(cal: Calendar): String =
        "${cal.get(Calendar.DAY_OF_MONTH)} ${months[cal.get(Calendar.MONTH)]}"

    private fun fillHome() {
        val box = homeBox
        box.removeAllViews()

        val cal = Calendar.getInstance()
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val todayIdx = Schedule.dayIndex(cal)
        val focus = Schedule.focusDate(this, cal)
        val focusDate = focus.first
        val focusDay = focusDate.dayOfWeek.value - 1
        val offset = focus.second
        val s = Schedule.compute(this, cal)

        // шапка: иконка и день недели
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = FrameLayout(this).apply { background = glass(15, 55) }
        logo.addView(TabIconView(this, 0), FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER))
        head.addView(logo, LinearLayout.LayoutParams(dp(48), dp(48)).apply { rightMargin = dp(14) })
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(label(Schedule.WEEK_NAMES[todayIdx], 32f, Color.WHITE, true))
        titles.addView(label(dateText(cal), 15f, soft))
        head.addView(titles)
        box.addView(head)

        // главная карточка: что сейчас или что дальше
        val a = (maxOf(style.glassAlpha, 55) * 255 / 100)
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(withAlpha(style.color1, a), withAlpha(style.color2, a))
            ).apply {
                cornerRadius = dp(maxOf(style.radiusDp, 18)).toFloat()
                setStroke(dp(1), Color.argb(120, 255, 255, 255))
            }
        }
        val cur = s.current
        hero.addView(styled(s.label, 12f, style.accentColor))
        hero.addView(styled(cur?.subject ?: "Уроков нет", 30f, style.textColor, 2), lp(4))
        if (cur != null) {
            hero.addView(styled(cur.timeText(), 36f, style.textColor), lp(2))
            val sub = if (offset == 0) {
                if (cur.start <= nowMin) "Идёт, до конца ${minsText(cur.end - nowMin)}"
                else "Начнётся через ${minsText(cur.start - nowMin)}"
            } else {
                "${s.dayLabel}, начало в ${cur.startText()}"
            }
            hero.addView(styled(sub, 15f, style.accentColor), lp(6))
        }
        box.addView(hero, lp(20))

        // список уроков дня
        val title = when (offset) {
            0 -> "Сегодня"
            1 -> "Завтра · ${Schedule.WEEK_NAMES[focusDay]}"
            else -> "${Schedule.WEEK_NAMES[focusDay]}, ${Schedule.dateLabel(focusDate)}"
        }
        box.addView(label(title, 19f, Color.WHITE, true), lp(24))
        val lessons = Schedule.lessonsOn(this, focusDate)
        if (lessons.isEmpty()) {
            box.addView(emptyNote(), lp(10))
        } else {
            for (i in lessons.indices) {
                val l = lessons[i]
                val state = when {
                    offset != 0 -> 0
                    l.end <= nowMin -> -1
                    l.start <= nowMin -> 1
                    else -> 0
                }
                box.addView(lessonRow(i + 1, l, state, focusDate), lp(8))
            }
            box.addView(label("Нажми на урок, чтобы записать домашку", 12f, soft), lp(10))
        }
        box.addView(
            button("Открыть электронный дневник", Color.argb(40, 255, 255, 255), Color.WHITE) {
                openJournal()
            },
            lp(18)
        )
        box.addView(
            button("Решатель примеров (фото и текст)", Color.argb(40, 255, 255, 255), Color.WHITE) {
                startActivity(Intent(this, SolverActivity::class.java))
            },
            lp(10)
        )
        refreshFrostLater()
    }

    private fun emptyNote(): View =
        label("Уроков нет. Добавь их на вкладке «Уроки».", 14f, soft).apply {
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = glass(18, 30)
        }

    /** state: -1 — урок прошёл, 0 — обычный, 1 — идёт сейчас. */
    private fun lessonRow(num: Int, l: Lesson, state: Int, date: LocalDate): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(16), dp(12))
            background = if (state == 1) {
                GradientDrawable().apply {
                    setColor(Color.argb(75, 255, 255, 255))
                    cornerRadius = dp(18).toFloat()
                    setStroke(dp(2), style.accentColor)
                }
            } else {
                glass(18, 34)
            }
            alpha = if (state == -1) 0.5f else 1f
        }
        val badge = TextView(this).apply {
            text = num.toString()
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (state == 1) Color.parseColor("#1B1F3B") else Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (state == 1) style.accentColor else Color.argb(60, 255, 255, 255))
            }
        }
        row.addView(badge, LinearLayout.LayoutParams(dp(30), dp(30)).apply { rightMargin = dp(12) })
        val hw = Homework.get(this, date, l.subject)
        val middle = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        middle.addView(styled(l.subject, 17f, Color.WHITE, 2))
        if (hw.isNotEmpty()) {
            middle.addView(label("ДЗ: $hw", 13f, style.accentColor), lp(3))
        }
        row.addView(middle, LinearLayout.LayoutParams(0, WRAP, 1f))
        row.addView(
            label(l.timeText(), 14f, soft),
            LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dp(10) }
        )
        row.isClickable = true
        row.setOnClickListener { editHomework(date, l.subject) }
        return row
    }

    /** Окно, где записывается или стирается домашка по предмету. */
    private fun editHomework(date: LocalDate, subject: String) {
        val input = EditText(this).apply {
            setText(Homework.get(this@MainActivity, date, subject))
            hint = "Что задали"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = 2
            setPadding(dp(20), dp(12), dp(20), dp(12))
        }
        AlertDialog.Builder(this)
            .setTitle("Домашка: $subject, ${Schedule.dateLabel(date)}")
            .setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                Homework.set(this, date, subject, input.text.toString())
                refreshLessonPages()
            }
            .setNeutralButton("Сделано") { _, _ ->
                Homework.set(this, date, subject, "")
                refreshLessonPages()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun refreshLessonPages() {
        fillHome()
        fillMonth()
    }

    private fun openJournal() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://edu.rk.gov.ru/journal-app")))
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось открыть дневник", Toast.LENGTH_SHORT).show()
        }
    }

    // ---------- страница 2: месяц ----------

    private fun buildMonthPage(): ScrollView {
        monthBox = pageContent()
        val f = Schedule.focusDate(this).first
        selDate = f
        shownMonth = YearMonth.from(f)
        fillMonth()
        return scrollOf(monthBox)
    }

    private fun marksFor(ym: YearMonth): IntArray {
        val marks = IntArray(32)
        val hw = Homework.daysWithHomework(this, ym)
        for (day in 1..ym.lengthOfMonth()) {
            val date = ym.atDay(day)
            var m = 0
            if (Schedule.lessonsOn(this, date).isNotEmpty()) m = m or 1
            if (day in hw) m = m or 2
            if (Schedule.hasChange(this, date)) m = m or 4
            if (Exams.on(this, date).isNotEmpty()) m = m or 8
            marks[day] = m
        }
        return marks
    }

    private fun refreshAll() {
        fillHome()
        fillMonth()
        ScheduleWidget.refresh(this)
        Reminders.scheduleAll(this)
    }

    private fun navButton(text: String, onClick: () -> Unit): View =
        TextView(this).apply {
            this.text = text
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = chipBg(false)
            isClickable = true
            setOnClickListener { onClick() }
        }

    private fun fillMonth() {
        val box = monthBox
        box.removeAllViews()
        box.addView(label("Календарь", 32f, Color.WHITE, true))
        box.addView(label("Нажми на день: уроки, домашка, выходной или замена", 14f, soft), lp(2))

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        nav.addView(
            navButton("‹") {
                shownMonth = shownMonth.minusMonths(1)
                selDate = if (shownMonth == YearMonth.now()) LocalDate.now() else shownMonth.atDay(1)
                fillMonth()
            },
            LinearLayout.LayoutParams(dp(48), dp(44))
        )
        nav.addView(
            label(
                "${Schedule.MONTHS_NOM[shownMonth.monthValue - 1]} ${shownMonth.year}", 20f, Color.WHITE, true
            ).apply { gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(0, WRAP, 1f)
        )
        nav.addView(
            navButton("›") {
                shownMonth = shownMonth.plusMonths(1)
                selDate = if (shownMonth == YearMonth.now()) LocalDate.now() else shownMonth.atDay(1)
                fillMonth()
            },
            LinearLayout.LayoutParams(dp(48), dp(44))
        )
        box.addView(nav, lp(18))

        val grid = MonthView(this, { style }) { date ->
            selDate = date
            fillMonth()
        }
        grid.month = shownMonth
        grid.selected = selDate
        grid.marks = marksFor(shownMonth)
        box.addView(grid, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(10) })

        // выбранный день
        val date = selDate
        val dow = date.dayOfWeek.value - 1
        box.addView(
            label("${Schedule.WEEK_NAMES[dow]}, ${Schedule.dateLabel(date)}", 19f, Color.WHITE, true), lp(18)
        )
        val lessons = Schedule.lessonsOn(this, date)
        val dayChanged = Schedule.hasChange(this, date)

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        if (dayChanged) {
            actions.addView(
                button("Как по расписанию", Color.argb(40, 255, 255, 255), Color.WHITE) {
                    Schedule.setOverride(this, date, null)
                    Schedule.setOff(this, date, false)
                    refreshAll()
                },
                LinearLayout.LayoutParams(0, WRAP, 1f).apply { rightMargin = dp(8) }
            )
        } else if (lessons.isNotEmpty()) {
            actions.addView(
                button("Сделать выходным", Color.argb(40, 255, 255, 255), Color.WHITE) {
                    Schedule.setOverride(this, date, null)
                    Schedule.setOff(this, date, true)
                    refreshAll()
                },
                LinearLayout.LayoutParams(0, WRAP, 1f).apply { rightMargin = dp(8) }
            )
        }
        actions.addView(
            button("Изменить уроки", Color.argb(40, 255, 255, 255), Color.WHITE) {
                editDayLessons(date)
            },
            LinearLayout.LayoutParams(0, WRAP, 1f)
        )
        box.addView(actions, lp(10))

        if (lessons.isEmpty()) {
            val note = label(
                if (Schedule.isOff(this, date)) "В этот день уроков нет (выходной или каникулы)."
                else "В этот день уроков нет.",
                14f, soft
            )
            note.setPadding(dp(16), dp(14), dp(16), dp(14))
            note.background = glass(18, 30)
            box.addView(note, lp(10))
        } else {
            for (i in lessons.indices) box.addView(lessonRow(i + 1, lessons[i], 0, date), lp(8))
            box.addView(label("Нажми на урок, чтобы записать домашку", 12f, soft), lp(10))
        }

        // каникулы
        val vac = card()
        vac.addView(label("Каникулы", 18f, Color.WHITE, true))
        vac.addView(label("В эти дни уроков нет, виджет и напоминания их пропускают", 12f, soft), lp(4))
        for (v in Schedule.vacations(this)) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(
                label("${Schedule.dateLabel(v.first)} – ${Schedule.dateLabel(v.second)}", 15f, Color.WHITE),
                LinearLayout.LayoutParams(0, WRAP, 1f)
            )
            row.addView(
                label("✕", 18f, soft, true).apply {
                    setPadding(dp(12), dp(6), dp(12), dp(6))
                    setOnClickListener {
                        Schedule.removeVacation(this@MainActivity, v.first, v.second)
                        refreshAll()
                    }
                }
            )
            vac.addView(row, lp(8))
        }
        vac.addView(
            button("Добавить каникулы", Color.argb(40, 255, 255, 255), Color.WHITE) { pickVacation() },
            lp(12)
        )
        box.addView(vac, lp(22))

        // контрольные
        val ex = card()
        ex.addView(label("Контрольные", 18f, Color.WHITE, true))
        ex.addView(
            label("Дата и предмет: в виджете появится обратный отсчёт, накануне придёт напоминание", 12f, soft),
            lp(4)
        )
        val todayDate = LocalDate.now()
        for (e in Exams.all(this).filter { !it.date.isBefore(todayDate) }) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(
                label(Schedule.dateLabel(e.date) + " · " + e.subject, 15f, Color.WHITE),
                LinearLayout.LayoutParams(0, WRAP, 1f)
            )
            row.addView(
                label("✕", 18f, soft, true).apply {
                    setPadding(dp(12), dp(6), dp(12), dp(6))
                    setOnClickListener {
                        Exams.remove(this@MainActivity, e)
                        refreshAll()
                    }
                }
            )
            ex.addView(row, lp(8))
        }
        ex.addView(
            button("Добавить контрольную", Color.argb(40, 255, 255, 255), Color.WHITE) { pickExam() },
            lp(12)
        )
        box.addView(ex, lp(14))
        refreshFrostLater()
    }

    /** Меняет уроки только на один день. Пустой список делает день выходным. */
    private fun editDayLessons(date: LocalDate) {
        val current = Schedule.lessonsOn(this, date).joinToString("\n") { it.subject }
        val input = EditText(this).apply {
            setText(current)
            hint = "Один урок на строку"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            gravity = Gravity.TOP
            minLines = 6
            setPadding(dp(20), dp(12), dp(20), dp(12))
        }
        AlertDialog.Builder(this)
            .setTitle("Уроки: ${Schedule.dateLabel(date)}")
            .setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                val text = input.text.toString()
                if (text.isBlank()) {
                    Schedule.setOverride(this, date, null)
                    Schedule.setOff(this, date, true)
                } else {
                    Schedule.setOff(this, date, false)
                    Schedule.setOverride(this, date, text)
                }
                refreshAll()
            }
            .setNeutralButton("Как по расписанию") { _, _ ->
                Schedule.setOverride(this, date, null)
                Schedule.setOff(this, date, false)
                refreshAll()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    /** Выбор даты и предмета контрольной. */
    private fun pickExam() {
        val d = selDate
        DatePickerDialog(
            this,
            { _, y, m, day ->
                val date = LocalDate.of(y, m + 1, day)
                val input = EditText(this).apply {
                    setText(Schedule.lessonsOn(this@MainActivity, date).firstOrNull()?.subject ?: "")
                    hint = "Предмет"
                    setSingleLine(true)
                    setPadding(dp(20), dp(12), dp(20), dp(12))
                }
                AlertDialog.Builder(this)
                    .setTitle("Контрольная: " + Schedule.dateLabel(date))
                    .setView(input)
                    .setPositiveButton("Добавить") { _, _ ->
                        val t = input.text.toString().trim()
                        if (t.isNotEmpty()) {
                            Exams.add(this, date, t)
                            refreshAll()
                        }
                    }
                    .setNegativeButton("Отмена", null)
                    .show()
            },
            d.year, d.monthValue - 1, d.dayOfMonth
        ).apply { setTitle("Дата контрольной") }.show()
    }

    /** Два выбора даты подряд: первый и последний день каникул. */
    private fun pickVacation() {
        val d = selDate
        DatePickerDialog(
            this,
            { _, y, m, day ->
                val start = LocalDate.of(y, m + 1, day)
                DatePickerDialog(
                    this,
                    { _, y2, m2, day2 ->
                        Schedule.addVacation(this, start, LocalDate.of(y2, m2 + 1, day2))
                        refreshAll()
                    },
                    y, m, day
                ).apply { setTitle("Последний день каникул") }.show()
            },
            d.year, d.monthValue - 1, d.dayOfMonth
        ).apply { setTitle("Первый день каникул") }.show()
    }

    // ---------- страница 3: перемены (напоминания) ----------

    private fun buildRemindersPage(): ScrollView {
        remBox = pageContent()
        fillReminders()
        return scrollOf(remBox)
    }

    private fun chipBg(selected: Boolean) = GradientDrawable().apply {
        setColor(Color.argb(if (selected) 110 else 30, 255, 255, 255))
        cornerRadius = dp(16).toFloat()
        setStroke(dp(1), Color.argb(if (selected) 210 else 60, 255, 255, 255))
    }

    private fun needsExactAlarm(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return !am.canScheduleExactAlarms()
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
        }
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val i = Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                i.data = Uri.parse("package:$packageName")
                startActivity(i)
            } catch (e: Exception) {
                Toast.makeText(this, "Открой настройки телефона и разреши будильники и напоминания", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun fillReminders() {
        val box = remBox
        box.removeAllViews()

        box.addView(label("Перемены", 32f, Color.WHITE, true))
        box.addView(label("Напомню сообщением, когда закончится выбранный урок", 14f, soft), lp(2))

        if (needsExactAlarm()) {
            val warn = card()
            warn.addView(label("Нужно разрешение", 16f, style.accentColor, true))
            warn.addView(
                label("Чтобы сообщение приходило точно в срок, разреши «Будильники и напоминания».", 13f, soft),
                lp(4)
            )
            warn.addView(
                button("Разрешить", Color.argb(235, 255, 255, 255), Color.parseColor("#1B1F3B")) {
                    openExactAlarmSettings()
                },
                lp(10)
            )
            box.addView(warn, lp(16))
        }

        val bells = Settings.bells(this)
        val count = if (bells.isEmpty()) 1 else bells.size
        if (remAfter > count) remAfter = count

        val form = card()
        form.addView(label("Новое напоминание", 18f, Color.WHITE, true))

        form.addView(label("Перемена после урока", 13f, soft), lp(12))
        val lessonRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (n in 1..count) {
            val sel = n == remAfter
            val chip = TextView(this).apply {
                text = n.toString()
                textSize = 16f
                gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (sel) Color.WHITE else soft)
                background = chipBg(sel)
                setOnClickListener {
                    remAfter = n
                    fillReminders()
                }
            }
            lessonRow.addView(
                chip,
                LinearLayout.LayoutParams(dp(44), dp(44)).apply { rightMargin = dp(8) }
            )
        }
        form.addView(
            HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                addView(lessonRow)
            },
            lp(6)
        )
        if (bells.isNotEmpty()) {
            val m = bells[remAfter - 1].second
            form.addView(label("Сообщение придёт в ${Reminders.fmt(m)}", 12f, soft), lp(6))
        }

        form.addView(label("Дни", 13f, soft), lp(12))
        val dayRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val shortNames = listOf("Пн", "Вт", "Ср", "Чт", "Пт")
        for (i in 0..4) {
            val on = (remDays and (1 shl i)) != 0
            val chip = TextView(this).apply {
                text = shortNames[i]
                textSize = 15f
                gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (on) Color.WHITE else soft)
                setPadding(0, dp(10), 0, dp(10))
                background = chipBg(on)
                setOnClickListener {
                    val next = remDays xor (1 shl i)
                    if (next != 0) {
                        remDays = next
                        fillReminders()
                    }
                }
            }
            dayRow.addView(
                chip,
                LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (i < 4) rightMargin = dp(8) }
            )
        }
        form.addView(dayRow, lp(6))

        form.addView(label("Текст сообщения", 13f, soft), lp(12))
        val input = EditText(this).apply {
            setText(remDraft)
            hint = "Например: Купить булочку"
            setHintTextColor(Color.argb(120, 255, 255, 255))
            textSize = 15f
            setTextColor(Color.WHITE)
            setSingleLine(true)
            background = glass(14, 30)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            doAfterTextChanged { remDraft = it?.toString().orEmpty() }
        }
        form.addView(input, lp(6))

        form.addView(
            button("Добавить", Color.argb(235, 255, 255, 255), Color.parseColor("#1B1F3B")) {
                val all = Reminders.load(this)
                val text = remDraft.trim().ifEmpty { "Перемена" }
                val r = Reminder(Reminders.newId(all), remDays, remAfter, text, true)
                Reminders.save(this, all + r)
                Reminders.schedule(this, r)
                remDraft = ""
                askNotificationPermission()
                fillReminders()
            },
            lp(14)
        )
        box.addView(form, lp(16))

        val list = Reminders.load(this)
        box.addView(label("Мои напоминания", 19f, Color.WHITE, true), lp(24))
        if (list.isEmpty()) {
            val hintView = label("Пока пусто. Добавь первое выше.", 14f, soft)
            hintView.setPadding(dp(16), dp(14), dp(16), dp(14))
            hintView.background = glass(18, 30)
            box.addView(hintView, lp(10))
        } else {
            for (r in list) box.addView(reminderRow(r), lp(8))
        }

        val evening = card()
        evening.addView(label("Вечером: домашка на завтра", 18f, Color.WHITE, true))
        evening.addView(
            label("В выбранное время придёт список домашки на ближайший учебный день", 12f, soft),
            lp(4)
        )
        val evRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val evMin = Evening.minutes(this)
        evRow.addView(
            label("Время: ${Reminders.fmt(evMin)}", 16f, Color.WHITE, true).apply {
                setPadding(dp(14), dp(10), dp(14), dp(10))
                background = chipBg(false)
                setOnClickListener {
                    TimePickerDialog(
                        this@MainActivity,
                        { _, h, m ->
                            Evening.setTime(this@MainActivity, h * 60 + m)
                            fillReminders()
                        },
                        evMin / 60, evMin % 60, true
                    ).show()
                }
            },
            LinearLayout.LayoutParams(0, WRAP, 1f)
        )
        evRow.addView(
            Switch(this).apply {
                isChecked = Evening.enabled(this@MainActivity)
                setOnCheckedChangeListener { _, on ->
                    Evening.setEnabled(this@MainActivity, on)
                    if (on) askNotificationPermission()
                }
            }
        )
        evening.addView(evRow, lp(12))
        box.addView(evening, lp(22))

        box.addView(
            button("Проверить уведомление", Color.TRANSPARENT, soft) {
                askNotificationPermission()
                Reminders.notifyTest(this)
            },
            lp(14)
        )
        refreshFrostLater()
    }

    private fun reminderRow(r: Reminder): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(10), dp(12))
            background = glass(18, 34)
        }
        val bells = Settings.bells(this)
        val idx = r.afterLesson - 1
        val whenText = if (idx in bells.indices) Reminders.fmt(bells[idx].second) else "—"

        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(label(r.text, 16f, Color.WHITE, true))
        texts.addView(
            label("После ${r.afterLesson}-го урока · $whenText · ${Reminders.daysText(r.days)}", 12f, soft),
            lp(2)
        )
        row.addView(texts, LinearLayout.LayoutParams(0, WRAP, 1f))

        val sw = Switch(this).apply {
            isChecked = r.enabled
            setOnCheckedChangeListener { _, on ->
                val all = Reminders.load(this@MainActivity)
                val updated = all.map { if (it.id == r.id) it.copy(enabled = on) else it }
                Reminders.save(this@MainActivity, updated)
                updated.firstOrNull { it.id == r.id }?.let { Reminders.schedule(this@MainActivity, it) }
                if (on) askNotificationPermission()
            }
        }
        row.addView(sw, LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dp(8) })

        val del = label("✕", 18f, soft, true).apply {
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setOnClickListener {
                Reminders.cancel(this@MainActivity, r.id)
                Reminders.save(this@MainActivity, Reminders.load(this@MainActivity).filter { it.id != r.id })
                fillReminders()
            }
        }
        row.addView(del)
        return row
    }

    // ---------- страница 4: вид ----------

    private fun buildStylePage(): ScrollView {
        previews.clear()
        val root = pageContent()

        root.addView(label("Вид", 32f, Color.WHITE, true))
        root.addView(label("Так будет выглядеть виджет на рабочем столе", 14f, soft), lp(2))

        // предпросмотр на «обоях»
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
        addPreview("СРЕДНИЙ  4×2", 330, 120)
        addPreview("ПОЛОСКА  4×1", 330, 70)
        addPreview("БОЛЬШОЙ  4×4", 330, 280)
        root.addView(stage, lp(18))
        root.addView(
            label("Виджет можно растягивать на рабочем столе, раскладка подстроится сама.", 12f, soft),
            lp(8)
        )

        root.addView(buildConstructorCard(), lp(18))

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
                    style = p.style.copy(
                        font = style.font, useBg = style.useBg, bgDim = style.bgDim, textScale = style.textScale,
                        look = if (style.look == 2) 2 else p.style.look, blocks = style.blocks
                    )
                    changed(true)
                    rebuildPage(3) { buildStylePage() }
                }
            }
            presetRow.addView(
                chip,
                LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(8) }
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
        look.addView(slider("Размер текста в виджете", 80, 180, style.textScale, "%") { style.textScale = it }, lp(10))

        look.addView(label("Шрифт", 13f, soft), lp(14))
        look.addView(fontChips(), lp(6))

        look.addView(
            button("Сбросить оформление", Color.TRANSPARENT, soft) {
                Settings.resetStyle(this)
                style = Settings.load(this)
                changed(true)
                rebuildPage(3) { buildStylePage() }
            },
            lp(10)
        )
        root.addView(look, lp(18))
        root.addView(buildExtraCard(), lp(14))
        return scrollOf(root)
    }

    /** Конструктор виджета: макеты, перетаскивание блоков, включение, размер и цвет каждого блока. */
    private fun buildConstructorCard(): View {
        val cc = card()
        cc.addView(label("Конструктор виджета", 18f, Color.WHITE, true))
        cc.addView(
            label("Выбери макет, потом двигай блоки пальцем на превью и включай только нужное", 12f, soft),
            lp(4)
        )

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val current = Blocks.currentLayout(this)
        for (i in Blocks.LAYOUTS.indices) {
            val name = Blocks.LAYOUTS[i]
            val sel = style.look == 2 && current == name
            val chip = TextView(this).apply {
                text = name
                textSize = 14f
                gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (sel) Color.WHITE else soft)
                setPadding(0, dp(10), 0, dp(10))
                background = chipBg(sel)
                setOnClickListener {
                    Blocks.setLayout(this@MainActivity, name)
                    style.look = 2
                    style.blocks = Blocks.load(this@MainActivity)
                    changed(true)
                    rebuildPage(3) { buildStylePage() }
                }
            }
            row.addView(
                chip,
                LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (i < Blocks.LAYOUTS.size - 1) rightMargin = dp(6) }
            )
        }
        cc.addView(row, lp(10))

        val stage = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#355C7D"), Color.parseColor("#6C5B7B"), Color.parseColor("#C06C84"))
            ).apply { cornerRadius = dp(22).toFloat() }
        }
        val editor = BlockEditor(this, { style }) { sync -> changed(sync) }
        previews.add(editor)
        stage.addView(editor, LinearLayout.LayoutParams(MATCH, WRAP))
        cc.addView(stage, lp(12))

        val selLabel = label("Нажми на блок, чтобы выбрать его", 12f, soft)
        editor.onSelect = { id ->
            selLabel.text = if (id == null) "Нажми на блок, чтобы выбрать его"
            else "Выбран блок: " + (Blocks.TITLES[id] ?: id) + ". Стрелками можно сдвинуть точнее."
        }
        cc.addView(selLabel, lp(8))
        val arrows = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val moves = listOf(Triple("◀", -1, 0), Triple("▲", 0, -1), Triple("▼", 0, 1), Triple("▶", 1, 0))
        for (i in moves.indices) {
            val mv = moves[i]
            arrows.addView(
                button(mv.first, Color.argb(40, 255, 255, 255), Color.WHITE) {
                    if (!editor.nudge(mv.second * 0.015f, mv.third * 0.015f)) {
                        Toast.makeText(this, "Сначала нажми на блок в превью", Toast.LENGTH_SHORT).show()
                    }
                },
                LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (i < moves.size - 1) rightMargin = dp(6) }
            )
        }
        cc.addView(arrows, lp(8))
        cc.addView(
            label(
                if (style.look == 2) "Зажми блок и перетащи. Выключенные блоки не показываются."
                else "Выбери макет выше, чтобы включить конструктор.",
                12f, soft
            ),
            lp(6)
        )

        for (id in Blocks.IDS) cc.addView(blockControl(id), lp(10))
        return cc
    }

    private fun blockControl(id: String): View {
        val b = style.blocks[id] ?: return View(this)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glass(14, 26)
            setPadding(dp(12), dp(8), dp(12), dp(10))
        }
        val more = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (b.on) View.VISIBLE else View.GONE
        }

        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(
            label(Blocks.TITLES[id] ?: id, 15f, Color.WHITE, true),
            LinearLayout.LayoutParams(0, WRAP, 1f)
        )
        head.addView(
            Switch(this).apply {
                isChecked = b.on
                setOnCheckedChangeListener { _, on ->
                    b.on = on
                    style.look = 2
                    more.visibility = if (on) View.VISIBLE else View.GONE
                    changed(true)
                }
            }
        )
        box.addView(head)

        // размер блока
        val sizeNames = listOf("Мелко", "Средне", "Крупно")
        val sizeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val chips = mutableListOf<TextView>()
        for (i in sizeNames.indices) {
            val chip = TextView(this).apply {
                text = sizeNames[i]
                textSize = 13f
                gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                setPadding(0, dp(8), 0, dp(8))
            }
            chips.add(chip)
            sizeRow.addView(
                chip,
                LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (i < sizeNames.size - 1) rightMargin = dp(6) }
            )
        }
        fun paintChips() {
            for (i in chips.indices) {
                val sel = b.size == i
                chips[i].background = chipBg(sel)
                chips[i].setTextColor(if (sel) Color.WHITE else soft)
            }
        }
        for (i in chips.indices) {
            chips[i].setOnClickListener {
                b.size = i
                style.look = 2
                paintChips()
                changed(true)
            }
        }
        paintChips()
        more.addView(sizeRow, lp(10))

        // цвет блока: первый кружок — «авто»
        val swatches = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val auto = TextView(this).apply {
            text = "авто"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(40, 255, 255, 255))
                setStroke(dp(1), Color.argb(150, 255, 255, 255))
            }
            setOnClickListener {
                b.color = 0
                style.look = 2
                changed(true)
            }
        }
        swatches.addView(auto, LinearLayout.LayoutParams(dp(36), dp(36)).apply { rightMargin = dp(8) })
        for (code in palette) {
            val col = Color.parseColor(code)
            val sw = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(col)
                    setStroke(dp(1), Color.argb(150, 255, 255, 255))
                }
                setOnClickListener {
                    b.color = col
                    style.look = 2
                    changed(true)
                }
            }
            swatches.addView(sw, LinearLayout.LayoutParams(dp(32), dp(32)).apply { rightMargin = dp(8) })
        }
        more.addView(
            HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                addView(swatches)
            },
            lp(10)
        )
        box.addView(more)
        return box
    }

    /** Стиль виджета, фото на фоне и свой шрифт. */
    private fun buildExtraCard(): View {
        val extra = card()
        extra.addView(label("Стиль, фон и шрифт", 18f, Color.WHITE, true))

        extra.addView(label("Стиль виджета", 13f, soft), lp(12))
        val looks = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val names = listOf("Стекло", "Тёмный", "Конструктор")
        for (i in names.indices) {
            val sel = style.look == i
            val chip = TextView(this).apply {
                text = names[i]
                textSize = 15f
                gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (sel) Color.WHITE else soft)
                setPadding(0, dp(11), 0, dp(11))
                background = chipBg(sel)
                setOnClickListener {
                    style.look = i
                    changed(true)
                    rebuildPage(3) { buildStylePage() }
                }
            }
            looks.addView(
                chip,
                LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (i < names.size - 1) rightMargin = dp(8) }
            )
        }
        extra.addView(looks, lp(6))

        extra.addView(label("Фото на фон (в приложении и в виджете)", 13f, soft), lp(16))
        val photoRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        photoRow.addView(
            button("Выбрать фото", Color.argb(235, 255, 255, 255), Color.parseColor("#1B1F3B")) {
                pickFile(REQ_BG, "image/*")
            },
            LinearLayout.LayoutParams(0, WRAP, 1f).apply { rightMargin = dp(8) }
        )
        photoRow.addView(
            button("Убрать", Color.argb(40, 255, 255, 255), Color.WHITE) {
                Settings.clearBackground(this)
                style.useBg = false
                changed(true)
                rebuildPage(3) { buildStylePage() }
            },
            LinearLayout.LayoutParams(0, WRAP, 1f)
        )
        extra.addView(photoRow, lp(6))
        if (style.useBg && Settings.bgBitmap != null) {
            extra.addView(slider("Затемнение фото", 0, 85, style.bgDim, "%") { style.bgDim = it }, lp(12))
        }

        extra.addView(label("Свой шрифт (файл .ttf или .otf из памяти телефона)", 13f, soft), lp(16))
        val fontRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fontRow.addView(
            button("Выбрать шрифт", Color.argb(235, 255, 255, 255), Color.parseColor("#1B1F3B")) {
                pickFile(REQ_FONT, "*/*")
            },
            LinearLayout.LayoutParams(0, WRAP, 1f).apply { rightMargin = dp(8) }
        )
        fontRow.addView(
            button("Убрать", Color.argb(40, 255, 255, 255), Color.WHITE) {
                Settings.clearFont(this)
                if (style.font == "custom") style.font = "normal"
                changed(true)
                rebuildPage(3) { buildStylePage() }
            },
            LinearLayout.LayoutParams(0, WRAP, 1f)
        )
        extra.addView(fontRow, lp(6))
        return extra
    }

    private fun pickFile(code: Int, type: String) {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.type = type
        try {
            startActivityForResult(i, code)
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось открыть выбор файла", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            REQ_BG -> {
                if (Settings.saveBackground(this, uri)) {
                    style.useBg = true
                    changed(true)
                    rebuildPage(3) { buildStylePage() }
                } else {
                    Toast.makeText(this, "Не получилось открыть это фото", Toast.LENGTH_LONG).show()
                }
            }
            REQ_EXPORT -> {
                try {
                    contentResolver.openOutputStream(uri)?.use {
                        it.write(Backup.dump(this).toByteArray(Charsets.UTF_8))
                    }
                    Toast.makeText(this, "Копия сохранена", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    Toast.makeText(this, "Не получилось сохранить файл", Toast.LENGTH_LONG).show()
                }
            }
            REQ_IMPORT -> {
                val text = try {
                    contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                } catch (e: Exception) {
                    null
                }
                if (text != null && Backup.restore(this, text)) {
                    Reminders.scheduleAll(this)
                    ScheduleWidget.refresh(this)
                    Toast.makeText(this, "Копия загружена", Toast.LENGTH_LONG).show()
                    recreate()
                } else {
                    Toast.makeText(this, "Это не файл копии из этого приложения", Toast.LENGTH_LONG).show()
                }
            }
            REQ_FONT -> {
                if (Settings.saveFont(this, uri)) {
                    style.font = "custom"
                    changed(true)
                    rebuildPage(3) { buildStylePage() }
                } else {
                    Toast.makeText(this, "Не получилось открыть этот шрифт", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // ---------- страница 5: уроки и звонки ----------

    private fun buildEditPage(): ScrollView {
        dayFields.clear()
        val root = pageContent()

        root.addView(label("Уроки", 32f, Color.WHITE, true))
        root.addView(label("Расписание звонков и уроки по дням", 14f, soft), lp(2))

        val bellsCard = card()
        bellsCard.addView(label("Расписание звонков", 18f, Color.WHITE, true))
        bellsCard.addView(
            label("Одна строка: один урок, формат 8:00-8:40. Первая строка: 1-й урок.", 12f, soft),
            lp(4)
        )
        val bf = EditText(this).apply {
            setText(Settings.bellsText(this@MainActivity))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            gravity = Gravity.TOP
            minLines = 5
            textSize = 15f
            setTextColor(Color.WHITE)
            background = glass(14, 30)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        bellsField = bf
        bellsCard.addView(bf, lp(10))
        root.addView(bellsCard, lp(18))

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
            button("Сохранить", Color.argb(235, 255, 255, 255), Color.parseColor("#1B1F3B")) {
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
                rebuildPage(4) { buildEditPage() }
            },
            lp(8)
        )

        val bk = card()
        bk.addView(label("Резервная копия", 18f, Color.WHITE, true))
        bk.addView(
            label(
                "Расписание, звонки, домашка, календарь, напоминания, контрольные и оформление одним файлом. " +
                    "Фото на фоне и свой шрифт в копию не входят.",
                12f, soft
            ),
            lp(4)
        )
        bk.addView(
            button("Сохранить копию в файл", Color.argb(40, 255, 255, 255), Color.WHITE) { exportBackup() },
            lp(12)
        )
        bk.addView(
            button("Загрузить копию из файла", Color.argb(40, 255, 255, 255), Color.WHITE) {
                pickFile(REQ_IMPORT, "*/*")
            },
            lp(8)
        )
        root.addView(bk, lp(22))
        return scrollOf(root)
    }

    private fun exportBackup() {
        val i = Intent(Intent.ACTION_CREATE_DOCUMENT)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.type = "application/json"
        i.putExtra(Intent.EXTRA_TITLE, "raspisanie-backup.json")
        try {
            startActivityForResult(i, REQ_EXPORT)
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось открыть выбор места для файла", Toast.LENGTH_SHORT).show()
        }
    }

    // ---------- элементы настроек ----------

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
                        // неполный или неверный код: просто ждём дальше
                    }
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        box.addView(
            hex,
            LinearLayout.LayoutParams(dp(120), WRAP).apply { topMargin = dp(6) }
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
            for (pair in chips) pair.first.background = chipBg(pair.second.key == style.font)
        }

        val fonts = Settings.FONTS +
            (if (Settings.customFace != null) listOf(FontOption("custom", "Свой", "sans-serif")) else emptyList())
        for (f in fonts) {
            val tv = TextView(this).apply {
                text = f.title
                textSize = 15f
                setTextColor(Color.WHITE)
                typeface = if (f.key == "custom") Settings.customFace else Typeface.create(f.family, Typeface.NORMAL)
                setPadding(dp(14), dp(9), dp(14), dp(9))
                setOnClickListener {
                    style.font = f.key
                    paintSelection()
                    changed(true)
                }
            }
            chips.add(Pair(tv, f))
            row.addView(
                tv,
                LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(8) }
            )
        }
        paintSelection()
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        }
    }
}
package com.sasha.schedule

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.graphics.Color
import android.graphics.Rect
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import java.time.LocalDate
import java.time.YearMonth
import java.util.Calendar

class MainActivity : Activity() {

    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    private lateinit var style: Style
    private lateinit var backdrop: BackdropView
    private lateinit var host: FrameLayout
    private lateinit var tabBar: GlassTabBar
    private lateinit var homeBox: LinearLayout
    private lateinit var monthBox: LinearLayout

    private val pages = arrayOfNulls<ScrollView>(5)
    private var current = 0
    private var shownMonth: YearMonth = YearMonth.now()
    private var selDate: LocalDate = LocalDate.now()
    private var transition: ValueAnimator? = null

    private var remAfter = 1
    private var remDays = Reminders.ALL_DAYS
    private var remDraft = ""
    private lateinit var remBox: LinearLayout

    private val previews = mutableListOf<View>()
    private val dayFields = mutableListOf<EditText>()
    private var bellsField: EditText? = null

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            if (current == 0) fillHome()
            handler.postDelayed(this, 20_000)
        }
    }

    private val REQ_BG = 201
    private val REQ_FONT = 202
    private val REQ_EXPORT = 203
    private val REQ_IMPORT = 204

    private val soft = Color.parseColor("#C9CFE0")
    private val palette = listOf(
        "#FFFFFF", "#FFE9A8", "#FFC95C", "#FF9966", "#FF5E62", "#F06292", "#D45EC1", "#A18CD1",
        "#6FB1FC", "#4364F7", "#38F9D7", "#43E97B", "#11998E", "#3A3F4B", "#14161B", "#000000"
    )
    private val months = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        style = Settings.load(this)
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        if (current == 0) fillHome()
        if (current == 2) fillReminders()
        Reminders.scheduleAll(this)
        handler.removeCallbacks(tick)
        handler.postDelayed(tick, 20_000)
    }

    override fun onPause() {
        saveTexts()
        handler.removeCallbacks(tick)
        super.onPause()
    }

    // ---------- вспомогательные функции ----------

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun withAlpha(c: Int, a: Int): Int = (c and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)

    private fun dark(c: Int, f: Float) = Color.rgb(
        (Color.red(c) * f).toInt(),
        (Color.green(c) * f).toInt(),
        (Color.blue(c) * f).toInt()
    )

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    /** Текст выбранным пользователем шрифтом (для главного экрана). */
    private fun styled(value: String, size: Float, color: Int, lines: Int = 1) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            typeface = Settings.typeface(style.font, true)
            maxLines = lines
        }

    private fun lp(top: Int = 0) = LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(top) }

    private fun centered(top: Int) = LinearLayout.LayoutParams(WRAP, WRAP).apply {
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

    private fun pageContent(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(18), dp(16), dp(120))
    }

    private fun scrollOf(content: View): ScrollView = ScrollView(this).apply {
        isVerticalScrollBarEnabled = false
        setOnScrollChangeListener { _, _, _, _, _ -> refreshFrostNow() }
        addView(content)
    }

    private fun refreshFrostNow() {
        if (::tabBar.isInitialized) tabBar.refreshFrost()
    }

    private fun refreshFrostLater() {
        if (::tabBar.isInitialized) host.post { tabBar.refreshFrost() }
    }

    private fun hexOf(c: Int) = String.format("#%06X", c and 0xFFFFFF)

    private fun applyBars() {
        window.statusBarColor = dark(style.color1, 0.45f)
        window.navigationBarColor = dark(style.color2, 0.22f)
    }

    private fun changed(syncWidgets: Boolean) {
        Settings.save(this, style)
        backdrop.invalidate()
        applyBars()
        refreshFrostLater()
        previews.forEach { it.invalidate() }
        if (syncWidgets) ScheduleWidget.refresh(this)
    }

    /** Сохраняет тексты уроков и звонки. Возвращает число распознанных звонков. */
    private fun saveTexts(): Int {
        val bf = bellsField ?: return 0
        if (dayFields.size < 5) return 0
        for (d in 0..4) Schedule.saveText(this, d, dayFields[d].text.toString())
        Settings.saveBellsText(this, bf.text.toString())
        ScheduleWidget.refresh(this)
        Reminders.scheduleAll(this)
        return Settings.parseBells(bf.text.toString()).size
    }

    private fun minsText(m: Int): String {
        val h = m / 60
        val mm = m % 60
        return when {
            h > 0 && mm > 0 -> "$h ч $mm мин"
            h > 0 -> "$h ч"
            else -> "$mm мин"
        }
    }

    // ---------- каркас и переключение вкладок ----------

    private fun buildUi() {
        val rootFrame = FrameLayout(this)

        backdrop = BackdropView(this) { style }
        rootFrame.addView(backdrop, FrameLayout.LayoutParams(MATCH, MATCH))

        host = FrameLayout(this)
        rootFrame.addView(host, FrameLayout.LayoutParams(MATCH, MATCH))

        pages[0] = buildHomePage()
        pages[1] = buildMonthPage()
        pages[2] = buildRemindersPage()
        pages[3] = buildStylePage()
        pages[4] = buildEditPage()
        for (i in 0..4) {
            val p = pages[i]!!
            p.visibility = if (i == current) View.VISIBLE else View.GONE
            host.addView(p, FrameLayout.LayoutParams(MATCH, MATCH))
        }

        tabBar = GlassTabBar(
            this,
            listOf("Сегодня", "Месяц", "Перемены", "Вид", "Уроки"),
            listOf(backdrop, host),
            { dark(style.color2, 0.45f) }
        ) { switchTo(it) }
        val barLp = FrameLayout.LayoutParams(MATCH, dp(66)).apply {
            gravity = Gravity.BOTTOM
            setMargins(dp(18), 0, dp(18), dp(16))
        }
        rootFrame.addView(tabBar, barLp)

        // Когда открыта клавиатура, панель вкладок прячем, чтобы не закрывала поля ввода
        rootFrame.viewTreeObserver.addOnGlobalLayoutListener {
            val r = Rect()
            rootFrame.getWindowVisibleDisplayFrame(r)
            val screenH = rootFrame.rootView.height
            val keyboard = screenH > 0 && (screenH - r.bottom) > screenH * 0.15f
            tabBar.visibility = if (keyboard) View.GONE else View.VISIBLE
        }

        setContentView(rootFrame)
        applyBars()
    }

    private fun blur(v: View, radius: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (radius < 0.5f) {
                v.setRenderEffect(null)
            } else {
                v.setRenderEffect(RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP))
            }
        }
    }

    private fun resetPage(v: View) {
        v.alpha = 1f
        v.translationX = 0f
        v.scaleX = 1f
        v.scaleY = 1f
        blur(v, 0f)
    }

    /** Переключение вкладки: старая страница уходит с размытием, новая «проявляется» из размытия. */
    private fun switchTo(i: Int) {
        if (i == current) return
        transition?.end()
        if (current == 4) saveTexts()

        val from = pages[current]!!
        val to = pages[i]!!
        val dir = if (i > current) 1f else -1f
        current = i
        when (i) {
            0 -> fillHome()
            1 -> fillMonth()
            2 -> fillReminders()
        }

        val shift = 36f * resources.displayMetrics.density
        to.visibility = View.VISIBLE
        to.alpha = 0f

        val a = ValueAnimator.ofFloat(0f, 1f)
        a.duration = 440
        a.interpolator = DecelerateInterpolator(1.3f)
        a.addUpdateListener { va ->
            val f = va.animatedValue as Float
            from.alpha = (1f - f * 1.7f).coerceAtLeast(0f)
            from.translationX = -dir * shift * f
            from.scaleX = 1f - 0.05f * f
            from.scaleY = 1f - 0.05f * f
            blur(from, 24f * f)

            to.alpha = ((f - 0.1f) / 0.9f).coerceIn(0f, 1f)
            to.translationX = dir * shift * (1f - f)
            to.scaleX = 0.95f + 0.05f * f
            to.scaleY = 0.95f + 0.05f * f
            blur(to, 24f * (1f - f))
            refreshFrostNow()
        }
        a.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                from.visibility = View.GONE
                resetPage(from)
                resetPage(to)
                transition = null
                refreshFrostNow()
            }
        })
        transition = a
        a.start()
    }

    private fun rebuildPage(index: Int, builder: () -> ScrollView) {
        val old = pages[index]!!
        val y = old.scrollY
        val pos = host.indexOfChild(old)
        val fresh = builder()
        fresh.visibility = old.visibility
        host.removeViewAt(pos)
        host.addView(fresh, pos, FrameLayout.LayoutParams(MATCH, MATCH))
        pages[index] = fresh
        fresh.post { fresh.scrollTo(0, y) }
        refreshFrostLater()
    }

    // ---------- страница 1: сегодня ----------

    private fun buildHomePage(): ScrollView {
        homeBox = pageContent()
        fillHome()
        return scrollOf(homeBox)
    }

    private fun dateText(cal: Calendar): String =
        "${cal.get(Calendar.DAY_OF_MONTH)} ${months[cal.get(Calendar.MONTH)]}"

    private fun fillHome() {
        val box = homeBox
        box.removeAllViews()

        val cal = Calendar.getInstance()
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val todayIdx = Schedule.dayIndex(cal)
        val focus = Schedule.focusDate(this, cal)
        val focusDate = focus.first
        val focusDay = focusDate.dayOfWeek.value - 1
        val offset = focus.second
        val s = Schedule.compute(this, cal)

        // шапка: иконка и день недели
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = FrameLayout(this).apply { background = glass(15, 55) }
        logo.addView(TabIconView(this, 0), FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER))
        head.addView(logo, LinearLayout.LayoutParams(dp(48), dp(48)).apply { rightMargin = dp(14) })
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(label(Schedule.WEEK_NAMES[todayIdx], 32f, Color.WHITE, true))
        titles.addView(label(dateText(cal), 15f, soft))
        head.addView(titles)
        box.addView(head)

        // главная карточка: что сейчас или что дальше
        val a = (maxOf(style.glassAlpha, 55) * 255 / 100)
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(withAlpha(style.color1, a), withAlpha(style.color2, a))
            ).apply {
                cornerRadius = dp(maxOf(style.radiusDp, 18)).toFloat()
                setStroke(dp(1), Color.argb(120, 255, 255, 255))
            }
        }
        val cur = s.current
        hero.addView(styled(s.label, 12f, style.accentColor))
        hero.addView(styled(cur?.subject ?: "Уроков нет", 30f, style.textColor, 2), lp(4))
        if (cur != null) {
            hero.addView(styled(cur.timeText(), 36f, style.textColor), lp(2))
            val sub = if (offset == 0) {
                if (cur.start <= nowMin) "Идёт, до конца ${minsText(cur.end - nowMin)}"
                else "Начнётся через ${minsText(cur.start - nowMin)}"
            } else {
                "${s.dayLabel}, начало в ${cur.startText()}"
            }
            hero.addView(styled(sub, 15f, style.accentColor), lp(6))
        }
        box.addView(hero, lp(20))

        // список уроков дня
        val title = when (offset) {
            0 -> "Сегодня"
            1 -> "Завтра · ${Schedule.WEEK_NAMES[focusDay]}"
            else -> "${Schedule.WEEK_NAMES[focusDay]}, ${Schedule.dateLabel(focusDate)}"
        }
        box.addView(label(title, 19f, Color.WHITE, true), lp(24))
        val lessons = Schedule.lessonsOn(this, focusDate)
        if (lessons.isEmpty()) {
            box.addView(emptyNote(), lp(10))
        } else {
            for (i in lessons.indices) {
                val l = lessons[i]
                val state = when {
                    offset != 0 -> 0
                    l.end <= nowMin -> -1
                    l.start <= nowMin -> 1
                    else -> 0
                }
                box.addView(lessonRow(i + 1, l, state, focusDate), lp(8))
            }
            box.addView(label("Нажми на урок, чтобы записать домашку", 12f, soft), lp(10))
        }
        box.addView(
            button("Открыть электронный дневник", Color.argb(40, 255, 255, 255), Color.WHITE) {
                openJournal()
            },
            lp(18)
        )
        refreshFrostLater()
    }

    private fun emptyNote(): View =
        label("Уроков нет. Добавь их на вкладке «Уроки».", 14f, soft).apply {
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = glass(18, 30)
        }

    /** state: -1 — урок прошёл, 0 — обычный, 1 — идёт сейчас. */
    private fun lessonRow(num: Int, l: Lesson, state: Int, date: LocalDate): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(16), dp(12))
            background = if (state == 1) {
                GradientDrawable().apply {
                    setColor(Color.argb(75, 255, 255, 255))
                    cornerRadius = dp(18).toFloat()
                    setStroke(dp(2), style.accentColor)
                }
            } else {
                glass(18, 34)
            }
            alpha = if (state == -1) 0.5f else 1f
        }
        val badge = TextView(this).apply {
            text = num.toString()
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (state == 1) Color.parseColor("#1B1F3B") else Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(if (state == 1) style.accentColor else Color.argb(60, 255, 255, 255))
            }
        }
        row.addView(badge, LinearLayout.LayoutParams(dp(30), dp(30)).apply { rightMargin = dp(12) })
        val hw = Homework.get(this, date, l.subject)
        val middle = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        middle.addView(styled(l.subject, 17f, Color.WHITE, 2))
        if (hw.isNotEmpty()) {
            middle.addView(label("ДЗ: $hw", 13f, style.accentColor), lp(3))
        }
        row.addView(middle, LinearLayout.LayoutParams(0, WRAP, 1f))
        row.addView(
            label(l.timeText(), 14f, soft),
            LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dp(10) }
        )
        row.isClickable = true
        row.setOnClickListener { editHomework(date, l.subject) }
        return row
    }

    /** Окно, где записывается или стирается домашка по предмету. */
    private fun editHomework(date: LocalDate, subject: String) {
        val input = EditText(this).apply {
            setText(Homework.get(this@MainActivity, date, subject))
            hint = "Что задали"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = 2
            setPadding(dp(20), dp(12), dp(20), dp(12))
        }
        AlertDialog.Builder(this)
            .setTitle("Домашка: $subject, ${Schedule.dateLabel(date)}")
            .setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                Homework.set(this, date, subject, input.text.toString())
                refreshLessonPages()
            }
            .setNeutralButton("Сделано") { _, _ ->
                Homework.set(this, date, subject, "")
                refreshLessonPages()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun refreshLessonPages() {
        fillHome()
        fillMonth()
    }

    private fun openJournal() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://edu.rk.gov.ru/journal-app")))
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось открыть дневник", Toast.LENGTH_SHORT).show()
        }
    }

    // ---------- страница 2: месяц ----------

    private fun buildMonthPage(): ScrollView {
        monthBox = pageContent()
        val f = Schedule.focusDate(this).first
        selDate = f
        shownMonth = YearMonth.from(f)
        fillMonth()
        return scrollOf(monthBox)
    }

    private fun marksFor(ym: YearMonth): IntArray {
        val marks = IntArray(32)
        val hw = Homework.daysWithHomework(this, ym)
        for (day in 1..ym.lengthOfMonth()) {
            val date = ym.atDay(day)
            var m = 0
            if (Schedule.lessonsOn(this, date).isNotEmpty()) m = m or 1
            if (day in hw) m = m or 2
            if (Schedule.hasChange(this, date)) m = m or 4
            if (Exams.on(this, date).isNotEmpty()) m = m or 8
            marks[day] = m
        }
        return marks
    }

    private fun refreshAll() {
        fillHome()
        fillMonth()
        ScheduleWidget.refresh(this)
        Reminders.scheduleAll(this)
    }

    private fun navButton(text: String, onClick: () -> Unit): View =
        TextView(this).apply {
            this.text = text
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = chipBg(false)
            isClickable = true
            setOnClickListener { onClick() }
        }

    private fun fillMonth() {
        val box = monthBox
        box.removeAllViews()
        box.addView(label("Календарь", 32f, Color.WHITE, true))
        box.addView(label("Нажми на день: уроки, домашка, выходной или замена", 14f, soft), lp(2))

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        nav.addView(
            navButton("‹") {
                shownMonth = shownMonth.minusMonths(1)
                selDate = if (shownMonth == YearMonth.now()) LocalDate.now() else shownMonth.atDay(1)
                fillMonth()
            },
            LinearLayout.LayoutParams(dp(48), dp(44))
        )
        nav.addView(
            label(
                "${Schedule.MONTHS_NOM[shownMonth.monthValue - 1]} ${shownMonth.year}", 20f, Color.WHITE, true
            ).apply { gravity = Gravity.CENTER },
            LinearLayout.LayoutParams(0, WRAP, 1f)
        )
        nav.addView(
            navButton("›") {
                shownMonth = shownMonth.plusMonths(1)
                selDate = if (shownMonth == YearMonth.now()) LocalDate.now() else shownMonth.atDay(1)
                fillMonth()
            },
            LinearLayout.LayoutParams(dp(48), dp(44))
        )
        box.addView(nav, lp(18))

        val grid = MonthView(this, { style }) { date ->
            selDate = date
            fillMonth()
        }
        grid.month = shownMonth
        grid.selected = selDate
        grid.marks = marksFor(shownMonth)
        box.addView(grid, LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = dp(10) })

        // выбранный день
        val date = selDate
        val dow = date.dayOfWeek.value - 1
        box.addView(
            label("${Schedule.WEEK_NAMES[dow]}, ${Schedule.dateLabel(date)}", 19f, Color.WHITE, true), lp(18)
        )
        val lessons = Schedule.lessonsOn(this, date)
        val dayChanged = Schedule.hasChange(this, date)

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        if (dayChanged) {
            actions.addView(
                button("Как по расписанию", Color.argb(40, 255, 255, 255), Color.WHITE) {
                    Schedule.setOverride(this, date, null)
                    Schedule.setOff(this, date, false)
                    refreshAll()
                },
                LinearLayout.LayoutParams(0, WRAP, 1f).apply { rightMargin = dp(8) }
            )
        } else if (lessons.isNotEmpty()) {
            actions.addView(
                button("Сделать выходным", Color.argb(40, 255, 255, 255), Color.WHITE) {
                    Schedule.setOverride(this, date, null)
                    Schedule.setOff(this, date, true)
                    refreshAll()
                },
                LinearLayout.LayoutParams(0, WRAP, 1f).apply { rightMargin = dp(8) }
            )
        }
        actions.addView(
            button("Изменить уроки", Color.argb(40, 255, 255, 255), Color.WHITE) {
                editDayLessons(date)
            },
            LinearLayout.LayoutParams(0, WRAP, 1f)
        )
        box.addView(actions, lp(10))

        if (lessons.isEmpty()) {
            val note = label(
                if (Schedule.isOff(this, date)) "В этот день уроков нет (выходной или каникулы)."
                else "В этот день уроков нет.",
                14f, soft
            )
            note.setPadding(dp(16), dp(14), dp(16), dp(14))
            note.background = glass(18, 30)
            box.addView(note, lp(10))
        } else {
            for (i in lessons.indices) box.addView(lessonRow(i + 1, lessons[i], 0, date), lp(8))
            box.addView(label("Нажми на урок, чтобы записать домашку", 12f, soft), lp(10))
        }

        // каникулы
        val vac = card()
        vac.addView(label("Каникулы", 18f, Color.WHITE, true))
        vac.addView(label("В эти дни уроков нет, виджет и напоминания их пропускают", 12f, soft), lp(4))
        for (v in Schedule.vacations(this)) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(
                label("${Schedule.dateLabel(v.first)} – ${Schedule.dateLabel(v.second)}", 15f, Color.WHITE),
                LinearLayout.LayoutParams(0, WRAP, 1f)
            )
            row.addView(
                label("✕", 18f, soft, true).apply {
                    setPadding(dp(12), dp(6), dp(12), dp(6))
                    setOnClickListener {
                        Schedule.removeVacation(this@MainActivity, v.first, v.second)
                        refreshAll()
                    }
                }
            )
            vac.addView(row, lp(8))
        }
        vac.addView(
            button("Добавить каникулы", Color.argb(40, 255, 255, 255), Color.WHITE) { pickVacation() },
            lp(12)
        )
        box.addView(vac, lp(22))

        // контрольные
        val ex = card()
        ex.addView(label("Контрольные", 18f, Color.WHITE, true))
        ex.addView(
            label("Дата и предмет: в виджете появится обратный отсчёт, накануне придёт напоминание", 12f, soft),
            lp(4)
        )
        val todayDate = LocalDate.now()
        for (e in Exams.all(this).filter { !it.date.isBefore(todayDate) }) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            row.addView(
                label(Schedule.dateLabel(e.date) + " · " + e.subject, 15f, Color.WHITE),
                LinearLayout.LayoutParams(0, WRAP, 1f)
            )
            row.addView(
                label("✕", 18f, soft, true).apply {
                    setPadding(dp(12), dp(6), dp(12), dp(6))
                    setOnClickListener {
                        Exams.remove(this@MainActivity, e)
                        refreshAll()
                    }
                }
            )
            ex.addView(row, lp(8))
        }
        ex.addView(
            button("Добавить контрольную", Color.argb(40, 255, 255, 255), Color.WHITE) { pickExam() },
            lp(12)
        )
        box.addView(ex, lp(14))
        refreshFrostLater()
    }

    /** Меняет уроки только на один день. Пустой список делает день выходным. */
    private fun editDayLessons(date: LocalDate) {
        val current = Schedule.lessonsOn(this, date).joinToString("\n") { it.subject }
        val input = EditText(this).apply {
            setText(current)
            hint = "Один урок на строку"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            gravity = Gravity.TOP
            minLines = 6
            setPadding(dp(20), dp(12), dp(20), dp(12))
        }
        AlertDialog.Builder(this)
            .setTitle("Уроки: ${Schedule.dateLabel(date)}")
            .setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                val text = input.text.toString()
                if (text.isBlank()) {
                    Schedule.setOverride(this, date, null)
                    Schedule.setOff(this, date, true)
                } else {
                    Schedule.setOff(this, date, false)
                    Schedule.setOverride(this, date, text)
                }
                refreshAll()
            }
            .setNeutralButton("Как по расписанию") { _, _ ->
                Schedule.setOverride(this, date, null)
                Schedule.setOff(this, date, false)
                refreshAll()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    /** Выбор даты и предмета контрольной. */
    private fun pickExam() {
        val d = selDate
        DatePickerDialog(
            this,
            { _, y, m, day ->
                val date = LocalDate.of(y, m + 1, day)
                val input = EditText(this).apply {
                    setText(Schedule.lessonsOn(this@MainActivity, date).firstOrNull()?.subject ?: "")
                    hint = "Предмет"
                    setSingleLine(true)
                    setPadding(dp(20), dp(12), dp(20), dp(12))
                }
                AlertDialog.Builder(this)
                    .setTitle("Контрольная: " + Schedule.dateLabel(date))
                    .setView(input)
                    .setPositiveButton("Добавить") { _, _ ->
                        val t = input.text.toString().trim()
                        if (t.isNotEmpty()) {
                            Exams.add(this, date, t)
                            refreshAll()
                        }
                    }
                    .setNegativeButton("Отмена", null)
                    .show()
            },
            d.year, d.monthValue - 1, d.dayOfMonth
        ).apply { setTitle("Дата контрольной") }.show()
    }

    /** Два выбора даты подряд: первый и последний день каникул. */
    private fun pickVacation() {
        val d = selDate
        DatePickerDialog(
            this,
            { _, y, m, day ->
                val start = LocalDate.of(y, m + 1, day)
                DatePickerDialog(
                    this,
                    { _, y2, m2, day2 ->
                        Schedule.addVacation(this, start, LocalDate.of(y2, m2 + 1, day2))
                        refreshAll()
                    },
                    y, m, day
                ).apply { setTitle("Последний день каникул") }.show()
            },
            d.year, d.monthValue - 1, d.dayOfMonth
        ).apply { setTitle("Первый день каникул") }.show()
    }

    // ---------- страница 3: перемены (напоминания) ----------

    private fun buildRemindersPage(): ScrollView {
        remBox = pageContent()
        fillReminders()
        return scrollOf(remBox)
    }

    private fun chipBg(selected: Boolean) = GradientDrawable().apply {
        setColor(Color.argb(if (selected) 110 else 30, 255, 255, 255))
        cornerRadius = dp(16).toFloat()
        setStroke(dp(1), Color.argb(if (selected) 210 else 60, 255, 255, 255))
    }

    private fun needsExactAlarm(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return !am.canScheduleExactAlarms()
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
        }
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val i = Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                i.data = Uri.parse("package:$packageName")
                startActivity(i)
            } catch (e: Exception) {
                Toast.makeText(this, "Открой настройки телефона и разреши будильники и напоминания", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun fillReminders() {
        val box = remBox
        box.removeAllViews()

        box.addView(label("Перемены", 32f, Color.WHITE, true))
        box.addView(label("Напомню сообщением, когда закончится выбранный урок", 14f, soft), lp(2))

        if (needsExactAlarm()) {
            val warn = card()
            warn.addView(label("Нужно разрешение", 16f, style.accentColor, true))
            warn.addView(
                label("Чтобы сообщение приходило точно в срок, разреши «Будильники и напоминания».", 13f, soft),
                lp(4)
            )
            warn.addView(
                button("Разрешить", Color.argb(235, 255, 255, 255), Color.parseColor("#1B1F3B")) {
                    openExactAlarmSettings()
                },
                lp(10)
            )
            box.addView(warn, lp(16))
        }

        val bells = Settings.bells(this)
        val count = if (bells.isEmpty()) 1 else bells.size
        if (remAfter > count) remAfter = count

        val form = card()
        form.addView(label("Новое напоминание", 18f, Color.WHITE, true))

        form.addView(label("Перемена после урока", 13f, soft), lp(12))
        val lessonRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (n in 1..count) {
            val sel = n == remAfter
            val chip = TextView(this).apply {
                text = n.toString()
                textSize = 16f
                gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (sel) Color.WHITE else soft)
                background = chipBg(sel)
                setOnClickListener {
                    remAfter = n
                    fillReminders()
                }
            }
            lessonRow.addView(
                chip,
                LinearLayout.LayoutParams(dp(44), dp(44)).apply { rightMargin = dp(8) }
            )
        }
        form.addView(
            HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                addView(lessonRow)
            },
            lp(6)
        )
        if (bells.isNotEmpty()) {
            val m = bells[remAfter - 1].second
            form.addView(label("Сообщение придёт в ${Reminders.fmt(m)}", 12f, soft), lp(6))
        }

        form.addView(label("Дни", 13f, soft), lp(12))
        val dayRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val shortNames = listOf("Пн", "Вт", "Ср", "Чт", "Пт")
        for (i in 0..4) {
            val on = (remDays and (1 shl i)) != 0
            val chip = TextView(this).apply {
                text = shortNames[i]
                textSize = 15f
                gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (on) Color.WHITE else soft)
                setPadding(0, dp(10), 0, dp(10))
                background = chipBg(on)
                setOnClickListener {
                    val next = remDays xor (1 shl i)
                    if (next != 0) {
                        remDays = next
                        fillReminders()
                    }
                }
            }
            dayRow.addView(
                chip,
                LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (i < 4) rightMargin = dp(8) }
            )
        }
        form.addView(dayRow, lp(6))

        form.addView(label("Текст сообщения", 13f, soft), lp(12))
        val input = EditText(this).apply {
            setText(remDraft)
            hint = "Например: Купить булочку"
            setHintTextColor(Color.argb(120, 255, 255, 255))
            textSize = 15f
            setTextColor(Color.WHITE)
            setSingleLine(true)
            background = glass(14, 30)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            doAfterTextChanged { remDraft = it?.toString().orEmpty() }
        }
        form.addView(input, lp(6))

        form.addView(
            button("Добавить", Color.argb(235, 255, 255, 255), Color.parseColor("#1B1F3B")) {
                val all = Reminders.load(this)
                val text = remDraft.trim().ifEmpty { "Перемена" }
                val r = Reminder(Reminders.newId(all), remDays, remAfter, text, true)
                Reminders.save(this, all + r)
                Reminders.schedule(this, r)
                remDraft = ""
                askNotificationPermission()
                fillReminders()
            },
            lp(14)
        )
        box.addView(form, lp(16))

        val list = Reminders.load(this)
        box.addView(label("Мои напоминания", 19f, Color.WHITE, true), lp(24))
        if (list.isEmpty()) {
            val hintView = label("Пока пусто. Добавь первое выше.", 14f, soft)
            hintView.setPadding(dp(16), dp(14), dp(16), dp(14))
            hintView.background = glass(18, 30)
            box.addView(hintView, lp(10))
        } else {
            for (r in list) box.addView(reminderRow(r), lp(8))
        }

        val evening = card()
        evening.addView(label("Вечером: домашка на завтра", 18f, Color.WHITE, true))
        evening.addView(
            label("В выбранное время придёт список домашки на ближайший учебный день", 12f, soft),
            lp(4)
        )
        val evRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val evMin = Evening.minutes(this)
        evRow.addView(
            label("Время: ${Reminders.fmt(evMin)}", 16f, Color.WHITE, true).apply {
                setPadding(dp(14), dp(10), dp(14), dp(10))
                background = chipBg(false)
                setOnClickListener {
                    TimePickerDialog(
                        this@MainActivity,
                        { _, h, m ->
                            Evening.setTime(this@MainActivity, h * 60 + m)
                            fillReminders()
                        },
                        evMin / 60, evMin % 60, true
                    ).show()
                }
            },
            LinearLayout.LayoutParams(0, WRAP, 1f)
        )
        evRow.addView(
            Switch(this).apply {
                isChecked = Evening.enabled(this@MainActivity)
                setOnCheckedChangeListener { _, on ->
                    Evening.setEnabled(this@MainActivity, on)
                    if (on) askNotificationPermission()
                }
            }
        )
        evening.addView(evRow, lp(12))
        box.addView(evening, lp(22))

        box.addView(
            button("Проверить уведомление", Color.TRANSPARENT, soft) {
                askNotificationPermission()
                Reminders.notifyTest(this)
            },
            lp(14)
        )
        refreshFrostLater()
    }

    private fun reminderRow(r: Reminder): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(10), dp(12))
            background = glass(18, 34)
        }
        val bells = Settings.bells(this)
        val idx = r.afterLesson - 1
        val whenText = if (idx in bells.indices) Reminders.fmt(bells[idx].second) else "—"

        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(label(r.text, 16f, Color.WHITE, true))
        texts.addView(
            label("После ${r.afterLesson}-го урока · $whenText · ${Reminders.daysText(r.days)}", 12f, soft),
            lp(2)
        )
        row.addView(texts, LinearLayout.LayoutParams(0, WRAP, 1f))

        val sw = Switch(this).apply {
            isChecked = r.enabled
            setOnCheckedChangeListener { _, on ->
                val all = Reminders.load(this@MainActivity)
                val updated = all.map { if (it.id == r.id) it.copy(enabled = on) else it }
                Reminders.save(this@MainActivity, updated)
                updated.firstOrNull { it.id == r.id }?.let { Reminders.schedule(this@MainActivity, it) }
                if (on) askNotificationPermission()
            }
        }
        row.addView(sw, LinearLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = dp(8) })

        val del = label("✕", 18f, soft, true).apply {
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setOnClickListener {
                Reminders.cancel(this@MainActivity, r.id)
                Reminders.save(this@MainActivity, Reminders.load(this@MainActivity).filter { it.id != r.id })
                fillReminders()
            }
        }
        row.addView(del)
        return row
    }

    // ---------- страница 4: вид ----------

    private fun buildStylePage(): ScrollView {
        previews.clear()
        val root = pageContent()

        root.addView(label("Вид", 32f, Color.WHITE, true))
        root.addView(label("Так будет выглядеть виджет на рабочем столе", 14f, soft), lp(2))

        // предпросмотр на «обоях»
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
        addPreview("СРЕДНИЙ  4×2", 330, 120)
        addPreview("ПОЛОСКА  4×1", 330, 70)
        addPreview("БОЛЬШОЙ  4×4", 330, 280)
        root.addView(stage, lp(18))
        root.addView(
            label("Виджет можно растягивать на рабочем столе, раскладка подстроится сама.", 12f, soft),
            lp(8)
        )

        root.addView(buildConstructorCard(), lp(18))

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
                    style = p.style.copy(
                        font = style.font, useBg = style.useBg, bgDim = style.bgDim, textScale = style.textScale,
                        look = if (style.look == 2) 2 else p.style.look, blocks = style.blocks
                    )
                    changed(true)
                    rebuildPage(3) { buildStylePage() }
                }
            }
            presetRow.addView(
                chip,
                LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(8) }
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
        look.addView(slider("Размер текста в виджете", 80, 180, style.textScale, "%") { style.textScale = it }, lp(10))

        look.addView(label("Шрифт", 13f, soft), lp(14))
        look.addView(fontChips(), lp(6))

        look.addView(
            button("Сбросить оформление", Color.TRANSPARENT, soft) {
                Settings.resetStyle(this)
                style = Settings.load(this)
                changed(true)
                rebuildPage(3) { buildStylePage() }
            },
            lp(10)
        )
        root.addView(look, lp(18))
        root.addView(buildExtraCard(), lp(14))
        return scrollOf(root)
    }

    /** Конструктор виджета: макеты, перетаскивание блоков, включение, размер и цвет каждого блока. */
    private fun buildConstructorCard(): View {
        val cc = card()
        cc.addView(label("Конструктор виджета", 18f, Color.WHITE, true))
        cc.addView(
            label("Выбери макет, потом двигай блоки пальцем на превью и включай только нужное", 12f, soft),
            lp(4)
        )

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val current = Blocks.currentLayout(this)
        for (i in Blocks.LAYOUTS.indices) {
            val name = Blocks.LAYOUTS[i]
            val sel = style.look == 2 && current == name
            val chip = TextView(this).apply {
                text = name
                textSize = 14f
                gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (sel) Color.WHITE else soft)
                setPadding(0, dp(10), 0, dp(10))
                background = chipBg(sel)
                setOnClickListener {
                    Blocks.setLayout(this@MainActivity, name)
                    style.look = 2
                    style.blocks = Blocks.load(this@MainActivity)
                    changed(true)
                    rebuildPage(3) { buildStylePage() }
                }
            }
            row.addView(
                chip,
                LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (i < Blocks.LAYOUTS.size - 1) rightMargin = dp(6) }
            )
        }
        cc.addView(row, lp(10))

        val stage = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#355C7D"), Color.parseColor("#6C5B7B"), Color.parseColor("#C06C84"))
            ).apply { cornerRadius = dp(22).toFloat() }
        }
        val editor = BlockEditor(this, { style }) { sync -> changed(sync) }
        previews.add(editor)
        stage.addView(editor, LinearLayout.LayoutParams(MATCH, WRAP))
        cc.addView(stage, lp(12))

        val selLabel = label("Нажми на блок, чтобы выбрать его", 12f, soft)
        editor.onSelect = { id ->
            selLabel.text = if (id == null) "Нажми на блок, чтобы выбрать его"
            else "Выбран блок: " + (Blocks.TITLES[id] ?: id) + ". Стрелками можно сдвинуть точнее."
        }
        cc.addView(selLabel, lp(8))
        val arrows = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val moves = listOf(Triple("◀", -1, 0), Triple("▲", 0, -1), Triple("▼", 0, 1), Triple("▶", 1, 0))
        for (i in moves.indices) {
            val mv = moves[i]
            arrows.addView(
                button(mv.first, Color.argb(40, 255, 255, 255), Color.WHITE) {
                    if (!editor.nudge(mv.second * 0.015f, mv.third * 0.015f)) {
                        Toast.makeText(this, "Сначала нажми на блок в превью", Toast.LENGTH_SHORT).show()
                    }
                },
                LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (i < moves.size - 1) rightMargin = dp(6) }
            )
        }
        cc.addView(arrows, lp(8))
        cc.addView(
            label(
                if (style.look == 2) "Зажми блок и перетащи. Выключенные блоки не показываются."
                else "Выбери макет выше, чтобы включить конструктор.",
                12f, soft
            ),
            lp(6)
        )

        for (id in Blocks.IDS) cc.addView(blockControl(id), lp(10))
        return cc
    }

    private fun blockControl(id: String): View {
        val b = style.blocks[id] ?: return View(this)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glass(14, 26)
            setPadding(dp(12), dp(8), dp(12), dp(10))
        }
        val more = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (b.on) View.VISIBLE else View.GONE
        }

        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(
            label(Blocks.TITLES[id] ?: id, 15f, Color.WHITE, true),
            LinearLayout.LayoutParams(0, WRAP, 1f)
        )
        head.addView(
            Switch(this).apply {
                isChecked = b.on
                setOnCheckedChangeListener { _, on ->
                    b.on = on
                    style.look = 2
                    more.visibility = if (on) View.VISIBLE else View.GONE
                    changed(true)
                }
            }
        )
        box.addView(head)

        // размер блока
        val sizeNames = listOf("Мелко", "Средне", "Крупно")
        val sizeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val chips = mutableListOf<TextView>()
        for (i in sizeNames.indices) {
            val chip = TextView(this).apply {
                text = sizeNames[i]
                textSize = 13f
                gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                setPadding(0, dp(8), 0, dp(8))
            }
            chips.add(chip)
            sizeRow.addView(
                chip,
                LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (i < sizeNames.size - 1) rightMargin = dp(6) }
            )
        }
        fun paintChips() {
            for (i in chips.indices) {
                val sel = b.size == i
                chips[i].background = chipBg(sel)
                chips[i].setTextColor(if (sel) Color.WHITE else soft)
            }
        }
        for (i in chips.indices) {
            chips[i].setOnClickListener {
                b.size = i
                style.look = 2
                paintChips()
                changed(true)
            }
        }
        paintChips()
        more.addView(sizeRow, lp(10))

        // цвет блока: первый кружок — «авто»
        val swatches = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val auto = TextView(this).apply {
            text = "авто"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(40, 255, 255, 255))
                setStroke(dp(1), Color.argb(150, 255, 255, 255))
            }
            setOnClickListener {
                b.color = 0
                style.look = 2
                changed(true)
            }
        }
        swatches.addView(auto, LinearLayout.LayoutParams(dp(36), dp(36)).apply { rightMargin = dp(8) })
        for (code in palette) {
            val col = Color.parseColor(code)
            val sw = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(col)
                    setStroke(dp(1), Color.argb(150, 255, 255, 255))
                }
                setOnClickListener {
                    b.color = col
                    style.look = 2
                    changed(true)
                }
            }
            swatches.addView(sw, LinearLayout.LayoutParams(dp(32), dp(32)).apply { rightMargin = dp(8) })
        }
        more.addView(
            HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                addView(swatches)
            },
            lp(10)
        )
        box.addView(more)
        return box
    }

    /** Стиль виджета, фото на фоне и свой шрифт. */
    private fun buildExtraCard(): View {
        val extra = card()
        extra.addView(label("Стиль, фон и шрифт", 18f, Color.WHITE, true))

        extra.addView(label("Стиль виджета", 13f, soft), lp(12))
        val looks = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val names = listOf("Стекло", "Тёмный", "Конструктор")
        for (i in names.indices) {
            val sel = style.look == i
            val chip = TextView(this).apply {
                text = names[i]
                textSize = 15f
                gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (sel) Color.WHITE else soft)
                setPadding(0, dp(11), 0, dp(11))
                background = chipBg(sel)
                setOnClickListener {
                    style.look = i
                    changed(true)
                    rebuildPage(3) { buildStylePage() }
                }
            }
            looks.addView(
                chip,
                LinearLayout.LayoutParams(0, WRAP, 1f).apply { if (i < names.size - 1) rightMargin = dp(8) }
            )
        }
        extra.addView(looks, lp(6))

        extra.addView(label("Фото на фон (в приложении и в виджете)", 13f, soft), lp(16))
        val photoRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        photoRow.addView(
            button("Выбрать фото", Color.argb(235, 255, 255, 255), Color.parseColor("#1B1F3B")) {
                pickFile(REQ_BG, "image/*")
            },
            LinearLayout.LayoutParams(0, WRAP, 1f).apply { rightMargin = dp(8) }
        )
        photoRow.addView(
            button("Убрать", Color.argb(40, 255, 255, 255), Color.WHITE) {
                Settings.clearBackground(this)
                style.useBg = false
                changed(true)
                rebuildPage(3) { buildStylePage() }
            },
            LinearLayout.LayoutParams(0, WRAP, 1f)
        )
        extra.addView(photoRow, lp(6))
        if (style.useBg && Settings.bgBitmap != null) {
            extra.addView(slider("Затемнение фото", 0, 85, style.bgDim, "%") { style.bgDim = it }, lp(12))
        }

        extra.addView(label("Свой шрифт (файл .ttf или .otf из памяти телефона)", 13f, soft), lp(16))
        val fontRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fontRow.addView(
            button("Выбрать шрифт", Color.argb(235, 255, 255, 255), Color.parseColor("#1B1F3B")) {
                pickFile(REQ_FONT, "*/*")
            },
            LinearLayout.LayoutParams(0, WRAP, 1f).apply { rightMargin = dp(8) }
        )
        fontRow.addView(
            button("Убрать", Color.argb(40, 255, 255, 255), Color.WHITE) {
                Settings.clearFont(this)
                if (style.font == "custom") style.font = "normal"
                changed(true)
                rebuildPage(3) { buildStylePage() }
            },
            LinearLayout.LayoutParams(0, WRAP, 1f)
        )
        extra.addView(fontRow, lp(6))
        return extra
    }

    private fun pickFile(code: Int, type: String) {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.type = type
        try {
            startActivityForResult(i, code)
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось открыть выбор файла", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            REQ_BG -> {
                if (Settings.saveBackground(this, uri)) {
                    style.useBg = true
                    changed(true)
                    rebuildPage(3) { buildStylePage() }
                } else {
                    Toast.makeText(this, "Не получилось открыть это фото", Toast.LENGTH_LONG).show()
                }
            }
            REQ_EXPORT -> {
                try {
                    contentResolver.openOutputStream(uri)?.use {
                        it.write(Backup.dump(this).toByteArray(Charsets.UTF_8))
                    }
                    Toast.makeText(this, "Копия сохранена", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    Toast.makeText(this, "Не получилось сохранить файл", Toast.LENGTH_LONG).show()
                }
            }
            REQ_IMPORT -> {
                val text = try {
                    contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                } catch (e: Exception) {
                    null
                }
                if (text != null && Backup.restore(this, text)) {
                    Reminders.scheduleAll(this)
                    ScheduleWidget.refresh(this)
                    Toast.makeText(this, "Копия загружена", Toast.LENGTH_LONG).show()
                    recreate()
                } else {
                    Toast.makeText(this, "Это не файл копии из этого приложения", Toast.LENGTH_LONG).show()
                }
            }
            REQ_FONT -> {
                if (Settings.saveFont(this, uri)) {
                    style.font = "custom"
                    changed(true)
                    rebuildPage(3) { buildStylePage() }
                } else {
                    Toast.makeText(this, "Не получилось открыть этот шрифт", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // ---------- страница 5: уроки и звонки ----------

    private fun buildEditPage(): ScrollView {
        dayFields.clear()
        val root = pageContent()

        root.addView(label("Уроки", 32f, Color.WHITE, true))
        root.addView(label("Расписание звонков и уроки по дням", 14f, soft), lp(2))

        val bellsCard = card()
        bellsCard.addView(label("Расписание звонков", 18f, Color.WHITE, true))
        bellsCard.addView(
            label("Одна строка: один урок, формат 8:00-8:40. Первая строка: 1-й урок.", 12f, soft),
            lp(4)
        )
        val bf = EditText(this).apply {
            setText(Settings.bellsText(this@MainActivity))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            gravity = Gravity.TOP
            minLines = 5
            textSize = 15f
            setTextColor(Color.WHITE)
            background = glass(14, 30)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        bellsField = bf
        bellsCard.addView(bf, lp(10))
        root.addView(bellsCard, lp(18))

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
            button("Сохранить", Color.argb(235, 255, 255, 255), Color.parseColor("#1B1F3B")) {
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
                rebuildPage(4) { buildEditPage() }
            },
            lp(8)
        )

        val bk = card()
        bk.addView(label("Резервная копия", 18f, Color.WHITE, true))
        bk.addView(
            label(
                "Расписание, звонки, домашка, календарь, напоминания, контрольные и оформление одним файлом. " +
                    "Фото на фоне и свой шрифт в копию не входят.",
                12f, soft
            ),
            lp(4)
        )
        bk.addView(
            button("Сохранить копию в файл", Color.argb(40, 255, 255, 255), Color.WHITE) { exportBackup() },
            lp(12)
        )
        bk.addView(
            button("Загрузить копию из файла", Color.argb(40, 255, 255, 255), Color.WHITE) {
                pickFile(REQ_IMPORT, "*/*")
            },
            lp(8)
        )
        root.addView(bk, lp(22))
        return scrollOf(root)
    }

    private fun exportBackup() {
        val i = Intent(Intent.ACTION_CREATE_DOCUMENT)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.type = "application/json"
        i.putExtra(Intent.EXTRA_TITLE, "raspisanie-backup.json")
        try {
            startActivityForResult(i, REQ_EXPORT)
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось открыть выбор места для файла", Toast.LENGTH_SHORT).show()
        }
    }

    // ---------- элементы настроек ----------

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
                        // неполный или неверный код: просто ждём дальше
                    }
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        box.addView(
            hex,
            LinearLayout.LayoutParams(dp(120), WRAP).apply { topMargin = dp(6) }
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
            for (pair in chips) pair.first.background = chipBg(pair.second.key == style.font)
        }

        val fonts = Settings.FONTS +
            (if (Settings.customFace != null) listOf(FontOption("custom", "Свой", "sans-serif")) else emptyList())
        for (f in fonts) {
            val tv = TextView(this).apply {
                text = f.title
                textSize = 15f
                setTextColor(Color.WHITE)
                typeface = if (f.key == "custom") Settings.customFace else Typeface.create(f.family, Typeface.NORMAL)
                setPadding(dp(14), dp(9), dp(14), dp(9))
                setOnClickListener {
                    style.font = f.key
                    paintSelection()
                    changed(true)
                }
            }
            chips.add(Pair(tv, f))
            row.addView(
                tv,
                LinearLayout.LayoutParams(WRAP, WRAP).apply { rightMargin = dp(8) }
            )
        }
        paintSelection()
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        }
    }
}
