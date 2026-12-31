plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
}

kotlin {
    android {
        namespace = "app.netshareplus.shared"
        compileSdk = 37
        minSdk = 29
    }
    jvm("desktop")
    // The iPhone app links these as "Shared". Only a Mac can turn them into a framework.
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }

        // Code that needs java.net, used by Android and desktop.
        val jvmShared = create("jvmShared") { dependsOn(commonMain.get()) }
        val jvmSharedTest = create("jvmSharedTest") { dependsOn(commonTest.get()) }
        androidMain.get().dependsOn(jvmShared)
        getByName("desktopMain").dependsOn(jvmShared)
        getByName("desktopTest").dependsOn(jvmSharedTest)
    }
}

// So that `./gradlew test` runs these too, not only the Android app's tests.
tasks.register("test") { dependsOn("desktopTest") }
