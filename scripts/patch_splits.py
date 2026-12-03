#!/usr/bin/env python3
"""Suporte a splits no BlackBox: o app virtual passa a enxergar split_*.apk (codigo, recursos)
e as bibliotecas nativas (.so) de base + splits sao extraidas para a pasta lib do app virtual."""
import sys, os

ROOT = "blackbox/Bcore/src/main/java/top/niunaijun/blackbox/core/system/pm/"
COMPAT = ROOT + "PackageManagerCompat.java"
HELPER = ROOT + "SplitHelper.java"
MARK = "VBOX_PATCH_SPLITS"

HELPER_SRC = '''package top.niunaijun.blackbox.core.system.pm;

import android.content.pm.ApplicationInfo;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import top.niunaijun.blackbox.core.env.BEnvironment;
import top.niunaijun.blackbox.utils.NativeUtils;

/** VBOX: suporte a APKs divididos (split). */
public class SplitHelper {
    public static String[] findSplits(String baseCodePath) {
        try {
            if (baseCodePath == null) return new String[0];
            File dir = new File(baseCodePath).getParentFile();
            if (dir == null) return new String[0];
            File[] fs = dir.listFiles();
            if (fs == null) return new String[0];
            List<String> out = new ArrayList<>();
            for (File f : fs) {
                String n = f.getName();
                if (n.startsWith("split_") && n.endsWith(".apk")) out.add(f.getAbsolutePath());
            }
            String[] r = out.toArray(new String[0]);
            Arrays.sort(r);
            return r;
        } catch (Throwable t) {
            return new String[0];
        }
    }

    public static void ensureLibs(String pkg, String base, String[] splits) {
        try {
            File libDir = BEnvironment.getAppLibDir(pkg);
            File marker = new File(libDir, ".vbox_splits_v1");
            if (marker.exists()) return;
            if (!libDir.exists()) libDir.mkdirs();
            try { NativeUtils.copyNativeLib(new File(base), libDir); } catch (Throwable ignored) {}
            for (String s : splits) {
                try { NativeUtils.copyNativeLib(new File(s), libDir); } catch (Throwable ignored) {}
            }
            marker.createNewFile();
        } catch (Throwable ignored) {}
    }

    public static void setSplits(ApplicationInfo ai, String[] splits) {
        try {
            ApplicationInfo.class.getField("splitSourceDirs").set(ai, splits);
        } catch (Throwable ignored) {}
        try {
            ApplicationInfo.class.getField("splitPublicSourceDirs").set(ai, splits);
        } catch (Throwable ignored) {}
    }
}
'''

s = open(COMPAT, encoding="utf-8").read()
if MARK in s:
    print("patch splits ja aplicado"); sys.exit(0)

a = "        ai.sourceDir = sourceDir;\n"
if s.count(a) != 1:
    print("ERRO: ancora ai.sourceDir nao encontrada"); sys.exit(1)
ins = a + (
    "        // " + MARK + "\n"
    "        try {\n"
    "            String[] vsp = SplitHelper.findSplits(sourceDir);\n"
    "            if (vsp.length > 0) {\n"
    "                SplitHelper.ensureLibs(ai.packageName, sourceDir, vsp);\n"
    "                ai.nativeLibraryDir = BEnvironment.getAppLibDir(ai.packageName).getAbsolutePath();\n"
    "                SplitHelper.setSplits(ai, vsp);\n"
    "            }\n"
    "        } catch (Throwable ignored) {}\n"
)
s = s.replace(a, ins)

b = "            BRAssetManager.get(assets).addAssetPath(ps.pkg.baseCodePath);\n"
if s.count(b) != 1:
    print("ERRO: ancora addAssetPath nao encontrada"); sys.exit(1)
s = s.replace(b, b +
    "            try { for (String vs : SplitHelper.findSplits(ps.pkg.baseCodePath)) BRAssetManager.get(assets).addAssetPath(vs); } catch (Throwable ignored) {}\n")
open(COMPAT, "w", encoding="utf-8").write(s)
open(HELPER, "w", encoding="utf-8").write(HELPER_SRC)
print("patch splits aplicado")
