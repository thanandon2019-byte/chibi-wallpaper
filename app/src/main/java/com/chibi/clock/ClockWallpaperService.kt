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
        private val cfg = Cfg(svc)
        private var visible = false
        private var registered = false

        private val tick = object : Runnable {
            override fun run() {
                draw()
                Weather.refresh(svc) { hd.post { draw() } }
                if (visible) hd.postDelayed(this, 10000)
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
            if (v) {
                if (!registered) {
                    ContextCompat.registerReceiver(
                        svc, recv, IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                        ContextCompat.RECEIVER_NOT_EXPORTED
                    )
                    registered = true
                }
                hd.post(tick)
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
            stopReceiver()
            super.onDestroy()
        }

        private fun stopReceiver() {
            if (registered) {
                try {
                    svc.unregisterReceiver(recv)
                } catch (e: Exception) {
                }
                registered = false
            }
        }

        private fun draw() {
            val sh = surfaceHolder
            var cv: Canvas? = null
            try {
                cv = sh.lockCanvas()
                if (cv != null) {
                    val w = cv.width.toFloat()
                    val h = cv.height.toFloat()
                    Renderer.background(cv, w, h, BgCache.get(svc, cfg))
                    Renderer.draw(cv, w, h, cfg, Info.read(svc), Icons.get(svc), null, -1)
                }
            } catch (e: Exception) {
            } finally {
                if (cv != null) {
                    try {
                        sh.unlockCanvasAndPost(cv)
                    } catch (e: Exception) {
                    }
                }
            }
        }
    }
}
