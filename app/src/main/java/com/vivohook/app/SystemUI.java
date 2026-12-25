package com.vivohook.app;

import com.vivohook.base.BaseLoad;
import com.vivohook.rules.systemui.ClockCustomize;
import com.vivohook.rules.systemui.DoubleTapSleep;
import com.vivohook.rules.systemui.HideClearAll;
import com.vivohook.rules.systemui.NetworkSpeedVertical;

public class SystemUI extends BaseLoad {

    @Override
    public void onPackageReady() {
        initHook(new ClockCustomize());
        initHook(new HideClearAll());
        initHook(new NetworkSpeedVertical());
        initHook(new DoubleTapSleep());
    }
}
