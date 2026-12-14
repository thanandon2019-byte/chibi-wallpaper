package com.chibi.clock

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import java.io.File

/** เก็บค่าตั้งค่าทั้งหมด (ตำแหน่ง ขนาด สี พิกัดอากาศ) */
class Cfg(ctx: Context) {
    val p: SharedPreferences =
        ctx.applicationContext.getSharedPreferences("chibi", Context.MODE_PRIVATE)

    fun x(i: Int) = p.getFloat("x$i", Renderer.DX[i])
    fun y(i: Int) = p.getFloat("y$i", Renderer.DY[i])
    fun scale(i: Int) = p.getFloat("s$i", 1f)
    fun color(i: Int) = p.getInt("c$i", Color.WHITE)

    fun setPos(i: Int, x: Float, y: Float) {
        p.edit().putFloat("x$i", x).putFloat("y$i", y).apply()
    }
    fun setScale(i: Int, s: Float) {
        p.edit().putFloat("s$i", s).apply()
    }
    fun setColor(i: Int, c: Int) {
        p.edit().putInt("c$i", c).apply()
    }
    fun resetLayout() {
        val e = p.edit()
        for (i in 0 until 5) e.remove("x$i").remove("y$i").remove("s$i")
        e.apply()
    }

    var place: String
        get() = p.getString("place", "") ?: ""
        set(v) { p.edit().putString("place", v).apply() }
    var lat: Float
        get() = p.getFloat("lat", 13.75f)
        set(v) { p.edit().putFloat("lat", v).apply() }
    var lon: Float
        get() = p.getFloat("lon", 100.5f)
        set(v) { p.edit().putFloat("lon", v).apply() }
    var bgVer: Int
        get() = p.getInt("bgv", 0)
        set(v) { p.edit().putInt("bgv", v).apply() }

    val wTemp: Float get() = p.getFloat("wt", Float.NaN)
    val wRain: Int get() = p.getInt("wr", -1)
    val wCode: Int get() = p.getInt("wc", -1)
    val wTime: Long get() = p.getLong("wtime", 0L)

    fun saveWeather(t: Float, r: Int, c: Int) {
        p.edit().putFloat("wt", t).putInt("wr", r).putInt("wc", c)
            .putLong("wtime", System.currentTimeMillis()).apply()
    }
}

/** เก็บรูปวอลเปเปอร์ที่ผู้ใช้เลือก (ไฟล์ bg.jpg) ไว้ในหน่วยความจำ */
object BgCache {
    private var bmp: Bitmap? = null
    private var ver = -1

    @Synchronized
    fun get(ctx: Context, cfg: Cfg): Bitmap? {
        val v = cfg.bgVer
        if (v != ver) {
            ver = v
            bmp = try {
                BitmapFactory.decodeFile(File(ctx.applicationContext.filesDir, "bg.jpg").path)
            } catch (e: Exception) {
                null
            }
        }
        return bmp
    }
}
