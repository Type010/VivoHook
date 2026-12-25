import java.util.Properties

plugins {
    // AGP 9 has built-in Kotlin support: do NOT apply org.jetbrains.kotlin.android
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localProperties = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

fun signingValue(name: String): String =
    System.getenv(name)?.takeIf { it.isNotBlank() }
        ?: localProperties.getProperty(name, "")

android {
    namespace = "com.vivohook"
    compileSdkVersion("android-37.0")

    defaultConfig {
        applicationId = "com.vivohook"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    signingConfigs {
        create("release") {
            storeFile = file(signingValue("KEYSTORE_FILE").ifBlank { "../keystore/vivohook.jks" })
            storePassword = signingValue("KEYSTORE_PASSWORD")
            keyAlias = signingValue("KEY_ALIAS")
            keyPassword = signingValue("KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/versions/**", "DebugProbesKt.bin")
        }
    }

    lint {
        abortOnError = false
    }
}

dependencies {
    // Provided by the Xposed framework at runtime, compile-time only
    compileOnly("io.github.libxposed:api:102.0.0")
    // Bundled in the module app: exposes the XposedService provider used to sync remote prefs
    implementation("io.github.libxposed:service:102.0.0")

    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.18.0")

    // Miuix (MIUI/HyperOS style Compose component library)
    implementation("top.yukonga.miuix.kmp:miuix-android:0.8.8")

    // Liquid Glass (Kyant0/AndroidLiquidGlass)
    implementation("io.github.kyant0:backdrop:2.0.2")
    implementation("io.github.kyant0:shapes:1.2.1")
}
