package com.vivohook;

import android.content.SharedPreferences;

/** 模块配置：按目标包名分别保存，模块 App 与目标进程读同一组 remote prefs。 */
public final class Config {

    public static final String GROUP = "config";
    public static final String STATUS_GROUP = "status";

    public boolean muteNotify = false;  // vivo服务：系统提示静音
    public boolean noUpdate = false;    // 系统更新：检查更新直接显示已是最新
    public boolean skipVersionCheck = false; // 系统更新：绕过本地包版本检查
    public boolean noSignatureCheck = false; // 系统更新：禁用本地包签名校验
    public boolean spoofVersion = false; // 系统更新：伪装系统版本
    public String spoofVersionValue = ""; // 系统更新：伪装版本值
    public boolean themeImport = false; // 主题商店：允许导入第三方主题
    public boolean vipUnlock = false;   // 主题商店：会员能力解锁
    public boolean findNetwork = false; // vivo查找：允许查找网络（设备信用风控）
    public boolean installerClean = false; // 安装器：跳过深度检测/密码验证
    public boolean clockShow = true;
    public boolean clockSeconds = false;
    public boolean hideClearAll = false;
    public boolean networkSpeedVertical = false;
    public int networkSpeedIcon = 0;
    public boolean networkSpeedSwap = false;
    public int networkSpeedAlign = 1;
    public int networkSpeedRefresh = 1;
    public boolean networkSpeedHideLow = false;
    public int networkSpeedLowThreshold = 10;
    public boolean doubleTapSleep = false;
    public boolean cameraZoomStyle = false;

    public static Config defaults() {
        return new Config();
    }

    public static Config from(SharedPreferences sp, String pkg) {
        Config c = new Config();
        if (sp == null) return c;
        c.muteNotify = sp.getBoolean(key(pkg, "muteNotify"), false);
        c.noUpdate = "com.bbk.updater".equals(pkg)
                && sp.getBoolean(key(pkg, "noUpdate"), false);
        c.skipVersionCheck = "com.bbk.updater".equals(pkg)
                && sp.getBoolean(key(pkg, "skipVersionCheck"), false);
        c.noSignatureCheck = "com.bbk.updater".equals(pkg)
                && sp.getBoolean(key(pkg, "noSignatureCheck"), false);
        c.spoofVersion = "com.bbk.updater".equals(pkg)
                && sp.getBoolean(key(pkg, "spoofVersion"), false);
        c.spoofVersionValue = sp.getString(key(pkg, "spoofVersionValue"), "");
        c.themeImport = "com.bbk.theme".equals(pkg)
                && sp.getBoolean(key(pkg, "themeImport"), false);
        c.vipUnlock = "com.bbk.theme".equals(pkg)
                && sp.getBoolean(key(pkg, "vipUnlock"), false);
        c.findNetwork = "com.vivo.e2ee".equals(pkg)
                && sp.getBoolean(key(pkg, "findNetwork"), false);
        c.installerClean = "com.android.packageinstaller".equals(pkg)
                && sp.getBoolean(key(pkg, "installerClean"), false);
        c.clockShow = !"com.android.systemui".equals(pkg)
                || sp.getBoolean(key(pkg, "clockShow"), true);
        c.clockSeconds = "com.android.systemui".equals(pkg)
                && sp.getBoolean(key(pkg, "clockSeconds"), false);
        c.hideClearAll = "com.android.systemui".equals(pkg)
                && sp.getBoolean(key(pkg, "hideClearAll"), false);
        c.networkSpeedVertical = "com.android.systemui".equals(pkg)
                && sp.getBoolean(key(pkg, "networkSpeedVertical"), false);
        if ("com.android.systemui".equals(pkg)) {
            c.networkSpeedIcon = clamp(
                    intValue(sp.getString(key(pkg, "networkSpeedIcon"), "0"), 0), 0, 2);
            c.networkSpeedSwap = sp.getBoolean(key(pkg, "networkSpeedSwap"), false);
            c.networkSpeedAlign = clamp(
                    intValue(sp.getString(key(pkg, "networkSpeedAlign"), "1"), 1), 0, 2);
            c.networkSpeedRefresh = clamp(
                    intValue(sp.getString(key(pkg, "networkSpeedRefresh"), "1"), 1), 1, 5);
            c.networkSpeedHideLow = sp.getBoolean(key(pkg, "networkSpeedHideLow"), false);
            c.networkSpeedLowThreshold = Math.max(0, intValue(
                    sp.getString(key(pkg, "networkSpeedLowThreshold"), "10"), 10));
            c.doubleTapSleep = sp.getBoolean(key(pkg, "doubleTapSleep"), false);
        }
        if ("com.android.camera".equals(pkg)) {
            c.cameraZoomStyle = sp.getBoolean(key(pkg, "cameraZoomStyle"), false);
        }
        return c;
    }

    public static String key(String pkg, String name) {
        return pkg + "." + name;
    }

    private static int intValue(String value, int def) {
        try {
            return Integer.parseInt(value);
        } catch (Throwable t) {
            return def;
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    /** 状态行编码：N=静音提示，U=屏蔽更新，K=版本检查，S=签名校验，P=伪装版本，T=第三方主题，V=会员解锁，F=查找网络，I=安装器净化 */
    public String encode() {
        return (muteNotify ? "N" : "-") + (noUpdate ? "U" : "-")
                + (skipVersionCheck ? "K" : "-") + (noSignatureCheck ? "S" : "-")
                + (spoofVersion ? "P" : "-") + (themeImport ? "T" : "-")
                + (vipUnlock ? "V" : "-") + (findNetwork ? "F" : "-")
                + (installerClean ? "I" : "-");
    }
}
