package com.vivohook.app;

import com.vivohook.base.BaseLoad;
import com.vivohook.rules.installer.InstallerClean;

public class PackageInstaller extends BaseLoad {

    @Override
    public void onPackageReady() {
        initHook(new InstallerClean(), config.installerClean);
    }
}
