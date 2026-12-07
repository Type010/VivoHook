# VivoHook

[![Build](https://github.com/Type010/VivoHook/actions/workflows/build.yml/badge.svg)](https://github.com/Type010/VivoHook/actions/workflows/build.yml)

VivoHook 是一个基于 **libxposed API 102** 的 Xposed / LSPosed 模块，用于调整 vivo / OriginOS 上部分系统应用的行为。

> 非官方项目，与 vivo 无关联。仅供个人学习、研究与自用，请遵守当地法律和目标应用的服务条款。

## 功能

| 作用域 | 功能 |
|---|---|
| `com.vivo.daemonService`（vivo服务） | 静音异常提示；拦截系统损坏/设备异常通知；关闭恢复弹窗 |
| `com.bbk.updater`（系统更新） | 屏蔽系统更新；绕过版本检查；禁用签名校验；伪装系统版本 |
| `com.bbk.theme`（主题商店） | 允许第三方主题；解锁会员状态、跳过试用弹窗 |
| `com.vivo.e2ee`（vivo查找） | 解决解锁后查找网络无法开启 |
| `com.android.packageinstaller`（安装器） | 跳过病毒/拦截/风险扫描，隐藏超级守护与安装页部分入口 |
| `com.android.systemui`（系统界面） | 隐藏状态栏时钟；状态栏时钟显示秒；网速上下行自定义；隐藏通知栏底部的全部清除按钮 |

模块界面支持按应用单独开关、按功能分组展示、功能搜索、Hook 日志和重启作用域应用。

## 环境要求

- Android 8.0+（`minSdk 26`，`targetSdk 36`）
- 已安装并启用 LSPosed（或兼容 libxposed API 102 的框架）
- 重启作用域、导入本地主题需要 root
- 构建需要 JDK 21、Gradle 9.8.1、Android SDK Platform 37.0、Build-Tools 37.0.0

## 构建

项目没有附带 Gradle Wrapper，使用本机 Gradle 9.8.1：

```bash
gradle :app:assembleDebug
```

## 项目结构

```text
app/src/main/
├─ java/com/vivohook/
│  ├─ HookEntry.java          # 模块入口、配置读取、状态回传
│  ├─ Config.java             # 按包名保存的开关
│  ├─ LogStore.java           # Hook 日志与普通日志
│  ├─ StatusProvider.java     # ContentProvider 状态回传
│  ├─ Targets.java            # 作用域与通知静音清单
│  ├─ app/                    # 每个目标应用的 BaseLoad
│  ├─ base/                   # BaseHook / BaseLoad
│  └─ rules/                  # 各功能的具体规则
├─ kotlin/com/vivohook/
│  ├─ MainActivity.kt         # Miuix 界面
│  ├─ ConfigSync.kt           # LSPosed remote prefs 同步
│  ├─ AppLabels.kt            # 应用名称
│  └─ VivoHookApp.kt
└─ resources/META-INF/xposed/ # module.prop / scope.list / java_init.list
```

## License

[MIT](LICENSE)
