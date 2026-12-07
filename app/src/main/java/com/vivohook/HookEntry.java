package com.vivohook;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import com.vivohook.base.BaseLoad;
import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

/** 模块入口（libxposed API 102）。 */
public final class HookEntry extends XposedModule {

    private static final String TAG = "VivoHook";
    private static final Uri STATUS_URI = Uri.parse("content://com.vivohook.status");
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "vivogate-status");
        t.setDaemon(true);
        return t;
    });
    private static final AtomicInteger HOOKS = new AtomicInteger();
    private static final AtomicInteger FAILS = new AtomicInteger();
    private static HookEntry instance;

    private final Map<String, Config> configs = new ConcurrentHashMap<>();
    private volatile long lastReportAt = 0L;

    public static void install(Method method, XposedInterface.Hooker hooker) {
        HookEntry entry = instance;
        if (entry == null) return;
        try {
            entry.hook(method).setPriority(PRIORITY_HIGHEST).intercept(hooker);
            HOOKS.incrementAndGet();
        } catch (Throwable t) {
            FAILS.incrementAndGet();
            Log.w(TAG, "hook failed: " + method, t);
        }
    }

    public static void install(Constructor<?> ctor, XposedInterface.Hooker hooker) {
        HookEntry entry = instance;
        if (entry == null) return;
        try {
            entry.hook(ctor).setPriority(PRIORITY_HIGHEST).intercept(hooker);
            HOOKS.incrementAndGet();
        } catch (Throwable t) {
            FAILS.incrementAndGet();
            Log.w(TAG, "hook failed: " + ctor, t);
        }
    }

    public static int hookCount() {
        return HOOKS.get();
    }

    /** 目标进程内的实时远程配置；LSPosed 会持续同步模块 App 的修改。 */
    public static android.content.SharedPreferences remotePreferences() {
        HookEntry entry = instance;
        if (entry == null) return null;
        try {
            return entry.getRemotePreferences(Config.GROUP);
        } catch (Throwable t) {
            return null;
        }
    }

    public static void noteFailure() {
        FAILS.incrementAndGet();
    }

    public static int failCount() {
        return FAILS.get();
    }

    @Override
    public void onModuleLoaded(XposedModuleInterface.ModuleLoadedParam param) {
        instance = this;
        log(Log.INFO, TAG, "loaded in " + param.getProcessName()
                + " (" + getFrameworkName() + " " + getFrameworkVersion() + ")");
    }

    @Override
    public void onPackageLoaded(XposedModuleInterface.PackageLoadedParam param) {
        String pkg = param.getPackageName();
        if (!Targets.SCOPE.contains(pkg)) return;
        BaseLoad load = BaseLoad.of(pkg);
        if (load == null) return;
        load.load(HookEntry.class.getClassLoader(), pkg, configFor(pkg));
        log(Log.INFO, TAG, "target " + pkg);
    }

    @Override
    public void onPackageReady(XposedModuleInterface.PackageReadyParam param) {
        String pkg = param.getPackageName();
        if (!Targets.SCOPE.contains(pkg)) return;
        BaseLoad load = BaseLoad.of(pkg);
        if (load != null) {
            load.ready(param.getClassLoader(), pkg, configFor(pkg));
        }
        log(Log.INFO, TAG, pkg + ": " + hookCount() + " hooks installed");
        hookAppCreate(param.getClassLoader(), pkg);
        reportStatus(pkg, null);
    }

    /** onPackageReady 时 Application 还没建好，等 onCreate 过后再回传状态。 */
    private void hookAppCreate(ClassLoader cl, String pkg) {
        try {
            Class<?> app = Class.forName("android.app.Application", false, cl);
            for (Method m : app.getDeclaredMethods()) {
                if (!"onCreate".equals(m.getName()) || m.getParameterCount() != 0) continue;
                hook(m).intercept(chain -> {
                    Object r = chain.proceed();
                    Object self = chain.getThisObject();
                    if (self instanceof Context) reportStatus(pkg, (Context) self);
                    return r;
                });
            }
        } catch (Throwable t) {
            noteFailure();
            log(Log.WARN, TAG, "hook Application.onCreate: " + t);
        }
    }

    private Config configFor(String pkg) {
        Config c = configs.get(pkg);
        if (c != null) return c;
        try {
            c = Config.from(getRemotePreferences(Config.GROUP), pkg);
        } catch (Throwable t) {
            log(Log.WARN, TAG, "remote prefs failed: " + t);
            c = Config.defaults();
        }
        configs.put(pkg, c);
        return c;
    }

    private void reportStatus(String pkg, Context ctx) {
        final Context c = ctx != null ? ctx : appContext();
        if (c == null) {
            log(Log.WARN, TAG, "no app context yet, defer status");
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastReportAt < 1500L) return;
        lastReportAt = now;

        final Bundle b = new Bundle();
        b.putString("pkg", pkg);
        b.putInt("hooks", hookCount());
        b.putInt("fails", failCount());
        b.putString("flags", configFor(pkg).encode());
        b.putLong("ts", now);

        IO.execute(() -> {
            try {
                c.getContentResolver().call(STATUS_URI, "report", null, b);
            } catch (Throwable t) {
                log(Log.DEBUG, TAG, "status failed: " + t);
            }
        });
    }

    private static Context appContext() {
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Object app = at.getMethod("currentApplication").invoke(null);
            if (app instanceof Context) return (Context) app;
        } catch (Throwable ignored) {
        }
        return null;
    }
}
