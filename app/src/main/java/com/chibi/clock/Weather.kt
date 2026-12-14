package com.chibi.clock

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** ดึงอากาศจาก Open-Meteo และค้นหาพิกัดจากชื่ออำเภอ */
object Weather {
    private var busy = false
    private var lastTry = 0L

    private fun get(u: String): String {
        val c = URL(u).openConnection() as HttpURLConnection
        c.connectTimeout = 10000
        c.readTimeout = 10000
        c.setRequestProperty("User-Agent", "ChibiClock/1.0")
        try {
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    /** คืนค่า (ชื่อ, ละติจูด, ลองจิจูด) หรือ null ถ้าไม่พบ — เรียกจากเธรดเบื้องหลังเท่านั้น */
    fun geocode(q: String): Triple<String, Double, Double>? {
        val e = URLEncoder.encode(q, "UTF-8")
        try {
            val a = JSONArray(
                get("https://nominatim.openstreetmap.org/search?q=$e&countrycodes=th&format=json&limit=1&accept-language=th")
            )
            if (a.length() > 0) {
                val o = a.getJSONObject(0)
                val name = o.optString("display_name", q).split(",")[0].trim()
                return Triple(name, o.getDouble("lat"), o.getDouble("lon"))
            }
        } catch (x: Exception) {
        }
        try {
            val r = JSONObject(
                get("https://geocoding-api.open-meteo.com/v1/search?name=$e&count=1&language=th")
            ).optJSONArray("results")
            if (r != null && r.length() > 0) {
                val o = r.getJSONObject(0)
                return Triple(o.optString("name", q), o.getDouble("latitude"), o.getDouble("longitude"))
            }
        } catch (x: Exception) {
        }
        return null
    }

    /** ดึงอากาศใหม่ถ้าเก่ากว่า 15 นาที (force = true คือดึงทันที) */
    fun refresh(ctx: Context, force: Boolean = false, done: (() -> Unit)? = null) {
        val cfg = Cfg(ctx.applicationContext)
        val now = System.currentTimeMillis()
        synchronized(this) {
            if (busy) return
            if (!force && (now - cfg.wTime < 15 * 60 * 1000L || now - lastTry < 60 * 1000L)) return
            busy = true
            lastTry = now
        }
        Thread {
            try {
                val u = "https://api.open-meteo.com/v1/forecast?latitude=${cfg.lat}&longitude=${cfg.lon}" +
                    "&current=temperature_2m,weather_code&hourly=precipitation_probability" +
                    "&forecast_days=1&timezone=auto"
                val j = JSONObject(get(u))
                val cur = j.getJSONObject("current")
                val hour = cur.getString("time").substring(11, 13).toInt()
                val hp = j.getJSONObject("hourly").getJSONArray("precipitation_probability")
                val rain = if (hour < hp.length() && !hp.isNull(hour)) hp.getInt(hour) else -1
                cfg.saveWeather(cur.getDouble("temperature_2m").toFloat(), rain, cur.getInt("weather_code"))
            } catch (e: Exception) {
            } finally {
                synchronized(this) { busy = false }
            }
            done?.invoke()
        }.start()
    }
}
