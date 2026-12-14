package com.chibi.clock

import android.Manifest
import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import java.io.File
import java.io.FileOutputStream

class SettingsActivity : Activity() {

    private lateinit var cfg: Cfg
    private lateinit var editor: EditorView
    private lateinit var sizeBar: SeekBar
    private lateinit var status: TextView
    private val chips = ArrayList<Button>()
    private val names = arrayOf("เวลา", "วันที่", "แบต", "อากาศ", "เน็ต")
    private val palette = intArrayOf(
        Color.WHITE, Color.BLACK, 0xFFFF8FB1.toInt(), 0xFFFFB6C8.toInt(),
        0xFFC9A7FF.toInt(), 0xFF8FD3FF.toInt(), 0xFFA8E6CF.toInt(), 0xFFFFE08A.toInt(),
        0xFFFFB36B.toInt(), 0xFFFF6B6B.toInt(), 0xFF5FD0C8.toInt(), 0xFF888888.toInt()
    )

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun label(t: String): TextView {
        val tv = TextView(this)
        tv.text = t
        tv.textSize = 14f
        tv.setTextColor(0xFF6B4A5A.toInt())
        tv.setPadding(0, dp(12), 0, dp(4))
        return tv
    }

    private fun button(t: String, onClick: () -> Unit): Button {
        val b = Button(this)
        b.text = t
        b.isAllCaps = false
        b.setOnClickListener { onClick() }
        return b
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cfg = Cfg(this)
        val icons = Icons.get(this)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(0xFFFFF5F8.toInt())
        root.fitsSystemWindows = true

        // หัวข้อ + ไอคอนเฟือง
        val title = LinearLayout(this)
        title.gravity = Gravity.CENTER_VERTICAL
        title.setPadding(dp(12), dp(6), dp(12), dp(6))
        val gear = ImageView(this)
        icons[5]?.let { gear.setImageBitmap(it) }
        title.addView(gear, LinearLayout.LayoutParams(dp(32), dp(32)))
        val tt = TextView(this)
        tt.text = "  ตั้งค่านาฬิกาจิบิ"
        tt.textSize = 18f
        tt.setTextColor(0xFF6B4A5A.toInt())
        title.addView(tt)
        root.addView(title)

        editor = EditorView(this)
        root.addView(editor, LinearLayout.LayoutParams(-1, 0, 1.1f))

        val sv = ScrollView(this)
        val panel = LinearLayout(this)
        panel.orientation = LinearLayout.VERTICAL
        panel.setPadding(dp(14), dp(4), dp(14), dp(28))
        sv.addView(panel)
        root.addView(sv, LinearLayout.LayoutParams(-1, 0, 1f))

        // เลือกชิ้น
        panel.addView(label("แตะชิ้นบนจอ หรือเลือกที่นี่ แล้วลากเพื่อย้าย / บีบสองนิ้วเพื่อขยาย"))
        val chipRow = LinearLayout(this)
        for (i in 0 until 5) {
            val b = button(names[i]) {
                editor.sel = i
                refreshUi()
                editor.invalidate()
            }
            b.textSize = 12f
            b.setPadding(0, 0, 0, 0)
            chips.add(b)
            chipRow.addView(b, LinearLayout.LayoutParams(0, -2, 1f))
        }
        panel.addView(chipRow)

        // ล็อกตำแหน่ง + ไอคอนกุญแจ
        val lockRow = LinearLayout(this)
        lockRow.gravity = Gravity.CENTER_VERTICAL
        val lockIcon = ImageView(this)
        icons[6]?.let { lockIcon.setImageBitmap(it) }
        lockRow.addView(lockIcon, LinearLayout.LayoutParams(dp(30), dp(30)))
        val sw = Switch(this)
        sw.text = "  ล็อกตำแหน่ง (กันลากพลาด)"
        sw.setOnCheckedChangeListener { _, on -> editor.locked = on }
        lockRow.addView(sw, LinearLayout.LayoutParams(-1, -2))
        panel.addView(lockRow)

        // ขนาด
        panel.addView(label("ขนาด"))
        sizeBar = SeekBar(this)
        sizeBar.max = 270
        sizeBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar, p: Int, fromUser: Boolean) {
                if (fromUser && !editor.locked) {
                    cfg.setScale(editor.sel, 0.3f + p / 100f)
                    editor.invalidate()
                }
            }
            override fun onStartTrackingTouch(s: SeekBar) {}
            override fun onStopTrackingTouch(s: SeekBar) {}
        })
        panel.addView(sizeBar)

        // สี
        panel.addView(label("สี"))
        val hs = HorizontalScrollView(this)
        val colorRow = LinearLayout(this)
        for (c in palette) {
            val v = View(this)
            val g = GradientDrawable()
            g.shape = GradientDrawable.OVAL
            g.setColor(c)
            g.setStroke(dp(2), 0xFFCCCCCC.toInt())
            v.background = g
            v.setOnClickListener {
                cfg.setColor(editor.sel, c)
                editor.invalidate()
            }
            val lp = LinearLayout.LayoutParams(dp(40), dp(40))
            lp.setMargins(dp(4), dp(4), dp(4), dp(4))
            colorRow.addView(v, lp)
        }
        hs.addView(colorRow)
        panel.addView(hs)

        // อากาศ: อำเภอ / GPS
        panel.addView(label("ที่ตั้งสำหรับอากาศ"))
        val place = EditText(this)
        place.hint = "พิมพ์อำเภอ/จังหวัด เช่น แม่ริม เชียงใหม่"
        place.setSingleLine()
        place.setText(cfg.place)
        panel.addView(place)
        val locRow = LinearLayout(this)
        locRow.addView(button("ค้นหาที่ตั้ง") { search(place.text.toString().trim()) },
            LinearLayout.LayoutParams(0, -2, 1f))
        locRow.addView(button("ใช้ GPS") { useGps() }, LinearLayout.LayoutParams(0, -2, 1f))
        panel.addView(locRow)
        status = TextView(this)
        status.textSize = 13f
        status.setTextColor(0xFF888888.toInt())
        status.text = if (cfg.place.isEmpty()) "ยังไม่ได้ตั้งที่ตั้ง (ตอนนี้ใช้กรุงเทพฯ)" else "ที่ตั้ง: ${cfg.place}"
        panel.addView(status)

        // ปุ่มหลัก
        panel.addView(label("รูปวอลเปเปอร์"))
        panel.addView(button("เลือกรูปจากแกลเลอรี") {
            val i = Intent(Intent.ACTION_GET_CONTENT)
            i.type = "image/*"
            startActivityForResult(Intent.createChooser(i, "เลือกรูป"), 1)
        })
        panel.addView(button("รีเซ็ตตำแหน่ง/ขนาดทั้งหมด") {
            cfg.resetLayout()
            refreshUi()
            editor.invalidate()
        })
        val setBtn = button("ตั้งเป็นวอลเปเปอร์หน้าจอหลัก") { applyWallpaper() }
        setBtn.textSize = 16f
        panel.addView(setBtn)

        setContentView(root)
        editor.onSel = { refreshUi() }
        refreshUi()
        Weather.refresh(this) { runOnUiThread { editor.invalidate() } }
    }

    private fun refreshUi() {
        sizeBar.progress = ((cfg.scale(editor.sel) - 0.3f) * 100).toInt().coerceIn(0, 270)
        for (i in chips.indices) chips[i].alpha = if (i == editor.sel) 1f else 0.45f
    }

    private fun say(t: String) {
        runOnUiThread { status.text = t }
    }

    private fun applyWallpaper() {
        try {
            val i = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            i.putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this, ClockWallpaperService::class.java)
            )
            startActivity(i)
        } catch (e: Exception) {
            startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
        }
    }

    // ---------- อากาศ ----------
    private fun search(q: String) {
        if (q.isEmpty()) {
            say("พิมพ์ชื่ออำเภอก่อน")
            return
        }
        say("กำลังค้นหา...")
        Thread {
            val r = Weather.geocode(q)
            if (r == null) {
                say("ไม่พบ ลองพิมพ์ใหม่ เช่น เพิ่มชื่อจังหวัด")
            } else {
                cfg.place = r.first
                cfg.lat = r.second.toFloat()
                cfg.lon = r.third.toFloat()
                say("ที่ตั้ง: ${r.first}")
                Weather.refresh(this, true) { runOnUiThread { editor.invalidate() } }
            }
        }.start()
    }

    private fun applyLoc(l: Location) {
        cfg.place = "ตำแหน่ง GPS"
        cfg.lat = l.latitude.toFloat()
        cfg.lon = l.longitude.toFloat()
        say("ที่ตั้ง: ตำแหน่ง GPS (จำพิกัดไว้แล้ว)")
        Weather.refresh(this, true) { runOnUiThread { editor.invalidate() } }
    }

    private fun useGps() {
        val ok = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!ok) {
            requestPermissions(
                arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION), 7
            )
            return
        }
        say("กำลังหาตำแหน่ง...")
        try {
            val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
            var best: Location? = null
            for (p in lm.getProviders(true)) {
                val l = lm.getLastKnownLocation(p)
                if (l != null && (best == null || l.accuracy < best.accuracy)) best = l
            }
            if (best != null) {
                applyLoc(best)
            } else {
                val p = if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER))
                    LocationManager.NETWORK_PROVIDER else LocationManager.GPS_PROVIDER
                lm.requestSingleUpdate(p, object : LocationListener {
                    override fun onLocationChanged(l: Location) {
                        applyLoc(l)
                    }
                    override fun onProviderEnabled(p: String) {}
                    override fun onProviderDisabled(p: String) {}
                    override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
                }, Looper.getMainLooper())
            }
        } catch (e: Exception) {
            say("หาตำแหน่งไม่ได้ ลองเปิด GPS หรือใช้ปุ่มค้นหาแทน")
        }
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(code, perms, res)
        if (code == 7 && res.any { it == PackageManager.PERMISSION_GRANTED }) useGps()
        else if (code == 7) say("ไม่ได้อนุญาตตำแหน่ง ใช้ปุ่มค้นหาอำเภอแทนได้")
    }

    // ---------- รูปวอลเปเปอร์ ----------
    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        val u = data?.data
        if (req == 1 && res == RESULT_OK && u != null) saveBg(u)
    }

    private fun saveBg(u: Uri) {
        try {
            val o = BitmapFactory.Options()
            o.inJustDecodeBounds = true
            contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, o) }
            var ss = 1
            while (maxOf(o.outWidth, o.outHeight) / ss > 2400) ss *= 2
            val o2 = BitmapFactory.Options()
            o2.inSampleSize = ss
            var bmp: Bitmap = contentResolver.openInputStream(u)?.use {
                BitmapFactory.decodeStream(it, null, o2)
            } ?: return
            var deg = 0
            contentResolver.openInputStream(u)?.use {
                val ex = ExifInterface(it)
                deg = when (ex.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            }
            if (deg != 0) {
                val m = Matrix()
                m.postRotate(deg.toFloat())
                bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
            }
            FileOutputStream(File(filesDir, "bg.jpg")).use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            cfg.bgVer = cfg.bgVer + 1
            editor.invalidate()
            say("ใส่รูปแล้ว กด \"ตั้งเป็นวอลเปเปอร์\" ได้เลย")
        } catch (e: Exception) {
            say("เปิดรูปไม่ได้ ลองเลือกรูปอื่น")
        }
    }

    // ---------- พื้นที่ตัวอย่าง ลากวางได้ ----------
    inner class EditorView(c: Context) : View(c) {
        var sel = 0
        var locked = false
        var onSel: (() -> Unit)? = null

        private val bounds = Array(5) { RectF() }
        private val dm = resources.displayMetrics
        private val sw = dm.widthPixels.toFloat()
        private val sh = dm.heightPixels.toFloat()
        private var sc = 1f
        private var ox = 0f
        private var oy = 0f
        private var drag = false
        private var lx = 0f
        private var ly = 0f
        private val icons = Icons.get(c)
        private val frame = Paint().apply {
            style = Paint.Style.STROKE
            color = Color.WHITE
            strokeWidth = 3f
        }
        private val scaler = ScaleGestureDetector(c, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(d: ScaleGestureDetector): Boolean {
                if (!locked) {
                    cfg.setScale(sel, (cfg.scale(sel) * d.scaleFactor).coerceIn(0.3f, 3f))
                    invalidate()
                    onSel?.invoke()
                }
                return true
            }
        })

        override fun onDraw(cv: Canvas) {
            cv.drawColor(0xFF2A2A2A.toInt())
            sc = minOf(width / sw, height / sh)
            ox = (width - sw * sc) / 2
            oy = (height - sh * sc) / 2
            cv.save()
            cv.translate(ox, oy)
            cv.scale(sc, sc)
            cv.clipRect(0f, 0f, sw, sh)
            Renderer.background(cv, sw, sh, BgCache.get(context, cfg))
            Renderer.draw(cv, sw, sh, cfg, Info.read(context), icons, bounds, sel)
            cv.restore()
            cv.drawRect(ox, oy, ox + sw * sc, oy + sh * sc, frame)
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            scaler.onTouchEvent(e)
            val px = (e.x - ox) / sc
            val py = (e.y - oy) / sc
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    var hit = -1
                    for (i in 4 downTo 0) {
                        if (bounds[i].contains(px, py)) {
                            hit = i
                            break
                        }
                    }
                    if (hit >= 0) {
                        sel = hit
                        drag = true
                        lx = px
                        ly = py
                        onSel?.invoke()
                        invalidate()
                    }
                }
                MotionEvent.ACTION_MOVE -> {
                    if (drag && !locked && e.pointerCount == 1 && !scaler.isInProgress) {
                        cfg.setPos(
                            sel,
                            (cfg.x(sel) + (px - lx) / sw).coerceIn(0f, 1f),
                            (cfg.y(sel) + (py - ly) / sh).coerceIn(0f, 1f)
                        )
                        lx = px
                        ly = py
                        invalidate()
                    }
                }
                MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_POINTER_UP -> drag = false
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> drag = false
            }
            return true
        }
    }
}
