package com.vivohook

import android.content.Context

/** 读取目标应用的显示名称。 */
object AppLabels {

    private var context: Context? = null
    private val cache = HashMap<String, String>()

    fun init(ctx: Context) {
        context = ctx.applicationContext
    }

    fun of(pkg: String): String {
        cache[pkg]?.let { return it }
        val app = context ?: return pkg
        val label = runCatching {
            val info = app.packageManager.getApplicationInfo(pkg, 0)
            app.packageManager.getApplicationLabel(info).toString()
        }.getOrDefault("")
        val name = label.ifBlank { pkg }
        cache[pkg] = name
        return name
    }
}
