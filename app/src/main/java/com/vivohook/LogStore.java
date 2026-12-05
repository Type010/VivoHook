package com.vivohook;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 模块自身的轻量日志：注入状态、配置同步、开关变更与重启操作。供「关于」页展示。 */
public final class LogStore {

    public static final String PREFS = "logs";
    private static final String KEY = "entries";
    private static final String HOOK_KEY = "hook_entries";
    private static final int MAX = 100;

    private LogStore() {
    }

    public static synchronized void append(Context ctx, String level, String message) {
        if (ctx == null || message == null) return;
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String lv = level == null ? "INFO" : clean(level);
        String msg = clean(message);
        String line = System.currentTimeMillis() + "|" + lv + "|" + msg;

        String old = sp.getString(KEY, "");
        List<String> lines = new ArrayList<>();
        if (old != null && !old.isEmpty()) Collections.addAll(lines, old.split("\n"));
        lines.add(line);
        while (lines.size() > MAX) lines.remove(0);
        sp.edit().putString(KEY, TextUtils.join("\n", lines)).apply();
    }

    public static synchronized List<LogEntry> read(Context ctx) {
        List<LogEntry> out = new ArrayList<>();
        if (ctx == null) return out;
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String old = sp.getString(KEY, "");
        if (old == null || old.isEmpty()) return out;
        for (String line : old.split("\n")) {
            String[] parts = line.split("\\|", 3);
            if (parts.length < 3) continue;
            try {
                out.add(new LogEntry(Long.parseLong(parts[0]), parts[1], parts[2]));
            } catch (Throwable ignored) {
            }
        }
        return out;
    }

    public static synchronized void clear(Context ctx) {
        if (ctx == null) return;
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply();
    }

    public static synchronized void appendHook(
            Context ctx,
            long ts,
            String pkg,
            String label,
            int hooks,
            int fails,
            String flags
    ) {
        if (ctx == null || pkg == null) return;
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String line = ts + "|" + clean(pkg) + "|" + clean(label == null ? pkg : label)
                + "|" + hooks + "|" + fails + "|" + clean(flags == null ? "" : flags);

        String old = sp.getString(HOOK_KEY, "");
        List<String> lines = new ArrayList<>();
        if (old != null && !old.isEmpty()) Collections.addAll(lines, old.split("\n"));
        lines.add(line);
        while (lines.size() > MAX) lines.remove(0);
        sp.edit().putString(HOOK_KEY, TextUtils.join("\n", lines)).apply();
    }

    public static synchronized List<HookLog> readHooks(Context ctx) {
        List<HookLog> out = new ArrayList<>();
        if (ctx == null) return out;
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String old = sp.getString(HOOK_KEY, "");
        if (old == null || old.isEmpty()) return out;
        for (String line : old.split("\n")) {
            String[] parts = line.split("\\|", 6);
            if (parts.length < 6) continue;
            try {
                out.add(new HookLog(
                        Long.parseLong(parts[0]),
                        parts[1],
                        parts[2],
                        Integer.parseInt(parts[3]),
                        Integer.parseInt(parts[4]),
                        parts[5]
                ));
            } catch (Throwable ignored) {
            }
        }
        return out;
    }

    public static synchronized void clearHooks(Context ctx) {
        if (ctx == null) return;
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(HOOK_KEY).apply();
    }

    private static String clean(String s) {
        return s.replace('|', ' ').replace('\n', ' ').replace('\r', ' ');
    }

    public static final class LogEntry {
        public final long ts;
        public final String level;
        public final String message;

        public LogEntry(long ts, String level, String message) {
            this.ts = ts;
            this.level = level;
            this.message = message;
        }
    }

    public static final class HookLog {
        public final long ts;
        public final String pkg;
        public final String label;
        public final int hooks;
        public final int fails;
        public final String flags;

        public HookLog(long ts, String pkg, String label, int hooks, int fails, String flags) {
            this.ts = ts;
            this.pkg = pkg;
            this.label = label;
            this.hooks = hooks;
            this.fails = fails;
            this.flags = flags;
        }
    }
}
