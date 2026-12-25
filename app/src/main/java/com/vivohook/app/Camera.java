package com.vivohook.app;

import com.vivohook.base.BaseLoad;
import com.vivohook.rules.camera.CameraZoomStyle;

public class Camera extends BaseLoad {

    @Override
    public void onPackageReady() {
        initHook(new CameraZoomStyle());
    }
}
