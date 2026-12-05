package com.vivohook.rules.daemon;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

import com.vivohook.Targets;
import com.vivohook.base.BaseHook;

/** vivo服务：系统损坏 / 设备异常通知。 */
public class NotifyBlock extends BaseHook {

    @Override
    public void init() {
        Context app = appContext();
        if (app != null) cancelLater(app);

        hookRecoveryDialog();

        Class<?> c = findClassIfExists("u3.a");
        if (c == null) return;

        try {
            Constructor<?> ctor = c.getDeclaredConstructor(Context.class);
            hook(ctor, chain -> {
                Object result = chain.proceed();
                Object arg = chain.getArg(0);
                if (arg instanceof Context) cancelLater((Context) arg);
                return result;
            });
            log("notification cancel on init");
        } catch (Throwable t) {
            logW("notification ctor: " + t);
        }

        for (Method m : c.getDeclaredMethods()) {
            if (!"m".equals(m.getName())) continue;
            Class<?>[] pt = m.getParameterTypes();
            if (pt.length != 2 || pt[0] != int.class || pt[1] != boolean.class) continue;
            hook(m, chain -> {
                int id = (Integer) chain.getArg(0);
                boolean show = Boolean.TRUE.equals(chain.getArg(1));
                if (isMuteId(id)) {
                    if (show) {
                        cancelByField(chain.getThisObject(), id);
                        log("blocked notification id " + id);
                        return null;
                    }
                    return chain.proceed();
                }
                return show ? null : chain.proceed();
            });
            log("notification block u3.a.m");
        }
    }

    /** 开机 dm-verity / 系统修复弹窗：创建后立即关闭。 */
    private void hookRecoveryDialog() {
        Class<?> cls = findClassIfExists("com.vivo.daemonService.unlock.RequestRecovery");
        if (cls == null) return;
        try {
            Method onCreate = cls.getDeclaredMethod("onCreate", Bundle.class);
            onCreate.setAccessible(true);
            hook(onCreate, chain -> {
                Object result = chain.proceed();
                try {
                    ((Activity) chain.getThisObject()).finish();
                    log("recovery dialog closed");
                } catch (Throwable ignored) {
                }
                return result;
            });
            log("recovery dialog suppressed");
        } catch (Throwable t) {
            logW("hook recovery dialog: " + t);
        }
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

    private static boolean isMuteId(int id) {
        for (int v : Targets.MUTE_NOTIFY_IDS) if (v == id) return true;
        return false;
    }

    private void cancelLater(Context context) {
        Handler handler = new Handler(Looper.getMainLooper());
        for (long delay : new long[]{800L, 2500L, 6000L}) {
            handler.postDelayed(() -> {
                try {
                    NotificationManager nm =
                            (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
                    if (nm == null) return;
                    for (int id : Targets.MUTE_NOTIFY_IDS) nm.cancel(id);
                } catch (Throwable ignored) {
                }
            }, delay);
        }
    }

    private static void cancelByField(Object target, int id) {
        try {
            Class<?> c = target.getClass();
            while (c != null && c != Object.class) {
                try {
                    Field f = c.getDeclaredField("f");
                    f.setAccessible(true);
                    Object value = f.get(target);
                    if (value instanceof NotificationManager) {
                        ((NotificationManager) value).cancel(id);
                        return;
                    }
                } catch (NoSuchFieldException e) {
                    c = c.getSuperclass();
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
