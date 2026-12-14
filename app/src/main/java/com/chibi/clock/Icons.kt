package com.chibi.clock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory

/**
 * ตัดภาพ ui_icons.jpg (ตาราง 2 คอลัมน์ x 4 แถว) เป็น 8 ชิ้น แล้วลบพื้นหลังขาว
 * ลำดับ 0-7: พระอาทิตย์ เมฆฝน แบต สายฟ้า Wi-Fi เฟือง กุญแจ ปฏิทิน
 */
object Icons {
    private var cache: Array<Bitmap?>? = null
    private val ROWS = floatArrayOf(0f, 320f / 1152f, 588f / 1152f, 840f / 1152f, 1f)

    @Synchronized
    fun get(ctx: Context): Array<Bitmap?> {
        cache?.let { return it }
        val arr = arrayOfNulls<Bitmap>(8)
        try {
            val o = BitmapFactory.Options()
            o.inScaled = false
            val src = BitmapFactory.decodeResource(ctx.applicationContext.resources, R.drawable.ui_icons, o)
            if (src != null) {
                for (k in 0 until 8) arr[k] = cut(src, k % 2, k / 2)
                src.recycle()
            }
        } catch (e: Exception) {
        }
        cache = arr
        return arr
    }

    private fun cut(src: Bitmap, col: Int, row: Int): Bitmap? {
        val x0 = col * src.width / 2
        val x1 = (col + 1) * src.width / 2
        val y0 = (ROWS[row] * src.height).toInt()
        val y1 = (ROWS[row + 1] * src.height).toInt()
        val w = x1 - x0
        val h = y1 - y0
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, x0, y0, w, h)

        val gone = BooleanArray(w * h)
        val stack = IntArray(w * h)
        var sp = 0

        fun white(c: Int): Boolean =
            minOf((c shr 16) and 255, (c shr 8) and 255, c and 255) >= 238

        fun push(i: Int) {
            if (!gone[i] && white(px[i])) {
                gone[i] = true
                stack[sp++] = i
            }
        }

        // เริ่มลบจากขอบภาพเข้ามา (ขาวที่อยู่ข้างในรูปจะไม่ถูกลบ เช่น ตาของเฟือง)
        for (x in 0 until w) { push(x); push((h - 1) * w + x) }
        for (y in 0 until h) { push(y * w); push(y * w + w - 1) }
        while (sp > 0) {
            val i = stack[--sp]
            val x = i % w
            val y = i / w
            if (x > 0) push(i - 1)
            if (x < w - 1) push(i + 1)
            if (y > 0) push(i - w)
            if (y < h - 1) push(i + w)
        }

        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        for (i in px.indices) {
            if (gone[i]) {
                px[i] = 0
            } else {
                val x = i % w
                val y = i / w
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
        }
        if (maxX < 0) return null

        val full = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
        val cw = maxX - minX + 1
        val ch = maxY - minY + 1
        val crop = Bitmap.createBitmap(full, minX, minY, cw, ch)
        val s = 256f / maxOf(cw, ch)
        return if (s < 1f) Bitmap.createScaledBitmap(crop, (cw * s).toInt(), (ch * s).toInt(), true) else crop
    }
}
