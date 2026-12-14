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
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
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
private val chips = mutableListOf<Button>()
private val names = arrayOf("เวลา", "วันที่", "แบตเตอรี่", "อุณหภูมิ")
private val palette = intArrayOf(Color.WHITE, Color.BLACK, 0xFFFF8FB1.toInt(), 0xFFFFB6C8.toInt(), 0xFFC9A7FF.toInt(), 0xFF8FD3FF.toInt(), 0xFFA8E6CF.toInt(), 0xFFFFE08A.toInt())
private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
private fun lbl(t: String) = TextView(this).apply { text = t; textSize = 14f; setTextColor(0xFF6B4A5A.toInt()); setPadding(0, dp(10), 0, dp(4)) }
private fun btn(t: String, f: () -> Unit) = Button(this).apply { text = t; isAllCaps = false; setOnClickListener { f() } }
override fun onCreate(savedInstanceState: Bundle?) {
super.onCreate(savedInstanceState)
cfg = Cfg(this)
val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(0xFFFFF5F8.toInt()); fitsSystemWindows = true }
editor = EditorView(this)
root.addView(editor, LinearLayout.LayoutParams(-1, 0, 1.1f))
val sv = ScrollView(this)
val p = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(4), dp(14), dp(24)) }
sv.addView(p); root.addView(sv, LinearLayout.LayoutParams(-1, 0, 1f))
val row = LinearLayout(this)
for (i in 0 until 4) {
val b = btn(names[i]) { editor.sel = i; ui(); editor.invalidate() }.apply { textSize = 12f; setPadding(0, 0, 0, 0) }
chips.add(b); row.addView(b, LinearLayout.LayoutParams(0, -2, 1f))
}
p.addView(row)
p.addView(Switch(this).apply { text = "ล็อกตำแหน่ง"; setOnCheckedChangeListener { buttonView, on -> editor.locked = on } })
p.addView(lbl("ขนาด"))
sizeBar = SeekBar(this).apply {
max = 270
setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
override fun onProgressChanged(s: SeekBar, v: Int, u: Boolean) { if (u && !editor.locked) { cfg.setScale(editor.sel, 0.3f + v / 100f); editor.invalidate() } }
override fun onStartTrackingTouch(s: SeekBar) {}; override fun onStopTrackingTouch(s: SeekBar) {}
})
}
p.addView(sizeBar)
p.addView(lbl("สี"))
val cr = LinearLayout(this)
for (c in palette) {
cr.addView(View(this).apply {
background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(c); setStroke(dp(2), 0xFFCCCCCC.toInt()) }
setOnClickListener { cfg.setColor(editor.sel, c); editor.invalidate() }
}, LinearLayout.LayoutParams(dp(38), dp(38)).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
}
p.addView(HorizontalScrollView(this).apply { addView(cr) })
val place = EditText(this).apply { hint = "พิมพ์อำเภอ/จังหวัด"; setSingleLine(); setText(cfg.place) }
p.addView(lbl("ที่ตั้งสำหรับอุณหภูมิ")); p.addView(place)
val lr = LinearLayout(this)
lr.addView(btn("ค้นหา") { search(place.text.toString().trim()) }, LinearLayout.LayoutParams(0, -2, 1f))
lr.addView(btn("ใช้ GPS") { useGps() }, LinearLayout.LayoutParams(0, -2, 1f))
p.addView(lr)
status = TextView(this).apply { textSize = 13f; text = if (cfg.place.isEmpty()) "ที่ตั้ง: กรุงเทพฯ" else "ที่ตั้ง: " + cfg.place }
p.addView(status)
p.addView(btn("เลือกรูปวอลเปเปอร์") { startActivityForResult(Intent.createChooser(Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }, "เลือกรูป"), 1) })
p.addView(btn("รีเซ็ตตำแหน่ง/ขนาด") { cfg.resetLayout(); ui(); editor.invalidate() })
p.addView(btn("ตั้งเป็นวอลเปเปอร์หน้าจอหลัก") {
try { startActivity(Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply { putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(this@SettingsActivity, ClockWallpaperService::class.java)) }) }
catch (e: Exception) { startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) }
})
setContentView(root); editor.onSel = { ui() }; ui()
Weather.refresh(this) { runOnUiThread { editor.invalidate() } }
}
private fun ui() { sizeBar.progress = ((cfg.scale(editor.sel) - 0.3f) * 100).toInt().coerceIn(0, 270); chips.forEachIndexed { i, b -> b.alpha = if (i == editor.sel) 1f else 0.45f } }
private fun say(t: String) = runOnUiThread { status.text = t }
private fun search(q: String) {
if (q.isEmpty()) return; say("กำลังค้นหา...")
Thread { val r = Weather.geocode(q); if (r == null) say("ไม่พบ") else { cfg.place = r.first; cfg.lat = r.second.toFloat(); cfg.lon = r.third.toFloat(); say("ที่ตั้ง: " + r.first); Weather.refresh(this, true) { runOnUiThread { editor.invalidate() } } } }.start()
}
private fun applyLoc(l: Location) { cfg.place = "GPS"; cfg.lat = l.latitude.toFloat(); cfg.lon = l.longitude.toFloat(); say("ที่ตั้ง: GPS"); Weather.refresh(this, true) { runOnUiThread { editor.invalidate() } } }
private fun useGps() {
if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) { requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION), 7); return }
try {
val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
val l = lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.minByOrNull { it.accuracy }
if (l != null) applyLoc(l) else lm.requestSingleUpdate(LocationManager.NETWORK_PROVIDER, object : LocationListener { override fun onLocationChanged(loc: Location) = applyLoc(loc); override fun onProviderEnabled(p: String) {}; override fun onProviderDisabled(p: String) {}; override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {} }, Looper.getMainLooper())
} catch (e: Exception) { say("เปิด GPS ก่อน") }
}
override fun onRequestPermissionsResult(c: Int, 1. p: Array<out String>, r: IntArray) { if (c == 7 && r.any { it == PackageManager.PERMISSION_GRANTED }) useGps() }
override fun onActivityResult(req: Int, res: Int, d: Intent?) {
if (req == 1 && res == RESULT_OK && d?.data != null) try {
val u = d.data!!; val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, o) }
var ss = 1; while (maxOf(o.outWidth, o.outHeight) / ss > 2400) ss *= 2
var bmp = contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = ss }) } ?: return
var deg = 0; contentResolver.openInputStream(u)?.use { deg = when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) { 6 -> 90; 3 -> 180; 8 -> 270; else -> 0 } }
if (deg != 0) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(deg.toFloat()) }, true)
FileOutputStream(File(filesDir, "bg.jpg")).use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
cfg.bgVer += 1; editor.invalidate(); say("ใส่รูปแล้ว")
} catch (e: Exception) { say("เปิดรูปไม่ได้") }
}
inner class EditorView(c: Context) : View(c) {
var sel = 0; var locked = false; var onSel: (() -> Unit)? = null
private val bounds = Array(4) { RectF() }; private val sw = resources.displayMetrics.widthPixels.toFloat(); private val sh = resources.displayMetrics.heightPixels.toFloat()
private var sc = 1f; private var ox = 0f; private var oy = 0f; private var drag = false; private var lx = 0f; private var ly = 0f
private val frame = Paint().apply { style = Paint.Style.STROKE; color = Color.WHITE; strokeWidth = 3f }
private val scaler = ScaleGestureDetector(c, object : ScaleGestureDetector.SimpleOnScaleGestureListener() { override fun onScale(d: ScaleGestureDetector): Boolean { if (!locked) { cfg.setScale(sel, (cfg.scale(sel) * d.scaleFactor).coerceIn(0.3f, 3f)); invalidate(); onSel?.invoke() }; return true } })
override fun onDraw(cv: Canvas) {
cv.drawColor(0xFF2A2A2A.toInt()); sc = minOf(width / sw, height / sh); ox = (width - sw * sc) / 2; oy = (height - sh * sc) / 2
cv.save(); cv.translate(ox, oy); cv.scale(sc, sc); cv.clipRect(0f, 0f, sw, sh)
Renderer.background(cv, sw, sh, BgCache.get(context, cfg)); Renderer.draw(cv, sw, sh, cfg, Info.read(context), emptyArray(), bounds, sel)
cv.restore(); cv.drawRect(ox, oy, ox + sw * sc, oy + sh * sc, frame)
}
override fun onTouchEvent(e: MotionEvent): Boolean {
scaler.onTouchEvent(e); val px = (e.x - ox) / sc; val py = (e.y - oy) / sc
when (e.actionMasked) {
MotionEvent.ACTION_DOWN -> { val hit = (3 downTo 0).firstOrNull { bounds[it].contains(px, py) } ?: -1; if (hit >= 0) { sel = hit; drag = true; lx = px; ly = py; onSel?.invoke(); invalidate() } }
MotionEvent.ACTION_MOVE -> if (drag && !locked && e.pointerCount == 1 && !scaler.isInProgress) { cfg.setPos(sel, (cfg.x(sel) + (px - lx) / sw).coerceIn(0f, 1f), (cfg.y(sel) + (py - ly) / sh).coerceIn(0f, 1f)); lx = px; ly = py; invalidate() }
MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> drag = false
}
return true
}
}
}
