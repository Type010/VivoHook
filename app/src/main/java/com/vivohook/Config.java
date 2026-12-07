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
    public boolean clockShow = true; // 系统界面：显示状态栏时钟
    public boolean clockSeconds = false; // 系统界面：状态栏时钟显示秒
    public boolean hideClearAll = false; // 系统界面：隐藏通知栏底部的全部清除按钮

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
        return c;
    }

    public static String key(String pkg, String name) {
        return pkg + "." + name;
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
