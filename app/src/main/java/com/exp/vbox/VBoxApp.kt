package com.exp.vbox

import android.app.Application
import android.content.Context
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.app.configuration.ClientConfiguration

class VBoxApp : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        // libera as APIs internas do Android (o motor precisa delas; no Android 15 a liberação dele falha)
        try {
            org.lsposed.hiddenapibypass.HiddenApiBypass.addHiddenApiExemptions("L")
        } catch (e: Throwable) {
            android.util.Log.e("VBox", "hiddenapi: " + e.message)
        }
        try {
            BlackBoxCore.get().doAttachBaseContext(base, object : ClientConfiguration() {
                override fun getHostPackageName(): String = base.packageName
            })
        } catch (e: Throwable) {
            android.util.Log.e("VBox", "attach: " + e.message)
        }
    }

    override fun onCreate() {
        super.onCreate()
        try {
            BlackBoxCore.get().doCreate()
            BlackBoxCore.get().addAppLifecycleCallback(object : top.niunaijun.blackbox.app.configuration.AppLifecycleCallback() {
                override fun onActivityStarted(activity: android.app.Activity) { AutoRunner.onResume(activity) }
                override fun onActivityDestroyed(activity: android.app.Activity) { AutoRunner.onPause(activity) }
            })
        } catch (e: Throwable) {
            android.util.Log.e("VBox", "create: " + e.message)
        }
    }
}
