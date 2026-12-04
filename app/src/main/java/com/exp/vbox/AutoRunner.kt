package com.exp.vbox

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import org.json.JSONObject
import java.io.File
import java.util.Random

/**
 * Rolagem/curtida automática DENTRO do TikTok virtual (sem acessibilidade e sem APK extra).
 * Roda no processo virtual; lê a configuração do arquivo escrito pela tela do VBox.
 * Só gera toques normais na tela (deslizar para cima, duplo toque para curtir).
 */
object AutoRunner {
    const val CFG = "/data/user/0/com.exp.vbox/files/vbox_auto.json"
    private val main = Handler(Looper.getMainLooper())
    private val rnd = Random()
    @Volatile private var cur: Activity? = null
    @Volatile private var injecting = false
    @Volatile private var lastTouch = 0L
    @Volatile private var enabledSince = 0L
    @Volatile private var wasOn = false

    /** Marca toques de verdade (do usuário) para pausar a automação enquanto ele mexe. */
    private class TouchCb(val o: android.view.Window.Callback) : android.view.Window.Callback by o {
        override fun dispatchTouchEvent(event: MotionEvent): Boolean {
            if (!injecting) lastTouch = SystemClock.uptimeMillis()
            return o.dispatchTouchEvent(event)
        }
    }
    private fun wrap(a: Activity) {
        try {
            val cb = a.window.callback
            if (cb != null && cb !is TouchCb) a.window.callback = TouchCb(cb)
        } catch (_: Throwable) {}
    }
    private val procStart = System.currentTimeMillis()
    @Volatile private var started = false

    fun onResume(a: Activity) { cur = a; start() }
    fun onPause(a: Activity) { if (cur === a) cur = null }

    private fun start() {
        if (started) return
        started = true
        main.postDelayed(tick, 3000)
    }

    private val tick = object : Runnable {
        override fun run() {
            var next = 2000L
            try {
                val f = File(CFG)
                val a = cur
                if (f.exists() && a != null) {
                    val j = JSONObject(f.readText())
                    // so vale se "Ligar" foi tocado DEPOIS desta abertura do TikTok
                    val on = j.optBoolean("on", false) && j.optLong("ts", 0L) > procStart
                    if (!on) { next = 2000L }
                    if (false) {
                    } else if (on) {
                        val min = j.optInt("min", 8).coerceAtLeast(2)
                        val max = j.optInt("max", 15).coerceAtLeast(min)
                        val like = j.optInt("likePct", 30).coerceIn(0, 100)
                        if (rnd.nextInt(100) < like) doubleTap(a)
                        main.postDelayed({ cur?.let { swipeUp(it) } }, 900)
                        next = (min + rnd.nextInt(max - min + 1)) * 1000L
                    }
                }
            } catch (t: Throwable) {
                android.util.Log.w("VBOX", "auto: " + t)
            }
            main.postDelayed(this, next)
        }
    }

    private fun send(a: Activity, action: Int, x: Float, y: Float, down: Long) {
        val e = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0)
        e.source = android.view.InputDevice.SOURCE_TOUCHSCREEN
        injecting = true
        try { a.window.decorView.dispatchTouchEvent(e) } finally { injecting = false }
        e.recycle()
    }

    private fun swipeUp(a: Activity) {
        val v = a.window.decorView
        val w = v.width.toFloat(); val h = v.height.toFloat()
        if (w <= 0f) return
        val x = w * (0.4f + rnd.nextFloat() * 0.2f)
        val y0 = h * 0.75f; val y1 = h * 0.25f
        val down = SystemClock.uptimeMillis()
        send(a, MotionEvent.ACTION_DOWN, x, y0, down)
        val steps = 8
        for (i in 1..steps) {
            val t = i
            main.postDelayed({ send(a, MotionEvent.ACTION_MOVE, x, y0 + (y1 - y0) * t / steps, down) }, (t * 25).toLong())
        }
        main.postDelayed({ send(a, MotionEvent.ACTION_UP, x, y1, down) }, (steps * 25 + 30).toLong())
    }

    private fun doubleTap(a: Activity) {
        val v = a.window.decorView
        val x = v.width * 0.45f; val y = v.height * 0.45f
        for (k in 0..1) {
            main.postDelayed({
                val d = SystemClock.uptimeMillis()
                send(a, MotionEvent.ACTION_DOWN, x, y, d)
                send(a, MotionEvent.ACTION_UP, x, y, d)
            }, (k * 110).toLong())
        }
    }
}
