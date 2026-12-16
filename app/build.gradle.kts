plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.tifunction.xo.muxlauncher"
    // 37.1 is the oldest platform the current Compose libraries accept.
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.tifunction.xo.muxlauncher"
        // The tablet runs Android 16, which is API 36. Nothing older is supported.
        minSdk = 36
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    // The YAML files the app reads are packaged from the design folder, not copied.
    sourceSets {
        getByName("main") {
            assets.directories.add("../design/launcher/yaml")
        }
    }

    packaging {
        jniLibs {
            // Compose ships this library with its debug symbols already removed, so Gradle
            // cannot strip it again. Saying so here removes the warning.
            keepDebugSymbols += "**/libandroidx.graphics.path.so"
        }
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    // The BOM (bill of materials) fixes one matching version for every Compose library.
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.activity.compose)

    // kaml reads YAML into classes marked @Serializable.
    implementation(libs.kaml)
    implementation(libs.kotlinx.serialization.core)
    // Mux answers in JSON. The same @Serializable classes read it, so JSON costs one module.
    implementation(libs.kotlinx.serialization.json)

    // The Onyx SDK's device module: full refresh, refresh mode and front light on a Boox
    // tablet (see eink/Onyx.kt). The larger onyxsdk-base is left out: it brings many
    // libraries and permissions the launcher has no use for.
    implementation(libs.onyxsdk.device)
    // The SDK reaches Boox's additions to Android by reflection. Android 9 and later block
    // reflection on hidden classes; this library lifts the block (see LauncherApp.kt).
    implementation(libs.hiddenapibypass)

    testImplementation(libs.junit)
}

// The unit tests read the YAML files straight from the design folder. Saying so here makes
// Gradle run the tests again when a YAML file changes, instead of reusing the last result.
tasks.withType<Test>().configureEach {
    inputs.dir("../design/launcher/yaml")
}
