package com.vivohook.rules.updater;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Map;

import com.vivohook.base.BaseHook;

/** 系统更新：绕过本地升级包的版本检查。 */
public class SkipVersionCheck extends BaseHook {

    @Override
    public void init() {
        Class<?> utils = findClassIfExists("i.a");
        if (utils == null) {
            logW("LocalUpgradeUtils not found");
            return;
        }
        force(utils, "D", 1, String.class, String.class, boolean.class);
        force(utils, "L", true, String.class);
        force(utils, "h", true, int.class, String.class, ArrayList.class, Map.class);
    }

    private void force(Class<?> cls, String name, Object value, Class<?>... params) {
        try {
            Method m = cls.getDeclaredMethod(name, params);
            hook(m, chain -> value);
            log("version check bypassed: " + name + " -> " + value);
        } catch (Throwable t) {
            logW("version check point " + name + " not found: " + t);
        }
    }
}
