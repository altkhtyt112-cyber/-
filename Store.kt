package com.wamda.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Msg(val id: Long, var text: String, var on: Boolean = true, var col: Int = 0)

fun Context.dp(v: Int) = (v * resources.displayMetrics.density).toInt()

object Store {
    private fun sp(c: Context) = c.getSharedPreferences("wamda", Context.MODE_PRIVATE)

    fun msgs(c: Context): MutableList<Msg> {
        val s = sp(c).getString("m", null) ?: return mutableListOf(
            Msg(1, "مرحباً بك في ومضة ✨"), Msg(2, "اقرأ… فالعلم نور 📚"))
        val a = JSONArray(s)
        return MutableList(a.length()) {
            val o = a.getJSONObject(it); Msg(o.getLong("id"), o.getString("t"), o.optBoolean("on", true), o.optInt("c", 0))
        }
    }

    fun save(c: Context, l: List<Msg>) {
        val a = JSONArray()
        l.forEach { a.put(JSONObject().put("id", it.id).put("t", it.text).put("on", it.on).put("c", it.col)) }
        sp(c).edit().putString("m", a.toString()).apply()
    }

    fun int(c: Context, k: String, d: Int) = sp(c).getInt(k, d)
    fun setInt(c: Context, k: String, v: Int) = sp(c).edit().putInt(k, v).apply()
    fun bool(c: Context, k: String, d: Boolean) = sp(c).getBoolean(k, d)
    fun setBool(c: Context, k: String, v: Boolean) = sp(c).edit().putBoolean(k, v).apply()
}
