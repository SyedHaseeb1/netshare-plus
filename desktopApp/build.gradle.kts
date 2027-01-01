import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

dependencies {
    implementation(project(":ui"))
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.11.0") // Dispatchers.Main
    implementation("com.google.zxing:core:3.6.0")
    testImplementation(kotlin("test"))
}

// The Linux tunnel program, built from the same source as the Android library. It is built from
// a copy because make, like ndk-build, fails on paths with spaces.
val tunnelResources = layout.buildDirectory.dir("tunnel")
val buildTunnelLinux by tasks.registering {
    val source = file("../androidApp/src/main/jni/hev-socks5-tunnel")
    val work = File(gradle.gradleUserHomeDir, "netshare-native-linux")
    val output = tunnelResources
    val linux = System.getProperty("os.name") == "Linux"
    onlyIf { linux }
    inputs.files(fileTree(source) { exclude(".git", "**/.git") })
    outputs.dir(output)
    doLast {
        fun run(vararg command: String) {
            val code = ProcessBuilder(*command).inheritIO().start().waitFor()
            check(code == 0) { "${command.first()} failed with code $code" }
        }
        work.deleteRecursively()
        work.mkdirs()
        run("cp", "-a", "$source/.", work.path)
        run("make", "-s", "-j8", "-C", work.path)
        run("cp", "$work/bin/hev-socks5-tunnel", output.get().asFile.path)
    }
}
sourceSets["main"].resources.srcDir(tunnelResources)
tasks.named("processResources") { dependsOn(buildTunnelLinux) }

// The Android app, carried inside the desktop app so the hotspot's page can hand it to phones.
val androidResources = layout.buildDirectory.dir("android-app")
val copyAndroidApp by tasks.registering(Sync::class) {
    dependsOn(":androidApp:assembleRelease-pub")
    val built = project(":androidApp").layout.buildDirectory.dir("outputs/apk/release-pub")
    from(built) {
        include("*.apk")
        rename { "netshare-plus.apk" }
    }
    into(androidResources)
    // The built file is named after its version; keep that name for the download.
    doLast {
        val name = built.get().asFile.list().orEmpty().single { it.endsWith(".apk") }
        File(androidResources.get().asFile, "netshare-plus.apk.name").writeText(name)
    }
}
sourceSets["main"].resources.srcDir(androidResources)
tasks.named("processResources") { dependsOn(copyAndroidApp) }

val appName = "netshare-plus"

// Packaging needs jpackage, which Android Studio's own JDK leaves out. When Gradle runs on such a
// JDK, a full one of the same Java version is used for the desktop app instead.
fun packagingJdk(): String? {
    val current = File(System.getProperty("java.home"))
    if (File(current, "bin/jpackage").exists() || File(current, "bin/jpackage.exe").exists()) return null
    return runCatching {
        javaToolchains.launcherFor {
            languageVersion.set(JavaLanguageVersion.of(JavaVersion.current().majorVersion))
            vendor.set(JvmVendorSpec.ADOPTIUM)
        }.get().metadata.installationPath.asFile.path
    }.getOrNull()
}

compose.desktop {
    application {
        mainClass = "app.netshareplus.desktop.MainKt"
        packagingJdk()?.let { javaHome = it }
        jvmArgs += "--enable-native-access=ALL-UNNAMED" // the drawing library loads native code
        nativeDistributions {
            // An installer can only be built on its own system: .msi and .exe need Windows.
            targetFormats(TargetFormat.Deb, TargetFormat.Rpm, TargetFormat.Msi, TargetFormat.Exe)
            packageName = appName
            modules("java.prefs") // saved settings
            packageVersion = "0.2.0"
            description = "Get internet from a phone running NetShare+"
            linux {
                iconFile.set(file("src/main/resources/icon.png"))
                shortcut = true
                menuGroup = "Network"
            }
            windows {
                iconFile.set(file("icons/icon.ico"))
                shortcut = true
                menu = true
                dirChooser = true
                // Keep for good: it is how Windows knows a new installer updates the old one.
                upgradeUuid = "6f1d3b2a-8c4e-4d0a-9b57-2e6a1c9f4d83"
            }
        }
    }
}

// For Linux systems that take neither .deb nor .rpm: installs for this user, no admin rights.
// ./gradlew :desktopApp:setupLinux  (another place: -PinstallRoot=/some/folder)
// Not named install*: some Gradle setups treat those as phone installs.
tasks.register("setupLinux") {
    group = "distribution"
    description = "Installs the desktop app into ~/.local and adds it to the app menu."
    dependsOn("createDistributable")
    val image = layout.buildDirectory.dir("compose/binaries/main/app/$appName")
    val root = providers.gradleProperty("installRoot")
        .orElse(providers.systemProperty("user.home").map { "$it/.local" })
    doLast {
        val target = File(root.get(), "share/$appName")
        target.deleteRecursively()
        // cp keeps the executable bits.
        val code = ProcessBuilder("cp", "-a", image.get().asFile.path, target.apply { parentFile.mkdirs() }.path)
            .inheritIO().start().waitFor()
        check(code == 0) { "cp failed with code $code" }
        // By theme name, because GNOME keeps showing a cached picture for a file path it has seen.
        val icons = File(root.get(), "share/icons/hicolor")
        File(target, "lib/$appName.png").copyTo(File(icons, "512x512/apps/$appName.png"), overwrite = true)
        icons.setLastModified(System.currentTimeMillis()) // tells running desktops to look again
        val entry = File(root.get(), "share/applications/$appName.desktop")
        entry.parentFile.mkdirs()
        entry.writeText(
            """
            [Desktop Entry]
            Type=Application
            Name=NetShare+
            Comment=Get internet from a phone
            Exec="${target.path}/bin/$appName"
            Icon=$appName
            Categories=Network;
            Terminal=false
            StartupWMClass=app-netshareplus-desktop-MainKt
            """.trimIndent() + "\n",
        )
        logger.lifecycle("Installed to ${target.path}")
    }
}

// The real tunnel between two private network namespaces; needs no admin rights.
tasks.register<Exec>("tunnelTest") {
    group = "verification"
    dependsOn("testClasses", buildTunnelLinux)
    val classpath = sourceSets["test"].runtimeClasspath
    val program = tunnelResources.map { it.file("hev-socks5-tunnel") }
    doFirst {
        commandLine(
            "sh", file("tunnel-test.sh").path, file("src/main/resources/tunnel.sh").path,
            program.get().asFile.path, classpath.asPath, "${System.getProperty("java.home")}/bin/java",
        )
    }
}

// ./gradlew :desktopApp:render -Pinto=/some/folder
tasks.register<JavaExec>("render") {
    dependsOn("testClasses")
    classpath = sourceSets["test"].runtimeClasspath
    mainClass = "app.netshareplus.desktop.RenderKt"
    args(providers.gradleProperty("into").getOrElse(layout.buildDirectory.dir("screens").get().asFile.path))
}

// ./gradlew :desktopApp:screenshots
tasks.register<JavaExec>("screenshots") {
    dependsOn("testClasses")
    classpath = sourceSets["test"].runtimeClasspath
    mainClass = "app.netshareplus.desktop.ScreenshotsKt"
    args(providers.gradleProperty("into").getOrElse(layout.buildDirectory.dir("screenshots").get().asFile.path))
}
