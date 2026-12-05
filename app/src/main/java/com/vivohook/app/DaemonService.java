package com.vivohook.app;

import com.vivohook.base.BaseLoad;
import com.vivohook.rules.common.NotifyMute;
import com.vivohook.rules.daemon.NotifyBlock;

public class DaemonService extends BaseLoad {

    @Override
    public void onPackageLoaded() {
        initHook(new NotifyMute(), config.muteNotify);
    }

    @Override
    public void onPackageReady() {
        initHook(new NotifyBlock(), config.muteNotify);
    }
}
