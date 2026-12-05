package com.vivohook

import android.app.Application
import kotlin.concurrent.thread

/** 模块 App 进程入口：注册 LSPosed 服务，用于把配置同步到 remote prefs。 */
class VivoHookApp : Application() {

    override fun onCreate() {
        super.onCreate()
        AppLabels.init(this)
        // Binder/remote prefs 初始化不能占用首帧
        thread(name = "config-sync-init") { ConfigSync.init(this) }
    }
}
