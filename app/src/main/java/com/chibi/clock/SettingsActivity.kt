package com.chibi.clock
import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.location.*
import android.media.ExifInterface
import android.net.Uri
import android.os.*
import android.view.*
import android.widget.*
import java.io.*
class SettingsActivity : Activity() {
private lateinit var cfg: Cfg
private lateinit var editor: EditorView
private lateinit var sizeBar: SeekBar
private lateinit var status: TextView
private val chips = ArrayList()
private val names = arrayOf("เวลา", "วันที่", "แบตเตอรี่", "อุณหภูมิ")
private val palette = intArrayOf(
Color.WHITE, Color.BLACK, 0xFFFF8FB1.toInt(), 0xFFFFB6C8.toInt(),
0xFFC9A7FF.toInt(), 0xFF8FD3FF.toInt(), 0xFFA8E6CF.toInt(), 0xFFFFE08A.toInt(),
0xFFFFB36B.toInt(), 0xFFFF6B6B.toInt(), 0xFF5FD0C8.toInt(), 0xFF888888.toInt()
)
private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
private fun label(t: String) = TextView(this).apply {
text = t; textSize = 14f; setTextColor(0xFF6B4A5A.toInt()); setPadding(0, dp(12), 0, dp(4))
}
private fun button(t: String, f: () -> Unit) = Button(this).apply {
text = t; isAllCaps = false; setOnClickListener { f() }
}
override fun onCreate(savedInstanceState: Bundle?) {
super.onCreate(savedInstanceState)
cfg = Cfg(this)
val root = LinearLayout(this).apply {
orientation = LinearLayout.VERTICAL; setBackgroundColor(0xFFFFF5F8.toInt()); fitsSystemWindows = true
}
val title = TextView(this).apply {
text = "ตั้งค่าหน้าจอนาฬิกา"; textSize = 18f; setTextColor(0xFF6B4A5A.toInt()); setPadding(dp(12), dp(8), dp(12), dp(8))
}
root.addView(title)
editor = EditorView(this)
root.addView(editor, LinearLayout.LayoutParams(-1, 0, 1.1f))
val sv = ScrollView(this)
val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(4), dp(14), dp(28)) }
sv.addView(panel)
root.addView(sv, LinearLayout.LayoutParams(-1, 0, 1f))
panel.addView(label("แตะชิ้นบนจอ หรือเลือกที่นี่ แล้วลากเพื่อย้าย / บีบสองนิ้วเพื่อขยาย"))
val chipRow = LinearLayout(this)
for (i in 0 until 4) {
val b = button(names[i]) { editor.sel = i; refreshUi(); editor.invalidate() }.apply { textSize = 12f; setPadding(0, 0, 0, 0) }
chips.add(b)
chipRow.addView(b, LinearLayout.LayoutParams(0, -2, 1f))
}
panel.addView(chipRow)
panel.addView(Switch(this).apply {
text = "ล็อกตำแหน่ง (กันลากพลาด)"; setPadding(0, dp(10), 0, dp(4)); setOnCheckedChangeListener { _, on -> editor.locked = on }
})
panel.addView(label("ขนาด"))
sizeBar = SeekBar(this).apply {
max = 270
setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
override fun onProgressChanged(s: SeekBar, p: Int, u: Boolean) {
if (u && !editor.locked) { cfg.setScale(editor.sel, 0.3f + p / 100f); editor.invalidate() }
}
override fun onStartTrackingTouch(s: SeekBar) {}
override fun onStopTrackingTouch(s: SeekBar) {}
})
}
panel.addView(sizeBar)
panel.addView(label("สี"))
val hs = HorizontalScrollView(this)
val colorRow = LinearLayout(this)
for (c in palette) {
val v = View(this).apply {
background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(c); setStroke(dp(2), 0xFFCCCCCC.toInt()) }
setOnClickListener { cfg.setColor(editor.sel, c); editor.invalidate() }
}
colorRow.addView(v, LinearLayout.LayoutParams(dp(40), dp(40)).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
}
hs.addView(colorRow)
panel.addView(hs)
panel.addView(label("ที่ตั้งสำหรับอุณหภูมิ"))
val place = EditText(this).apply { hint = "พิมพ์อำเภอ/จังหวัด เช่น จอมทอง เชียงใหม่"; setSingleLine(); setText(cfg.place) }
panel.addView(place)
val locRow = LinearLayout(this)
locRow.addView(button("ค้นหาที่ตั้ง") { search(place.text.toString().trim()) }, LinearLayout.LayoutParams(0, -2, 1f))
locRow.addView(button("ใช้ GPS") { useGps() }, LinearLayout.LayoutParams(0, -2, 1f))
panel.addView(locRow)
status = TextView(this).apply {
textSize = 13f; setTextColor(0xFF888888.toInt())
text = if (cfg.place.isEmpty()) "ยังไม่ได้ตั้งที่ตั้ง (ตอนนี้ใช้กรุงเทพฯ)" else "ที่ตั้ง: ${cfg.place}"
}
panel.addView(status)
panel.addView(label("รูปวอลเปเปอร์"))
panel.addView(button("เลือกรูปจากแกลเลอรี") {
startActivityForResult(Intent.createChooser(Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }, "เลือกรูป"), 1)
})
panel.addView(button("รีเซ็ตตำแหน่ง/ขนาดทั้งหมด") { cfg.resetLayout(); refreshUi(); editor.invalidate() })
panel.addView(button("ตั้งเป็นวอลเปเปอร์หน้าจอหลัก") { applyWallpaper() }.apply { textSize = 16f })
setContentView(root)
editor.onSel = { refreshUi() }
refreshUi()
Weather.refresh(this) { runOnUiThread { editor.invalidate() } }
}
private fun refreshUi() {
sizeBar.progress = ((cfg.scale(editor.sel) - 0.3f) * 100).toInt().coerceIn(0, 270)
for (i in chips.indices) chips[i].alpha = if (i == editor.sel) 1f else 0.45f
}
private fun say(t: String) = runOnUiThread { status.text = t }
private fun applyWallpaper() {
try {
startActivity(Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(this@SettingsActivity, ClockWallpaperService::class.java))
})
} catch (e: Exception) {
startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
}
}
private fun search(q: String) {
if (q.isEmpty()) { say("พิมพ์ชื่ออำเภอก่อน"); return }
say("กำลังค้นหา...")
Thread {
val r = Weather.geocode(q)
if (r == null) say("ไม่พบ ลองพิมพ์ใหม่ เช่น เพิ่มชื่อจังหวัด")
else {
cfg.place = r.first; cfg.lat = r.second.toFloat(); cfg.lon = r.third.toFloat()
say("ที่ตั้ง: ${r.first}")
Weather.refresh(this, true) { runOnUiThread { editor.invalidate() } }
}
}.start()
}
private fun applyLoc(l: Location) {
cfg.place = "ตำแหน่ง GPS"; cfg.lat = l.latitude.toFloat(); cfg.lon = l.longitude.toFloat()
say("ที่ตั้ง: ตำแหน่ง GPS (จำพิกัดไว้แล้ว)")
Weather.refresh(this, true) { runOnUiThread { editor.invalidate() } }
}
private fun useGps() {
val ok = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
if (!ok) { requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION), 7); return }
say("กำลังหาตำแหน่ง...")
try {
val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
var best: Location? = null
for (p in lm.getProviders(true)) {
val l = lm.getLastKnownLocation(p)
if (l != null && (best == null || l.accuracy < best.accuracy)) best = l
}
if (best != null) applyLoc(best)
else {
val p = if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) LocationManager.NETWORK_PROVIDER else LocationManager.GPS_PROVIDER
lm.requestSingleUpdate(p, object : LocationListener {
override fun onLocationChanged(l: Location) = applyLoc(l)
override fun onProviderEnabled(p: String) {}
override fun onProviderDisabled(p: String) {}
override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
}, Looper.getMainLooper())
}
} catch (e: Exception) { say("หาตำแหน่งไม่ได้ ลองเปิด GPS หรือใช้ปุ่มค้นหาแทน") }
}
override fun onRequestPermissionsResult(code: Int, perms: Array, res: IntArray) {
super.onRequestPermissionsResult(code, perms, res)
if (code == 7 && res.any { it == PackageManager.PERMISSION_GRANTED }) useGps()
else if (code == 7) say("ไม่ได้อนุญาตตำแหน่ง ใช้ปุ่มค้นหาอำเภอแทนได้")
}
override fun onActivityResult(req: Int, res: Int, data: Intent?) {
super.onActivityResult(req, res, data)
if (req == 1 && res == RESULT_OK && data?.data != null) saveBg(data.data!!)
}
private fun saveBg(u: Uri) {
try {
val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, o) }
var ss = 1
while (maxOf(o.outWidth, o.outHeight) / ss > 2400) ss *= 2
var bmp = contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = ss }) } ?: return
var deg = 0
contentResolver.openInputStream(u)?.use {
deg = when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) { 6 -> 90; 3 -> 180; 8 -> 270; else -> 0 }
}
if (deg != 0) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(deg.toFloat()) }, true)
FileOutputStream(File(filesDir, "bg.jpg")).use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
cfg.bgVer += 1; editor.invalidate(); say("ใส่รูปแล้ว กดตั้งเป็นวอลเปเปอร์หน้าจอหลักได้เลย")
} catch (e: Exception) { say("เปิดรูปไม่ได้ ลองเลือกรูปอื่น") }
}
inner class EditorView(c: Context) : View(c) {
var sel = 0; var locked = false; var onSel: (() -> Unit)? = null
private val bounds = Array(4) { RectF() }
private val sw = resources.displayMetrics.widthPixels.toFloat()
private val sh = resources.displayMetrics.heightPixels.toFloat()
private var sc = 1f; private var ox = 0f; private var oy = 0f; private var drag = false; private var lx = 0f; private var ly = 0f
private val frame = Paint().apply { style = Paint.Style.STROKE; color = Color.WHITE; strokeWidth = 3f }
private val scaler = ScaleGestureDetector(c, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
override fun onScale(d: ScaleGestureDetector): Boolean {
if (!locked) { cfg.setScale(sel, (cfg.scale(sel) * d.scaleFactor).coerceIn(0.3f, 3f)); invalidate(); onSel?.invoke() }
return true
}
})
override fun onDraw(cv: Canvas) {
cv.drawColor(0xFF2A2A2A.toInt())
sc = minOf(width / sw, height / sh); ox = (width - sw * sc) / 2; oy = (height - sh * sc) / 2
cv.save(); cv.translate(ox, oy); cv.scale(sc, sc); cv.clipRect(0f, 0f, sw, sh)
Renderer.background(cv, sw, sh, BgCache.get(context, cfg))
Renderer.draw(cv, sw, sh, cfg, Info.read(context), emptyArray(), bounds, sel)
cv.restore(); cv.drawRect(ox, oy, ox + sw * sc, oy + sh * sc, frame)
}
override fun onTouchEvent(e: MotionEvent): Boolean {
scaler.onTouchEvent(e)
val px = (e.x - ox) / sc; val py = (e.y - oy) / sc
when (e.actionMasked) {
MotionEvent.ACTION_DOWN -> {
val hit = (3 downTo 0).firstOrNull { bounds[it].contains(px, py) } ?: -1
if (hit >= 0) { sel = hit; drag = true; lx = px; ly = py; onSel?.invoke(); invalidate() }
}
MotionEvent.ACTION_MOVE -> if (drag && !locked && e.pointerCount == 1 && !scaler.isInProgress) {
cfg.setPos(sel, (cfg.x(sel) + (px - lx) / sw).coerceIn(0f, 1f), (cfg.y(sel) + (py - ly) / sh).coerceIn(0f, 1f))
lx = px; ly = py; invalidate()
}
MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> drag = false
}
return true
}
}
}
