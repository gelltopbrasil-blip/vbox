package com.exp.vbox

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.os.Debug
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import top.niunaijun.blackbox.BlackBoxCore

/**
 * Tela leve (sem layout XML, sem biblioteca de UI): só TikTok Lite e Gmail.
 * Cada "cópia" fica num espaço (userId) separado dentro do motor.
 */
class MainActivity : Activity() {

    private class Slot(val label: String, val pkg: String, val user: Int)

    private val TIKTOK = "com.zhiliaoapp.musically.go"
    private val GMAIL = "com.google.android.gm"

    private val h = Handler(Looper.getMainLooper())
    private lateinit var box: LinearLayout
    private lateinit var ramTv: TextView
    private val statusViews = HashMap<String, TextView>()
    private var slots = listOf<Slot>()

    private val ramTick = object : Runnable {
        override fun run() {
            ramTv.text = ramText()
            h.postDelayed(this, 3000)
        }
    }

    private fun copies(): Int = getSharedPreferences("vbox", MODE_PRIVATE).getInt("copies", 1).coerceIn(1, 3)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val sv = ScrollView(this)
        box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(24))
        }
        sv.addView(box)
        setContentView(sv)
        build()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        h.post(ramTick)
    }

    override fun onPause() {
        super.onPause()
        h.removeCallbacks(ramTick)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun tv(t: String, size: Float = 14f, bold: Boolean = false) = TextView(this).apply {
        text = t; textSize = size
        if (bold) setTypeface(null, Typeface.BOLD)
    }

    private fun btn(t: String, f: () -> Unit) = Button(this).apply {
        text = t; textSize = 12f; isAllCaps = false
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        setOnClickListener { f() }
    }

    private fun build() {
        box.removeAllViews()
        statusViews.clear()
        box.addView(tv("VBox", 22f, true))
        ramTv = tv(ramText(), 12f)
        box.addView(ramTv)

        // cópias de TikTok
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(10), 0, dp(4)) }
        row.addView(tv("Cópias do TikTok Lite: ${copies()}  (cada uma gasta RAM)", 13f).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        row.addView(btn("−") { setCopies(copies() - 1) })
        row.addView(btn("+") { setCopies(copies() + 1) })
        box.addView(row)

        slots = (0 until copies()).map { Slot("TikTok Lite #${it + 1}", TIKTOK, it) } + Slot("Gmail", GMAIL, 0)

        for (s in slots) {
            box.addView(tv(s.label, 16f, true).apply { setPadding(0, dp(14), 0, 0) })
            val st = tv("", 12f)
            statusViews[key(s)] = st
            box.addView(st)
            val r = LinearLayout(this)
            r.addView(btn("Instalar") { install(s) })
            r.addView(btn("Abrir") { open(s) })
            r.addView(btn("Parar") { stop(s) })
            r.addView(btn("Limpar") { clear(s) })
            box.addView(r)
        }
        box.addView(Button(this).apply {
            text = "Parar tudo"; isAllCaps = false
            setOnClickListener { stopAll(null); toast("Tudo parado") }
        })
        box.addView(tv(
            "Os apps são copiados dos que já estão instalados no celular. " +
                "Abrir um app para os outros automaticamente (um por vez, poupa RAM).", 11f
        ).apply { setPadding(0, dp(14), 0, 0) })
        refreshStatus()
    }

    private fun key(s: Slot) = s.pkg + "#" + s.user

    private fun setCopies(n: Int) {
        getSharedPreferences("vbox", MODE_PRIVATE).edit().putInt("copies", n.coerceIn(1, 3)).apply()
        build()
    }

    private fun installed(s: Slot): Boolean = try {
        BlackBoxCore.get().isInstalled(s.pkg, s.user)
    } catch (_: Throwable) { false }

    private fun refreshStatus() {
        for (s in slots) {
            statusViews[key(s)]?.text = if (installed(s)) "✔ instalado no espaço ${s.user}" else "não instalado"
        }
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_LONG).show()

    private fun install(s: Slot) {
        try {
            packageManager.getPackageInfo(s.pkg, 0)
        } catch (_: Throwable) {
            toast("Instale o ${s.label.substringBefore(" #")} no celular primeiro (da Play Store)")
            return
        }
        toast("Instalando…")
        Thread {
            var msg: String
            try {
                try { BlackBoxCore.get().createUser(s.user) } catch (_: Throwable) {}
                val r = BlackBoxCore.get().installPackageAsUser(s.pkg, s.user)
                msg = if (r.success) "Instalado" else "Falhou: " + r.msg
            } catch (e: Throwable) {
                msg = "Erro: " + e.message
            }
            h.post { toast(msg); refreshStatus() }
        }.start()
    }

    private fun open(s: Slot) {
        if (!installed(s)) { toast("Instale primeiro"); return }
        stopAll(s)
        val ok = try { BlackBoxCore.get().launchApk(s.pkg, s.user) } catch (_: Throwable) { false }
        if (!ok) toast("Não abriu")
    }

    private fun stop(s: Slot) {
        try { BlackBoxCore.get().stopPackage(s.pkg, s.user) } catch (_: Throwable) {}
        toast("Parado")
    }

    private fun clear(s: Slot) {
        try {
            BlackBoxCore.get().stopPackage(s.pkg, s.user)
            BlackBoxCore.get().clearPackage(s.pkg, s.user)
            toast("Dados limpos")
        } catch (e: Throwable) { toast("Erro: " + e.message) }
    }

    private fun stopAll(except: Slot?) {
        for (s in slots) {
            if (s === except || !installed(s)) continue
            try { BlackBoxCore.get().stopPackage(s.pkg, s.user) } catch (_: Throwable) {}
        }
    }

    private fun ramText(): String {
        return try {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            val mine = am.runningAppProcesses?.filter { it.processName.startsWith(packageName) }
                ?.map { it.pid }?.toIntArray() ?: IntArray(0)
            var kb = 0
            if (mine.isNotEmpty()) for (m: Debug.MemoryInfo in am.getProcessMemoryInfo(mine)) kb += m.totalPss
            "RAM livre: ${mi.availMem / 1048576} MB de ${mi.totalMem / 1048576} MB · VBox usando: ${kb / 1024} MB"
        } catch (_: Throwable) { "RAM: indisponível" }
    }
}
