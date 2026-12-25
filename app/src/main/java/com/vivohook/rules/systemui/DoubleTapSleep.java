package com.vivohook.rules.systemui;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import com.vivohook.Config;
import com.vivohook.HookEntry;
import com.vivohook.base.BaseHook;

public class DoubleTapSleep extends BaseHook {

    private static final String CLS_VIEW = "com.android.systemui.statusbar.phone.PhoneStatusBarView";
    private static final long TIMEOUT = 300L;
    private static final float SLOP = 100f;

    private final Map<View, long[]> taps = Collections.synchronizedMap(new WeakHashMap<>());
    private SharedPreferences prefs;
    private Method goToSleep;

    @Override
    public void init() {
        Class<?> cls = findClassIfExists(CLS_VIEW);
        if (cls == null) {
            logW("status bar view not found");
            return;
        }
        try {
            Method touch = cls.getDeclaredMethod("onTouchEvent", MotionEvent.class);
            touch.setAccessible(true);
            hook(touch, chain -> {
                Object result = chain.proceed();
                Object arg = chain.getArg(0);
                Object self = chain.getThisObject();
                if (!(arg instanceof MotionEvent) || !(self instanceof View)) return result;
                if (!enabled()) return result;
                MotionEvent event = (MotionEvent) arg;
                if (event.getActionMasked() != MotionEvent.ACTION_DOWN) return result;
                View view = (View) self;
                long now = SystemClock.uptimeMillis();
                long[] last = taps.get(view);
                boolean doubleTap = last != null
                        && now - last[0] <= TIMEOUT
                        && Math.abs(event.getX() - last[1]) <= SLOP
                        && Math.abs(event.getY() - last[2]) <= SLOP;
                if (doubleTap) {
                    taps.remove(view);
                    sleep(view.getContext());
                    return true;
                }
                taps.put(view, new long[]{now, (long) event.getX(), (long) event.getY()});
                return result;
            });
        } catch (Throwable t) {
            logW("onTouchEvent: " + t);
        }
        watchPrefs();
        log("double tap hooks installed");
    }

    private void sleep(Context context) {
        try {
            if (goToSleep == null) {
                goToSleep = PowerManager.class.getDeclaredMethod("goToSleep", long.class);
                goToSleep.setAccessible(true);
            }
            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            if (pm != null) goToSleep.invoke(pm, SystemClock.uptimeMillis());
        } catch (Throwable ignored) {
        }
    }

    private void watchPrefs() {
        prefs = HookEntry.remotePreferences();
    }

    private boolean enabled() {
        SharedPreferences sp = prefs != null ? prefs : HookEntry.remotePreferences();
        if (sp == null) return config.doubleTapSleep;
        try {
            return sp.getBoolean(Config.key(packageName, "doubleTapSleep"), config.doubleTapSleep);
        } catch (Throwable t) {
            return config.doubleTapSleep;
        }
    }
}
