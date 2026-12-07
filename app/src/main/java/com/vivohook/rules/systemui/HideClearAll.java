package com.vivohook.rules.systemui;

import android.content.SharedPreferences;
import android.os.Handler;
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

/** com.android.systemui：隐藏通知栏底部的全部清除按钮。 */
public class HideClearAll extends BaseHook {

    private static final String CLS_STACK =
            "com.android.systemui.statusbar.notification.stack.NotificationStackScrollLayout";
    private static final String CLS_BUTTON =
            "com.vivo.systemui.statusbar.ui.NotificationClearAllImageView";

    private SharedPreferences prefs;
    private SharedPreferences.OnSharedPreferenceChangeListener listener;
    private Method updateVisibility;
    private Field clearAllField;
    private final Set<View> buttons =
            Collections.newSetFromMap(new WeakHashMap<>());
    private final Set<Object> stacks =
            Collections.newSetFromMap(new WeakHashMap<>());

    @Override
    public void init() {
        Class<?> button = findClassIfExists(CLS_BUTTON);
        if (button == null) {
            logW("clear-all button not found");
            return;
        }
        Class<?> stack = findClassIfExists(CLS_STACK);
        if (stack != null) {
            try {
                updateVisibility = stack.getDeclaredMethod("setClearAllButtonVisibility");
                updateVisibility.setAccessible(true);
            } catch (Throwable t) {
                logW("setClearAllButtonVisibility: " + t);
            }
            try {
                clearAllField = stack.getDeclaredField("mClearAllButton");
                clearAllField.setAccessible(true);
            } catch (Throwable t) {
                logW("mClearAllButton: " + t);
            }
            try {
                Method m = stack.getDeclaredMethod("setClearAllButton", button);
                m.setAccessible(true);
                hook(m, chain -> {
                    Object result = chain.proceed();
                    Object self = chain.getThisObject();
                    rememberStack(self);
                    applyStack(self);
                    return result;
                });
            } catch (Throwable t) {
                logW("setClearAllButton: " + t);
            }
            hookStackVisibility(stack);
        }
        hookButton(button);
        watchPrefs();
        log("clear-all hooks installed");
    }

    private void hookStackVisibility(Class<?> stack) {
        try {
            Method m = stack.getDeclaredMethod("setClearAllButtonVisibility");
            m.setAccessible(true);
            hook(m, chain -> {
                Object result = chain.proceed();
                Object self = chain.getThisObject();
                rememberStack(self);
                applyStack(self);
                return result;
            });
        } catch (Throwable t) {
            logW("setClearAllButtonVisibility: " + t);
        }
    }

    private void hookButton(Class<?> button) {
        try {
            Method attach = button.getDeclaredMethod("onAttachedToWindow");
            attach.setAccessible(true);
            hook(attach, chain -> {
                Object result = chain.proceed();
                applyButton(chain.getThisObject());
                return result;
            });
        } catch (Throwable t) {
            logW("button onAttachedToWindow: " + t);
        }
        try {
            Method layout = button.getDeclaredMethod("onLayout",
                    boolean.class, int.class, int.class, int.class, int.class);
            layout.setAccessible(true);
            hook(layout, chain -> {
                Object result = chain.proceed();
                applyButton(chain.getThisObject());
                return result;
            });
        } catch (Throwable t) {
            logW("button onLayout: " + t);
        }
    }

    private void watchPrefs() {
        prefs = HookEntry.remotePreferences();
        if (prefs == null) {
            logW("remote prefs unavailable");
            return;
        }
        listener = (sp, key) -> {
            if (key == null || key.equals(Config.key(packageName, "hideClearAll"))) {
                refresh();
            }
        };
        prefs.registerOnSharedPreferenceChangeListener(listener);
    }

    private void rememberStack(Object stack) {
        if (stack == null) return;
        synchronized (stacks) {
            stacks.add(stack);
        }
    }

    private void applyStack(Object stack) {
        if (stack == null || clearAllField == null) return;
        try {
            Object button = clearAllField.get(stack);
            if (button instanceof View) {
                applyButton(button);
            }
        } catch (Throwable ignored) {
        }
    }

    private void applyButton(Object self) {
        if (!(self instanceof View)) return;
        View view = (View) self;
        synchronized (buttons) {
            buttons.add(view);
        }
        if (!hidden()) return;
        view.post(() -> {
            if (hidden() && view.getVisibility() != View.GONE) {
                view.setVisibility(View.GONE);
            }
        });
    }

    private void refresh() {
        new Handler(Looper.getMainLooper()).post(() -> {
            if (hidden()) {
                View[] views;
                synchronized (buttons) {
                    views = buttons.toArray(new View[0]);
                }
                for (View view : views) {
                    if (view.getVisibility() != View.GONE) {
                        view.setVisibility(View.GONE);
                    }
                }
                Object[] stackArray;
                synchronized (stacks) {
                    stackArray = stacks.toArray();
                }
                for (Object stack : stackArray) {
                    applyStack(stack);
                }
            } else if (updateVisibility != null) {
                Object[] stackArray;
                synchronized (stacks) {
                    stackArray = stacks.toArray();
                }
                for (Object stack : stackArray) {
                    try {
                        updateVisibility.invoke(stack);
                    } catch (Throwable ignored) {
                    }
                }
            }
        });
    }

    private boolean hidden() {
        SharedPreferences sp = prefs != null ? prefs : HookEntry.remotePreferences();
        if (sp == null) return config.hideClearAll;
        try {
            return sp.getBoolean(Config.key(packageName, "hideClearAll"), config.hideClearAll);
        } catch (Throwable t) {
            return config.hideClearAll;
        }
    }
}
