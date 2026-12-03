package com.sasha.schedule

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Резервная копия всех настроек приложения одним текстовым файлом. Фото и свой шрифт в копию не входят. */
object Backup {
    private val NAMES = listOf(
        "schedule", "calendar", "homework_v2", "reminders", "evening", "style", "blocks", "exams"
    )

    fun dump(ctx: Context): String {
        val root = JSONObject()
        root.put("app", "schedule")
        root.put("v", 1)
        val all = JSONObject()
        for (n in NAMES) {
            val sp = ctx.getSharedPreferences(n, Context.MODE_PRIVATE)
            val o = JSONObject()
            for (entry in sp.all.entries) {
                val k = entry.key
                val v = entry.value
                val item = JSONObject()
                if (v is String) {
                    item.put("t", "s")
                    item.put("v", v)
                } else if (v is Int) {
                    item.put("t", "i")
                    item.put("v", v)
                } else if (v is Long) {
                    item.put("t", "l")
                    item.put("v", v)
                } else if (v is Float) {
                    item.put("t", "f")
                    item.put("v", v.toDouble())
                } else if (v is Boolean) {
                    item.put("t", "b")
                    item.put("v", v)
                } else if (v is Set<*>) {
                    val a = JSONArray()
                    for (x in v) a.put(x.toString())
                    item.put("t", "set")
                    item.put("v", a)
                } else {
                    continue
                }
                o.put(k, item)
            }
            all.put(n, o)
        }
        root.put("prefs", all)
        return root.toString()
    }

    /** Сначала файл целиком разбирается, и только потом настройки заменяются, поэтому битый файл ничего не ломает. */
    fun restore(ctx: Context, text: String): Boolean {
        val parsed = LinkedHashMap<String, Map<String, Any>>()
        try {
            val root = JSONObject(text)
            if (root.optString("app") != "schedule") return false
            val all = root.getJSONObject("prefs")
            for (n in NAMES) {
                val o = all.optJSONObject(n) ?: continue
                val values = LinkedHashMap<String, Any>()
                val keys = o.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val item = o.getJSONObject(k)
                    when (item.getString("t")) {
                        "s" -> values[k] = item.getString("v")
                        "i" -> values[k] = item.getInt("v")
                        "l" -> values[k] = item.getLong("v")
                        "f" -> values[k] = item.getDouble("v").toFloat()
                        "b" -> values[k] = item.getBoolean("v")
                        "set" -> {
                            val a = item.getJSONArray("v")
                            val s = HashSet<String>()
                            for (i in 0 until a.length()) s.add(a.getString(i))
                            values[k] = s
                        }
                    }
                }
                parsed[n] = values
            }
        } catch (e: Exception) {
            return false
        }

        for (n in parsed.keys) {
            val values = parsed[n] ?: continue
            val e = ctx.getSharedPreferences(n, Context.MODE_PRIVATE).edit()
            e.clear()
            for (entry in values.entries) {
                val v = entry.value
                if (v is String) e.putString(entry.key, v)
                else if (v is Int) e.putInt(entry.key, v)
                else if (v is Long) e.putLong(entry.key, v)
                else if (v is Float) e.putFloat(entry.key, v)
                else if (v is Boolean) e.putBoolean(entry.key, v)
                else if (v is Set<*>) {
                    val s = HashSet<String>()
                    for (x in v) s.add(x.toString())
                    e.putStringSet(entry.key, s)
                }
            }
            e.commit()
        }
        return true
    }
}
