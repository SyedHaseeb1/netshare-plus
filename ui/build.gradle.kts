plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

// The screens, texts and icons of the Android and desktop apps.
kotlin {
    android {
        namespace = "app.netshareplus.ui"
        compileSdk = 37
        minSdk = 29
        androidResources.enable = true // the texts and icons must end up in the APK
    }
    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            api(project(":shared"))
            api("org.jetbrains.compose.runtime:runtime:1.12.2")
            api("org.jetbrains.compose.foundation:foundation:1.12.2")
            api("org.jetbrains.compose.material3:material3:1.9.0")
            api("org.jetbrains.compose.components:components-resources:1.12.2")
            api("io.insert-koin:koin-compose-viewmodel:4.2.2")
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "app.netshareplus.ui"
}
