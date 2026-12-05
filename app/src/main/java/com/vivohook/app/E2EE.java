package com.vivohook.app;

import com.vivohook.base.BaseLoad;
import com.vivohook.rules.e2ee.FindNetworkUnlock;

public class E2EE extends BaseLoad {

    @Override
    public void onPackageReady() {
        initHook(new FindNetworkUnlock(), config.findNetwork);
    }
}
