import org.jetbrains.compose.ComposeBuildConfig
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

plugins {
    kotlin("jvm")
    kotlin("plugin.compose")
    kotlin("plugin.serialization")
    id("org.jetbrains.compose")
    id("edu.sc.seis.launch4j")
    id("dev.detekt")
}

repositories {
    mavenCentral()
    google()
    maven("https://www.jetbrains.com/intellij-repository/releases")
}

val testUiSandbox = testing.suites.register<JvmTestSuite>("testUiSandbox") {
    useJUnit()
    targets.all {
        testTask.configure {
            description = "Runs the UI tests against the inFakt sandbox."
            environment("BARON_INFAKT_URL", "https://api.sandbox-infakt.pl/api/v3")
            inputs.property("sandboxApiKeySet", providers.environmentVariable("INFAKT_SANDBOX_KEY").map { true }.orElse(false))
        }
    }
}

dependencies {
    implementation(project(":core"))
    implementation(compose.desktop.currentOs)
    runtimeOnly("ch.qos.logback:logback-classic:1.6.8")
    implementation("org.jetbrains.jewel:jewel-int-ui-standalone:0.42.0-263.7307.353")
    implementation("com.jetbrains.intellij.platform:icons:263.7307.353")
    implementation(platform("org.jetbrains.kotlinx:kotlinx-coroutines-bom:1.11.0"))
    detektPlugins("io.nlopez.compose.rules:detekt:0.6.9")
    testImplementation(kotlin("test"))
    "testUiSandboxImplementation"(kotlin("test-junit"))
    "testUiSandboxImplementation"(compose.desktop.uiTestJUnit4)
}

configurations.all {
    resolutionStrategy.dependencySubstitution {
        substitute(module("org.jetbrains.intellij.deps.kotlinx:kotlinx-coroutines-core-jvm"))
            .using(module("org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm:1.11.0"))
    }
}

kotlin {
    sourceSets.named(testUiSandbox.name) {
        languageSettings.optIn("androidx.compose.ui.test.ExperimentalTestApi")
        // the sandbox seed is shared with the UI tests of Android
        kotlin.srcDir(rootProject.file("testing/sandbox/kotlin"))
        resources.srcDir(rootProject.file("testing/sandbox/resources"))
    }
    target.compilations.named(testUiSandbox.name) { associateWith(target.compilations.getByName("main")) }
    jvmToolchain {
        languageVersion = JavaLanguageVersion.of(25)
        vendor = JvmVendorSpec.ADOPTIUM
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("detekt.yml"))
}

val jdk = javaToolchains.launcherFor(java.toolchain).get().metadata

val javaOptions = listOf("--enable-native-access=ALL-UNNAMED", "-Dcompose.application.configure.swing.globals=true")

compose.desktop {
    application {
        mainClass = "baron.Main"
        jvmArgs += javaOptions
        javaHome = jdk.installationPath.asFile.path
    }
}

// the built-in colors of Jewel, for the Android app, which cannot depend on Jewel
tasks.register<JavaExec>("exportThemeColors") {
    val out = layout.buildDirectory.dir("generated/themeColors")
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "baron.themes.ThemeColorsExport"
    args(out.get().file("themes/colors.properties").asFile.path)
    systemProperty("java.awt.headless", "true")
    outputs.dir(out)
}

val distributions = layout.buildDirectory.dir("distributions")

fun download(name: String, url: String, file: String) = tasks.register(name) {
    val out = layout.buildDirectory.file("tools/$file")
    inputs.property("url", url)
    outputs.file(out)
    doLast { URI(url).toURL().openStream().use { input -> out.get().asFile.outputStream().use { input.copyTo(it) } } }
}

tasks.withType<JavaExec>().named { it == "run" }.configureEach {
    val jar = tasks.jar.flatMap { it.archiveFile }
    val runJar = temporaryDir.resolve("baron.jar")
    val runClasspath = files(runJar)
    val sandboxHome = layout.buildDirectory.dir("baron-sandbox").get().asFile.path
    val sandboxApiKey = providers.environmentVariable("INFAKT_SANDBOX_KEY")
    environment("BARON_HOME", layout.buildDirectory.dir("baron").get().asFile.path)
    doFirst {
        if (project.gradle.taskGraph.hasTask(":runSandbox")) {
            environment("BARON_HOME", sandboxHome)
            environment("BARON_INFAKT_URL", "https://api.sandbox-infakt.pl/api/v3")
            environment("BARON_API_KEY", sandboxApiKey.get())
        }
        val staging = Files.createTempFile(runJar.toPath().parent, "baron", ".jar")
        Files.copy(jar.get().asFile.toPath(), staging, REPLACE_EXISTING)
        Files.move(staging, runJar.toPath(), REPLACE_EXISTING, ATOMIC_MOVE)
        classpath = runClasspath + classpath.filter { it != jar.get().asFile }
    }
}

tasks.register("runSandbox") { dependsOn("run") }

tasks.withType<Test>().configureEach {
    useJUnit()
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    doFirst { environment("BARON_HOME", temporaryDir.resolve("baron-${System.currentTimeMillis()}").path) }
}

// one jar for every OS: only Skiko ships its natives per platform
val packageClasspath = configurations.runtimeClasspath.get().copyRecursive().apply {
    listOf("linux", "windows").forEach {
        dependencies.add(project.dependencies.create("org.jetbrains.compose.desktop:desktop-jvm-$it-x64:${ComposeBuildConfig.composeVersion}"))
    }
}

val fatJar = tasks.register<Jar>("fatJar") {
    archiveFileName = "baron.jar"
    destinationDirectory = layout.buildDirectory.dir("fatJar")
    from(tasks.jar.flatMap { it.archiveFile }.map { zipTree(it) })
    from(packageClasspath.elements.map { jars -> jars.map { zipTree(it) } })
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    isZip64 = true
    manifest { attributes("Main-Class" to "baron.Main") }
}

val runtimeModules = listOf(
    "java.base", "java.desktop", "java.instrument", "java.logging", "java.naming", "java.net.http", "java.sql",
    "jdk.crypto.ec", "jdk.localedata", "jdk.net", "jdk.security.auth", "jdk.unsupported",
)

// the Linux jlink links its own runtime, and a Windows one from the Windows jmods
fun runtime(os: String, jmods: Provider<File>? = null) = tasks.register<Exec>("${os}Runtime") {
    val out = layout.buildDirectory.dir("runtime/$os").map { it.asFile }
    jmods?.let { inputs.dir(it) }
    inputs.property("jdk", jdk.javaRuntimeVersion)
    inputs.property("modules", runtimeModules)
    outputs.dir(out)
    doFirst {
        out.get().deleteRecursively()
        commandLine(
            listOf(jdk.installationPath.file("bin/jlink").asFile) + listOfNotNull(jmods).flatMap { listOf("--module-path", it.get()) } +
                listOf("--add-modules", runtimeModules.joinToString(","), "--include-locales=en,pl") +
                listOf("--strip-debug", "--no-header-files", "--no-man-pages", "--output", out.get())
        )
    }
}

launch4j {
    mainClassName = "baron.Main"
    setJarTask(fatJar.get())
    dontWrapJar = true
    libraryDir = "."
    copyConfigurable = emptyList<Any>()
    outfile = "baron.exe"
    bundledJrePath = "jre/windows"
    requires64Bit = true
    jreMinVersion = "25"
    jvmOptions = javaOptions.toSet()
}

val jdkRelease = "jdk-" + jdk.javaRuntimeVersion.substringBefore("-")

val windowsJmodsZip = download(
    "downloadWindowsJmods",
    "https://api.adoptium.net/v3/binary/version/${jdkRelease.replace("+", "%2B")}/windows/x64/jmods/hotspot/normal/eclipse",
    "$jdkRelease-windows-jmods.zip",
).map { it.outputs.files.singleFile }

val windowsJmods = tasks.register<Sync>("unpackWindowsJmods") {
    from(windowsJmodsZip.map { zipTree(it) }) {
        include("**/*.jmod")
        eachFile { relativePath = RelativePath(true, name) }
        includeEmptyDirs = false
    }
    into(layout.buildDirectory.dir("tools/$jdkRelease-windows-jmods"))
}

val linuxRuntime = runtime("linux")
val windowsRuntime = runtime("windows", windowsJmods.map { it.destinationDir })

val linuxLauncher = tasks.register("linuxLauncher") {
    val out = layout.buildDirectory.file("launcher/baron")
    inputs.property("options", javaOptions)
    outputs.file(out)
    doLast {
        out.get().asFile.writeText(
            "#!/bin/sh\nhere=\"\$(dirname \"\$(readlink -f \"\$0\")\")\"\n" +
                "exec \"\$here/jre/linux/bin/java\" ${javaOptions.joinToString(" ")} -jar \"\$here/baron.jar\" \"\$@\"\n"
        )
    }
}

// one archive for every OS: baron.exe and baron share baron.jar, each with its own runtime
tasks.register<Zip>("dist") {
    destinationDirectory = distributions
    useFileSystemPermissions()
    into("baron") {
        from(fatJar)
        from(tasks.createExe.flatMap { it.dest }) { include("baron.exe") }
        from(linuxLauncher) { filePermissions { unix("rwxr-xr-x") } }
        from(linuxRuntime) { into("jre/linux") }
        from(windowsRuntime) { into("jre/windows") }
    }
}
