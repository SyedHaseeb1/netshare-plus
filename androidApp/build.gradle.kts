import java.text.SimpleDateFormat
import java.util.Date

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// ndk-build fails on paths with spaces, so the tunnel library is built from a copy in the Gradle cache.
val nativeWork = File(gradle.gradleUserHomeDir, "netshare-native")
val nativeLibs = File(nativeWork, "libs")
val ndk = "28.2.13676358"

android {
    namespace = "app.netshareplus"
    compileSdk = 37
    defaultConfig {
        applicationId = "app.netshareplus"
        minSdk = 29
        targetSdk = 36
        versionCode = 2
        versionName = "0.2"
        // Shown in Settings, so two builds of the same version can be told apart.
        val built = SimpleDateFormat("d MMM yyyy, HH:mm").format(Date())
        buildConfigField("String", "BUILD_TIME", "\"$built\"")
    }
    // Both versions are the same app, so installing one replaces the other.
    testBuildType = "debug-internal" // where the unit tests run

    // Both are the same app, so installing one replaces the other.
    buildTypes {
        create("debug-internal") {
            initWith(getByName("debug"))
            versionNameSuffix = "-debug-internal"
        }
        create("release-pub") {
            initWith(getByName("release"))
            versionNameSuffix = "-release-pub"
            // Signed with the debug key so it installs directly. Use your own key before publishing.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    sourceSets["main"].jniLibs.directories.add(nativeLibs.absolutePath)
}

val buildTunnel by tasks.registering {
    val source = file("src/main/jni/hev-socks5-tunnel")
    val sdk = androidComponents.sdkComponents.sdkDirectory
    inputs.files(fileTree(source) { exclude(".git", "**/.git") })
    outputs.dir(nativeLibs)
    doLast {
        fun run(vararg command: String) {
            val code = ProcessBuilder(*command).inheritIO().start().waitFor()
            check(code == 0) { "${command.first()} failed with code $code" }
        }
        val copy = File(nativeWork, "source")
        copy.deleteRecursively()
        copy.mkdirs()
        run("cp", "-a", "$source/.", copy.path)
        run(
            "${sdk.get().asFile}/ndk/$ndk/ndk-build", "-j8",
            "NDK_PROJECT_PATH=null",
            "APP_BUILD_SCRIPT=$copy/Android.mk",
            "NDK_APPLICATION_MK=$copy/Application.mk",
            "APP_ABI=arm64-v8a armeabi-v7a x86_64",
            "APP_MODULES=hev-socks5-tunnel", // only the library, not the command-line tool
            "APP_PLATFORM=android-29",
            "NDK_OUT=$nativeWork/obj",
            "NDK_LIBS_OUT=$nativeLibs",
            // Tell the library which Kotlin class its native methods belong to.
            "APP_CFLAGS=-O3 -DPKGNAME=app/netshareplus/data/client -DCLSNAME=TunnelNative",
        )
    }
}
tasks.named("preBuild") { dependsOn(buildTunnel) }

// No on-device tests, so Android Studio does not need a slot for them.
androidComponents {
    beforeVariants {
        it.androidTest.enable = false
        // Gradle always defines debug and release; hide them in favour of the two named above.
        if (it.buildType == "debug" || it.buildType == "release") it.enable = false
    }
    // netshare-plus-0.2-debug-internal.apk, netshare-plus-0.2-release-pub.apk
    onVariants { variant ->
        variant.outputs.forEach { output ->
            output.outputFileName.set(output.versionName.map { "netshare-plus-$it.apk" })
        }
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(project(":ui"))
    implementation(platform("androidx.compose:compose-bom:2025.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("io.insert-koin:koin-androidx-compose:4.2.2")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    implementation("com.google.zxing:core:3.6.0")
    testImplementation("io.insert-koin:koin-test-junit4:4.2.2")
    testImplementation("junit:junit:4.13.2")
}
