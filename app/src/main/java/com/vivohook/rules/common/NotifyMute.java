package com.vivohook.rules.common;

import android.app.Notification;
import android.os.Bundle;

import java.lang.reflect.Method;
import java.util.List;

import com.vivohook.Targets;
import com.vivohook.base.BaseHook;

/** 通知静音：命中频道或关键字的通知直接丢弃。 */
public class NotifyMute extends BaseHook {

    @Override
    public void init() {
        Class<?> nm = findClassIfExists("android.app.NotificationManager");
        if (nm == null) return;
        for (Method m : nm.getDeclaredMethods()) {
            if (!"notify".equals(m.getName())) continue;
            Class<?>[] pt = m.getParameterTypes();
            if (pt.length < 2 || pt[pt.length - 1] != Notification.class) continue;
            try {
                hook(m, chain -> {
                    List<Object> args = chain.getArgs();
                    if ("com.vivo.daemonService".equals(packageName) && !args.isEmpty()
                            && args.get(0) instanceof Integer) {
                        int id = (Integer) args.get(0);
                        for (int v : Targets.MUTE_NOTIFY_IDS) {
                            if (v == id) {
                                log("muted notification id " + id);
                                return null;
                            }
                        }
                    }
                    Object last = args.get(args.size() - 1);
                    if (last instanceof Notification) {
                        Notification n = (Notification) last;
                        String channel = n.getChannelId();
                        if (channel != null && Targets.MUTE_CHANNELS.contains(channel)) {
                            log("muted channel: " + channel);
                            return null;
                        }
                        String text = textOf(n);
                        if (shouldMute(text)) {
                            log("muted: " + text);
                            return null;
                        }
                    }
                    return chain.proceed();
                });
            } catch (Throwable ignored) {
            }
        }
    }

    private static boolean shouldMute(String text) {
        if (text.isEmpty()) return false;
        for (String kw : Targets.MUTE_KEYWORDS) {
            if (text.contains(kw)) return true;
        }
        return false;
    }

    private static String textOf(Notification n) {
        try {
            Bundle ex = n.extras;
            if (ex == null) return "";
            StringBuilder sb = new StringBuilder();
            for (String key : new String[]{Notification.EXTRA_TITLE, Notification.EXTRA_TEXT,
                    Notification.EXTRA_SUB_TEXT, Notification.EXTRA_BIG_TEXT}) {
                CharSequence cs = ex.getCharSequence(key);
                if (cs != null) sb.append(cs).append(' ');
            }
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }
}
