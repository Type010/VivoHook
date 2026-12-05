package com.vivohook.app;

import com.vivohook.base.BaseLoad;
import com.vivohook.rules.themestore.ThirdPartyTheme;
import com.vivohook.rules.themestore.VipUnlock;

public class ThemeStore extends BaseLoad {

    @Override
    public void onPackageReady() {
        initHook(new ThirdPartyTheme(), config.themeImport);
        initHook(new VipUnlock(), config.vipUnlock);
    }
}
