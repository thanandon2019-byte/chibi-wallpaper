package com.chibi.clock

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager

/** ข้อมูลสด: แบตเตอรี่ เน็ต และอากาศ (อากาศอ่านจากค่าที่ดึงไว้) */
class Info(
    val battery: Int,
    val charging: Boolean,
    val net: String,
    val temp: Float,
    val rain: Int,
    val code: Int
) {
    val rainy: Boolean
        get() = (code in 51..67) || (code in 80..99) || rain >= 60

    companion object {
        fun read(ctx: Context): Info {
            val c = ctx.applicationContext

            val b = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val lv = b?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val sc = b?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val st = b?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val pct = if (lv >= 0 && sc > 0) lv * 100 / sc else -1
            val chg = st == BatteryManager.BATTERY_STATUS_CHARGING ||
                st == BatteryManager.BATTERY_STATUS_FULL

            var net = "ไม่มีเน็ต"
            try {
                val cm = c.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                val caps = cm.getNetworkCapabilities(cm.activeNetwork)
                if (caps != null) {
                    net = when {
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "เน็ตมือถือ"
                        else -> "เชื่อมต่อแล้ว"
                    }
                }
            } catch (e: Exception) {
            }

            val cfg = Cfg(c)
            return Info(pct, chg, net, cfg.wTemp, cfg.wRain, cfg.wCode)
        }
    }
}
