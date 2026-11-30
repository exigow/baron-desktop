import org.jetbrains.compose.ComposeBuildConfig
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

plugins {
    kotlin("jvm") version "2.4.21"
    kotlin("plugin.compose") version "2.4.21"
    kotlin("plugin.serialization") version "2.4.21"
    id("org.jetbrains.compose") version "1.12.2"
    id("edu.sc.seis.launch4j") version "4.0.0"
    id("dev.detekt") version "2.0.0-alpha.6"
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
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    implementation("org.xerial:sqlite-jdbc:3.54.1.0")
    implementation("org.slf4j:slf4j-api:2.0.20")
    runtimeOnly("ch.qos.logback:logback-classic:1.6.8")
    implementation("com.github.javakeyring:java-keyring:1.0.4")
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
    sourceSets.named(testUiSandbox.name) { languageSettings.optIn("androidx.compose.ui.test.ExperimentalTestApi") }
    target.compilations.named(testUiSandbox.name) { associateWith(target.compilations.getByName("main")) }
    jvmToolchain {
        languageVersion = JavaLanguageVersion.of(25)
        vendor = JvmVendorSpec.ADOPTIUM
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom("detekt.yml")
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

tasks.processResources {
    val version = version.toString()
    inputs.property("version", version)
    filesMatching("version.properties") { expand("version" to version) }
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

val checkTestPackages = tasks.register("checkTestPackages") {
    description = "Checks that the test packages mirror the main packages."
    group = "verification"
    val main = layout.projectDirectory.dir("src/main/kotlin")
    val tests = layout.projectDirectory.dir("src/test/kotlin")
    inputs.dir(main)
    inputs.dir(tests)
    doLast {
        val mainRoot = main.asFile
        val packages = mainRoot.walk().filter { it.extension == "kt" }
            .groupBy({ it.nameWithoutExtension }, { it.parentFile.relativeTo(mainRoot).invariantSeparatorsPath })
        val allPackages = packages.values.flatten().toSet()
        val root = tests.asFile
        val misplaced = root.walk().filter { it.extension == "kt" }.mapNotNull { file ->
            val dir = file.parentFile.relativeTo(root).invariantSeparatorsPath
            val tested = file.nameWithoutExtension.removeSuffix("Test")
            val expected = packages[tested] ?: allPackages
            val hint = packages[tested]?.joinToString(" or ") ?: "a package of src/main/kotlin"
            if (dir in expected) null else "${file.relativeTo(projectDir)} must be in $hint"
        }.toList()
        if (misplaced.isNotEmpty()) throw GradleException(misplaced.joinToString("\n", "Test packages must mirror main packages:\n"))
    }
}

tasks.check { dependsOn(checkTestPackages) }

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
