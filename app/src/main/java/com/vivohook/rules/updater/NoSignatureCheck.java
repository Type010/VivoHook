package com.vivohook.rules.updater;

import java.lang.reflect.Method;

import com.vivohook.base.BaseHook;

/** 系统更新：禁用本地升级包的签名校验。 */
public class NoSignatureCheck extends BaseHook {

    @Override
    public void init() {
        bypass("com.bbk.updater.utils.UpgradeSecurityHelper", "verifierSignByRSA");
        bypass("com.bbk.updater.utils.UpgradeSecurityHelper", "verifierSignByEC");
    }

    private void bypass(String className, String methodName) {
        Class<?> cls = findClassIfExists(className);
        if (cls == null) {
            logW(className + " not found");
            return;
        }
        for (Method m : cls.getDeclaredMethods()) {
            if (!methodName.equals(m.getName()) || m.getParameterCount() != 2) continue;
            hook(m, chain -> true);
            log("signature check bypassed: " + methodName);
            return;
        }
        logW(methodName + " not found");
    }
}
