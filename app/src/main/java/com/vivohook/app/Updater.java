package com.vivohook.app;

import com.vivohook.base.BaseLoad;
import com.vivohook.rules.updater.NoSignatureCheck;
import com.vivohook.rules.updater.NoUpdate;
import com.vivohook.rules.updater.SkipVersionCheck;
import com.vivohook.rules.updater.SpoofVersion;

public class Updater extends BaseLoad {

    @Override
    public void onPackageReady() {
        initHook(new NoUpdate(), config.noUpdate && !config.spoofVersion);
        initHook(new SkipVersionCheck(), config.skipVersionCheck);
        initHook(new NoSignatureCheck(), config.noSignatureCheck);
        initHook(new SpoofVersion(), config.spoofVersion);
    }
}
