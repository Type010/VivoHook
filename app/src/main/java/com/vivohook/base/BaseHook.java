package com.vivohook.base;

import android.util.Log;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import com.vivohook.Config;
import com.vivohook.HookEntry;
import io.github.libxposed.api.XposedInterface;

/**
 * Hook 规则基类。
 * 每个功能一个子类，只实现 init()。
 */
public abstract class BaseHook {

    protected ClassLoader classLoader;
    protected String packageName;
    protected Config config;
    protected final String TAG = getClass().getSimpleName();

    public final void setup(ClassLoader cl, String pkg, Config c) {
        classLoader = cl;
        packageName = pkg;
        config = c;
    }

    public abstract void init();

    protected Class<?> findClass(String name) throws ClassNotFoundException {
        return Class.forName(name, false, classLoader);
    }

    protected Class<?> findClassIfExists(String name) {
        try {
            return findClass(name);
        } catch (Throwable t) {
            return null;
        }
    }

    protected void hook(Method method, XposedInterface.Hooker hooker) {
        HookEntry.install(method, hooker);
    }

    protected void hook(Constructor<?> ctor, XposedInterface.Hooker hooker) {
        HookEntry.install(ctor, hooker);
    }

    protected void log(String msg) {
        Log.i(TAG, msg);
    }

    protected void logW(String msg) {
        Log.w(TAG, msg);
        HookEntry.noteFailure();
    }

    /** 命中类的全部“纯动作型”方法返回默认值。 */
    protected int silenceAll(Class<?> c) {
        int n = 0;
        Method[] methods;
        try {
            methods = c.getDeclaredMethods();
        } catch (Throwable t) {
            return 0;
        }
        for (Method m : methods) {
            if (Modifier.isAbstract(m.getModifiers())) continue;
            if (!silenceable(m)) continue;
            final Class<?> ret = m.getReturnType();
            try {
                hook(m, chain -> defaultValue(ret));
                n++;
            } catch (Throwable ignored) {
            }
        }
        return n;
    }

    protected static Object defaultValue(Class<?> ret) {
        if (ret == void.class || !ret.isPrimitive()) return null;
        if (ret == boolean.class) return Boolean.FALSE;
        if (ret == int.class) return 0;
        if (ret == long.class) return 0L;
        if (ret == short.class) return (short) 0;
        if (ret == byte.class) return (byte) 0;
        if (ret == char.class) return (char) 0;
        if (ret == float.class) return 0f;
        if (ret == double.class) return 0d;
        return null;
    }

    private static boolean silenceable(Method m) {
        Class<?> ret = m.getReturnType();
        if (ret != void.class && !ret.isPrimitive()) return false;
        String n = m.getName();
        if (n.equals("equals") || n.equals("hashCode") || n.equals("toString") || n.equals("clone")) {
            return false;
        }
        String l = n.toLowerCase();
        return !(l.startsWith("get") || l.startsWith("set") || l.startsWith("has") || l.startsWith("is"));
    }
}
