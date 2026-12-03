#!/usr/bin/env python3
"""BlackBox: a tela preta do TikTok e um loop de ProxyActivity$P0 (o motor abre a activity 'ponte' em vez da real).
Este patch (1) torna a busca do LaunchActivityItem mais tolerante (Android 15), (2) registra com a tag VBOX
cada passo da troca ponte->real, e (3) interrompe o loop de relancamento."""
import sys

R = "blackbox/Bcore/src/main/java/top/niunaijun/blackbox/"
H = R + "fake/service/HCallbackProxy.java"
P = R + "proxy/ProxyActivity.java"
MARK = "VBOX_PATCH_HCB"

s = open(H, encoding="utf-8").read()
if MARK in s:
    print("patch hcallback ja aplicado"); sys.exit(0)

def rep(text, old, new, label):
    if text.count(old) != 1:
        print("ERRO: ancora nao encontrada/ambigua:", label, text.count(old)); sys.exit(1)
    return text.replace(old, new)

s = rep(s,
 "        List<Object> mActivityCallbacks = BRClientTransaction.get(clientTransaction).mActivityCallbacks();\n",
 "        List<Object> mActivityCallbacks = vboxCallbacks(clientTransaction);\n", "callbacks")

s = rep(s,
 "            if (BRLaunchActivityItem.getRealClass().getName().equals(obj.getClass().getCanonicalName())) {",
 "            Log.w(\"VBOX\", \"item da transacao: \" + obj.getClass().getName());\n"
 "            if (obj.getClass().getName().endsWith(\"LaunchActivityItem\") || BRLaunchActivityItem.getRealClass().getName().equals(obj.getClass().getCanonicalName())) {",
 "match")

s = rep(s,
 "        if (r == null)\n            return false;\n",
 "        if (r == null) {\n            Log.w(\"VBOX\", \"LaunchActivityItem NAO encontrado na transacao\");\n            return false;\n        }\n",
 "r null")

s = rep(s,
 "        ActivityInfo activityInfo = stubRecord.mActivityInfo;\n",
 "        ActivityInfo activityInfo = stubRecord.mActivityInfo;\n"
 "        try { Log.w(\"VBOX\", \"troca ponte->real: info=\" + (activityInfo != null) + \" appConfigNull=\" + (BActivityThread.getAppConfig() == null) + \" target=\" + stubRecord.mTarget); } catch (Throwable ignored) {}\n",
 "info")

helper = (
 "    // " + MARK + "\n"
 "    @SuppressWarnings(\"unchecked\")\n"
 "    private List<Object> vboxCallbacks(Object ct) {\n"
 "        List<Object> l = null;\n"
 "        try { l = BRClientTransaction.get(ct).mActivityCallbacks(); } catch (Throwable t) { Log.w(\"VBOX\", \"mActivityCallbacks erro: \" + t); }\n"
 "        if (l == null) {\n"
 "            for (String f : new String[]{\"mTransactionItems\", \"mActivityCallbacks\"}) {\n"
 "                try {\n"
 "                    java.lang.reflect.Field fl = ct.getClass().getDeclaredField(f);\n"
 "                    fl.setAccessible(true);\n"
 "                    Object o = fl.get(ct);\n"
 "                    if (o instanceof List) { l = (List<Object>) o; Log.w(\"VBOX\", \"callbacks via campo \" + f); break; }\n"
 "                } catch (Throwable ignored) {}\n"
 "            }\n"
 "        }\n"
 "        return l;\n"
 "    }\n\n"
)
s = rep(s,
 "                        activityInfo.processName);\n                return true;\n            }\n",
 "                        activityInfo.processName);\n"
 "                Log.w(\"VBOX\", \"app iniciado; troca continua na mesma passada (sem reenfileirar)\");\n"
 "            }\n", "bind")

s = rep(s,
 "                    if (msg.what == BRActivityThreadH.get().EXECUTE_TRANSACTION()) {\n",
 "                    if (msg.what == BRActivityThreadH.get().EXECUTE_TRANSACTION()) {\n"
 "                        Log.w(\"VBOX\", \"H recebeu EXECUTE_TRANSACTION\");\n", "exec")

s = rep(s, "    private Object getLaunchActivityItem(Object clientTransaction) {\n",
        helper + "    private Object getLaunchActivityItem(Object clientTransaction) {\n", "helper")
open(H, "w", encoding="utf-8").write(s)

p = open(P, encoding="utf-8").read()
p = rep(p,
 "        Log.d(TAG, \"onCreate\");\n        finish();\n",
 "        Log.d(TAG, \"onCreate\");\n"
 "        // " + MARK + " : quebra o loop de relancamento\n"
 "        long vnow = System.currentTimeMillis();\n"
 "        if (vnow - sVboxWin > 3000) { sVboxWin = vnow; sVboxCount = 0; }\n"
 "        if (++sVboxCount > 6) {\n"
 "            Log.e(\"VBOX\", \"LOOP de ProxyActivity detectado (\" + sVboxCount + \" em 3s): a troca ponte->real nao acontece. Parando.\");\n"
 "            finish();\n"
 "            return;\n"
 "        }\n"
 "        finish();\n", "loop")
p = rep(p,
 "    public static final String TAG = \"ProxyActivity\";\n",
 "    public static final String TAG = \"ProxyActivity\";\n    private static long sVboxWin = 0;\n    private static int sVboxCount = 0;\n", "fields")
open(P, "w", encoding="utf-8").write(p)
print("patch hcallback aplicado")
