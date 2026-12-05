package com.vivohook.rules.installer;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import java.lang.reflect.Method;

import com.vivohook.base.BaseHook;

/** vivo 软件包安装程序净化。 */
public class InstallerClean extends BaseHook {

    private static final String PKG = "com.android.packageinstaller";
    private static final String CLS_VIRUS_INFO = "com.android.packageinstaller.vivo.model.VirusInfo";
    private static final String CLS_APK_BASE_INFO = "com.android.packageinstaller.vivo.model.ApkBaseInfo";
    private static final String CLS_INTERCEPT_ACTIVITY = "com.android.packageinstaller.PackageInterceptActivity";
    private static final String CLS_INSTALLING_ACTIVITY = "com.android.packageinstaller.NewInstallInstalling";
    private static final String CLS_SUPER_GUARD_GUIDE = "com.android.packageinstaller.vivo.view.OpenSuperGuardGuideView";

    private static final String[] CLS_VIRUS_STRATEGIES = {
            "N0.y", "N0.u", "J0.t", "L0.t"
    };
    private static final String[] CLS_INTERCEPT_STRATEGIES = {
            "N0.n", "N0.k", "J0.k", "L0.k"
    };
    private static final String[] CLS_SCAN_ANIMATORS = {
            "com.android.packageinstaller.vivo.view.M",
            "com.android.packageinstaller.vivo.view.P",
            "com.android.packageinstaller.vivo.view.Q"
    };

    private static final String DESC_SEARCH = "搜索";
    private static final String DESC_DOWNLOAD = "下载";

    @Override
    public void init() {
        hookVirusScan();
        hookInterceptService();
        hookTrustedApk();
        hookScanAnimator();
        hookScanCompletion();
        hookSuperGuardGuide();
        hookHideTopBar();
    }

    /** 病毒扫描：直接返回 scanStatus=1、耗时为 0 的安全结果。 */
    private void hookVirusScan() {
        final Class<?> virusCls = findClassIfExists(CLS_VIRUS_INFO);
        Class<?> strategy = firstClassWithMethod(CLS_VIRUS_STRATEGIES, "s");
        if (virusCls == null || strategy == null) {
            logW("installer clean: virus strategy not found");
            return;
        }
        Method s = declaredNoArg(strategy, "s");
        if (s == null || !virusCls.isAssignableFrom(s.getReturnType())) {
            logW("installer clean: virus strategy s() not found");
            return;
        }
        s.setAccessible(true);
        hook(s, chain -> {
            try {
                return newCleanVirusInfo(virusCls);
            } catch (Throwable t) {
                logW("installer clean: build clean virus info failed: " + t);
                return null;
            }
        });
        log("installer clean: virus scan skipped via " + strategy.getName());
    }

    private void hookInterceptService() {
        Class<?> cls = firstClassWithMethod(CLS_INTERCEPT_STRATEGIES, "v");
        if (cls == null) {
            logW("installer clean: intercept strategy not found");
            return;
        }
        Method v = declaredNoArg(cls, "v");
        if (v == null || v.getReturnType() != boolean.class) {
            logW("installer clean: intercept strategy v() not found");
            return;
        }
        final boolean canComplete = declaredNoArg(cls, "A") != null;
        v.setAccessible(true);
        hook(v, chain -> {
            final Object self = chain.getThisObject();
            if (canComplete) {
                new Handler(Looper.getMainLooper()).post(() -> invokeCompletion(self));
            }
            return true;
        });
        log("installer clean: intercept service skipped via " + cls.getName());
    }

    /** 所有安装包都视为可信包，避免进入强制身份验证。 */
    private void hookTrustedApk() {
        Class<?> cls = findClassIfExists(CLS_APK_BASE_INFO);
        if (cls == null) return;
        try {
            Method m = cls.getDeclaredMethod("isTrustedApk");
            m.setAccessible(true);
            hook(m, chain -> true);
            log("installer clean: isTrustedApk -> true");
        } catch (Throwable t) {
            logW("installer clean: hook isTrustedApk failed: " + t);
        }
    }

    private void hookScanAnimator() {
        Class<?> cls = findScanAnimator();
        if (cls == null) {
            logW("installer clean: scan animator not found");
            return;
        }
        Method q = declaredNoArg(cls, "q");
        if (q != null) {
            q.setAccessible(true);
            hook(q, chain -> {
                completeScan(chain.getThisObject());
                return null;
            });
            log("installer clean: scan animator q() skipped via " + cls.getName());
        }
    }

    private void hookScanCompletion() {
        Class<?> cls = findScanAnimator();
        if (cls == null) return;
        Method f = null;
        for (Method m : cls.getDeclaredMethods()) {
            if (!"f".equals(m.getName())) continue;
            if (m.getParameterCount() != 1) continue;
            if (!Runnable.class.isAssignableFrom(m.getParameterTypes()[0])) continue;
            f = m;
            break;
        }
        if (f == null) {
            logW("installer clean: scan completion f(Runnable) not found");
            return;
        }
        f.setAccessible(true);
        hook(f, chain -> {
            completeScan(chain.getThisObject());
            try {
                Object arg = chain.getArgs().get(0);
                if (arg instanceof Runnable) ((Runnable) arg).run();
            } catch (Throwable t) {
                logW("installer clean: run scan callback failed: " + t);
            }
            return null;
        });
        log("installer clean: scan completion skipped via " + cls.getName());
    }

    private void hookSuperGuardGuide() {
        Class<?> cls = findClassIfExists(CLS_SUPER_GUARD_GUIDE);
        if (cls == null) return;
        try {
            Method l = cls.getDeclaredMethod("l", boolean.class);
            l.setAccessible(true);
            hook(l, chain -> {
                Object self = chain.getThisObject();
                if (self instanceof View) ((View) self).setVisibility(View.GONE);
                return null;
            });
            log("installer clean: super guard guide hidden");
        } catch (Throwable t) {
            logW("installer clean: hook super guard guide failed: " + t);
        }
    }

    private void hookHideTopBar() {
        hookActivityOnCreate(CLS_INTERCEPT_ACTIVITY, false);
        hookActivityOnCreate(CLS_INSTALLING_ACTIVITY, true);
    }

    private void hookActivityOnCreate(String className, final boolean watchLayout) {
        Class<?> cls = findClassIfExists(className);
        if (cls == null) return;
        try {
            Method onCreate = cls.getDeclaredMethod("onCreate", Bundle.class);
            onCreate.setAccessible(true);
            hook(onCreate, chain -> {
                Object result = chain.proceed();
                try {
                    Activity activity = (Activity) chain.getThisObject();
                    applyHide(activity);
                    if (watchLayout) watchLayout(activity);
                } catch (Throwable t) {
                    logW("installer clean: hide top bar failed: " + t);
                }
                return result;
            });
            log("installer clean: top bar hooked in " + className);
        } catch (Throwable t) {
            logW("installer clean: hook " + className + " failed: " + t);
        }
    }

    private static void watchLayout(final Activity activity) {
        try {
            activity.getWindow().getDecorView().getViewTreeObserver()
                    .addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                        @Override
                        public void onGlobalLayout() {
                            applyHide(activity);
                        }
                    });
        } catch (Throwable ignored) {
        }
    }

    private static void applyHide(Activity activity) {
        try {
            View decor = activity.getWindow().getDecorView();
            hideByDescription(decor);
            int id = activity.getResources().getIdentifier("goto_main_activity", "id", PKG);
            if (id != 0) {
                View view = decor.findViewById(id);
                if (view != null && view.getVisibility() != View.GONE) {
                    view.setVisibility(View.GONE);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static int hideByDescription(View view) {
        if (view == null) return 0;
        CharSequence desc = view.getContentDescription();
        if (desc != null) {
            String text = desc.toString();
            if ((DESC_SEARCH.equals(text) || DESC_DOWNLOAD.equals(text))
                    && view.getVisibility() != View.GONE) {
                view.setVisibility(View.GONE);
                return 1;
            }
        }
        if (!(view instanceof ViewGroup)) return 0;
        ViewGroup group = (ViewGroup) view;
        int count = 0;
        for (int i = 0; i < group.getChildCount(); i++) {
            count += hideByDescription(group.getChildAt(i));
        }
        return count;
    }

    private void completeScan(Object self) {
        try {
            Method m;
            try {
                m = self.getClass().getDeclaredMethod("m", Long.class);
            } catch (NoSuchMethodException e) {
                m = self.getClass().getDeclaredMethod("m", long.class);
            }
            m.setAccessible(true);
            m.invoke(self, Long.valueOf(-1L));
        } catch (Throwable t) {
            logW("installer clean: complete scan failed: " + t);
        }
    }

    private void invokeCompletion(Object self) {
        try {
            Method a = self.getClass().getDeclaredMethod("A");
            a.setAccessible(true);
            a.invoke(self);
        } catch (Throwable t) {
            logW("installer clean: intercept completion failed: " + t);
        }
    }

    private static Object newCleanVirusInfo(Class<?> virusCls) throws Exception {
        Object info = virusCls.getDeclaredConstructor().newInstance();
        long now = System.currentTimeMillis();
        virusCls.getMethod("setVirusScanStatus", int.class).invoke(info, 1);
        virusCls.getMethod("setVirusScanStartTime", long.class).invoke(info, now);
        virusCls.getMethod("setVirusScanEndTime", long.class).invoke(info, now);
        virusCls.getMethod("setVirusDes", String.class).invoke(info, "");
        return info;
    }

    private Class<?> findScanAnimator() {
        Class<?> cls = firstClassWithMethod(CLS_SCAN_ANIMATORS, "q");
        if (cls != null) return cls;
        return firstClassWithMethod(CLS_SCAN_ANIMATORS, "f", Runnable.class);
    }

    private Class<?> firstClassWithMethod(String[] classNames, String method, Class<?>... params) {
        for (String className : classNames) {
            Class<?> cls = findClassIfExists(className);
            if (cls == null) continue;
            try {
                cls.getDeclaredMethod(method, params);
                return cls;
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static Method declaredNoArg(Class<?> cls, String name) {
        try {
            Method m = cls.getDeclaredMethod(name);
            return m.getParameterCount() == 0 ? m : null;
        } catch (Throwable t) {
            return null;
        }
    }
}
