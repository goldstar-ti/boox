pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        // The Onyx SDK is published only on Boox's own server, which answers over plain HTTP.
        // Gradle refuses HTTP unless told otherwise. The content filter keeps this server to
        // the one group it is needed for, so every other library still comes from the two above.
        maven {
            url = uri("http://repo.boox.com/repository/maven-public/")
            isAllowInsecureProtocol = true
            content {
                includeGroup("com.onyx.android.sdk")
                // A library the pen SDK needs in a version that only this server still holds.
                includeModule("com.tencent", "mmkv")
            }
        }
    }
}

rootProject.name = "boox-launcher"
include(":app")
