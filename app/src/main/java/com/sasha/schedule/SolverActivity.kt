package com.sasha.schedule
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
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
import android.graphics.Matrix
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
/** Решатель примеров: ввод текстом или фото, решение офлайн, а при наличии интернета и сервера — улучшение через ИИ. */
class SolverActivity : Activity() {
private val REQ_CAMERA = 701
private val REQ_GALLERY = 702
private lateinit var input: EditText
private lateinit var resultBox: LinearLayout
private lateinit var style: Style
private var token = 0
private lateinit var rootView: FrameLayout
private var lastOffline = ""
private var lastErr = ""
private lateinit var scrollRef: ScrollView
private val HELP = listOf(
"Математика" to listOf(
"3/4 + 5/6", "2/3 : 4/9", "2x^2 - 5x + 2 = 0", "x^2-5x+6>0", "2x+3y=12, x-y=1",
"(x^2-9)/(x-3)", "дискриминант x^2-5x+6", "производная x^3*sin(x)", "интеграл x^2",
"sin 150°", "arcsin(1/2)", "log2 8", "C(10,3)", "a1=2, d=3, n=10 арифметическая прогрессия"
),
"Химия (МУ, ПИУ, СИУ)" to listOf(
"CuSO4 + NaOH", "BaCl2 + Na2SO4", "Zn + HCl", "Na + H2O", "H2 + O2 = H2O",
"M(H2SO4)", "масса 2 моль NaOH", "сколько моль в 40 г NaOH"
),
"Физика, проценты, единицы" to listOf(
"найти F если m=2 a=3", "масса 2 кг ускорение 3 найти силу", "найти I если U=12 R=4", "найти T если l=1", "найти E если f=5e14",
"36 км/ч в м/с", "15% от 240", "255 в двоичной", "НОД 24 и 36"
)
)
private fun showFormulas() {
resultBox.removeAllViews()
val c = card()
c.addView(label("Формулы физики 7–11 классов", 15f, Color.WHITE, true), lp())
c.addView(
label("Можно искать любую величину: найти <буква> если <известные величины>. Нажми «Решить».", 12f, Color.argb(190, 255, 255, 255)),
lp(4)
)
for (line in Physics.catalog()) c.addView(label(line, 12f, Color.argb(225, 255, 255, 255)), lp(8))
resultBox.addView(c, lp())
scrollRef.smoothScrollTo(0, 0)
}
private fun exampleChip(ex: String): View = TextView(this).apply {
text = ex
textSize = 14f
setTextColor(Color.WHITE)
setPadding(dp(12), dp(9), dp(12), dp(9))
background = glass(12, 28)
isClickable = true
setOnClickListener {
input.setText(ex)
input.setSelection(ex.length)
scrollRef.smoothScrollTo(0, 0)
}
}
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
        Physics.setG(if (getSharedPreferences("solver", MODE_PRIVATE).getBoolean("g10", true)) "10" else "9.8")
val soft = Color.argb(190, 255, 255, 255)
val accent = Color.argb(110, 255, 255, 255)
val root = FrameLayout(this)
rootView = root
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
col.addView(label("Решатель примеров", 24f, Color.WHITE, true), lp(16))
col.addView(
label(
"Математика, физика, химия, проценты, единицы, системы счисления. Работает без интернета.",
13f, soft
), lp(4)
)
val inputCard = card()
input = EditText(this).apply {
hint = "Например: 2x^2 - 5x + 2 = 0"
setHintTextColor(Color.argb(120, 255, 255, 255))
setTextColor(Color.WHITE)
textSize = 18f
minLines = 2
gravity = Gravity.TOP
inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
setPadding(dp(12), dp(10), dp(12), dp(10))
background = glass(14, 30)
}
inputCard.addView(input, lp())
val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
val half = { LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) } }
row.addView(button("📷 Фото", accent) { takePhoto() }, half())
row.addView(button("🖼 Из галереи", accent) { pickGallery() }, half())
inputCard.addView(row, lp(10))
inputCard.addView(button("Решить", Color.argb(200, 60, 130, 255)) { solve() }, lp(10))
        inputCard.addView(button("🧮 Физика по формуле (выбрать и посчитать)", Color.argb(110, 255, 255, 255)) { startActivity(Intent(this, FormulaActivity::class.java)) }, lp(8))
        inputCard.addView(button("📐 Алгебра: шаблоны задач (вписать числа)", Color.argb(110, 255, 255, 255)) { startActivity(Intent(this, AlgebraActivity::class.java)) }, lp(8))
        inputCard.addView(button("🔤 Английский: перевод слов и предложений", Color.argb(110, 255, 255, 255)) { startActivity(Intent(this, TranslateActivity::class.java)) }, lp(8))
        inputCard.addView(button("📝 Русский язык: проверка и вставка букв/знаков", Color.argb(110, 255, 255, 255)) { startActivity(Intent(this, RussianActivity::class.java)) }, lp(8))
col.addView(inputCard, lp(14))
val helpCard = card()
val helpBody = LinearLayout(this).apply {
orientation = LinearLayout.VERTICAL
visibility = View.GONE
}
helpCard.addView(button("ℹ Как вводить примеры (нажми)", accent) {
helpBody.visibility = if (helpBody.visibility == View.GONE) View.VISIBLE else View.GONE
}, lp())
helpBody.addView(
label(
"Пиши как на клавиатуре: ^ — степень, * — умножить, / — дробь, : — деление, sqrt(x) — корень, pi — число π, ° — градусы. " +
"Химию пиши латиницей: H2SO4, CuSO4 + NaOH. Нажми на пример — он подставится в поле, потом «Решить».",
12f, soft
), lp(10)
)
helpBody.addView(
label(
"Физика: «найти F если m=2 a=3» или словами «масса 2 кг ускорение 3 найти силу». " +
"Постоянные (g, G, K, C, h, R, k) подставляются сами. Решается относительно любой величины, " +
"а если одной формулы мало — собирается цепочка из нескольких.",
12f, soft
), lp(8)
)
helpBody.addView(button("📚 Все формулы физики (7–11 класс)", accent) { showFormulas() }, lp(10))
for ((title, items) in HELP) {
helpBody.addView(label(title, 14f, Color.WHITE, true), lp(12))
for (ex in items) helpBody.addView(exampleChip(ex), lp(6))
}
helpCard.addView(helpBody, lp())
col.addView(helpCard, lp(14))
resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
col.addView(resultBox, lp(14))
// Спросить у ИИ: задача копируется, открывается выбранный сервис
val aiCard = card()
aiCard.addView(label("Спросить у ИИ", 15f, Color.WHITE, true), lp())
aiCard.addView(
label(
"Нажми на сервис: задача и решение скопируются, сервис откроется — останется нажать «вставить».",
12f, soft
), lp(4)
)
aiCard.addView(button("Алиса", accent) { askService("https://alice.yandex.ru") }, lp(8))
aiCard.addView(button("GigaChat", accent) { askService("https://giga.chat") }, lp(8))
aiCard.addView(button("ChatGPT", accent) { askService("https://chatgpt.com") }, lp(8))
col.addView(aiCard, lp(14))
}
// ---------- ввод ----------
private fun takePhoto() {
try {
startActivityForResult(Intent(this, CameraActivity::class.java), REQ_CAMERA)
} catch (e: Exception) {
Toast.makeText(this, "Камера недоступна", Toast.LENGTH_SHORT).show()
}
}
private fun pickGallery() {
try {
val i = Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE)
startActivityForResult(i, REQ_GALLERY)
} catch (e: Exception) {
Toast.makeText(this, "Галерея недоступна", Toast.LENGTH_SHORT).show()
}
}
@Deprecated("Deprecated in Java")
override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
super.onActivityResult(requestCode, resultCode, data)
if (resultCode != RESULT_OK) return
val bmp: Bitmap? = try {
when (requestCode) {
REQ_CAMERA -> data?.getStringExtra("path")?.let { decode(Uri.fromFile(File(it))) }
REQ_GALLERY -> data?.data?.let { decode(it) }
else -> null
}
} catch (e: Exception) {
null
}
if (bmp == null) {
Toast.makeText(this, "Не удалось открыть фото", Toast.LENGTH_SHORT).show()
return
}
showCrop(bmp)
}
private fun decode(uri: Uri): Bitmap? {
val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
open(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
var sample = 1
while (opts.outWidth / sample > 2200 || opts.outHeight / sample > 2200) sample *= 2
val o2 = BitmapFactory.Options().apply { inSampleSize = sample }
val bmp = open(uri)?.use { BitmapFactory.decodeStream(it, null, o2) } ?: return null
val turn = when (orientation(uri)) {
ExifInterface.ORIENTATION_ROTATE_90 -> 90f
ExifInterface.ORIENTATION_ROTATE_180 -> 180f
ExifInterface.ORIENTATION_ROTATE_270 -> 270f
else -> 0f
}
if (turn == 0f) return bmp
val m = Matrix().apply { postRotate(turn) }
return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
}
private fun orientation(uri: Uri): Int = try {
open(uri)?.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
?: ExifInterface.ORIENTATION_NORMAL
} catch (e: Exception) {
ExifInterface.ORIENTATION_NORMAL
}
private fun open(uri: Uri) =
if (uri.scheme == "file") File(uri.path!!).inputStream() else contentResolver.openInputStream(uri)
private var cropLayer: View? = null
/** Показывает фото с рамкой: обведи один пример и нажми «Распознать». */
private fun showCrop(bmp: Bitmap) {
cropLayer?.let { rootView.removeView(it) }
val layer = FrameLayout(this)
layer.setBackgroundColor(Color.BLACK)
val cv = CropView(this, bmp)
layer.addView(cv, FrameLayout.LayoutParams(-1, -1).apply { bottomMargin = dp(150) })
layer.addView(
label("Обведи рамкой один пример (тяни за углы или двигай рамку)", 14f, Color.WHITE).apply {
gravity = Gravity.CENTER
setPadding(dp(16), dp(10), dp(16), dp(10))
},
FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply { bottomMargin = dp(90) }
)
val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
val half = { LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) } }
bar.addView(button("Отмена", Color.argb(90, 255, 255, 255)) {
rootView.removeView(layer)
cropLayer = null
}, half())
bar.addView(button("Распознать", Color.argb(200, 60, 130, 255)) {
val part = cv.crop()
rootView.removeView(layer)
cropLayer = null
recognize(part)
}, half())
layer.addView(bar, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply {
setMargins(dp(16), 0, dp(8), dp(24))
})
rootView.addView(layer, FrameLayout.LayoutParams(-1, -1))
cropLayer = layer
}
override fun onBackPressed() {
val l = cropLayer
if (l != null) {
rootView.removeView(l)
cropLayer = null
} else {
super.onBackPressed()
}
}
private fun recognize(bmp: Bitmap) {
showNote("Читаю фото…")
val rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
val enh: Bitmap? = try { enhance(bmp) } catch (e: Throwable) { null }
rec.process(InputImage.fromBitmap(bmp, 0))
.addOnSuccessListener { t1 ->
val a = t1.text.trim()
if (enh == null) {
finishOcr(a)
} else {
rec.process(InputImage.fromBitmap(enh, 0))
.addOnSuccessListener { t2 ->
val b = t2.text.trim()
finishOcr(if (mathScore(b) > mathScore(a)) b else a)
}
.addOnFailureListener { finishOcr(a) }
}
}
.addOnFailureListener {
showNote("Не получилось прочитать фото. Впиши пример руками.")
}
}
private fun finishOcr(text: String) {
if (text.isEmpty()) {
showNote("На фото не нашёл текста. Попробуй сфотографировать ближе и ровнее или впиши пример руками.")
} else {
input.setText(cleanOcr(text))
showNote("Распознано. Проверь пример в поле выше (если что-то прочиталось не так — поправь) и нажми «Решить».")
}
}
/** Чем больше цифр и знаков действий и меньше случайных букв, тем больше похоже на пример. */
private fun mathScore(s: String): Int {
var sc = 0
for (c in s) {
if (c in "0123456789+-*/=()^<>×÷−") sc += 2
else if (c.isLetter()) sc -= 1
}
return sc
}
/** Серое изображение с локальной бинаризацией: тёмные штрихи на белом, тени и неровный свет убираются. */
private fun enhance(src: Bitmap): Bitmap {
var b = src
val side = maxOf(b.width, b.height)
if (side < 1000) {
val k = 1400f / side
b = Bitmap.createScaledBitmap(b, (b.width * k).toInt(), (b.height * k).toInt(), true)
} else if (b.width.toLong() * b.height > 3_000_000L) {
val k = Math.sqrt(3_000_000.0 / (b.width.toDouble() * b.height)).toFloat()
b = Bitmap.createScaledBitmap(b, (b.width * k).toInt(), (b.height * k).toInt(), true)
}
val w = b.width
val h = b.height
val px = IntArray(w * h)
b.getPixels(px, 0, w, 0, 0, w, h)
val gray = IntArray(w * h)
for (i in px.indices) {
val c = px[i]
gray[i] = (((c shr 16) and 255) * 3 + ((c shr 8) and 255) * 6 + (c and 255)) / 10
}
val stride = w + 1
val integral = LongArray(stride * (h + 1))
for (y in 1..h) {
var row = 0L
for (x in 1..w) {
row += gray[(y - 1) * w + x - 1]
integral[y * stride + x] = integral[(y - 1) * stride + x] + row
}
}
val r = maxOf(8, minOf(w, h) / 16)
val out = IntArray(w * h)
for (y in 0 until h) {
val y0 = maxOf(0, y - r)
val y1 = minOf(h - 1, y + r)
for (x in 0 until w) {
val x0 = maxOf(0, x - r)
val x1 = minOf(w - 1, x + r)
val area = (x1 - x0 + 1) * (y1 - y0 + 1)
val sum = integral[(y1 + 1) * stride + x1 + 1] - integral[y0 * stride + x1 + 1] -
integral[(y1 + 1) * stride + x0] + integral[y0 * stride + x0]
val mean = sum.toDouble() / area
out[y * w + x] = if (gray[y * w + x] < mean * 0.88) -16777216 else -1
}
}
val res = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
res.setPixels(out, 0, w, 0, 0, w, h)
return res
}
/** Типичные ошибки распознавания в примерах. */
private fun cleanOcr(s: String): String =
s.replace('×', '*').replace('·', '*').replace('÷', '/').replace('—', '-').replace('–', '-')
.replace('−', '-').replace('Х', 'x').replace('х', 'x')
.replace(Regex("(?<=\\d)[Oо](?=\\d)"), "0")
.replace(Regex("(?<=\\d)[lI|](?=\\d)"), "1")
// ---------- решение ----------
private fun showNote(msg: String) {
resultBox.removeAllViews()
resultBox.addView(label(msg, 14f, Color.argb(210, 255, 255, 255)), lp())
}
private fun solve() {
val q = input.text.toString().trim()
if (q.isEmpty()) {
Toast.makeText(this, "Впиши или сфотографируй пример", Toast.LENGTH_SHORT).show()
return
}
val my = ++token
showNote("Решаю…")
Thread(null, {
val lines = q.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
val results = ArrayList<Pair<String, Result?>>()
lastErr = ""
val whole = try { Solver.solve(q.replace('\n', ' ')) } catch (e: Throwable) { lastErr = e.toString(); null }
if (whole != null || lines.size <= 1) {
results.add(q to whole)
} else {
for (l in lines) {
val r = try { Solver.solve(l) } catch (e: Throwable) { lastErr = e.toString(); null }
if (r != null) results.add(l to r)
}
if (results.isEmpty()) results.add(q to null)
}
runOnUiThread {
if (my != token || isFinishing) return@runOnUiThread
showResults(results)
val offlineText = results.joinToString("\n\n") { it.second?.text() ?: "" }.trim()
lastOffline = offlineText
askAi(my, q, offlineText)
}
}, "solver", 32L * 1024 * 1024).start()
}
private fun showResults(results: List<Pair<String, Result?>>) {
resultBox.removeAllViews()
for ((q, r) in results) {
val c = card()
c.addView(label(q, 13f, Color.argb(170, 255, 255, 255)), lp())
if (r == null) {
c.addView(
label(
"Не понял, что тут нужно сделать. Для фото: обведи рамкой ровно один пример, текст слов на русском телефон не читает — впиши условие руками. Запиши пример в виде выражения или уравнения " +
"(например: 3/4 + 5/6, 2x+3=11, производная x^3, 15% от 240, 36 км/ч в м/с)." +
(if (lastErr.isNotEmpty()) "\n\nТехническая ошибка: " + lastErr.take(300) else ""),
15f, Color.WHITE
), lp(6)
)
} else {
if (r.steps.isNotEmpty()) {
c.addView(label(r.steps.joinToString("\n"), 15f, Color.WHITE), lp(8))
}
if (r.answer.isNotEmpty()) {
val box = TextView(this).apply {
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
c.addView(box, lp(10))
}
c.addView(button("Скопировать", Color.argb(90, 255, 255, 255)) { copy(r.text()) }, lp(10))
}
resultBox.addView(c, lp(10))
}
}
private fun askAi(my: Int, q: String, offline: String) {
if (AiClient.url(this).isEmpty()) return
if (!AiClient.online(this)) {
resultBox.addView(
label("Нет интернета — показано офлайн-решение.", 12f, Color.argb(160, 255, 255, 255)), lp(10)
)
return
}
val wait = label("Уточняю с помощью ИИ…", 12f, Color.argb(190, 255, 255, 255))
resultBox.addView(wait, lp(10))
AiClient.ask(this, q, offline.ifEmpty { null }) { a ->
if (my != token || isFinishing) return@ask
resultBox.removeView(wait)
if (a != null) {
val c = card()
c.addView(label("Ответ ИИ", 14f, Color.WHITE, true), lp())
c.addView(label(a, 15f, Color.WHITE), lp(6))
c.addView(button("Скопировать", Color.argb(90, 255, 255, 255)) { copy(a) }, lp(10))
resultBox.addView(c, lp(10))
}
}
}
private fun askService(url: String) {
val q = input.text.toString().trim()
var text = q
val own = lastOffline
if (own.isNotEmpty()) text += "\n\nМоё решение:\n" + own
if (text.isNotEmpty()) {
val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
cm.setPrimaryClip(ClipData.newPlainText("задача", "Реши и объясни по шагам:\n$text"))
Toast.makeText(this, "Задача скопирована — нажми «вставить»", Toast.LENGTH_LONG).show()
}
try {
startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
} catch (e: Exception) {
Toast.makeText(this, "Не удалось открыть сервис", Toast.LENGTH_SHORT).show()
}
}
private fun copy(text: String) {
val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
cm.setPrimaryClip(ClipData.newPlainText("решение", text))
Toast.makeText(this, "Скопировано", Toast.LENGTH_SHORT).show()
}
}
/** Фото с рамкой выбора: тяни углы или двигай рамку целиком. */
private class CropView(ctx: Context, private val bmp: Bitmap) : View(ctx) {
private val dest = RectF()
private val rect = RectF()
private val shade = Paint().apply { color = Color.argb(150, 0, 0, 0) }
private val line = Paint().apply {
color = Color.WHITE
style = Paint.Style.STROKE
strokeWidth = 3f * resources.displayMetrics.density
isAntiAlias = true
}
private val dot = Paint().apply {
color = Color.WHITE
isAntiAlias = true
}
private var mode = 0
private var lastX = 0f
private var lastY = 0f
private val grab = 40f * resources.displayMetrics.density
private val minSize = 60f * resources.displayMetrics.density
override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
val k = minOf(w.toFloat() / bmp.width, h.toFloat() / bmp.height)
val iw = bmp.width * k
val ih = bmp.height * k
dest.set((w - iw) / 2, (h - ih) / 2, (w + iw) / 2, (h + ih) / 2)
rect.set(dest.left + iw * 0.08f, dest.top + ih * 0.3f, dest.right - iw * 0.08f, dest.bottom - ih * 0.3f)
}
override fun onDraw(c: Canvas) {
c.drawBitmap(bmp, null, dest, null)
c.drawRect(dest.left, dest.top, dest.right, rect.top, shade)
c.drawRect(dest.left, rect.bottom, dest.right, dest.bottom, shade)
c.drawRect(dest.left, rect.top, rect.left, rect.bottom, shade)
c.drawRect(rect.right, rect.top, dest.right, rect.bottom, shade)
c.drawRect(rect, line)
val r = 9f * resources.displayMetrics.density
c.drawCircle(rect.left, rect.top, r, dot)
c.drawCircle(rect.right, rect.top, r, dot)
c.drawCircle(rect.left, rect.bottom, r, dot)
c.drawCircle(rect.right, rect.bottom, r, dot)
}
private fun near(x: Float, y: Float, cx: Float, cy: Float) =
Math.abs(x - cx) < grab && Math.abs(y - cy) < grab
override fun onTouchEvent(e: MotionEvent): Boolean {
val x = e.x
val y = e.y
when (e.actionMasked) {
MotionEvent.ACTION_DOWN -> {
mode = when {
near(x, y, rect.left, rect.top) -> 1
near(x, y, rect.right, rect.top) -> 2
near(x, y, rect.left, rect.bottom) -> 3
near(x, y, rect.right, rect.bottom) -> 4
rect.contains(x, y) -> 5
else -> 0
}
lastX = x
lastY = y
}
MotionEvent.ACTION_MOVE -> {
val dx = x - lastX
val dy = y - lastY
lastX = x
lastY = y
when (mode) {
1 -> { rect.left += dx; rect.top += dy }
2 -> { rect.right += dx; rect.top += dy }
3 -> { rect.left += dx; rect.bottom += dy }
4 -> { rect.right += dx; rect.bottom += dy }
5 -> rect.offset(dx, dy)
}
fix()
invalidate()
}
}
return true
}
private fun fix() {
if (mode == 5) {
val w = rect.width()
val h = rect.height()
if (rect.left < dest.left) rect.offsetTo(dest.left, rect.top)
if (rect.top < dest.top) rect.offsetTo(rect.left, dest.top)
if (rect.right > dest.right) rect.offsetTo(dest.right - w, rect.top)
if (rect.bottom > dest.bottom) rect.offsetTo(rect.left, dest.bottom - h)
return
}
rect.left = rect.left.coerceIn(dest.left, rect.right - minSize)
rect.right = rect.right.coerceIn(rect.left + minSize, dest.right)
rect.top = rect.top.coerceIn(dest.top, rect.bottom - minSize)
rect.bottom = rect.bottom.coerceIn(rect.top + minSize, dest.bottom)
}
fun crop(): Bitmap {
val k = bmp.width / dest.width()
val x = ((rect.left - dest.left) * k).toInt().coerceIn(0, bmp.width - 2)
val y = ((rect.top - dest.top) * k).toInt().coerceIn(0, bmp.height - 2)
val w = (rect.width() * k).toInt().coerceIn(1, bmp.width - x)
val h = (rect.height() * k).toInt().coerceIn(1, bmp.height - y)
return Bitmap.createBitmap(bmp, x, y, w, h)
}
}
