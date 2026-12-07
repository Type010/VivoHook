package com.vivohook.rules.systemui;

import android.content.SharedPreferences;
import android.os.Looper;
import android.view.View;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import com.vivohook.Config;
import com.vivohook.HookEntry;
import com.vivohook.base.BaseHook;

/** com.android.systemui：状态栏时钟显示与秒。 */
public class ClockCustomize extends BaseHook {

    private static final String CLS_CLOCK = "com.android.systemui.statusbar.policy.Clock";

    private SharedPreferences prefs;
    private SharedPreferences.OnSharedPreferenceChangeListener listener;
    private Method updateVisibility;
    private Method updateShowSeconds;
    private Field showSecondsField;
    private final Set<View> clocks =
            Collections.newSetFromMap(new WeakHashMap<>());
    private boolean applying;

    @Override
    public void init() {
        Class<?> clock = findClassIfExists(CLS_CLOCK);
        if (clock == null) {
            logW("Clock not found");
            return;
        }
        try {
            updateVisibility = clock.getDeclaredMethod("updateClockVisibility");
            updateVisibility.setAccessible(true);
        } catch (Throwable t) {
            logW("updateClockVisibility: " + t);
        }
        try {
            updateShowSeconds = clock.getDeclaredMethod("updateShowSeconds");
            updateShowSeconds.setAccessible(true);
            showSecondsField = clock.getDeclaredField("mShowSeconds");
            showSecondsField.setAccessible(true);
        } catch (Throwable t) {
            logW("show seconds: " + t);
        }
        hookVisibility(clock);
        hookTuning(clock);
        hookAttach(clock);
        watchPrefs();
        log("clock hooks installed");
    }

    private void watchPrefs() {
        prefs = HookEntry.remotePreferences();
        if (prefs == null) {
            logW("remote prefs unavailable");
            return;
        }
        listener = (sp, key) -> {
            if (key == null || key.startsWith(packageName + ".clock")) refresh();
        };
        prefs.registerOnSharedPreferenceChangeListener(listener);
    }

    private void hookVisibility(Class<?> clock) {
        hookAfter(clock, "updateClockVisibility");
        hookAfter(clock, "setClockVisibilityByPolicy", boolean.class);
        hookAfter(clock, "setClockVisibleByUser", boolean.class);
        hookAfter(clock, "setClockVisibleByScreen", boolean.class);
        hookAfter(clock, "onWindowVisibilityChanged", int.class);

        try {
            Method m = clock.getDeclaredMethod("setVisibility", int.class);
            m.setAccessible(true);
            hook(m, chain -> {
                remember(chain.getThisObject());
                if (!showEnabled()) {
                    Object[] args = chain.getArgs().toArray();
                    args[0] = View.GONE;
                    return chain.proceed(args);
                }
                return chain.proceed();
            });
            log("clock setVisibility hook installed");
        } catch (Throwable t) {
            logW("setVisibility: " + t);
        }
    }

    private void hookTuning(Class<?> clock) {
        hookAfter(clock, "onTuningChanged", String.class, String.class);
    }

    private void hookAfter(Class<?> clock, String name, Class<?>... params) {
        try {
            Method m = clock.getDeclaredMethod(name, params);
            m.setAccessible(true);
            hook(m, chain -> {
                Object result = chain.proceed();
                Object self = chain.getThisObject();
                remember(self);
                applySeconds(self);
                applyVisibility(self);
                return result;
            });
            log(name + " hook installed");
        } catch (Throwable t) {
            logW(name + ": " + t);
        }
    }

    private void hookAttach(Class<?> clock) {
        try {
            Method m = clock.getDeclaredMethod("onAttachedToWindow");
            m.setAccessible(true);
            hook(m, chain -> {
                Object result = chain.proceed();
                Object self = chain.getThisObject();
                remember(self);
                applySeconds(self);
                applyVisibility(self);
                return result;
            });
        } catch (Throwable t) {
            logW("onAttachedToWindow: " + t);
        }
    }

    private void remember(Object self) {
        if (self instanceof View) {
            synchronized (clocks) {
                clocks.add((View) self);
            }
        }
    }

    private void applySeconds(Object self) {
        if (!(self instanceof View)) return;
        if (showSecondsField == null || updateShowSeconds == null) return;
        View view = (View) self;
        if (Looper.myLooper() == Looper.getMainLooper()) {
            syncSeconds(view);
        } else {
            view.post(() -> syncSeconds(view));
        }
    }

    private void syncSeconds(View view) {
        boolean want = secondsEnabled();
        try {
            if (showSecondsField.getBoolean(view) == want) return;
            showSecondsField.setBoolean(view, want);
            updateShowSeconds.invoke(view);
        } catch (Throwable ignored) {
        }
    }

    private void applyVisibility(Object self) {
        if (!(self instanceof View) || showEnabled()) return;
        View view = (View) self;
        if (Looper.myLooper() == Looper.getMainLooper()) {
            hide(view);
        } else {
            view.post(() -> hide(view));
        }
    }

    private void hide(View view) {
        if (showEnabled() || applying) return;
        applying = true;
        try {
            if (view.getVisibility() != View.GONE) {
                view.setVisibility(View.GONE);
            }
        } finally {
            applying = false;
        }
    }

    /** 配置变化后立即刷新，不必等 SystemUI 重启。 */
    private void refresh() {
        View[] views;
        synchronized (clocks) {
            views = clocks.toArray(new View[0]);
        }
        for (View view : views) {
            view.post(() -> {
                syncSeconds(view);
                if (!showEnabled()) {
                    hide(view);
                } else if (updateVisibility != null) {
                    try {
                        updateVisibility.invoke(view);
                    } catch (Throwable ignored) {
                    }
                } else {
                    view.setVisibility(View.VISIBLE);
                }
            });
        }
    }

    private boolean showEnabled() {
        return readBoolean("clockShow", config.clockShow);
    }

    private boolean secondsEnabled() {
        return readBoolean("clockSeconds", config.clockSeconds);
    }

    private boolean readBoolean(String name, boolean def) {
        SharedPreferences sp = prefs != null ? prefs : HookEntry.remotePreferences();
        if (sp == null) return def;
        try {
            return sp.getBoolean(Config.key(packageName, name), def);
        } catch (Throwable t) {
            return def;
        }
    }
}
