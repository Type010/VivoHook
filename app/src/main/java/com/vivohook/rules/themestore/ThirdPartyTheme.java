package com.vivohook.rules.themestore;

import android.os.Handler;
import android.os.Looper;

import java.lang.reflect.Method;

import com.vivohook.base.BaseHook;

/** com.bbk.theme：第三方本地资源通道。 */
public class ThirdPartyTheme extends BaseHook {

    private static final String[] ITZ_UTILS = {
            "com.bbk.theme.utils.lg",
            "com.bbk.theme.utils.vf"
    };

    /** 扫描重入保护：本线程正在扫的资源类型。 */
    private static final ThreadLocal<java.util.Set<Integer>> SCANNING =
            ThreadLocal.withInitial(java.util.HashSet::new);

    @Override
    public void init() {
        guardScan();
        relaxTypeCheck();
        parseAsInner();
        skipIntegrityCheck();
        triggerScan();
    }

    private void guardScan() {
        Class<?> scan = findClassIfExists("com.bbk.theme.base.LocalScanManager");
        if (scan == null) {
            logW("LocalScanManager not found, scan guard skipped");
            return;
        }
        for (Method m : scan.getDeclaredMethods()) {
            if (!"startScanLocalRes".equals(m.getName()) || m.getParameterCount() != 2) continue;
            Class<?>[] p = m.getParameterTypes();
            if (p[0] != int.class || p[1] != boolean.class) continue;
            hook(m, chain -> {
                int type = (Integer) chain.getArg(0);
                java.util.Set<Integer> active = SCANNING.get();
                if (!active.add(type)) {
                    return null;
                }
                try {
                    return chain.proceed();
                } finally {
                    active.remove(type);
                }
            });
            log("nested rescan guard installed");
            return;
        }
        logW("startScanLocalRes(int, boolean) not found, scan guard skipped");
    }

    private void relaxTypeCheck() {
        for (String className : ITZ_UTILS) {
            Class<?> utils = findClassIfExists(className);
            if (utils == null) continue;
            for (Method m : utils.getDeclaredMethods()) {
                if (!"a".equals(m.getName()) || m.getParameterCount() != 4) continue;
                Class<?>[] p = m.getParameterTypes();
                if (p[0] != String.class || p[1] != int.class
                        || p[2] != boolean.class || p[3] != boolean.class) continue;
                hook(m, chain -> {
                    Object path = chain.getArg(0);
                    if (path instanceof String && hasDescription((String) path)) {
                        return true;
                    }
                    return chain.proceed();
                });
                log("theme type check relaxed via " + className);
                return;
            }
        }
        logW("ThemeItzUtils.a(String,int,boolean,boolean) not found, type check skipped");
    }

    private void parseAsInner() {
        for (String className : ITZ_UTILS) {
            Class<?> utils = findClassIfExists(className);
            if (utils == null) continue;
            for (Method m : utils.getDeclaredMethods()) {
                if (!"parseResItzFile".equals(m.getName()) || m.getParameterCount() != 7) continue;
                Class<?>[] p = m.getParameterTypes();
                if (p[0] != String.class || p[1] != int.class) continue;
                hook(m, chain -> {
                    String path = (String) chain.getArg(0);
                    boolean inner = Boolean.TRUE.equals(chain.getArg(2));
                    if (!inner && path != null && !hasKey(path)) {
                        Object[] args = chain.getArgs().toArray();
                        args[2] = true;
                        return chain.proceed(args);
                    }
                    return chain.proceed();
                });
                log("third-party parse path enabled via " + className);
                return;
            }
        }
        logW("parseResItzFile(String,int,...) not found, third-party parse disabled");
    }

    private static boolean hasKey(String path) {
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(path)) {
            return zip.getEntry("key") != null;
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean hasDescription(String path) {
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(path)) {
            return zip.getEntry("description.xml") != null;
        } catch (Throwable t) {
            return false;
        }
    }

    private void skipIntegrityCheck() {
        Class<?> interceptor = findClassIfExists(
                "com.bbk.theme.apply.theme.impl.ThemeIntegrityInterceptor");
        if (interceptor == null) {
            logW("ThemeIntegrityInterceptor not found");
            return;
        }
        for (Method m : interceptor.getDeclaredMethods()) {
            if (!"verifyIntegrity".equals(m.getName()) || m.getParameterCount() != 0) continue;
            hook(m, chain -> true);
            log("integrity check bypassed");
            return;
        }
    }

    private void triggerScan() {
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            try {
                Class<?> scan = findClass("com.bbk.theme.base.LocalScanManager");
                Object instance = scan.getMethod("getInstance").invoke(null);
                java.lang.reflect.Method scanRes = scan.getMethod("scanRes", int.class);
                for (int type : new int[]{1, 4, 5, 9, 18}) {
                    try {
                        scanRes.invoke(instance, type);
                    } catch (Throwable ignored) {
                    }
                }
                log("local res scan requested");
            } catch (Throwable t) {
                logW("trigger scan failed: " + t);
            }
        }, 2500L);
    }
}
