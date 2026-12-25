package com.vivohook.base;

import java.util.LinkedHashMap;
import java.util.Map;

import com.vivohook.Config;

/**
 * 每个目标应用一个 Load，负责组装该应用下的规则。
 */
public abstract class BaseLoad {

    protected ClassLoader classLoader;
    protected String packageName;
    protected Config config;

    private static final Map<String, BaseLoad> CACHE = new LinkedHashMap<>();

    public static BaseLoad of(String pkg) {
        synchronized (CACHE) {
            BaseLoad load = CACHE.get(pkg);
            if (load != null) return load;
            load = create(pkg);
            if (load != null) CACHE.put(pkg, load);
            return load;
        }
    }

    private static BaseLoad create(String pkg) {
        switch (pkg) {
            case "com.vivo.daemonService":
                return new com.vivohook.app.DaemonService();
            case "com.bbk.updater":
                return new com.vivohook.app.Updater();
            case "com.bbk.theme":
                return new com.vivohook.app.ThemeStore();
            case "com.vivo.e2ee":
                return new com.vivohook.app.E2EE();
            case "com.android.packageinstaller":
                return new com.vivohook.app.PackageInstaller();
            case "com.android.systemui":
                return new com.vivohook.app.SystemUI();
            case "com.android.camera":
                return new com.vivohook.app.Camera();
            default:
                return null;
        }
    }

    public final void load(ClassLoader cl, String pkg, Config c) {
        classLoader = cl;
        packageName = pkg;
        config = c;
        onPackageLoaded();
    }

    public final void ready(ClassLoader cl, String pkg, Config c) {
        classLoader = cl;
        packageName = pkg;
        config = c;
        onPackageReady();
    }

    public void onPackageLoaded() {
    }

    public void onPackageReady() {
    }

    protected void initHook(BaseHook hook, boolean condition) {
        if (!condition || hook == null) return;
        hook.setup(classLoader, packageName, config);
        try {
            hook.init();
        } catch (Throwable t) {
            com.vivohook.HookEntry.noteFailure();
            android.util.Log.w("VivoHook", "rule init failed: " + hook.getClass().getSimpleName(), t);
        }
    }

    protected void initHook(BaseHook hook) {
        initHook(hook, true);
    }
}
