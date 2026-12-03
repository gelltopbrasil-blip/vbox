#!/usr/bin/env python3
"""Corrige o hook de broadcast do BlackBox: userId negativo (USER_ALL = -1) vira o usuario atual,
senao o Android nega (INTERACT_ACROSS_USERS) e o app virtual cai."""
import re, sys

P = "blackbox/Bcore/src/main/java/top/niunaijun/blackbox/fake/service/IActivityManagerProxy.java"
s = open(P, encoding="utf-8").read()

MARK = "VBOX_PATCH_BROADCAST_USER"
if MARK in s:
    print("patch ja aplicado"); sys.exit(0)

m = re.search(r"class\s+BroadcastIntent\s+extends\s+MethodHook\s*\{", s)
if not m:
    print("ERRO: classe BroadcastIntent nao encontrada"); sys.exit(1)
i = s.find("return method.invoke(who, args);", m.end())
if i < 0:
    print("ERRO: return method.invoke nao encontrado"); sys.exit(1)

ins = (
    "// " + MARK + "\n"
    "            try {\n"
    "                int li = args.length - 1;\n"
    "                if (li >= 0 && args[li] instanceof Integer && ((Integer) args[li]) < 0) {\n"
    "                    args[li] = android.os.Process.myUid() / 100000;\n"
    "                }\n"
    "            } catch (Throwable ignored) {}\n"
    "            "
)
s = s[:i] + ins + s[i:]
open(P, "w", encoding="utf-8").write(s)
print("patch aplicado em BroadcastIntent")
