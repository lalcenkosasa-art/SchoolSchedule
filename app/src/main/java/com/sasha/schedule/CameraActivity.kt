package com.sasha.schedule
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.io.File
/** Своя камера внутри приложения: видно картинку, нажал кнопку — снимок сохранён и вернулся в решатель. */
class CameraActivity : ComponentActivity() {
private var capture: ImageCapture? = null
private lateinit var preview: PreviewView
private var busy = false
private val askPermission =
registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
if (granted) {
startCamera()
} else {
Toast.makeText(this, "Нужен доступ к камере, чтобы сфотографировать пример", Toast.LENGTH_LONG).show()
finish()
}
}
private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
override fun onCreate(savedInstanceState: Bundle?) {
super.onCreate(savedInstanceState)
val root = FrameLayout(this)
root.setBackgroundColor(Color.BLACK)
preview = PreviewView(this)
root.addView(preview, FrameLayout.LayoutParams(-1, -1))
val close = TextView(this).apply {
text = "✕"
textSize = 26f
setTextColor(Color.WHITE)
setPadding(dp(18), dp(10), dp(18), dp(10))
setOnClickListener { finish() }
}
root.addView(close, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply {
topMargin = dp(24)
})
val hint = TextView(this).apply {
text = "Наведи на пример и нажми кнопку"
textSize = 14f
setTextColor(Color.WHITE)
gravity = Gravity.CENTER
}
root.addView(hint, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply { bottomMargin = dp(130) })
val shutter = View(this).apply {
background = GradientDrawable().apply {
shape = GradientDrawable.OVAL
setColor(Color.WHITE)
setStroke(dp(5), Color.argb(150, 255, 255, 255))
}
setOnClickListener { takePicture() }
}
root.addView(shutter, FrameLayout.LayoutParams(dp(76), dp(76), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
bottomMargin = dp(40)
})
setContentView(root)
if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
startCamera()
} else {
askPermission.launch(Manifest.permission.CAMERA)
}
}
private fun startCamera() {
val future = ProcessCameraProvider.getInstance(this)
future.addListener({
try {
val provider = future.get()
val prev = Preview.Builder().build()
prev.setSurfaceProvider(preview.surfaceProvider)
val cap = ImageCapture.Builder()
.setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
.build()
capture = cap
provider.unbindAll()
provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, prev, cap)
} catch (e: Exception) {
Toast.makeText(this, "Камера недоступна", Toast.LENGTH_SHORT).show()
finish()
}
}, ContextCompat.getMainExecutor(this))
}
private fun takePicture() {
val cap = capture ?: return
if (busy) return
busy = true
val dir = File(cacheDir, "shots").apply { mkdirs() }
val file = File(dir, "task.jpg")
val opts = ImageCapture.OutputFileOptions.Builder(file).build()
cap.takePicture(opts, ContextCompat.getMainExecutor(this), object : ImageCapture.OnImageSavedCallback {
override fun onImageSaved(output: ImageCapture.OutputFileResults) {
setResult(RESULT_OK, Intent().putExtra("path", file.absolutePath))
finish()
}
override fun onError(exception: ImageCaptureException) {
busy = false
Toast.makeText(this@CameraActivity, "Не получилось снять, попробуй ещё раз", Toast.LENGTH_SHORT).show()
}
})
}
}
