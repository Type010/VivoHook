package com.vivohook.app;

import com.vivohook.base.BaseLoad;
import com.vivohook.rules.systemui.ClockCustomize;
import com.vivohook.rules.systemui.HideClearAll;

public class SystemUI extends BaseLoad {

    @Override
    public void onPackageReady() {
        initHook(new ClockCustomize());
        initHook(new HideClearAll());
    }
}
