package com.vivohook.rules.camera;

import android.content.SharedPreferences;

import java.lang.reflect.Method;

import com.vivohook.Config;
import com.vivohook.HookEntry;
import com.vivohook.base.BaseHook;

public class CameraZoomStyle extends BaseHook {

    private static final String CLS_CONFIG = "com.android.camera.featureconfig.FeatureConfig_common";
    private static final String METHOD_WHEEL = "isSupportCircleRulerZoom";

    @Override
    public void init() {
        Class<?> cls = findClassIfExists(CLS_CONFIG);
        if (cls == null) {
            logW("FeatureConfig_common not found");
            return;
        }
        try {
            Method method = cls.getDeclaredMethod(METHOD_WHEEL);
            method.setAccessible(true);
            hook(method, chain -> enabled() ? true : chain.proceed());
            log("camera wheel zoom hook installed");
        } catch (Throwable t) {
            logW(METHOD_WHEEL + ": " + t);
        }
    }

    private boolean enabled() {
        SharedPreferences sp = HookEntry.remotePreferences();
        if (sp == null) return config.cameraZoomStyle;
        try {
            return sp.getBoolean(Config.key(packageName, "cameraZoomStyle"),
                    config.cameraZoomStyle);
        } catch (Throwable t) {
            return config.cameraZoomStyle;
        }
    }
}
