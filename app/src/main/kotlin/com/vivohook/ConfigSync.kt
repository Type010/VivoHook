package com.vivohook

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper

/** 把本地配置同步到 LSPosed remote prefs。 */
object ConfigSync {

    private const val TAG = "VivoHookSync"
    @Volatile
    private var remote: SharedPreferences? = null
    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
        XposedServiceHelper.registerListener(object : XposedServiceHelper.OnServiceListener {
            override fun onServiceBind(service: XposedService) {
                remote = try {
                    service.getRemotePreferences(Config.GROUP)
                } catch (t: Throwable) {
                    Log.w(TAG, "getRemotePreferences failed", t)
                    LogStore.append(context, "ERROR", "LSPosed 配置服务连接失败")
                    null
                }
                remote?.let { pushAll(context.applicationContext) }
            }

            override fun onServiceDied(service: XposedService) {
                remote = null
                LogStore.append(appContext, "WARN", "LSPosed 配置服务已断开")
            }
        })
    }

    /** 单个开关变更后立即推送到 LSPosed。 */
    fun push(key: String, value: Boolean) {
        val prefs = remote ?: return
        try {
            prefs.edit().putBoolean(key, value).apply()
        } catch (t: Throwable) {
            Log.w(TAG, "push $key failed", t)
            LogStore.append(appContext, "ERROR", "配置推送失败：$key")
        }
    }

    /** 字符串配置（例如伪装版本号）推送。 */
    fun pushString(key: String, value: String) {
        val prefs = remote ?: return
        try {
            prefs.edit().putString(key, value).apply()
        } catch (t: Throwable) {
            Log.w(TAG, "push $key failed", t)
            LogStore.append(appContext, "ERROR", "配置推送失败：$key")
        }
    }

    /** 服务刚连上时，把本地已有的全局键与按应用键整体同步一次。 */
    private fun pushAll(context: Context) {
        val prefs = remote ?: return
        val local = context.getSharedPreferences(Config.GROUP, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        var count = 0
        local.all.forEach { (key, value) ->
            if (value is Boolean) {
                editor.putBoolean(key, value)
                count++
            } else if (value is String) {
                editor.putString(key, value)
                count++
            }
        }
        editor.apply()
        Log.i(TAG, "synced $count local keys to LSPosed")
        LogStore.append(context, "INFO", "配置已同步 · $count 个键")
    }
}
