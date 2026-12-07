package com.sasha.schedule
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
/**
* Необязательный «умный режим»: если указан адрес сервера и есть интернет, вопрос уходит на сервер с ИИ.
* Любая ошибка (нет сети, таймаут, плохой ответ) — тихо остаёмся на офлайн-ответе.
*/
object AiClient {
private const val PREFS = "solver"
private const val KEY_URL = "ai_url"
fun url(ctx: Context): String =
ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_URL, "")!!.trim()
fun setUrl(ctx: Context, value: String) {
ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_URL, value.trim()).apply()
}
fun online(ctx: Context): Boolean {
val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
val net = cm.activeNetwork ?: return false
val caps = cm.getNetworkCapabilities(net) ?: return false
return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
fun ask(ctx: Context, question: String, offline: String?, done: (String?) -> Unit) {
val address = url(ctx)
if (address.isEmpty() || !online(ctx)) {
done(null)
return
}
val main = Handler(Looper.getMainLooper())
Thread {
var answer: String? = null
try {
val conn = URL(address).openConnection() as HttpURLConnection
conn.connectTimeout = 6000
conn.readTimeout = 20000
conn.requestMethod = "POST"
conn.doOutput = true
conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
val body = JSONObject().put("q", question).put("offline", offline ?: "").toString()
conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
if (conn.responseCode in 200..299) {
val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
val a = JSONObject(text).optString("answer", "").trim()
if (a.isNotEmpty()) answer = a
}
conn.disconnect()
} catch (e: Exception) {
answer = null
}
main.post { done(answer) }
}.start()
}
}

