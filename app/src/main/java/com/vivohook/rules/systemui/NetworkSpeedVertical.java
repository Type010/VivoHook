package com.vivohook.rules.systemui;

import android.content.SharedPreferences;
import android.net.TrafficStats;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import com.vivohook.Config;
import com.vivohook.HookEntry;
import com.vivohook.base.BaseHook;

public class NetworkSpeedVertical extends BaseHook {

    private static final String CLS_VIEW =
            "com.vivo.systemui.statusbar.network.VivoNetworkSpeedView";
    private static final String CLS_TASK = CLS_VIEW + "$UpdateNetworkSpeedTask";

    private SharedPreferences prefs;
    private SharedPreferences.OnSharedPreferenceChangeListener listener;
    private Field taskOuterField;
    private Field horizontalField;
    private Field verticalField;
    private final Set<View> views =
            Collections.newSetFromMap(new WeakHashMap<>());
    private final Map<View, SizeCache> sizes = new WeakHashMap<>();
    private final Map<View, Integer> iconSizes = new WeakHashMap<>();
    private final AtomicBoolean scanningInterfaces = new AtomicBoolean(false);
    private final long[] traffic = new long[2];
    private volatile String[] interfaces = new String[0];
    private volatile long interfaceScanAt = 0L;
    private Method txBytesMethod;
    private Method rxBytesMethod;

    private long lastTx = -1L;
    private long lastRx = -1L;
    private long lastAt = 0L;
    private long lastRenderAt = 0L;
    private long uploadSpeed = 0L;
    private long downloadSpeed = 0L;
    private long shownUpload = 0L;
    private long shownDownload = 0L;

    private static final class SizeCache {
        final int iconSize;
        final float twoLines;

        SizeCache(int iconSize, float twoLines) {
            this.iconSize = iconSize;
            this.twoLines = twoLines;
        }
    }

    @Override
    public void init() {
        Class<?> view = findClassIfExists(CLS_VIEW);
        if (view == null) {
            logW("network speed view not found");
            return;
        }
        horizontalField = field(view, "mNetworkSpeedView");
        verticalField = field(view, "mNetworkSpeedVertical");

        try {
            txBytesMethod = TrafficStats.class.getDeclaredMethod("getTxBytes", String.class);
            txBytesMethod.setAccessible(true);
            rxBytesMethod = TrafficStats.class.getDeclaredMethod("getRxBytes", String.class);
            rxBytesMethod.setAccessible(true);
        } catch (Throwable t) {
            txBytesMethod = null;
            rxBytesMethod = null;
        }
        refreshInterfaces();

        hookTask();
        hookLayout(view);
        watchPrefs();
        log("network speed hooks installed");
    }

    private Field field(Class<?> cls, String name) {
        try {
            Field f = cls.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (Throwable t) {
            logW(name + ": " + t);
            return null;
        }
    }

    private void hookTask() {
        Class<?> task = findClassIfExists(CLS_TASK);
        if (task == null) {
            logW("speed task not found");
            return;
        }
        try {
            taskOuterField = task.getDeclaredField("this$0");
            taskOuterField.setAccessible(true);
            Method run = task.getDeclaredMethod("run");
            run.setAccessible(true);
            hook(run, chain -> {
                Object result = chain.proceed();
                try {
                    Object outer = taskOuterField.get(chain.getThisObject());
                    if (outer instanceof View) onSpeedUpdate((View) outer);
                } catch (Throwable ignored) {
                }
                return result;
            });
        } catch (Throwable t) {
            logW("speed task: " + t);
        }
    }

    private void hookLayout(Class<?> view) {
        try {
            Method m = view.getDeclaredMethod("setNetworkSpeedViewVisible", boolean.class);
            m.setAccessible(true);
            hook(m, chain -> {
                Object result = chain.proceed();
                Object self = chain.getThisObject();
                if (self instanceof View) {
                    View v = (View) self;
                    remember(v);
                    if (enabled()) {
                        forceHorizontal(v);
                        render(v);
                    }
                }
                return result;
            });
        } catch (Throwable t) {
            logW("setNetworkSpeedViewVisible: " + t);
        }
    }

    private void onSpeedUpdate(View view) {
        remember(view);
        if (!enabled()) return;
        sample();
        long interval = prefInt("networkSpeedRefresh", config.networkSpeedRefresh) * 1000L;
        long now = SystemClock.elapsedRealtime();
        if (now - lastRenderAt >= interval) {
            lastRenderAt = now;
            shownUpload = uploadSpeed;
            shownDownload = downloadSpeed;
        }
        render(view);
    }

    private void apply(View view) {
        sample();
        shownUpload = uploadSpeed;
        shownDownload = downloadSpeed;
        render(view);
    }

    private void render(View view) {
        if (horizontalField == null) return;
        try {
            TextView text = (TextView) horizontalField.get(view);
            if (text == null) return;

            boolean hideLow = prefBool("networkSpeedHideLow", config.networkSpeedHideLow);
            int threshold = prefInt("networkSpeedLowThreshold", config.networkSpeedLowThreshold);
            if (hideLow && Math.max(shownUpload, shownDownload) < threshold * 1024L) {
                text.setText("");
                forceHorizontal(view);
                return;
            }

            String up = arrow(true) + human(shownUpload);
            String down = arrow(false) + human(shownDownload);
            boolean swap = prefBool("networkSpeedSwap", config.networkSpeedSwap);
            String top = swap ? down : up;
            String bottom = swap ? up : down;
            String body = top + "\n" + bottom;

            text.setText(body);
            text.setSingleLine(false);
            text.setMaxLines(2);
            tune(text, size(view));
            applyAlign(text);
            fitTwoLines(text, view);
            forceHorizontal(view);
            view.setContentDescription(swap
                    ? "下载 " + down + "，上传 " + up
                    : "上传 " + up + "，下载 " + down);
        } catch (Throwable ignored) {
        }
    }

    private float size(View view) {
        int iconSize = iconSize(view);
        synchronized (sizes) {
            SizeCache cache = sizes.get(view);
            if (cache != null && cache.iconSize == iconSize) {
                return cache.twoLines;
            }
            float density = view.getResources().getDisplayMetrics().density;
            float two = iconSize / 1.18f * 0.5f;
            two = Math.max(5.5f * density, Math.min(9f * density, two));
            cache = new SizeCache(iconSize, two);
            sizes.put(view, cache);
            return cache.twoLines;
        }
    }

    private int iconSize(View view) {
        synchronized (iconSizes) {
            Integer cached = iconSizes.get(view);
            if (cached != null) return cached;
        }
        int px = 0;
        try {
            int id = view.getResources().getIdentifier(
                    "status_bar_icon_drawing_size", "dimen", "com.android.systemui");
            if (id != 0) px = view.getResources().getDimensionPixelSize(id);
        } catch (Throwable ignored) {
        }
        if (px <= 0) {
            px = Math.round(15f * view.getResources().getDisplayMetrics().density);
        }
        synchronized (iconSizes) {
            iconSizes.put(view, px);
        }
        return px;
    }

    private static void tune(TextView view, float size) {
        view.setIncludeFontPadding(false);
        view.setLineSpacing(0f, 1f);
        view.setTranslationY(0f);
        view.setGravity(Gravity.CENTER);
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
    }

    private void fitTwoLines(TextView text, View root) {
        int target = iconSize(root);
        int lineHeight = text.getLineHeight();
        if (target <= 0 || lineHeight <= 0) return;
        float multiplier = target / (2f * lineHeight);
        multiplier = Math.max(0.65f, multiplier);
        text.setLineSpacing(0f, multiplier);
        text.setPadding(0, 0, 0, 0);
        text.setTranslationY(0f);
    }

    private void applyAlign(TextView text) {
        int align = prefInt("networkSpeedAlign", config.networkSpeedAlign);
        if (align == 0) {
            text.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        } else if (align == 2) {
            text.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        } else {
            text.setGravity(Gravity.CENTER);
        }
    }

    private String arrow(boolean up) {
        int icon = prefInt("networkSpeedIcon", config.networkSpeedIcon);
        if (icon == 2) return "";
        if (icon == 1) return up ? "▲" : "▼";
        return up ? "↑" : "↓";
    }

    private void forceHorizontal(View view) {
        if (horizontalField == null || verticalField == null) return;
        try {
            TextView horizontal = (TextView) horizontalField.get(view);
            View vertical = (View) verticalField.get(view);
            if (horizontal != null) {
                int width = contentWidth(horizontal);
                if (width > 0) {
                    setWidth(horizontal, width);
                    setWidth(view, width);
                } else {
                    setWidth(horizontal, ViewGroup.LayoutParams.WRAP_CONTENT);
                    setWidth(view, ViewGroup.LayoutParams.WRAP_CONTENT);
                }
                setHeight(horizontal, ViewGroup.LayoutParams.MATCH_PARENT);
                horizontal.setVisibility(View.VISIBLE);
            }
            if (vertical != null) vertical.setVisibility(View.GONE);
        } catch (Throwable ignored) {
        }
    }

    private int contentWidth(TextView text) {
        String value = text.getText() == null ? "" : text.getText().toString();
        if (value.isEmpty()) return 0;
        android.graphics.Paint paint = text.getPaint();
        float max = 0f;
        for (String line : value.split("\n")) {
            max = Math.max(max, paint.measureText(line));
        }
        return (int) Math.ceil(max) + Math.round(1f
                * text.getResources().getDisplayMetrics().density);
    }

    private static void setWidth(View view, int width) {
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp != null && lp.width != width) {
            lp.width = width;
            view.setLayoutParams(lp);
        }
    }

    private static void setHeight(View view, int height) {
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp != null && lp.height != height) {
            lp.height = height;
            view.setLayoutParams(lp);
        }
    }

    private static void wrap(View view) {
        if (view == null) return;
        ViewGroup.LayoutParams lp = view.getLayoutParams();
        if (lp != null && lp.width != ViewGroup.LayoutParams.WRAP_CONTENT) {
            lp.width = ViewGroup.LayoutParams.WRAP_CONTENT;
            view.setLayoutParams(lp);
        }
    }

    private void getTrafficBytes(long[] out) {
        out[0] = 0L;
        out[1] = 0L;
        if (txBytesMethod != null && rxBytesMethod != null) {
            refreshInterfaces();
            String[] names = interfaces;
            if (names.length > 0) {
                try {
                    long tx = 0L;
                    long rx = 0L;
                    int valid = 0;
                    for (String name : names) {
                        Object txValue = txBytesMethod.invoke(null, name);
                        Object rxValue = rxBytesMethod.invoke(null, name);
                        if (txValue instanceof Long && rxValue instanceof Long) {
                            long txBytes = (Long) txValue;
                            long rxBytes = (Long) rxValue;
                            if (txBytes >= 0L && rxBytes >= 0L) {
                                tx += txBytes;
                                rx += rxBytes;
                                valid++;
                            }
                        }
                    }
                    if (valid > 0) {
                        out[0] = tx;
                        out[1] = rx;
                        return;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        out[0] = TrafficStats.getTotalTxBytes();
        out[1] = TrafficStats.getTotalRxBytes();
    }

    private void refreshInterfaces() {
        long now = SystemClock.elapsedRealtime();
        if (interfaceScanAt != 0L && now - interfaceScanAt < 10_000L) return;
        if (!scanningInterfaces.compareAndSet(false, true)) return;
        Thread thread = new Thread(() -> {
            ArrayList<String> names = new ArrayList<>();
            try {
                java.util.Enumeration<NetworkInterface> all = NetworkInterface.getNetworkInterfaces();
                if (all != null) {
                    while (all.hasMoreElements()) {
                        NetworkInterface item = all.nextElement();
                        try {
                            if (item.isUp() && !item.isLoopback()
                                    && !item.isVirtual() && !item.isPointToPoint()) {
                                String name = item.getName();
                                if (name != null && !name.isEmpty()) names.add(name);
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                interfaces = names.toArray(new String[0]);
                interfaceScanAt = SystemClock.elapsedRealtime();
                scanningInterfaces.set(false);
            }
        }, "vivohook-net");
        thread.setDaemon(true);
        thread.start();
    }

    private void sample() {
        long now = SystemClock.elapsedRealtime();
        getTrafficBytes(traffic);
        long tx = traffic[0];
        long rx = traffic[1];

        if (lastAt == 0L) {
            lastTx = tx;
            lastRx = rx;
            lastAt = now;
            uploadSpeed = 0L;
            downloadSpeed = 0L;
            return;
        }

        long interval = now - lastAt;
        if (interval < 150L) return;
        if (interval > 10_000L) interval = 10_000L;

        long dtx = tx >= lastTx ? tx - lastTx : 0L;
        long drx = rx >= lastRx ? rx - lastRx : 0L;
        uploadSpeed = dtx * 1000L / interval;
        downloadSpeed = drx * 1000L / interval;
        lastTx = tx;
        lastRx = rx;
        lastAt = now;
    }

    private static String human(long bytes) {
        double k = bytes / 1024.0;
        if (k < 1000.0) {
            return k < 10.0
                    ? String.format(java.util.Locale.US, "%.1fK", k)
                    : String.format(java.util.Locale.US, "%.0fK", k);
        }
        double m = k / 1024.0;
        if (m < 1000.0) {
            return m < 10.0
                    ? String.format(java.util.Locale.US, "%.1fM", m)
                    : String.format(java.util.Locale.US, "%.0fM", m);
        }
        return String.format(java.util.Locale.US, "%.1fG", m / 1024.0);
    }

    private void remember(View view) {
        synchronized (views) {
            views.add(view);
        }
    }

    private void watchPrefs() {
        prefs = HookEntry.remotePreferences();
        if (prefs == null) {
            logW("remote prefs unavailable");
            return;
        }
        listener = (sp, key) -> {
            if (key == null || key.startsWith(packageName + ".networkSpeed")) {
                refresh();
            }
        };
        prefs.registerOnSharedPreferenceChangeListener(listener);
    }

    private void refresh() {
        View[] array;
        synchronized (views) {
            array = views.toArray(new View[0]);
        }
        if (!enabled()) {
            for (View view : array) {
                wrap(view);
                if (horizontalField != null) {
                    try {
                        View horizontal = (View) horizontalField.get(view);
                        if (horizontal != null) wrap(horizontal);
                    } catch (Throwable ignored) {
                    }
                }
            }
            return;
        }
        lastRenderAt = 0L;
        for (View view : array) {
            view.post(() -> {
                if (enabled()) apply(view);
            });
        }
    }

    private boolean enabled() {
        return prefBool("networkSpeedVertical", config.networkSpeedVertical);
    }

    private boolean prefBool(String name, boolean def) {
        SharedPreferences sp = prefs != null ? prefs : HookEntry.remotePreferences();
        if (sp == null) return def;
        try {
            return sp.getBoolean(Config.key(packageName, name), def);
        } catch (Throwable t) {
            return def;
        }
    }

    private int prefInt(String name, int def) {
        SharedPreferences sp = prefs != null ? prefs : HookEntry.remotePreferences();
        if (sp == null) return def;
        try {
            String value = sp.getString(Config.key(packageName, name), String.valueOf(def));
            return value == null ? def : Integer.parseInt(value);
        } catch (Throwable t) {
            return def;
        }
    }
}
