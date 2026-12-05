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

模块界面支持按应用单独开关、功能搜索、Hook 日志和重启作用域应用。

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

Release 签名从环境变量或未跟踪的 `local.properties` 读取：

```bash
export KEYSTORE_FILE=../keystore/vivohook.jks
export KEYSTORE_PASSWORD=***
export KEY_ALIAS=vivohook
export KEY_PASSWORD=***

gradle :app:assembleRelease
```

`local.properties` 示例（该文件不会提交）：

```properties
sdk.dir=/path/to/Android/Sdk
KEYSTORE_FILE=../keystore/vivohook.jks
KEYSTORE_PASSWORD=***
KEY_ALIAS=vivohook
KEY_PASSWORD=***
```

如果更换了签名证书，旧版本需要先卸载，否则无法覆盖安装。

## 使用

1. 安装 APK。
2. 在 LSPosed 中启用 **VivoHook**，勾选需要作用的应用。
3. 打开 VivoHook，进入对应应用，开启需要的开关。
4. 点击右上角重启图标，或手动强行停止目标应用，让新配置生效。

### 导入本地主题

- 先开启「允许第三方主题」；
- 点击「导入本地主题」，使用系统文件选择器选择 `.itz`；
- 模块会把文件复制到主题商店的本地资源目录，修正权限与 SELinux 上下文，并重启主题商店触发扫描；
- 主题只能替换它包含的 `icons/<包名>.png`；未包含的应用仍显示原图标。

## 日志

「关于 → 日志」只展示 Hook 注入记录：

- 应用图标、名称、注入时间；
- `N hooks · N fail`；
- 失败数包含 hook 安装异常、规则初始化异常和规则内警告点位。

配置同步、主题导入等普通事件不会再显示在 Hook 日志中。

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

## CI

仓库包含两个独立工作流：

- `.github/workflows/build.yml`：push `main`、Pull Request 或手动触发，构建 debug APK 并上传 artifact。
- `.github/workflows/release.yml`：push `v*` 标签触发，构建签名 release APK 并创建 GitHub Release。

Release 需要以下仓库 Secrets：

| Secret | 说明 |
|---|---|
| `KEYSTORE_BASE64` | keystore 的 Base64 |
| `KEYSTORE_PASSWORD` | keystore 密码 |
| `KEY_ALIAS` | key alias |
| `KEY_PASSWORD` | key 密码 |

发布示例：

```bash
git tag v1.1
git push origin v1.1
```

## 说明与限制

- 目标应用升级后混淆类名可能变化；安装器和主题商店的点位通过候选类与方法签名探测，仍可能需要按新版本补充。
- `fail` 包含规则警告（例如某个可选点位在当前版本不存在），不一定代表核心功能不可用。
- 主题的图标覆盖范围由主题包自身决定，模块不会自动生成缺失的应用图标。
- 修改系统应用行为存在风险，建议先备份，并在可恢复的环境中测试。

## License

[MIT](LICENSE)
