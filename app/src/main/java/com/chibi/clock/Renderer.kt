package com.chibi.clock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.util.Calendar
import java.util.Locale

/** วาดข้อมูล 5 ชิ้น: 0 เวลา, 1 วันที่, 2 แบต, 3 อากาศ, 4 เน็ต (ใช้ทั้งวอลเปเปอร์และหน้าตั้งค่า) */
object Renderer {
    // ขนาดตัวอักษรเริ่มต้น (สัดส่วนของความกว้างจอ)
    val BASE = floatArrayOf(0.20f, 0.042f, 0.05f, 0.05f, 0.045f)
    // ตำแหน่งกึ่งกลางเริ่มต้น (สัดส่วนของจอ)
    val DX = floatArrayOf(0.5f, 0.5f, 0.27f, 0.73f, 0.5f)
    val DY = floatArrayOf(0.17f, 0.25f, 0.32f, 0.32f, 0.38f)

    private val DAYS = arrayOf("อาทิตย์", "จันทร์", "อังคาร", "พุธ", "พฤหัสบดี", "ศุกร์", "เสาร์")
    private val MONTHS = arrayOf(
        "มกราคม", "กุมภาพันธ์", "มีนาคม", "เมษายน", "พฤษภาคม", "มิถุนายน",
        "กรกฎาคม", "สิงหาคม", "กันยายน", "ตุลาคม", "พฤศจิกายน", "ธันวาคม"
    )

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val box = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = 0xFFFF6FA5.toInt()
        pathEffect = DashPathEffect(floatArrayOf(18f, 12f), 0f)
    }

    fun background(cv: Canvas, w: Float, h: Float, bg: Bitmap?) {
        cv.drawColor(Color.BLACK)
        if (bg != null) {
            val s = maxOf(w / bg.width, h / bg.height)
            val dw = bg.width * s
            val dh = bg.height * s
            cv.drawBitmap(bg, null, RectF((w - dw) / 2, (h - dh) / 2, (w + dw) / 2, (h + dh) / 2), bmpPaint)
        }
    }

    private fun icon(cv: Canvas, ic: Array<Bitmap?>, k: Int, x: Float, cy: Float, sz: Float) {
        val b = ic.getOrNull(k) ?: return
        val s = minOf(sz / b.width, sz / b.height)
        val dw = b.width * s
        val dh = b.height * s
        val l = x + (sz - dw) / 2
        cv.drawBitmap(b, null, RectF(l, cy - dh / 2, l + dw, cy + dh / 2), bmpPaint)
    }

    fun draw(
        cv: Canvas, w: Float, h: Float, cfg: Cfg, info: Info,
        icons: Array<Bitmap?>, bounds: Array<RectF>?, sel: Int
    ) {
        val cal = Calendar.getInstance()
        for (i in 0 until 5) {
            var left = -1
            var right = -1
            val text: String = when (i) {
                0 -> String.format(Locale.US, "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
                1 -> {
                    left = 7
                    "วัน${DAYS[cal.get(Calendar.DAY_OF_WEEK) - 1]}ที่ ${cal.get(Calendar.DAY_OF_MONTH)} " +
                        "${MONTHS[cal.get(Calendar.MONTH)]} ${cal.get(Calendar.YEAR) + 543}"
                }
                2 -> {
                    left = 2
                    if (info.charging) right = 3
                    if (info.battery >= 0) "${info.battery}%" else "--%"
                }
                3 -> {
                    left = if (info.rainy) 1 else 0
                    val t = if (info.temp.isNaN()) "--" else Math.round(info.temp).toString()
                    val r = if (info.rain < 0) "--" else info.rain.toString()
                    "$t°C ฝน $r%"
                }
                else -> {
                    left = 4
                    info.net
                }
            }

            val size = BASE[i] * w * cfg.scale(i)
            paint.textSize = size
            paint.color = cfg.color(i)
            paint.typeface = if (i == 0) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            paint.setShadowLayer(size * 0.12f, 0f, size * 0.05f, 0xAA000000.toInt())

            val tw = paint.measureText(text)
            val isz = size * 1.5f
            val gap = size * 0.3f
            var tot = tw
            if (left >= 0) tot += isz + gap
            if (right >= 0) tot += isz + gap
            val hh = maxOf(size * 1.3f, if (left >= 0) isz else 0f)

            val cx = cfg.x(i) * w
            val cy = cfg.y(i) * h
            var x = cx - tot / 2
            if (left >= 0) {
                icon(cv, icons, left, x, cy, isz)
                x += isz + gap
            }
            val fm = paint.fontMetrics
            cv.drawText(text, x, cy - (fm.ascent + fm.descent) / 2, paint)
            x += tw
            if (right >= 0) {
                x += gap
                icon(cv, icons, right, x, cy, isz)
            }

            if (bounds != null) {
                val pad = w * 0.02f
                bounds[i].set(cx - tot / 2 - pad, cy - hh / 2 - pad, cx + tot / 2 + pad, cy + hh / 2 + pad)
                if (i == sel) {
                    box.strokeWidth = w * 0.004f
                    cv.drawRect(bounds[i], box)
                }
            }
        }
    }
}
