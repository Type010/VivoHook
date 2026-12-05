plugins {
    id("com.android.application") version "9.1.0" apply false
    // AGP 9 自带 Kotlin 支持，但 Compose 编译器插件仍需显式声明
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.20" apply false
}
