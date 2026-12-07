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
val soft = Color.argb(190, 255, 255, 255)
val accent = Color.argb(110, 255, 255, 255)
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
col.addView(inputCard, lp(14))
resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
col.addView(resultBox, lp(14))
// Необязательный сервер с ИИ
val aiCard = card()
aiCard.addView(label("Умный режим (необязательно)", 15f, Color.WHITE, true), lp())
aiCard.addView(
label(
"Если указать адрес своего сервера с ИИ, то при наличии интернета ответ будет уточняться. " +
"Без интернета или без адреса всё считается на телефоне.", 12f, soft
), lp(4)
)
val url = EditText(this).apply {
hint = "https://…"
setHintTextColor(Color.argb(120, 255, 255, 255))
setTextColor(Color.WHITE)
textSize = 14f
setSingleLine(true)
inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
setText(AiClient.url(this@SolverActivity))
setPadding(dp(12), dp(8), dp(12), dp(8))
background = glass(12, 30)
}
aiCard.addView(url, lp(8))
aiCard.addView(button("Сохранить адрес", accent) {
AiClient.setUrl(this, url.text.toString())
Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show()
}, lp(8))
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
recognize(bmp)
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
private fun recognize(bmp: Bitmap) {
showNote("Читаю фото…")
val rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
rec.process(InputImage.fromBitmap(bmp, 0))
.addOnSuccessListener { t ->
val text = t.text.trim()
if (text.isEmpty()) {
showNote("На фото не нашёл текста. Попробуй сфотографировать ближе и ровнее или впиши пример руками.")
} else {
input.setText(cleanOcr(text))
showNote("Распознано. Проверь пример в поле выше (если что-то прочиталось не так — поправь) и нажми «Решить».")
}
}
.addOnFailureListener {
showNote("Не получилось прочитать фото. Впиши пример руками.")
}
}
/** Типичные ошибки распознавания в примерах. */
private fun cleanOcr(s: String): String =
s.replace('×', '*').replace('·', '*').replace('÷', '/').replace('—', '-').replace('–', '-')
.replace('−', '-').replace('Х', 'x').replace('х', 'x')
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
val whole = try { Solver.solve(q.replace('\n', ' ')) } catch (e: Throwable) { null }
if (whole != null || lines.size <= 1) {
results.add(q to whole)
} else {
for (l in lines) results.add(l to (try { Solver.solve(l) } catch (e: Throwable) { null }))
}
runOnUiThread {
if (my != token || isFinishing) return@runOnUiThread
showResults(results)
val offlineText = results.joinToString("\n\n") { it.second?.text() ?: "" }.trim()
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
"Не понял, что тут нужно сделать. Запиши пример в виде выражения или уравнения " +
"(например: 3/4 + 5/6, 2x+3=11, производная x^3, 15% от 240, 36 км/ч в м/с).",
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
private fun copy(text: String) {
val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
cm.setPrimaryClip(ClipData.newPlainText("решение", text))
Toast.makeText(this, "Скопировано", Toast.LENGTH_SHORT).show()
}
}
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
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
class SolverActivity : Activity() {
private val REQ_CAMERA = 701
private val REQ_GALLERY = 702
private lateinit var input: EditText
private lateinit var resultBox: LinearLayout
private lateinit var style: Style
private var shot: File? = null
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
val soft = Color.argb(190, 255, 255, 255)
val accent = Color.argb(110, 255, 255, 255)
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
col.addView(inputCard, lp(14))
resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
col.addView(resultBox, lp(14))
val aiCard = card()
aiCard.addView(label("Умный режим (необязательно)", 15f, Color.WHITE, true), lp())
aiCard.addView(
label(
"Если указать адрес своего сервера с ИИ, то при наличии интернета ответ будет уточняться. " +
"Без интернета или без адреса всё считается на телефоне.", 12f, soft
), lp(4)
)
val url = EditText(this).apply {
hint = "https://…"
setHintTextColor(Color.argb(120, 255, 255, 255))
setTextColor(Color.WHITE)
textSize = 14f
setSingleLine(true)
inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
setText(AiClient.url(this@SolverActivity))
setPadding(dp(12), dp(8), dp(12), dp(8))
background = glass(12, 30)
}
aiCard.addView(url, lp(8))
aiCard.addView(button("Сохранить адрес", accent) {
AiClient.setUrl(this, url.text.toString())
Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show()
}, lp(8))
col.addView(aiCard, lp(14))
}
private fun takePhoto() {
try {
val dir = File(cacheDir, "shots").apply { mkdirs() }
val f = File(dir, "task.jpg")
shot = f
val uri = FileProvider.getUriForFile(this, "$packageName.files", f)
val i = Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT, uri)
i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
startActivityForResult(i, REQ_CAMERA)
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
REQ_CAMERA -> shot?.let { decode(Uri.fromFile(it)) }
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
recognize(bmp)
}
private fun decode(uri: Uri): Bitmap? {
val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
open(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
var sample = 1
while (opts.outWidth / sample > 2200 || opts.outHeight / sample > 2200) sample *= 2
val o2 = BitmapFactory.Options().apply { inSampleSize = sample }
return open(uri)?.use { BitmapFactory.decodeStream(it, null, o2) }
}
private fun open(uri: Uri) =
if (uri.scheme == "file") File(uri.path!!).inputStream() else contentResolver.openInputStream(uri)
private fun recognize(bmp: Bitmap) {
showNote("Читаю фото…")
val rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
rec.process(InputImage.fromBitmap(bmp, 0))
.addOnSuccessListener { t ->
val text = t.text.trim()
if (text.isEmpty()) {
showNote("На фото не нашёл текста. Попробуй сфотографировать ближе и ровнее или впиши пример руками.")
} else {
input.setText(cleanOcr(text))
showNote("Распознано. Проверь пример в поле выше (если что-то прочиталось не так — поправь) и нажми «Решить».")
}
}
.addOnFailureListener {
showNote("Не получилось прочитать фото. Впиши пример руками.")
}
}
private fun cleanOcr(s: String): String =
s.replace('×', '*').replace('·', '*').replace('÷', '/').replace('—', '-').replace('–', '-')
.replace('−', '-').replace('Х', 'x').replace('х', 'x')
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
val whole = try { Solver.solve(q.replace('\n', ' ')) } catch (e: Throwable) { null }
if (whole != null || lines.size <= 1) {
results.add(q to whole)
} else {
for (l in lines) results.add(l to (try { Solver.solve(l) } catch (e: Throwable) { null }))
}
runOnUiThread {
if (my != token || isFinishing) return@runOnUiThread
showResults(results)
val offlineText = results.joinToString("\n\n") { it.second?.text() ?: "" }.trim()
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
"Не понял, что тут нужно сделать. Запиши пример в виде выражения или уравнения " +
"(например: 3/4 + 5/6, 2x+3=11, производная x^3, 15% от 240, 36 км/ч в м/с).",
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
private fun copy(text: String) {
val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
cm.setPrimaryClip(ClipData.newPlainText("решение", text))
Toast.makeText(this, "Скопировано", Toast.LENGTH_SHORT).show()
}
}

