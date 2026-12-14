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

/** วาดข้อมูล 4 ชิ้นหลัก (ไม่มีไอคอน): 0 เวลา, 1 วันที่, 2 แบตเตอรี่, 3 อุณหภูมิ */
object Renderer {
    // ขนาดตัวอักษรเริ่มต้น
    val BASE = floatArrayOf(0.22f, 0.045f, 0.06f, 0.06f, 0.045f)
    // ตำแหน่งกึ่งกลางเริ่มต้น
    val DX = floatArrayOf(0.5f, 0.5f, 0.28f, 0.72f, 0.5f)
    val DY = floatArrayOf(0.18f, 0.28f, 0.36f, 0.36f, 0.5f)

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

    fun draw(
        cv: Canvas, w: Float, h: Float, cfg: Cfg, info: Info,
        icons: Array<Bitmap?>, bounds: Array<RectF>?, sel: Int
    ) {
        val cal = Calendar.getInstance()
        for (i in 0 until 4) {
            val text: String = when (i) {
                0 -> String.format(Locale.US, "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
                1 -> "วัน${DAYS[cal.get(Calendar.DAY_OF_WEEK) - 1]}ที่ ${cal.get(Calendar.DAY_OF_MONTH)} " +
                    "${MONTHS[cal.get(Calendar.MONTH)]} ${cal.get(Calendar.YEAR) + 543}"
                2 -> if (info.battery >= 0) "${info.battery}%" else "--%"
                else -> {
                    val t = if (info.temp.isNaN()) "--" else Math.round(info.temp).toString()
                    "$t°C"
                }
            }

            val size = BASE[i] * w * cfg.scale(i)
            paint.textSize = size
            paint.color = cfg.color(i)
            paint.typeface = if (i == 0) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            paint.setShadowLayer(size * 0.12f, 0f, size * 0.05f, 0xAA000000.toInt())

            val tw = paint.measureText(text)
            val hh = size * 1.3f

            val cx = cfg.x(i) * w
            val cy = cfg.y(i) * h
            val x = cx - tw / 2
            val fm = paint.fontMetrics
            cv.drawText(text, x, cy - (fm.ascent + fm.descent) / 2, paint)

            if (bounds != null) {
                val pad = w * 0.02f
                bounds[i].set(cx - tw / 2 - pad, cy - hh / 2 - pad, cx + tw / 2 + pad, cy + hh / 2 + pad)
                if (i == sel) {
                    box.strokeWidth = w * 0.004f
                    cv.drawRect(bounds[i], box)
                }
            }
        }
    }
}
