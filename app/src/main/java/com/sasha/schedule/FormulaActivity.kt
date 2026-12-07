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
import android.text.method.DigitsKeyListener
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.math.BigDecimal
import java.math.MathContext
class FormulaActivity : Activity() {
private class Alt(val name: String, val num: String, val den: String = "1")
private val units: Map<String, List<Alt>> = mapOf(
"кг" to listOf(Alt("г", "1", "1000"), Alt("т", "1000"), Alt("мг", "1", "1000000")),
"м" to listOf(Alt("см", "1", "100"), Alt("мм", "1", "1000"), Alt("км", "1000"), Alt("дм", "1", "10")),
"с" to listOf(Alt("мин", "60"), Alt("ч", "3600"), Alt("мс", "1", "1000")),
"м/с" to listOf(Alt("км/ч", "5", "18")),
"Н" to listOf(Alt("кН", "1000"), Alt("мН", "1", "1000")),
"Дж" to listOf(Alt("кДж", "1000"), Alt("МДж", "1000000")),
"Вт" to listOf(Alt("кВт", "1000"), Alt("МВт", "1000000")),
"Па" to listOf(Alt("кПа", "1000"), Alt("МПа", "1000000"), Alt("гПа", "100")),
"м²" to listOf(Alt("см²", "1", "10000")),
"м³" to listOf(Alt("л", "1", "1000"), Alt("см³", "1", "1000000")),
"А" to listOf(Alt("мА", "1", "1000")),
"В" to listOf(Alt("кВ", "1000"), Alt("мВ", "1", "1000")),
"Ом" to listOf(Alt("кОм", "1000"), Alt("МОм", "1000000")),
"Кл" to listOf(Alt("мКл", "1", "1000"), Alt("мкКл", "1", "1000000"), Alt("нКл", "1", "1000000000")),
"Ф" to listOf(Alt("мкФ", "1", "1000000"), Alt("нФ", "1", "1000000000"), Alt("пФ", "1", "1000000000000")),
"Гц" to listOf(Alt("кГц", "1000"), Alt("МГц", "1000000")),
"Гн" to listOf(Alt("мГн", "1", "1000")),
"Тл" to listOf(Alt("мТл", "1", "1000"))
)
private lateinit var style: Style
private lateinit var searchBox: LinearLayout
private lateinit var listBox: LinearLayout
private lateinit var formBox: LinearLayout
private lateinit var scrollRef: ScrollView
private lateinit var search: EditText
private val infos: List<Physics.Info> by lazy { Physics.infos() }
private var current: Physics.Info? = null
private var target = ""
private val fields = LinkedHashMap<String, EditText>()
private val chips = LinkedHashMap<String, TextView>()
private val unitViews = LinkedHashMap<String, TextView>()
private val unitPick = HashMap<String, Int>()
private var resultBox: LinearLayout? = null
private val prefs by lazy { getSharedPreferences("solver", Context.MODE_PRIVATE) }
private var gTen = true
private var decimals = 2
private var subject = "Физика"
private var lenUnit = "см"
private val siOf = HashMap<String, String>()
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
gTen = prefs.getBoolean("g10", true)
decimals = prefs.getInt("dec", 2)
Physics.setG(if (gTen) "10" else "9.8")
val soft = Color.argb(190, 255, 255, 255)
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
col.addView(button("← Назад", Color.argb(40, 255, 255, 255)) { goBack() }, lp())
col.addView(label("Физика по формуле", 24f, Color.WHITE, true), lp(16))
col.addView(
label("Найди формулу, отметь, что нужно найти, и впиши известные величины.", 14f, soft),
lp(6)
)
col.addView(chipRowView("Предмет", listOf("Физика", "Геометрия", "Химия"), { listOf("Физика", "Геометрия", "Химия").indexOf(subject) }) { i ->
subject = listOf("Физика", "Геометрия", "Химия")[i]
fillList(search.text.toString())
}, lp(14))
col.addView(button("📖 Подсказки: обозначения, sin cos tg ctg, формулы", Color.argb(90, 255, 255, 255)) { startActivity(android.content.Intent(this, HintsActivity::class.java).putExtra("group", subject)) }, lp(10))
col.addView(button("📐 Геометрия по условию: вписать задачу и получить чертёж", Color.argb(90, 255, 255, 255)) { startActivity(android.content.Intent(this, GeoActivity::class.java)) }, lp(8))
col.addView(settingsCard(), lp(14))
searchBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
search = EditText(this).apply {
hint = "Поиск: «сила», «F», «m·a», «давление»…"
setHintTextColor(Color.argb(140, 255, 255, 255))
setTextColor(Color.WHITE)
textSize = 16f
setSingleLine(true)
setPadding(dp(14), dp(12), dp(14), dp(12))
background = glass(16, 28)
addTextChangedListener(object : TextWatcher {
override fun afterTextChanged(s: Editable?) = fillList(s?.toString() ?: "")
override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
})
}
searchBox.addView(search, lp())
listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
searchBox.addView(listBox, lp(10))
col.addView(searchBox, lp(14))
formBox = LinearLayout(this).apply {
orientation = LinearLayout.VERTICAL
visibility = View.GONE
}
col.addView(formBox, lp(14))
fillList("")
}
private fun chipRowView(title: String, options: List<String>, selected: () -> Int, onPick: (Int) -> Unit): View {
val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
wrap.addView(label(title, 13f, Color.argb(190, 255, 255, 255)), lp())
val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
val views = ArrayList<TextView>()
fun paint() {
for ((i, tv) in views.withIndex()) tv.background = GradientDrawable().apply {
setColor(if (i == selected()) Color.argb(150, 60, 200, 110) else Color.argb(40, 255, 255, 255))
cornerRadius = dp(14).toFloat()
}
}
for ((i, o) in options.withIndex()) {
val tv = TextView(this).apply {
text = o
textSize = 13f
setTextColor(Color.WHITE)
setPadding(dp(12), dp(7), dp(12), dp(7))
isClickable = true
setOnClickListener { onPick(i); paint() }
}
views.add(tv)
row.addView(tv, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(6) })
}
paint()
wrap.addView(row, lp(4))
return wrap
}
private fun settingsCard(): View {
val c = card()
c.addView(chipRowView("Ускорение свободного падения g", listOf("g = 10", "g = 9,8"), { if (gTen) 0 else 1 }) { i ->
gTen = i == 0
prefs.edit().putBoolean("g10", gTen).apply()
Physics.setG(if (gTen) "10" else "9.8")
fields["g"]?.setText(if (gTen) "10" else "9.8")
}, lp())
val decs = listOf(-1, 0, 1, 2, 3)
c.addView(chipRowView("Округление ответа (знаков после запятой)", listOf("как есть", "0", "1", "2", "3"), { decs.indexOf(decimals).coerceAtLeast(0) }) { i ->
decimals = decs[i]
prefs.edit().putInt("dec", decimals).apply()
}, lp(10))
return c
}
private fun goBack() {
if (current != null) {
current = null
formBox.visibility = View.GONE
searchBox.visibility = View.VISIBLE
scrollRef.scrollTo(0, 0)
} else finish()
}
@Deprecated("Deprecated in Java")
override fun onBackPressed() {
if (current != null) goBack() else super.onBackPressed()
}
private fun compact(s: String) = s.lowercase().replace(" ", "").replace("·", "").replace("*", "")
private fun matches(info: Physics.Info, q: String): Boolean {
val tokens = q.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
if (tokens.isEmpty()) return true
val hay = (info.title + " " + info.vars.joinToString(" ") { it[1] }).lowercase()
val exprC = compact(info.expr)
for (t in tokens) {
val tl = t.lowercase()
val ok = if (t.length == 1) {
info.vars.any { it[0].equals(t, ignoreCase = true) }
} else {
hay.contains(tl) || exprC.contains(compact(t))
}
if (!ok) return false
}
return true
}
private fun fillList(q: String) {
listBox.removeAllViews()
val found = infos.filter { it.subject == subject && matches(it, q) }
if (found.isEmpty()) {
listBox.addView(label("Ничего не нашлось. Попробуй другое слово или букву величины.", 14f, Color.argb(190, 255, 255, 255)), lp())
return
}
for (info in found) {
val c = LinearLayout(this).apply {
orientation = LinearLayout.VERTICAL
setPadding(dp(14), dp(10), dp(14), dp(10))
background = glass(16, 30)
isClickable = true
setOnClickListener { openFormula(info) }
}
c.addView(label(info.expr, 17f, Color.WHITE, true), lp())
c.addView(label(info.title, 12f, Color.argb(190, 255, 255, 255)), lp(2))
listBox.addView(c, lp(8))
}
}
private fun openFormula(info: Physics.Info) {
current = info
target = info.vars[0][0]
fields.clear(); chips.clear(); unitViews.clear(); unitPick.clear(); siOf.clear()
searchBox.visibility = View.GONE
formBox.visibility = View.VISIBLE
formBox.removeAllViews()
val c = card()
c.addView(label(info.expr, 22f, Color.WHITE, true), lp())
c.addView(label(info.title, 13f, Color.argb(200, 255, 255, 255)), lp(2))
c.addView(label("Нажми «найти» у величины, которую надо вычислить. У остальных впиши числа.", 12f, Color.argb(170, 255, 255, 255)), lp(8))
if (info.subject == "Геометрия") c.addView(chipRowView("Единицы длины", listOf("мм", "см", "дм", "м", "км"), { listOf("мм", "см", "дм", "м", "км").indexOf(lenUnit) }) { i ->
lenUnit = listOf("мм", "см", "дм", "м", "км")[i]
for ((k, uv) in unitViews) uv.text = lu(siOf[k] ?: "")
}, lp(10))
for (v in info.vars) {
val sym = v[0]
val head = LinearLayout(this).apply {
orientation = LinearLayout.HORIZONTAL
gravity = Gravity.CENTER_VERTICAL
}
head.addView(
label("$sym — ${v[1]}", 14f, Color.WHITE),
LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
)
val chip = TextView(this).apply {
text = "найти"
textSize = 13f
setTextColor(Color.WHITE)
setPadding(dp(12), dp(6), dp(12), dp(6))
isClickable = true
setOnClickListener { target = sym; refreshRows() }
}
chips[sym] = chip
head.addView(chip)
c.addView(head, lp(14))
val row = LinearLayout(this).apply {
orientation = LinearLayout.HORIZONTAL
gravity = Gravity.CENTER_VERTICAL
}
val et = EditText(this).apply {
setTextColor(Color.WHITE)
setHintTextColor(Color.argb(120, 255, 255, 255))
textSize = 17f
setSingleLine(true)
keyListener = DigitsKeyListener.getInstance("0123456789.,-eE")
setRawInputType(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED)
setPadding(dp(12), dp(9), dp(12), dp(9))
background = glass(12, 28)
if (v[3].isNotEmpty()) setText(if (sym == "g") (if (gTen) "10" else "9.8") else v[3])
}
fields[sym] = et
row.addView(et, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
val e10 = TextView(this).apply {
text = "×10ⁿ"
textSize = 13f
setTextColor(Color.WHITE)
setPadding(dp(8), dp(9), dp(8), dp(9))
isClickable = true
setOnClickListener {
val t = et.text.toString()
if (t.isNotEmpty() && !t.contains('e', true)) { et.setText(t + "e"); et.setSelection(et.text.length) }
}
}
row.addView(e10)
val si = v[2]
siOf[sym] = si
val alts = units[si].orEmpty()
val uv = TextView(this).apply {
text = lu(si)
textSize = 14f
setTextColor(Color.WHITE)
setTypeface(typeface, Typeface.BOLD)
gravity = Gravity.CENTER
minWidth = dp(54)
setPadding(dp(8), dp(9), dp(8), dp(9))
if (alts.isNotEmpty()) {
background = glass(12, 50)
isClickable = true
setOnClickListener {
val n = ((unitPick[sym] ?: 0) + 1) % (alts.size + 1)
unitPick[sym] = n
text = if (n == 0) lu(si) else alts[n - 1].name
}
}
}
unitViews[sym] = uv
row.addView(uv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(4) })
if (v[2] == "г/моль") row.addView(TextView(this).apply {
text = "M(?)"
textSize = 13f
setTextColor(Color.WHITE)
setPadding(dp(8), dp(9), dp(8), dp(9))
isClickable = true
setOnClickListener { askMass(et) }
})
c.addView(row, lp(4))
}
c.addView(button("Решить", Color.argb(110, 255, 255, 255)) { solve() }, lp(18))
val rb = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
resultBox = rb
c.addView(rb, lp(8))
formBox.addView(c, lp())
refreshRows()
scrollRef.scrollTo(0, 0)
}
private fun refreshRows() {
for ((sym, chip) in chips) {
val on = sym == target
chip.background = GradientDrawable().apply {
setColor(if (on) Color.argb(150, 60, 200, 110) else Color.argb(40, 255, 255, 255))
cornerRadius = dp(14).toFloat()
}
chip.text = if (on) "✓ найти" else "найти"
val et = fields[sym] ?: continue
et.isEnabled = !on
et.alpha = if (on) 0.35f else 1f
et.hint = if (on) "ищем" else "число"
}
}
private fun convert(raw: String, a: Alt): String? = try {
BigDecimal(raw.replace(',', '.'))
.multiply(BigDecimal(a.num))
.divide(BigDecimal(a.den), MathContext(15))
.stripTrailingZeros().toPlainString()
} catch (e: Exception) {
null
}
private fun solve() {
val info = current ?: return
val box = resultBox ?: return
box.removeAllViews()
val vals = LinkedHashMap<String, String>()
val notes = ArrayList<String>()
val missing = ArrayList<String>()
val dadoRows = ArrayList<String>()
val siRows = ArrayList<String>()
for (v in info.vars) {
val sym = v[0]
if (sym == target) continue
val raw = fields[sym]!!.text.toString().trim()
if (raw.isEmpty()) {
if (v[3].isEmpty()) missing.add(sym) else { dadoRows.add("$sym = " + nice(v[3]) + " " + lu(v[2])); siRows.add("") }
continue
}
val pick = unitPick[sym] ?: 0
val alts = units[v[2]].orEmpty()
if (pick > 0 && pick <= alts.size) {
val a = alts[pick - 1]
val si = convert(raw, a)
if (si == null) {
showResult(Result.err("Не понял число для $sym: «$raw»"))
return
}
notes.add("Переводим в СИ: $sym = $raw ${a.name} = $si ${v[2]}")
vals[sym] = si
dadoRows.add("$sym = " + nice(raw) + " " + a.name)
siRows.add(nice(si) + " " + lu(v[2]))
} else {
vals[sym] = raw
dadoRows.add("$sym = " + nice(raw) + " " + lu(v[2]))
siRows.add("")
}
}
if (missing.isNotEmpty()) {
showResult(Result.err("Впиши числа для: " + missing.joinToString(", ")))
return
}
try {
val r = Physics.solveFormula(info.index, target, vals, decimals)
r.answer = lu(r.answer)
val nb = if (r.error) null else buildNotebook(info, r, dadoRows, siRows)
if (!r.error) r.steps.addAll(0, notes)
showResult(r, nb)
} catch (e: Exception) {
showResult(Result.err("Ошибка расчёта: " + (e.message ?: e.javaClass.simpleName)))
}
}
private fun lu(u: String) = u.replace("ед.", lenUnit)
private fun askMass(target: EditText) {
val input = EditText(this)
input.hint = "например H2SO4"
android.app.AlertDialog.Builder(this).setTitle("Молярная масса вещества").setView(input).setPositiveButton("Посчитать") { _, _ ->
try {
val mass = Chem.schoolMass(Chem.parse(input.text.toString().trim()))
target.setText(Misc.fmt(mass).replace(',', '.'))
} catch (e: Exception) {
Toast.makeText(this, "Не понял формулу вещества", Toast.LENGTH_SHORT).show()
}
}.setNegativeButton("Отмена", null).show()
}
private fun figFor(info: Physics.Info): String {
if (info.subject != "Геометрия") return figureFor(info.index)
val t = info.title
return when {
t.contains("Пифагора") || t.contains("прямоугольного треугольника") -> "rtri"
t == "площадь треугольника" -> "tri_h"
t.contains("треугольника") || t.contains("Герона") -> "tri_abc"
t.contains("диагональ") -> "rectd"
t.contains("прямоугольника") -> "rect"
t.contains("квадрата") -> "square"
t.contains("параллелограмма") -> "para"
t.contains("ромба") -> "rhomb"
t.contains("трапеции") -> "trap"
t.contains("диаметр") -> "circled"
t.contains("окружности") || t.contains("круга") || t.contains("дуги") || t.contains("сектора") -> "circle"
t.contains("куба") -> "cube"
t.contains("параллелепипеда") -> "box"
t.contains("цилиндра") -> "cyl"
t.contains("конуса") -> "cone"
t.contains("шара") || t.contains("сферы") -> "sphere"
else -> ""
}
}
private fun nice(t: String): String {
val m = Regex("^(-?[0-9.,]+)[eE]([+-]?[0-9]+)$").find(t.trim())
val base = (if (m != null) m.groupValues[1] else t.trim()).replace('.', ',')
if (m == null) return base
val sup = m.groupValues[2].trimStart('+').map { ch -> if (ch == '-') '⁻' else "⁰¹²³⁴⁵⁶⁷⁸⁹"[ch - '0'] }.joinToString("")
return base + "·10" + sup
}
private fun figureFor(i: Int): String = when (i) {
2 -> "grav"
3, 17 -> "hook"
4 -> "fric"
7 -> "arch"
13 -> "lever"
33 -> "force"
5 -> "press"
64, 65, 67, 68, 69, 70, 71, 74 -> "ohm"
72 -> "series"
73 -> "parallel"
0, 22 -> "guni"
18, 19, 20, 21 -> "gacc"
24, 25, 26 -> "fall"
else -> ""
}
private fun buildNotebook(info: Physics.Info, r: Result, dado: List<String>, si: List<String>): NotebookData {
val dec = Regex("(?<=\\d)\\.(?=\\d)")
val steps = ArrayList<String>()
for (st in r.steps) {
if (st.startsWith("Переводим в СИ") || st.startsWith("Единицы:")) continue
var t = st
if (t.startsWith("Формула — ")) {
val k = t.indexOf(": ")
if (k >= 0) t = t.substring(k + 2)
}
t = t.removePrefix("Подставляем числа: ")
steps.add(dec.replace(t, ","))
}
val ans = dec.replace(r.answer.replace(Regex("\\s*\\([^()]*=[^()]*\\)\\s*$"), ""), ",")
var fk = figFor(info)
if (info.subject == "Геометрия" && fk.isNotEmpty()) {
val parts = ArrayList<String>()
for (row in dado) { val k = row.indexOf(" = "); if (k > 0) parts.add(row.substring(0, k) + "=" + row.substring(k + 3)) }
parts.add(target + "=?")
fk = fk + "|" + parts.joinToString(";")
}
return NotebookData("Тема: " + info.title, dado, si, "$target — ?", steps, ans, fk)
}
private fun openNotebook(nb: NotebookData) {
val it = android.content.Intent(this, NotebookActivity::class.java)
it.putExtra("task", nb.task)
it.putStringArrayListExtra("dado", ArrayList(nb.dado))
it.putStringArrayListExtra("si", ArrayList(nb.si))
it.putExtra("find", nb.find)
it.putStringArrayListExtra("steps", ArrayList(nb.steps))
it.putExtra("answer", nb.answer)
it.putExtra("fig", nb.fig)
startActivity(it)
}
private fun showResult(r: Result, nb: NotebookData? = null) {
val box = resultBox ?: return
box.removeAllViews()
if (r.steps.isNotEmpty()) box.addView(label(r.steps.joinToString("\n"), 15f, Color.WHITE), lp(6))
val ans = TextView(this).apply {
text = if (r.error) r.answer else "Ответ: ${r.answer}"
textSize = 20f
setTypeface(typeface, Typeface.BOLD)
setTextColor(Color.WHITE)
setPadding(dp(12), dp(10), dp(12), dp(10))
background = GradientDrawable().apply {
setColor(Color.argb(if (r.error) 70 else 90, if (r.error) 255 else 60, if (r.error) 90 else 200, 90))
cornerRadius = dp(14).toFloat()
}
}
box.addView(ans, lp(10))
if (!r.error) {
box.addView(button("Скопировать", Color.argb(90, 255, 255, 255)) {
val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
cm.setPrimaryClip(ClipData.newPlainText("solution", r.text()))
Toast.makeText(this, "Скопировано", Toast.LENGTH_SHORT).show()
}, lp(10))
if (nb != null) box.addView(button("📓 Оформление в тетрадь", Color.argb(130, 60, 200, 110)) { openNotebook(nb) }, lp(10))
}
}
}
