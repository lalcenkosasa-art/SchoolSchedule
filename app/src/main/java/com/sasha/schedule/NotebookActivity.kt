package com.sasha.schedule
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
class NotebookData(val task: String, val dado: List<String>, val si: List<String>, val find: String, val steps: List<String>, val answer: String, val fig: String) {
fun plain(): String {
val sb = StringBuilder()
if (task.isNotEmpty()) sb.append(task).append("\n\n")
sb.append("Дано:\n")
for (i in dado.indices) {
sb.append(dado[i])
val q = si.getOrElse(i) { "" }
if (q.isNotEmpty()) sb.append("   СИ: ").append(q)
sb.append("\n")
}
sb.append("Найти: ").append(find).append("\n\nРешение:\n")
for (s in steps) sb.append(s).append("\n")
sb.append("\nОтвет: ").append(answer)
return sb.toString()
}
}
class NotebookPage(private val d: NotebookData, private val width: Int) {
private val s = width / 1080f
private val ink = Color.rgb(45, 55, 190)
private val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)
private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 5f * s; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
private val thin = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; style = Paint.Style.STROKE; strokeWidth = 2f * s }
private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; style = Paint.Style.FILL }
private val x1 = 330f * s
private val x2 = 570f * s
private val figH = if (d.fig.isEmpty()) 0f else 340f * s
private val taskL: StaticLayout? = if (d.task.isEmpty()) null else lay(d.task, 26f, (width - 70f * s).toInt(), false)
private val top = if (taskL == null) 40f * s else 30f * s + taskL.height + 24f * s
private val rowsY = top + 110f * s
private val rowStep = 64f * s
private val lineY = rowsY + d.dado.size * rowStep + 10f * s
private val findY = lineY + 25f * s
private val rw = (width - x2 - 40f * s).toInt()
private val stepL = d.steps.map { lay(it, 36f, rw, false) }
private val ansL = lay("Ответ: " + d.answer, 40f, rw - (30f * s).toInt(), true)
private val rightY = top + 100f * s
private val stepsY = rightY + figH + 20f * s
private val ansY = stepsY + stepL.sumOf { it.height + (18f * s).toInt() } + 20f * s
private val figKind = d.fig.substringBefore('|')
private val geoMode = d.fig.startsWith("G|") || figKind in setOf("rtri", "tri_h", "tri_abc", "rect", "rectd", "square", "para", "rhomb", "trap", "circle", "circled", "cyl", "cone", "cube", "box", "sphere")
private val vals: Map<String, String> = if (d.fig.startsWith("G|") || !d.fig.contains('|')) emptyMap() else d.fig.substringAfter('|').split(';').filter { it.contains('=') }.associate { it.substringBefore('=') to it.substringAfter('=') }
private val gx = 490f * s
private val gw = (width - gx - 30f * s).toInt()
private val gDado = d.dado.map { lay(it, 36f, gw - (10f * s).toInt(), false) }
private val gFind = lay("Найти: " + d.find.removeSuffix(" — ?"), 38f, gw, true)
private val gSteps = d.steps.map { lay(it, 32f, gw - (10f * s).toInt(), false) }
private val gAns = lay("Ответ: " + d.answer, 38f, gw - (30f * s).toInt(), true)
private val gFigH = 470f * s
private val gRightH = 8f * s + 56f * s + gDado.sumOf { it.height + (6f * s).toInt() } + 24f * s + gFind.height + 20f * s + 56f * s + gSteps.sumOf { it.height + (12f * s).toInt() } + 20f * s + gAns.height + 30f * s
private val geoHeight = maxOf(top + maxOf(gRightH, gFigH + 20f * s) + 40f * s, 900f * s)
val height: Int = if (geoMode) geoHeight.toInt() else maxOf(maxOf(findY + 80f * s, ansY + ansL.height + 50f * s) + 50f * s, 900f * s).toInt()
private fun lay(t: String, size: Float, w: Int, bold: Boolean): StaticLayout {
val p = TextPaint(Paint.ANTI_ALIAS_FLAG)
p.color = ink
p.textSize = size * s
p.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
return StaticLayout.Builder.obtain(t, 0, t.length, p, maxOf(w, 50)).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
}
private fun txt(c: Canvas, t: String, x: Float, y: Float, size: Float, bold: Boolean = false, maxW: Float = 0f) {
tp.color = ink
tp.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
var sz = size * s
tp.textSize = sz
if (maxW > 0f) while (tp.measureText(t) > maxW && sz > 16f * s) { sz -= 1f * s; tp.textSize = sz }
c.drawText(t, x, y + sz, tp)
}
fun draw(c: Canvas) {
c.drawColor(Color.rgb(252, 252, 248))
val g = Paint().apply { color = Color.rgb(200, 215, 235); strokeWidth = 1f }
var k = 0f
while (k < width) { c.drawLine(k, 0f, k, height.toFloat(), g); k += 40f * s }
k = 0f
while (k < height) { c.drawLine(0f, k, width.toFloat(), k, g); k += 40f * s }
c.drawLine(20f * s, 0f, 20f * s, height.toFloat(), Paint().apply { color = Color.rgb(230, 120, 120); strokeWidth = 3f * s })
if (taskL != null) { c.save(); c.translate(50f * s, 30f * s); taskL.draw(c); c.restore() }
if (geoMode) { drawGeo(c); return }
c.drawLine(x1, top, x1, height - 20f * s, pen)
c.drawLine(x2, top, x2, height - 20f * s, pen)
txt(c, "Дано:", 60f * s, top + 10f * s, 44f, true)
txt(c, "СИ", x1 + 60f * s, top + 10f * s, 44f, true)
txt(c, "Решение:", x2 + 30f * s, top + 10f * s, 44f, true)
for (i in d.dado.indices) {
val y = rowsY + i * rowStep
txt(c, d.dado[i], 40f * s, y, 36f, false, x1 - 55f * s)
val q = d.si.getOrElse(i) { "" }
if (q.isNotEmpty()) txt(c, q, x1 + 22f * s, y, 36f, false, x2 - x1 - 40f * s)
}
c.drawLine(10f * s, lineY, x1 + 35f * s, lineY, pen)
txt(c, d.find, 50f * s, findY, 42f, true, x1 - 60f * s)
if (d.fig.isNotEmpty()) figure(c, d.fig, x2 + 20f * s + (width - x2 - 40f * s) / 2f, rightY + figH * 0.62f)
var y = stepsY
for (l in stepL) {
c.save(); c.translate(x2 + 30f * s, y); l.draw(c); c.restore()
y += l.height + 18f * s
}
c.drawRoundRect(x2 + 15f * s, ansY - 12f * s, width - 25f * s, ansY + ansL.height + 14f * s, 12f * s, 12f * s, pen)
c.save(); c.translate(x2 + 30f * s, ansY); ansL.draw(c); c.restore()
}
private fun ctr(c: Canvas, t: String, x: Float, y: Float, size: Float, bold: Boolean = false) {
tp.color = ink
tp.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
tp.textSize = size * s
c.drawText(t, x - tp.measureText(t) / 2f, y + tp.textSize * 0.35f, tp)
}
private fun drawGeo(c: Canvas) {
var y = top + 8f * s
txt(c, "Дано:", gx, y, 44f, true)
y += 56f * s
for (l in gDado) { c.save(); c.translate(gx + 10f * s, y); l.draw(c); c.restore(); y += l.height + 6f * s }
c.drawLine(gx - 10f * s, y + 4f * s, width - 25f * s, y + 4f * s, pen)
y += 24f * s
c.save(); c.translate(gx, y); gFind.draw(c); c.restore()
y += gFind.height + 20f * s
txt(c, "Решение:", gx, y, 44f, true)
y += 56f * s
for (l in gSteps) { c.save(); c.translate(gx + 10f * s, y); l.draw(c); c.restore(); y += l.height + 12f * s }
y += 20f * s
c.drawRoundRect(gx - 5f * s, y - 12f * s, width - 25f * s, y + gAns.height + 14f * s, 12f * s, 12f * s, pen)
c.save(); c.translate(gx + 10f * s, y); gAns.draw(c); c.restore()
if (d.fig.startsWith("G|")) drawTri(c, 30f * s, top + 8f * s, gx - 60f * s, gFigH) else figure(c, figKind, 30f * s + (gx - 60f * s) / 2f, top + 8f * s + gFigH * 0.6f)
}
private fun drawTri(c: Canvas, x0: Float, y0: Float, w: Float, h: Float) {
val p = d.fig.split("|")
if (p.size < 6) return
val nm = p[1]
val co = p[2].split(";").map { it.toFloat() }
if (co.size < 6) return
val sl = p[3].split(";")
val al = p[4].split(";")
val rt = p[5].trim().toInt()
val cv = if (p.size > 6 && p[6].isNotEmpty()) p[6].split(",") else emptyList()
var fxc = 0f
var fyc = 0f
var hasCev = false
if (cv.size >= 4) {
val ci = cv[1].toInt()
val cj = (ci + 1) % 3
val ck = (ci + 2) % 3
val ux = co[2 * ck] - co[2 * cj]
val uy = co[2 * ck + 1] - co[2 * cj + 1]
val tt: Float = when (cv[0]) {
"h" -> ((co[2 * ci] - co[2 * cj]) * ux + (co[2 * ci + 1] - co[2 * cj + 1]) * uy) / maxOf(ux * ux + uy * uy, 1e-9f)
"m" -> 0.5f
else -> {
val dj = Math.hypot((co[2 * ci] - co[2 * cj]).toDouble(), (co[2 * ci + 1] - co[2 * cj + 1]).toDouble()).toFloat()
val dk = Math.hypot((co[2 * ci] - co[2 * ck]).toDouble(), (co[2 * ci + 1] - co[2 * ck + 1]).toDouble()).toFloat()
dj / maxOf(dj + dk, 1e-9f)
}
}
fxc = co[2 * cj] + ux * tt
fyc = co[2 * cj + 1] + uy * tt
hasCev = true
}
val minx = minOf(co[0], co[2], co[4], if (hasCev) fxc else co[0])
val maxx = maxOf(co[0], co[2], co[4], if (hasCev) fxc else co[0])
val miny = minOf(co[1], co[3], co[5], if (hasCev) fyc else co[1])
val maxy = maxOf(co[1], co[3], co[5], if (hasCev) fyc else co[1])
val bw = maxOf(maxx - minx, 0.001f)
val bh = maxOf(maxy - miny, 0.001f)
val pad = 75f * s
val sc = minOf((w - 2 * pad) / bw, (h - 2 * pad) / bh)
val offx = x0 + (w - bw * sc) / 2f
val offy = y0 + (h - bh * sc) / 2f
val vx = FloatArray(3) { offx + (co[2 * it] - minx) * sc }
val vy = FloatArray(3) { offy + (maxy - co[2 * it + 1]) * sc }
val fpx = if (hasCev) offx + (fxc - minx) * sc else 0f
val fpy = if (hasCev) offy + (maxy - fyc) * sc else 0f
val cvI = if (hasCev) cv[1].toInt() else -1
poly(c, vx[0], vy[0], vx[1], vy[1], vx[2], vy[2])
val cx0 = (vx[0] + vx[1] + vx[2]) / 3f
val cy0 = (vy[0] + vy[1] + vy[2]) / 3f
if (hasCev) {
val cj = (cvI + 1) % 3
val ck = (cvI + 2) % 3
val dash = Paint(thin)
dash.pathEffect = DashPathEffect(floatArrayOf(14f * s, 10f * s), 0f)
c.drawLine(vx[cvI], vy[cvI], fpx, fpy, dash)
val sx = vx[ck] - vx[cj]
val sy = vy[ck] - vy[cj]
val sl2 = maxOf(Math.hypot(sx.toDouble(), sy.toDouble()).toFloat(), 1f)
val proj = ((fpx - vx[cj]) * sx + (fpy - vy[cj]) * sy) / sl2
if (proj < 0f) c.drawLine(vx[cj], vy[cj], fpx, fpy, dash)
if (proj > sl2) c.drawLine(vx[ck], vy[ck], fpx, fpy, dash)
if (cv[0] == "h") {
val dx = vx[cvI] - fpx
val dy = vy[cvI] - fpy
val dl = maxOf(Math.hypot(dx.toDouble(), dy.toDouble()).toFloat(), 1f)
val q = 26f * s
val ax = sx / sl2 * q
val ay = sy / sl2 * q
val bx = dx / dl * q
val by = dy / dl * q
c.drawLine(fpx + ax, fpy + ay, fpx + ax + bx, fpy + ay + by, thin)
c.drawLine(fpx + bx, fpy + by, fpx + ax + bx, fpy + ay + by, thin)
}
}
for (i in 0..2) {
val dx = vx[i] - cx0
val dy = vy[i] - cy0
val dl = maxOf(Math.hypot(dx.toDouble(), dy.toDouble()).toFloat(), 1f)
ctr(c, nm.substring(i, i + 1), vx[i] + dx / dl * 38f * s, vy[i] + dy / dl * 38f * s, 40f, true)
val av = al.getOrElse(i) { "" }
if (av.isNotEmpty()) {
val axp = vx[i] - dx / dl * 70f * s
val ayp = vy[i] - dy / dl * 70f * s
if (i == cvI) ctrBg(c, av, axp, ayp, 30f) else ctr(c, av, axp, ayp, 30f)
}
val j = (i + 1) % 3
val k = (i + 2) % 3
val mx = (vx[j] + vx[k]) / 2f
val my = (vy[j] + vy[k]) / 2f
val ex = mx - cx0
val ey = my - cy0
val el = maxOf(Math.hypot(ex.toDouble(), ey.toDouble()).toFloat(), 1f)
val sv = sl.getOrElse(i) { "" }
if (sv.isNotEmpty()) {
var px = mx + ex / el * 34f * s
var py = my + ey / el * 34f * s
if (hasCev && i == cvI && Math.hypot((fpx - mx).toDouble(), (fpy - my).toDouble()) < 90f * s) {
val sdx = vx[k] - vx[j]
val sdy = vy[k] - vy[j]
val sdl = maxOf(Math.hypot(sdx.toDouble(), sdy.toDouble()).toFloat(), 1f)
val tp0 = ((fpx - vx[j]) * sdx + (fpy - vy[j]) * sdy) / (sdl * sdl)
val dirn = if (tp0 >= 0.5f) -1f else 1f
px += dirn * sdx / sdl * 70f * s
py += dirn * sdy / sdl * 70f * s
}
ctr(c, sv, px, py, 34f, sv == "?")
}
}
if (rt in 0..2) {
val j = (rt + 1) % 3
val k = (rt + 2) % 3
val ux = vx[j] - vx[rt]
val uy = vy[j] - vy[rt]
val ul = maxOf(Math.hypot(ux.toDouble(), uy.toDouble()).toFloat(), 1f)
val wx = vx[k] - vx[rt]
val wy = vy[k] - vy[rt]
val wl = maxOf(Math.hypot(wx.toDouble(), wy.toDouble()).toFloat(), 1f)
val m = 30f * s
val p1x = vx[rt] + ux / ul * m
val p1y = vy[rt] + uy / ul * m
val p2x = vx[rt] + wx / wl * m
val p2y = vy[rt] + wy / wl * m
c.drawLine(p1x, p1y, p1x + wx / wl * m, p1y + wy / wl * m, thin)
c.drawLine(p2x, p2y, p1x + wx / wl * m, p1y + wy / wl * m, thin)
}
if (hasCev) {
val dx = vx[cvI] - fpx
val dy = vy[cvI] - fpy
val dl = maxOf(Math.hypot(dx.toDouble(), dy.toDouble()).toFloat(), 1f)
ctr(c, cv[2], fpx - dx / dl * 36f * s, fpy - dy / dl * 36f * s, 36f, true)
val mx = (vx[cvI] + fpx) / 2f
val my = (vy[cvI] + fpy) / 2f
val nx = -dy / dl
val ny = dx / dl
val sgn = if (Math.abs(ny) > 0.35f) (if (ny < 0f) 1f else -1f) else (if (nx > 0f) 1f else -1f)
ctrBg(c, cv[3] + " = ?", mx + sgn * nx * 58f * s, my + sgn * ny * 58f * s, 32f, true)
}
}
private fun ctrBg(c: Canvas, t: String, x: Float, y: Float, size: Float, bold: Boolean = false) {
tp.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
tp.textSize = size * s
val hw = tp.measureText(t) / 2f + 6f * s
val hh = tp.textSize * 0.7f
val bg = Paint()
bg.color = Color.argb(235, 253, 253, 248)
c.drawRect(x - hw, y - hh, x + hw, y + hh, bg)
ctr(c, t, x, y, size, bold)
}
fun render(): Bitmap {
val b = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
draw(Canvas(b))
return b
}
private fun arrow(c: Canvas, ax: Float, ay: Float, bx: Float, by: Float) {
c.drawLine(ax, ay, bx, by, pen)
val a = Math.atan2((by - ay).toDouble(), (bx - ax).toDouble())
val h = 24f * s
val p = Path()
p.moveTo(bx, by)
p.lineTo(bx - h * Math.cos(a - 0.4).toFloat(), by - h * Math.sin(a - 0.4).toFloat())
p.lineTo(bx - h * Math.cos(a + 0.4).toFloat(), by - h * Math.sin(a + 0.4).toFloat())
p.close()
c.drawPath(p, fill)
}
private fun ground(c: Canvas, x: Float, y: Float, w: Float) {
c.drawLine(x, y, x + w, y, pen)
var k = 0f
while (k < w) { c.drawLine(x + k, y, x + k - 14f * s, y + 14f * s, thin); k += 26f * s }
}
private fun block(c: Canvas, cx: Float, bottom: Float, w: Float, h: Float) {
c.drawRect(cx - w / 2, bottom - h, cx + w / 2, bottom, pen)
}
private fun res(c: Canvas, x: Float, y: Float, horizontal: Boolean) {
if (horizontal) c.drawRect(x - 45f * s, y - 18f * s, x + 45f * s, y + 18f * s, pen) else c.drawRect(x - 18f * s, y - 40f * s, x + 18f * s, y + 40f * s, pen)
}
private fun battery(c: Canvas, x: Float, y: Float) {
c.drawLine(x - 30f * s, y - 12f * s, x + 30f * s, y - 12f * s, thin)
c.drawLine(x - 16f * s, y + 8f * s, x + 16f * s, y + 8f * s, pen)
}
private fun poly(c: Canvas, vararg p: Float) {
val path = Path()
path.moveTo(p[0], p[1])
var i = 2
while (i < p.size) { path.lineTo(p[i], p[i + 1]); i += 2 }
path.close()
c.drawPath(path, pen)
}
private fun dash(c: Canvas, ax: Float, ay: Float, bx: Float, by: Float) {
val len = Math.hypot((bx - ax).toDouble(), (by - ay).toDouble()).toFloat()
val n = maxOf((len / (14f * s)).toInt(), 1)
for (i in 0 until n) {
val t1 = i.toFloat() / n
val t2 = (i + 0.5f) / n
c.drawLine(ax + (bx - ax) * t1, ay + (by - ay) * t1, ax + (bx - ax) * t2, ay + (by - ay) * t2, thin)
}
}
private fun lbl(c: Canvas, t: String, x: Float, y: Float) {
val v = vals[t]
txt(c, if (v == null) t else if (v == "?") t + " = ?" else v, x, y, 30f)
}
private fun figure(c: Canvas, kind: String, cx: Float, gy: Float) {
when (kind) {
"grav" -> {
ground(c, cx - 190f * s, gy, 380f * s)
block(c, cx, gy, 110f * s, 100f * s)
c.drawCircle(cx, gy - 50f * s, 5f * s, fill)
arrow(c, cx, gy - 50f * s, cx, gy + 125f * s)
txt(c, "Fтяж", cx + 22f * s, gy + 45f * s, 30f)
txt(c, "m", cx - 110f * s, gy - 100f * s, 34f)
}
"fric" -> {
ground(c, cx - 200f * s, gy, 400f * s)
block(c, cx, gy, 110f * s, 100f * s)
arrow(c, cx + 55f * s, gy - 60f * s, cx + 190f * s, gy - 60f * s)
txt(c, "F", cx + 130f * s, gy - 110f * s, 30f)
arrow(c, cx - 55f * s, gy - 12f * s, cx - 170f * s, gy - 12f * s)
txt(c, "Fтр", cx - 190f * s, gy - 70f * s, 30f)
}
"hook" -> {
val wx = cx - 200f * s
c.drawLine(wx, gy - 120f * s, wx, gy, pen)
var k = 0f
while (k < 120f * s) { c.drawLine(wx, gy - k, wx - 14f * s, gy - k - 14f * s, thin); k += 26f * s }
ground(c, wx, gy, 400f * s)
val p = Path()
var px = wx
val sy = gy - 50f * s
p.moveTo(px, sy)
for (i in 0 until 8) { px += 16f * s; p.lineTo(px, if (i % 2 == 0) sy - 22f * s else sy + 22f * s) }
p.lineTo(px + 16f * s, sy)
c.drawPath(p, pen)
block(c, px + 16f * s + 55f * s, gy, 110f * s, 100f * s)
arrow(c, px + 16f * s, gy + 50f * s, wx + 30f * s, gy + 50f * s)
txt(c, "Fупр", wx + 70f * s, gy + 55f * s, 30f)
}
"arch" -> {
c.drawLine(cx - 170f * s, gy - 150f * s, cx - 170f * s, gy + 110f * s, pen)
c.drawLine(cx - 170f * s, gy + 110f * s, cx + 170f * s, gy + 110f * s, pen)
c.drawLine(cx + 170f * s, gy + 110f * s, cx + 170f * s, gy - 150f * s, pen)
c.drawLine(cx - 170f * s, gy - 130f * s, cx + 170f * s, gy - 130f * s, thin)
block(c, cx, gy + 30f * s, 90f * s, 80f * s)
arrow(c, cx, gy - 50f * s, cx, gy - 120f * s)
txt(c, "FА", cx + 20f * s, gy - 125f * s, 30f)
arrow(c, cx, gy - 10f * s, cx, gy + 100f * s)
txt(c, "Fтяж", cx + 20f * s, gy + 55f * s, 28f)
}
"lever" -> {
c.drawLine(cx - 200f * s, gy - 60f * s, cx + 200f * s, gy - 60f * s, pen)
val p = Path()
p.moveTo(cx, gy - 60f * s); p.lineTo(cx - 32f * s, gy); p.lineTo(cx + 32f * s, gy); p.close()
c.drawPath(p, pen)
arrow(c, cx - 160f * s, gy - 60f * s, cx - 160f * s, gy + 40f * s)
txt(c, "F", cx - 150f * s, gy - 25f * s, 30f)
arrow(c, cx + 110f * s, gy - 60f * s, cx + 110f * s, gy + 40f * s)
txt(c, "P", cx + 120f * s, gy - 25f * s, 30f)
txt(c, "l", cx - 85f * s, gy - 120f * s, 30f)
txt(c, "L", cx + 50f * s, gy - 120f * s, 30f)
}
"force" -> {
ground(c, cx - 200f * s, gy, 400f * s)
block(c, cx, gy, 110f * s, 100f * s)
arrow(c, cx + 55f * s, gy - 50f * s, cx + 190f * s, gy - 50f * s)
txt(c, "F", cx + 130f * s, gy - 100f * s, 30f)
arrow(c, cx - 50f * s, gy - 140f * s, cx + 60f * s, gy - 140f * s)
txt(c, "a", cx - 5f * s, gy - 190f * s, 30f)
}
"press" -> {
ground(c, cx - 190f * s, gy, 380f * s)
block(c, cx, gy, 130f * s, 90f * s)
arrow(c, cx, gy - 200f * s, cx, gy - 95f * s)
txt(c, "F", cx + 20f * s, gy - 190f * s, 30f)
txt(c, "S", cx - 6f * s, gy + 22f * s, 30f)
}
"ohm", "series", "parallel" -> {
val l = cx - 170f * s
val r = cx + 170f * s
val t = gy - 150f * s
val b = gy + 50f * s
val m = (t + b) / 2
c.drawLine(l, t, l, m - 12f * s, pen)
c.drawLine(l, m + 8f * s, l, b, pen)
battery(c, l, m)
txt(c, "U", l - 60f * s, m - 20f, 30f)
c.drawLine(l, b, r, b, pen)
arrow(c, cx - 50f * s, b, cx + 50f * s, b)
txt(c, "I", cx, b + 10f * s, 30f)
when (kind) {
"ohm" -> {
c.drawLine(l, t, cx - 45f * s, t, pen); res(c, cx, t, true); c.drawLine(cx + 45f * s, t, r, t, pen)
c.drawLine(r, t, r, b, pen)
txt(c, "R", cx - 8f * s, t - 60f * s, 30f)
}
"series" -> {
c.drawLine(l, t, cx - 125f * s, t, pen); res(c, cx - 80f * s, t, true); c.drawLine(cx - 35f * s, t, cx + 35f * s, t, pen)
res(c, cx + 80f * s, t, true); c.drawLine(cx + 125f * s, t, r, t, pen)
c.drawLine(r, t, r, b, pen)
txt(c, "R₁", cx - 100f * s, t - 60f * s, 28f)
txt(c, "R₂", cx + 60f * s, t - 60f * s, 28f)
}
else -> {
val a1 = cx - 40f * s
val a2 = cx + 100f * s
c.drawLine(l, t, a2, t, pen)
for (xx in listOf(a1, a2)) {
c.drawLine(xx, t, xx, m - 40f * s, pen); res(c, xx, m, false); c.drawLine(xx, m + 40f * s, xx, b, pen)
}
c.drawLine(a2, b, r, b, thin)
txt(c, "R₁", a1 + 28f * s, m - 18f * s, 28f)
txt(c, "R₂", a2 + 28f * s, m - 18f * s, 28f)
}
}
}
"guni" -> {
val ox = cx - 170f * s
val oy = gy + 80f * s
arrow(c, ox, oy, ox + 350f * s, oy)
arrow(c, ox, oy, ox, oy - 250f * s)
txt(c, "t", ox + 340f * s, oy + 8f * s, 30f)
txt(c, "s", ox + 14f * s, oy - 255f * s, 30f)
c.drawLine(ox, oy, ox + 300f * s, oy - 200f * s, pen)
}
"gacc" -> {
val ox = cx - 170f * s
val oy = gy + 80f * s
arrow(c, ox, oy, ox + 350f * s, oy)
arrow(c, ox, oy, ox, oy - 250f * s)
txt(c, "t", ox + 340f * s, oy + 8f * s, 30f)
txt(c, "v", ox + 14f * s, oy - 255f * s, 30f)
c.drawLine(ox, oy - 70f * s, ox + 300f * s, oy - 220f * s, pen)
txt(c, "u", ox - 34f * s, oy - 90f * s, 28f)
}
"rtri" -> {
poly(c, cx - 150f * s, gy + 60f * s, cx + 150f * s, gy + 60f * s, cx - 150f * s, gy - 140f * s)
c.drawRect(cx - 150f * s, gy + 36f * s, cx - 126f * s, gy + 60f * s, thin)
lbl(c, "a", cx, gy + 70f * s)
lbl(c, "b", cx - 190f * s, gy - 40f * s)
lbl(c, "c", cx + 20f * s, gy - 70f * s)
}
"tri_h" -> {
poly(c, cx - 170f * s, gy + 60f * s, cx + 170f * s, gy + 60f * s, cx - 40f * s, gy - 150f * s)
dash(c, cx - 40f * s, gy - 150f * s, cx - 40f * s, gy + 60f * s)
lbl(c, "a", cx, gy + 70f * s)
lbl(c, "h", cx - 25f * s, gy - 50f * s)
}
"tri_abc" -> {
poly(c, cx - 170f * s, gy + 60f * s, cx + 170f * s, gy + 60f * s, cx - 40f * s, gy - 150f * s)
lbl(c, "a", cx, gy + 70f * s)
lbl(c, "b", cx - 150f * s, gy - 60f * s)
lbl(c, "c", cx + 75f * s, gy - 60f * s)
}
"rect", "rectd" -> {
c.drawRect(cx - 150f * s, gy - 100f * s, cx + 150f * s, gy + 60f * s, pen)
lbl(c, "a", cx, gy + 70f * s)
lbl(c, "b", cx + 160f * s, gy - 40f * s)
if (kind == "rectd") {
dash(c, cx - 150f * s, gy + 60f * s, cx + 150f * s, gy - 100f * s)
lbl(c, "d", cx - 40f * s, gy - 60f * s)
}
}
"square" -> {
c.drawRect(cx - 90f * s, gy - 100f * s, cx + 90f * s, gy + 80f * s, pen)
lbl(c, "a", cx - 8f * s, gy + 90f * s)
lbl(c, "a", cx + 100f * s, gy - 30f * s)
}
"para" -> {
poly(c, cx - 170f * s, gy + 60f * s, cx + 100f * s, gy + 60f * s, cx + 170f * s, gy - 110f * s, cx - 100f * s, gy - 110f * s)
dash(c, cx - 100f * s, gy - 110f * s, cx - 100f * s, gy + 60f * s)
lbl(c, "a", cx - 30f * s, gy + 70f * s)
lbl(c, "h", cx - 90f * s, gy - 40f * s)
}
"rhomb" -> {
poly(c, cx, gy - 150f * s, cx + 150f * s, gy - 20f * s, cx, gy + 110f * s, cx - 150f * s, gy - 20f * s)
dash(c, cx - 150f * s, gy - 20f * s, cx + 150f * s, gy - 20f * s)
dash(c, cx, gy - 150f * s, cx, gy + 110f * s)
lbl(c, "d", cx + 50f * s, gy - 65f * s)
lbl(c, "e", cx + 10f * s, gy + 40f * s)
}
"trap" -> {
poly(c, cx - 170f * s, gy + 60f * s, cx + 170f * s, gy + 60f * s, cx + 90f * s, gy - 110f * s, cx - 60f * s, gy - 110f * s)
dash(c, cx - 60f * s, gy - 110f * s, cx - 60f * s, gy + 60f * s)
lbl(c, "b", cx, gy + 70f * s)
lbl(c, "a", cx + 10f * s, gy - 160f * s)
lbl(c, "h", cx - 50f * s, gy - 30f * s)
}
"circle", "circled" -> {
c.drawCircle(cx, gy - 20f * s, 130f * s, pen)
c.drawCircle(cx, gy - 20f * s, 5f * s, fill)
if (kind == "circle") {
c.drawLine(cx, gy - 20f * s, cx + 130f * s, gy - 20f * s, pen)
lbl(c, "r", cx + 55f * s, gy - 65f * s)
} else {
c.drawLine(cx - 130f * s, gy - 20f * s, cx + 130f * s, gy - 20f * s, pen)
lbl(c, "d", cx - 8f * s, gy - 65f * s)
}
}
"cyl" -> {
c.drawOval(RectF(cx - 100f * s, gy - 170f * s, cx + 100f * s, gy - 110f * s), pen)
c.drawArc(RectF(cx - 100f * s, gy + 30f * s, cx + 100f * s, gy + 90f * s), 0f, 180f, false, pen)
c.drawLine(cx - 100f * s, gy - 140f * s, cx - 100f * s, gy + 60f * s, pen)
c.drawLine(cx + 100f * s, gy - 140f * s, cx + 100f * s, gy + 60f * s, pen)
dash(c, cx, gy - 140f * s, cx + 100f * s, gy - 140f * s)
lbl(c, "r", cx + 35f * s, gy - 135f * s)
lbl(c, "h", cx + 115f * s, gy - 40f * s)
}
"cone" -> {
c.drawLine(cx, gy - 170f * s, cx - 110f * s, gy + 40f * s, pen)
c.drawLine(cx, gy - 170f * s, cx + 110f * s, gy + 40f * s, pen)
c.drawOval(RectF(cx - 110f * s, gy + 10f * s, cx + 110f * s, gy + 70f * s), pen)
dash(c, cx, gy - 170f * s, cx, gy + 40f * s)
dash(c, cx, gy + 40f * s, cx + 110f * s, gy + 40f * s)
lbl(c, "h", cx + 8f * s, gy - 80f * s)
lbl(c, "r", cx + 40f * s, gy + 44f * s)
lbl(c, "l", cx + 70f * s, gy - 90f * s)
}
"cube", "box" -> {
val w = if (kind == "cube") 160f else 180f
val dpt = 50f
c.drawRect(cx - 130f * s, gy - 50f * s, cx - 130f * s + w * s, gy + 100f * s, pen)
c.drawRect(cx - 130f * s + dpt * s, gy - 50f * s - dpt * s, cx - 130f * s + w * s + dpt * s, gy + 100f * s - dpt * s, pen)
c.drawLine(cx - 130f * s, gy - 50f * s, cx - 130f * s + dpt * s, gy - 50f * s - dpt * s, pen)
c.drawLine(cx - 130f * s + w * s, gy - 50f * s, cx - 130f * s + (w + dpt) * s, gy - 50f * s - dpt * s, pen)
c.drawLine(cx - 130f * s, gy + 100f * s, cx - 130f * s + dpt * s, gy + 100f * s - dpt * s, pen)
c.drawLine(cx - 130f * s + w * s, gy + 100f * s, cx - 130f * s + (w + dpt) * s, gy + 100f * s - dpt * s, pen)
lbl(c, "a", cx - 40f * s, gy + 106f * s)
if (kind == "box") {
lbl(c, "c", cx - 170f * s, gy + 20f * s)
lbl(c, "b", cx + 70f * s, gy - 110f * s)
}
}
"sphere" -> {
c.drawCircle(cx, gy - 20f * s, 120f * s, pen)
c.drawArc(RectF(cx - 120f * s, gy - 60f * s, cx + 120f * s, gy + 20f * s), 0f, 180f, false, thin)
c.drawLine(cx, gy - 20f * s, cx + 120f * s, gy - 20f * s, pen)
c.drawCircle(cx, gy - 20f * s, 5f * s, fill)
lbl(c, "r", cx + 50f * s, gy - 65f * s)
}
"fall" -> {
c.drawCircle(cx, gy - 190f * s, 22f * s, pen)
arrow(c, cx, gy - 160f * s, cx, gy + 60f * s)
txt(c, "g", cx + 20f * s, gy - 80f * s, 30f)
ground(c, cx - 120f * s, gy + 70f * s, 240f * s)
c.drawLine(cx - 70f * s, gy - 190f * s, cx - 70f * s, gy + 70f * s, thin)
txt(c, "h", cx - 105f * s, gy - 60f * s, 30f)
}
}
}
}
class NotebookView(ctx: Context, private val data: NotebookData) : View(ctx) {
private var page: NotebookPage? = null
override fun onMeasure(w: Int, h: Int) {
val width = MeasureSpec.getSize(w)
val p = NotebookPage(data, width)
page = p
setMeasuredDimension(width, p.height)
}
override fun onDraw(c: Canvas) { page?.draw(c) }
}
class NotebookActivity : Activity() {
private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
private fun btn(text: String, onClick: () -> Unit) = TextView(this).apply {
this.text = text
textSize = 14f
setTextColor(Color.WHITE)
setTypeface(typeface, Typeface.BOLD)
gravity = Gravity.CENTER
setPadding(dp(8), dp(12), dp(8), dp(12))
background = GradientDrawable().apply { setColor(Color.argb(110, 255, 255, 255)); cornerRadius = dp(14).toFloat() }
isClickable = true
setOnClickListener { onClick() }
}
override fun onCreate(savedInstanceState: Bundle?) {
super.onCreate(savedInstanceState)
val i = intent
val data = NotebookData(
i.getStringExtra("task") ?: "",
i.getStringArrayListExtra("dado") ?: arrayListOf(),
i.getStringArrayListExtra("si") ?: arrayListOf(),
i.getStringExtra("find") ?: "",
i.getStringArrayListExtra("steps") ?: arrayListOf(),
i.getStringExtra("answer") ?: "",
i.getStringExtra("fig") ?: ""
)
val root = LinearLayout(this).apply {
orientation = LinearLayout.VERTICAL
setBackgroundColor(Color.rgb(28, 30, 44))
setPadding(dp(10), dp(26), dp(10), dp(10))
}
val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
val lpb = { LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(6) } }
bar.addView(btn("← Назад") { finish() }, lpb())
bar.addView(btn("💾 В галерею") { save(data) }, lpb())
bar.addView(btn("Копировать") {
val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
cm.setPrimaryClip(ClipData.newPlainText("solution", data.plain()))
Toast.makeText(this, "Скопировано", Toast.LENGTH_SHORT).show()
}, lpb())
root.addView(bar, LinearLayout.LayoutParams(-1, -2))
val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
scroll.addView(NotebookView(this, data))
root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) })
setContentView(root)
}
private fun save(data: NotebookData) {
try {
val bmp = NotebookPage(data, 1080).render()
val v = ContentValues()
v.put(MediaStore.Images.Media.DISPLAY_NAME, "zadacha_" + System.currentTimeMillis() + ".png")
v.put(MediaStore.Images.Media.MIME_TYPE, "image/png")
if (Build.VERSION.SDK_INT >= 29) v.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Решебник")
val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v)
if (uri == null) throw RuntimeException("нет доступа")
contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
Toast.makeText(this, "Сохранено в галерею (Решебник)", Toast.LENGTH_LONG).show()
} catch (e: Exception) {
Toast.makeText(this, "Не получилось сохранить: " + (e.message ?: "ошибка") + ". Скопируй текстом.", Toast.LENGTH_LONG).show()
}
}
}
