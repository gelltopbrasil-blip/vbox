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
        val ver = try { packageManager.getPackageInfo(packageName, 0).versionName } catch (_: Throwable) { "?" }
        box.addView(tv("VBox v" + ver, 22f, true))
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
        val auto = java.io.File(filesDir, "vbox_auto.json")
        fun cfg(on: Boolean) {
            val min = getSharedPreferences("vbox", MODE_PRIVATE).getInt("amin", 8)
            val max = getSharedPreferences("vbox", MODE_PRIVATE).getInt("amax", 15)
            val lk = getSharedPreferences("vbox", MODE_PRIVATE).getInt("alike", 30)
            try { auto.writeText("{\"on\":$on,\"ts\":${System.currentTimeMillis()},\"min\":$min,\"max\":$max,\"likePct\":$lk}"); auto.setReadable(true, false) } catch (_: Throwable) {}
        }
        box.addView(tv("Rolar/curtir automático (dentro do TikTok)", 16f, true).apply { setPadding(0, dp(14), 0, 0) })
        val pr = getSharedPreferences("vbox", MODE_PRIVATE)
        val info = tv("Troca de vídeo a cada ${pr.getInt("amin", 8)}–${pr.getInt("amax", 15)} s · curtir em ${pr.getInt("alike", 30)}% dos vídeos", 12f)
        box.addView(info)
        val ar = LinearLayout(this)
        ar.addView(btn("Ligar") { cfg(true); toast("Ligado: abra o TikTok e deixe na tela do feed") })
        ar.addView(btn("Desligar") { cfg(false); toast("Desligado") })
        ar.addView(btn("Mais lento") {
            pr.edit().putInt("amin", pr.getInt("amin", 8) + 2).putInt("amax", pr.getInt("amax", 15) + 3).apply(); build() })
        ar.addView(btn("Mais rápido") {
            pr.edit().putInt("amin", (pr.getInt("amin", 8) - 2).coerceAtLeast(3)).putInt("amax", (pr.getInt("amax", 15) - 3).coerceAtLeast(5)).apply(); build() })
        box.addView(ar)
        val lr = LinearLayout(this)
        lr.addView(btn("Curtir −10%") { pr.edit().putInt("alike", (pr.getInt("alike", 30) - 10).coerceAtLeast(0)).apply(); build() })
        lr.addView(btn("Curtir +10%") { pr.edit().putInt("alike", (pr.getInt("alike", 30) + 10).coerceAtMost(100)).apply(); build() })
        box.addView(lr)
        box.addView(Button(this).apply {
            text = "Google (GMS): ligar/desligar nos espaços"; isAllCaps = false
            setOnClickListener { installGms() }
        })
        box.addView(Button(this).apply {
            text = "Verificar bibliotecas do TikTok"; isAllCaps = false
            setOnClickListener {
                Thread {
                    val r = slots.filter { it.pkg == TIKTOK && installed(it) }.joinToString("\n\n") { copySplitLibs(it) }
                    h.post { showText("Bibliotecas", if (r.isEmpty()) "TikTok não instalado" else r) }
                }.start()
            }
        })
        box.addView(Button(this).apply {
            text = "Ver log de erros"; isAllCaps = false
            setOnClickListener { showLog() }
        })
        box.addView(Button(this).apply {
            text = "Ver log do TikTok (completo)"; isAllCaps = false
            setOnClickListener { showFullLog() }
        })
        box.addView(Button(this).apply {
            text = "Permissões"; isAllCaps = false
            setOnClickListener { showPerms() }
        })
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
        toast("Preparando… (na 1ª vez pode levar 1 minuto)")
        Thread {
            try {
                val src = packageManager.getApplicationInfo(s.pkg, 0).sourceDir
                val sp = top.niunaijun.blackbox.core.system.pm.SplitHelper.findSplits(src)
                if (sp.isNotEmpty()) top.niunaijun.blackbox.core.system.pm.SplitHelper.ensureLibs(s.pkg, src, sp)
                if (s.pkg == TIKTOK) android.util.Log.w("VBOX", copySplitLibs(s))
            } catch (_: Throwable) {}
            h.post {
                stopAll(s)
                val ok = try { BlackBoxCore.get().launchApk(s.pkg, s.user) } catch (_: Throwable) { false }
                if (!ok) toast("Não abriu")
            }
        }.start()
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

    /** O TikTok Lite da Play Store vem em pedaços (splits). O motor só copia o base.apk,
     *  então as bibliotecas nativas dos splits ficam de fora. Copia elas para a pasta que o TikTok usa. */
    private fun copySplitLibs(s: Slot): String {
        return try {
            try { BlackBoxCore.get().stopPackage(s.pkg, s.user) } catch (_: Throwable) {}
            val ai = packageManager.getApplicationInfo(s.pkg, 0)
            val splits = ai.splitSourceDirs ?: return "App sem splits"
            val dest = java.io.File(applicationInfo.dataDir, "blackbox/data/user/${s.user}/${s.pkg}/files/esolib/arm64-v8a")
            dest.mkdirs()
            // o TikTok deixa a pasta somente-leitura; libera para o dono (nós) poder gravar
            try { java.io.File(applicationInfo.dataDir, "blackbox/data/user/${s.user}/${s.pkg}/files").setWritable(true, true) } catch (_: Throwable) {}
            try { java.io.File(applicationInfo.dataDir, "blackbox/data/user/${s.user}/${s.pkg}/files/esolib").setWritable(true, true) } catch (_: Throwable) {}
            try { dest.setWritable(true, true); dest.setExecutable(true, true); dest.setReadable(true, false) } catch (_: Throwable) {}
            var stub = ""
            try {
                val sf = java.io.File(dest, "libimagepipeline.so")
                if (!sf.exists()) {
                    assets.open("libimagepipeline.so").use { i -> sf.outputStream().use { o -> i.copyTo(o) } }
                    sf.setReadable(true, false); sf.setExecutable(true, false)
                    stub = "\nlibimagepipeline substituta instalada"
                }
            } catch (t: Throwable) { stub = "\nsubstituta falhou: " + t }
            var n = 0
            var skipped = 0
            var failed = 0
            var found = ""
            var imgIn = ""
            for (sp in splits) {
                java.util.zip.ZipFile(sp).use { z ->
                    val en = z.entries()
                    while (en.hasMoreElements()) {
                        val e = en.nextElement()
                        if (e.isDirectory) continue
                        val name = e.name
                        if (!(name.startsWith("lib/arm64-v8a/") && name.endsWith(".so"))) continue
                        val out = java.io.File(dest, name.substringAfterLast('/'))
                        if (name.endsWith("libssquiche.so")) found = java.io.File(sp).name
                        if (name.endsWith("libimagepipeline.so")) imgIn = java.io.File(sp).name
                        if (out.exists()) { skipped++; continue }
                        try {
                            z.getInputStream(e).use { i -> out.outputStream().use { o -> i.copyTo(o) } }
                            out.setReadable(true, false)
                            out.setExecutable(true, false)
                            out.setReadOnly()
                            n++
                        } catch (t: Throwable) { failed++ }
                    }
                }
            }
            "libimagepipeline " + (if (imgIn.isNotEmpty()) "em $imgIn" else "NAO esta nos splits") + " | Espaço ${s.user}: $n novas copiadas, $skipped já existiam, $failed falharam (${splits.size} splits)" +
                (if (found.isNotEmpty()) "\nlibssquiche está em $found" else "\nlibssquiche NÃO está nos splits") +
                "\nlibssquiche na pasta agora: " + java.io.File(dest, "libssquiche.so").exists() +
                stub + "\nDestino: " + dest.path
        } catch (e: Throwable) { "Espaço ${s.user}: erro " + e.message }
    }

    private fun repairTikTok() {
        toast("Reparando…")
        Thread {
            val sb = StringBuilder()
            for (s in slots) if (s.pkg == TIKTOK && installed(s)) sb.append(copySplitLibs(s)).append("\n\n")
            if (sb.isEmpty()) sb.append("Instale o TikTok primeiro.")
            h.post { showText("Reparo das bibliotecas", sb.toString()) }
        }.start()
    }

    private fun installGms() {
        val core = BlackBoxCore.get()
        val sup = try { core.isSupportGms() } catch (_: Throwable) { false }
        if (!sup) { showText("Google (GMS)", "Este celular não tem o Google Play Services instalado, então o motor não consegue ligar o Google."); return }
        val users = (0 until copies()).toList()
        val on = users.all { try { core.isInstallGms(it) } catch (_: Throwable) { false } }
        if (on) {
            android.app.AlertDialog.Builder(this).setTitle("Google (GMS)")
                .setMessage("O Google já está ligado nos espaços. Desligar apaga os dados do Google dentro do vbox.")
                .setPositiveButton("Desligar") { _, _ ->
                    Thread {
                        for (u in users) try { core.uninstallGms(u) } catch (_: Throwable) {}
                        h.post { toast("Google desligado"); refreshStatus() }
                    }.start()
                }
                .setNegativeButton("Cancelar", null).show()
            return
        }
        toast("Ligando o Google (pode demorar)…")
        Thread {
            val sb = StringBuilder()
            for (u in users) {
                try {
                    try { core.createUser(u) } catch (_: Throwable) {}
                    val r = core.installGms(u)
                    sb.append("Espaço ").append(u).append(": ").append(if (r.success) "ok" else "falhou " + r.msg).append("\n")
                } catch (e: Throwable) { sb.append("Espaço $u: erro ${e.message}\n") }
            }
            h.post { showText("Resultado Google", sb.toString()) }
        }.start()
    }

    private fun showPerms() {
        val items = ArrayList<String>()
        val acts = ArrayList<() -> Unit>()
        val pkgUri = android.net.Uri.parse("package:" + packageName)
        fun go(i: android.content.Intent) { try { startActivity(i) } catch (e: Throwable) { toast("Não abriu: " + e.message) } }
        fun mark(ok: Boolean) = if (ok) "✔ " else "✘ "

        items.add(mark(android.provider.Settings.canDrawOverlays(this)) + "Aparecer sobre outros apps")
        acts.add { go(android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkgUri)) }

        val allFiles = if (android.os.Build.VERSION.SDK_INT >= 30) android.os.Environment.isExternalStorageManager() else true
        items.add(mark(allFiles) + "Acesso a todos os arquivos")
        acts.add {
            if (android.os.Build.VERSION.SDK_INT >= 30)
                go(android.content.Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, pkgUri))
        }

        val pm = getSystemService(POWER_SERVICE) as android.os.PowerManager
        items.add(mark(pm.isIgnoringBatteryOptimizations(packageName)) + "Sem restrição de bateria (segundo plano)")
        acts.add { go(android.content.Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkgUri)) }

        val nm = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        items.add(mark(nm.areNotificationsEnabled()) + "Notificações")
        acts.add {
            go(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, packageName))
        }

        val rt = arrayOf(android.Manifest.permission.CAMERA, android.Manifest.permission.RECORD_AUDIO,
            android.Manifest.permission.READ_EXTERNAL_STORAGE, android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
        val rtOk = rt.all { checkSelfPermission(it) == android.content.pm.PackageManager.PERMISSION_GRANTED }
        items.add(mark(rtOk) + "Câmera, microfone e armazenamento")
        acts.add { requestPermissions(rt, 7) }

        android.app.AlertDialog.Builder(this)
            .setTitle("Permissões do VBox")
            .setItems(items.toTypedArray()) { _, which -> acts[which]() }
            .setNegativeButton("Fechar", null)
            .show()
    }

    private fun showFullLog() {
        Thread {
            val out = StringBuilder()
            try {
                // rede: VPN, DNS privado e para onde os nomes do TikTok apontam
                val cm = getSystemService(CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
                val caps = cm.getNetworkCapabilities(cm.activeNetwork)
                val vpn = caps?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN) == true
                out.append("VPN ativa: ").append(if (vpn) "SIM" else "não").append("\n")
                val pdns = try { android.provider.Settings.Global.getString(contentResolver, "private_dns_mode") } catch (_: Throwable) { null }
                out.append("DNS privado: ").append(pdns ?: "?").append("\n")
                for (hn in listOf("www.tiktok.com", "api16-normal-c-useast1a.tiktokv.com", "www.google.com")) {
                    val r = try { java.net.InetAddress.getAllByName(hn).joinToString(",") { it.hostAddress ?: "?" } } catch (e: Throwable) { "erro: " + e.javaClass.simpleName }
                    out.append(hn).append(" -> ").append(r).append("\n")
                }
                out.append("----\n")
                val pr = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-v", "threadtime", "-t", "20000"))
                val noise = Regex("ApkAssets|ZipFile.close|failed to call close|avc:  |Access denied finding property|Failed to find entry|performReceive|AconfigFlags|RenderInspector|NativeCore: Skipping hook|NativeCore: Hooked|NativeCore: register|NativeCore: AccessFlag|TransactionThrottler|HardwareRenderer preload|ActivityDispatchInstrumentation|AppInstrumentation|ChimeraCfgMgr|FileUtils: Failed to set world")
                val all = pr.inputStream.bufferedReader().readLines().filter { !noise.containsMatchIn(it) }
                // começa na última vez que um processo virtual iniciou
                var start = all.indexOfLast { it.contains("SocialMediaCrashPrevention") || it.contains("doAttachBaseContext") }
                if (start < 0) start = maxOf(0, all.size - 250)
                all.drop(start).takeLast(300).forEach { out.append(it.take(240)).append("\n") }
            } catch (e: Throwable) { out.append("sem acesso ao log: ").append(e.message) }
            h.post { showText("Log do TikTok", out.toString()) }
        }.start()
    }

    private fun showLog() {
        Thread {
            val out = StringBuilder()
            try {
                val pr = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-t", "6000"))
                val noise = Regex("ApkAssets|ZipFile.close|failed to call close|avc:  granted|Access denied finding property|ActivityDispatchInstrumentation|AppInstrumentation|MIUIInput|MessageMonitor|UserSceneDetector|handleBoundsCompat")
                val key = Regex("FATAL|AndroidRuntime|Exception|crash|SIGSEGV|Abort|BlackBox|blackbox|VBox|ClassNotFound|NoSuch|denied|fail", RegexOption.IGNORE_CASE)
                val strong = Regex("Caused by|Uncaught|SecurityException|Permission Denial|ConnectException|UnknownHost|UnsatisfiedLink|NoClassDefFound|Abort message|has died|proc_died|Force finish|am_crash|Killing |lowmemorykiller|signal 9|SplitHelper|Failed to load|Skipping")
                val lvl = Regex("^\\S+ \\S+\\s+\\d+\\s+\\d+ ([VDIWEF]) ")
                val lines = pr.inputStream.bufferedReader().readLines().filter { l ->
                    if (noise.containsMatchIn(l)) return@filter false
                    val lv = lvl.find(l)?.groupValues?.get(1) ?: ""
                    lv == "E" || lv == "F" || (lv == "W" && key.containsMatchIn(l)) || l.contains("AndroidRuntime") || strong.containsMatchIn(l)
                }
                lines.takeLast(160).forEach { out.append(it.take(240)).append("\\n") }
            } catch (e: Throwable) { out.append("sem acesso ao log: ").append(e.message) }
            if (out.isEmpty()) out.append("(nenhum erro no log)")
            h.post { showText("Log (só erros)", out.toString()) }
        }.start()
    }

    private fun showText(title: String, text: String) {
        val t = TextView(this).apply { this.text = text; textSize = 9f; setTextIsSelectable(true); setPadding(dp(12), dp(8), dp(12), dp(8)) }
        val sv = ScrollView(this).apply { addView(t) }
        android.app.AlertDialog.Builder(this).setTitle(title).setView(sv)
            .setPositiveButton("Copiar") { _, _ ->
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                cm.setPrimaryClip(android.content.ClipData.newPlainText("vbox", text))
                toast("Copiado")
            }
            .setNegativeButton("Fechar", null).show()
        refreshStatus()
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
