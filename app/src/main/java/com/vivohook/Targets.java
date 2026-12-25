package com.vivohook;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 作用域与通知静音清单。 */
public final class Targets {

    private Targets() {}

    public static final Set<String> SCOPE = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            "com.vivo.daemonService",
            "com.bbk.updater",
            "com.bbk.theme",
            "com.vivo.e2ee",
            "com.android.packageinstaller",
            "com.android.systemui",
            "com.android.camera"
    )));

    public static final List<String> MUTE_KEYWORDS = Collections.unmodifiableList(Arrays.asList(
            "系统异常", "系统被", "完整性", "被修改", "被篡改", "非官方",
            "已被解锁", "已解锁", "Bootloader", "bootloader", "已root", "已被root", "Root权限",
            "设备异常", "系统数据空间损坏", "风险", "安全警告", "病毒", "诈骗"
    ));

    /** 直接按通知 ID 拦截：10011/10012 是 vivo服务的系统损坏/设备异常常驻通知。 */
    public static final int[] MUTE_NOTIFY_IDS = {10011, 10012};

    /** 直接按通知频道静音：vivo服务系统损坏通知 + 开发模式提醒。 */
    public static final List<String> MUTE_CHANNELS = Collections.unmodifiableList(Arrays.asList(
            "10011",
            "10012",
            "DEVELOPMENT_MODE"
    ));
}
