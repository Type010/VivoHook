package com.vivohook;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** 状态回传通道。 */
public class StatusProvider extends ContentProvider {

    public static final String AUTHORITY = "com.vivohook.status";
    public static final Uri URI = Uri.parse("content://" + AUTHORITY);
    public static final String PREFS = "status";

    @Override
    public boolean onCreate() {
        return true;
    }

    @Nullable
    @Override
    public Bundle call(@NonNull String method, @Nullable String arg, @Nullable Bundle extras) {
        if (!"report".equals(method) || extras == null) return Bundle.EMPTY;
        if (!callerAllowed()) return Bundle.EMPTY;

        String pkg = extras.getString("pkg", "?");
        int hooks = extras.getInt("hooks", 0);
        int fails = extras.getInt("fails", 0);
        String flags = extras.getString("flags", "----");
        long ts = extras.getLong("ts", System.currentTimeMillis());

        Context ctx = getContext();
        if (ctx == null) return Bundle.EMPTY;
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit().putString(pkg, ts + "|" + hooks + "|" + fails + "|" + flags).apply();
        String name = appLabel(ctx, pkg);
        LogStore.appendHook(ctx, ts, pkg, name, hooks, fails, flags);
        return Bundle.EMPTY;
    }

    private static String appLabel(Context ctx, String pkg) {
        try {
            android.content.pm.ApplicationInfo info = ctx.getPackageManager().getApplicationInfo(pkg, 0);
            CharSequence label = ctx.getPackageManager().getApplicationLabel(info);
            if (label != null && label.length() > 0) return label.toString();
        } catch (Throwable ignored) {
        }
        return pkg;
    }

    private boolean callerAllowed() {
        int uid = Binder.getCallingUid();
        if (uid == android.os.Process.myUid()) return true;
        try {
            String[] pkgs = getContext().getPackageManager().getPackagesForUid(uid);
            if (pkgs != null) {
                for (String p : pkgs) {
                    if (Targets.SCOPE.contains(p)) return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection, @Nullable String selection,
                        @Nullable String[] selectionArgs, @Nullable String sortOrder) {
        return null;
    }

    @Nullable
    @Override
    public String getType(@NonNull Uri uri) {
        return null;
    }

    @Nullable
    @Override
    public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) {
        return null;
    }

    @Override
    public int delete(@NonNull Uri uri, @Nullable String selection, @Nullable String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(@NonNull Uri uri, @Nullable ContentValues values, @Nullable String selection,
                      @Nullable String[] selectionArgs) {
        return 0;
    }
}
