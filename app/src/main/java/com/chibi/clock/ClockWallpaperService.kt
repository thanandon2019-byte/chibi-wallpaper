package com.chibi.clock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.core.content.ContextCompat

class ClockWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = ClockEngine()

    inner class ClockEngine : Engine() {
        private val hd = Handler(Looper.getMainLooper())
        private val svc = this@ClockWallpaperService
        private var visible = false
        private var registered = false

        private val tick = object : Runnable {
            override fun run() {
                draw()
                if (visible) {
                    hd.removeCallbacks(this)
                    val delay = 1000L - (System.currentTimeMillis() % 1000L)
                    hd.postDelayed(this, delay)
                }
            }
        }

        private val weatherTick = object : Runnable {
            override fun run() {
                Weather.refresh(svc) { hd.post { draw() } }
                if (visible) {
                    hd.removeCallbacks(this)
                    hd.postDelayed(this, 300000L)
                }
            }
        }

        private val recv = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                draw()
            }
        }

        override fun onVisibilityChanged(v: Boolean) {
            visible = v
            hd.removeCallbacks(tick)
            hd.removeCallbacks(weatherTick)
            if (v) {
                if (!registered) {
                    val filter = IntentFilter().apply {
                        addAction(Intent.ACTION_BATTERY_CHANGED)
                        addAction(Intent.ACTION_TIME_TICK)
                        addAction(Intent.ACTION_TIME_CHANGED)
                        addAction(Intent.ACTION_DATE_CHANGED)
                    }
                    ContextCompat.registerReceiver(
                        svc, recv, filter,
                        ContextCompat.RECEIVER_EXPORTED
                    )
                    registered = true
                }
                hd.post(tick)
                hd.post(weatherTick)
            } else {
                stopReceiver()
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            draw()
        }

        override fun onDestroy() {
            hd.removeCallbacks(tick)
            hd.removeCallbacks(weatherTick)
            stopReceiver()
            super.onDestroy()
        }

        private fun stopReceiver() {
            if (registered) {
                try {
                    svc.unregisterReceiver(recv)
                } catch (_: Exception) {
                }
                registered = false
            }
        }

        private fun draw() {
            val sh = surfaceHolder ?: return
            var cv: Canvas? = null
            try {
                cv = sh.lockCanvas()
                if (cv != null) {
                    val cfg = Cfg(svc)
                    val w = cv.width.toFloat()
                    val h = cv.height.toFloat()
                    Renderer.background(cv, w, h, BgCache.get(svc, cfg))
                    Renderer.draw(cv, w, h, cfg, Info.read(svc), emptyArray(), null, -1)
                }
            } catch (_: Exception) {
            } finally {
                if (cv != null) {
                    try {
                        sh.unlockCanvasAndPost(cv)
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }
}
