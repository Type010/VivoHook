package com.vivohook.rules.themestore;

import android.content.Context;
import android.util.Log;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import com.vivohook.base.BaseHook;

/** com.bbk.theme：会员能力解锁。 */
public class VipUnlock extends BaseHook {

    private static final long VIP_END_TIME = 4787107805000L;

    private static final String CLS_MEMBER_DATA = "com.bbk.theme.task.MemberInformationQuery$MemberData";
    private static final String CLS_THEME_ITEM = "com.bbk.theme.common.ThemeItem";
    private static final String CLS_THEME_UTILS = "com.bbk.theme.utils.ThemeUtils";
    private static final String CLS_VIP_ENTRY = "com.bbk.theme.utils.f5";
    private static final String CLS_TRY_USE = "com.bbk.theme.apply.tryuse.TryUseUtils";
    private static final String CLS_IMMERSION_PREVIEW = "com.bbk.theme.ImmersionResPreviewOnline";
    private static final String CLS_BASE_PREVIEW = "com.bbk.theme.preview.nonimmersive.ResBasePreview";

    private int done;
    private final List<String> missing = new ArrayList<>();

    @Override
    public void init() {
        done = 0;
        missing.clear();

        force(CLS_MEMBER_DATA, "isValid", Boolean.TRUE);
        force(CLS_MEMBER_DATA, "isActivated", Boolean.TRUE);
        force(CLS_MEMBER_DATA, "getEndTime", VIP_END_TIME);

        force(CLS_THEME_ITEM, "isVipStatus", Boolean.TRUE);
        force(CLS_THEME_ITEM, "isVipFreeUse", Boolean.TRUE);
        force(CLS_THEME_ITEM, "isIntendedForVipUse", Boolean.FALSE);

        force(CLS_THEME_UTILS, "isVipUser", Boolean.TRUE);
        force(CLS_THEME_UTILS, "isMemberStorageStatus", Boolean.TRUE);
        force(CLS_VIP_ENTRY, "getVipStatus", Boolean.TRUE);
        force("com.bbk.theme.utils.i4", "getVipStatus", Boolean.TRUE);

        force(CLS_TRY_USE, "checkVipUseResTypeCondition", new int[0], Context.class);
        force(CLS_TRY_USE, "checkVipUseResTypeCondition", new int[0], Context.class, boolean.class);

        skip(CLS_TRY_USE, "showVipUseEndDialogIfNeed", Context.class);
        skip(CLS_TRY_USE, "showVipUseEndDialogIfNeed", Context.class, boolean.class);
        skip(CLS_TRY_USE, "showVipUseEndDialogIfNeed", Context.class, boolean.class, boolean.class);
        skip(CLS_TRY_USE, "showVipUseEndDialogIfNeed",
                Context.class, boolean.class, int.class, boolean.class, boolean.class);
        skip(CLS_TRY_USE, "removeUnionTask", Context.class, int.class);
        skip(CLS_IMMERSION_PREVIEW, "onGetAuthorizeFailed", int.class);
        skip(CLS_BASE_PREVIEW, "onGetAuthorizeFailed", int.class);

        if (missing.isEmpty()) {
            log("vip unlock: " + done + " hooks installed");
        } else {
            log("vip unlock: " + done + " hooks installed, " + missing.size() + " not found");
            logW("points absent in this version: " + missing);
        }
    }

    private void force(String className, String name, Object value, Class<?>... params) {
        Method m = method(className, name, params);
        if (m == null) return;
        hook(m, chain -> value);
        done++;
        Log.d(TAG, "value " + name + " -> " + value);
    }

    /** 让方法体不执行，返回类型对应的默认值（void 即什么都不做）。 */
    private void skip(String className, String name, Class<?>... params) {
        Method m = method(className, name, params);
        if (m == null) return;
        Class<?> ret = m.getReturnType();
        hook(m, chain -> defaultValue(ret));
        done++;
        Log.d(TAG, "skip " + name + signature(params));
    }

    private Method method(String className, String name, Class<?>... params) {
        Class<?> c = findClassIfExists(className);
        if (c == null) {
            missing.add(shortName(className));
            return null;
        }
        try {
            return c.getDeclaredMethod(name, params);
        } catch (Throwable t) {
            missing.add(shortName(className) + "." + name + signature(params));
            return null;
        }
    }

    private static String signature(Class<?>[] params) {
        if (params == null || params.length == 0) return "()";
        StringBuilder sb = new StringBuilder("(");
        for (int i = 0; i < params.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(params[i].getSimpleName());
        }
        return sb.append(')').toString();
    }

    private static String shortName(String className) {
        int dot = className.lastIndexOf('.');
        return dot < 0 ? className : className.substring(dot + 1);
    }
}
