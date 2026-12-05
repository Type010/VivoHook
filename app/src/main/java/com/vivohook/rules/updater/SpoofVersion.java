package com.vivohook.rules.updater;

import android.widget.TextView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import com.vivohook.base.BaseHook;

/** 系统更新：伪装当前系统版本。 */
public class SpoofVersion extends BaseHook {

    @Override
    public void init() {
        String value = config == null ? null : config.spoofVersionValue;
        if (value == null || value.trim().isEmpty()) {
            logW("spoof version is empty");
            return;
        }
        value = value.trim();
        Class<?> utils = findClassIfExists("com.bbk.updater.utils.VersionUtils");
        if (utils == null) {
            logW("VersionUtils not found");
            return;
        }
        String realFull = read(utils, "getFullVersion");
        String realSoft = read(utils, "getSoftVersion");
        String fullValue = composeFull(realFull, value);
        String softValue = composeSoft(realSoft, value);
        force(utils, "getSoftVersion", softValue);
        force(utils, "getFullVersion", fullValue);
        hookDisplay(fullValue);
        log("spoof version input=" + value + ", full=" + fullValue + ", soft=" + softValue);
    }

    private static String read(Class<?> cls, String name) {
        try {
            Method m = cls.getDeclaredMethod(name);
            Object result = m.invoke(null);
            return result instanceof String ? (String) result : "";
        } catch (Throwable t) {
            return "";
        }
    }

    /** 用输入值替换完整版本里 _A_ 与 .W10 之间的段。 */
    private static String composeFull(String real, String value) {
        if (value.contains("_A_")) return value;
        if (real == null || real.isEmpty()) return value;
        int a = real.indexOf("_A_");
        int w = a < 0 ? -1 : real.indexOf(".W10", a + 3);
        if (a < 0 || w < 0 || w <= a + 3) return value;
        return real.substring(0, a + 3) + value + real.substring(w);
    }

    /** 软件版本同样替换 .W10 前的段。 */
    private static String composeSoft(String real, String value) {
        if (value.contains("_A_") || value.contains(".W")) return value;
        if (real == null || real.isEmpty()) return value;
        int w = real.indexOf(".W10");
        if (w < 0) return value;
        return value + real.substring(w);
    }

    private void force(Class<?> cls, String name, String value) {
        try {
            Method m = cls.getDeclaredMethod(name);
            if (m.getReturnType() != String.class) return;
            hook(m, chain -> value);
            log("spoof version: " + name + " -> " + value);
        } catch (Throwable t) {
            logW("spoof version " + name + " not found: " + t);
        }
    }

    private void hookDisplay(String value) {
        Class<?> cool = findClassIfExists("com.bbk.updater.ui.widget.CoolTextView");
        if (cool == null) {
            logW("CoolTextView not found");
            return;
        }
        try {
            Method show = cool.getDeclaredMethod("showVersion", boolean.class);
            final Field versionField = cool.getDeclaredField("mVersion");
            versionField.setAccessible(true);
            final Field viewField = cool.getDeclaredField("mVersionView");
            viewField.setAccessible(true);
            hook(show, chain -> {
                Object result = chain.proceed();
                Object self = chain.getThisObject();
                try {
                    Object current = versionField.get(self);
                    if (current == null || ((String) current).isEmpty()) {
                        Object tv = viewField.get(self);
                        if (tv instanceof TextView) {
                            ((TextView) tv).setText(value);
                        }
                    }
                } catch (Throwable ignored) {
                }
                return result;
            });
            log("spoof version: display -> " + value);
        } catch (Throwable t) {
            logW("CoolTextView showVersion not found: " + t);
        }
    }
}
