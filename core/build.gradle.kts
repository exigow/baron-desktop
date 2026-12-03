plugins {
    kotlin("multiplatform")
    kotlin("plugin.compose")
    kotlin("plugin.serialization")
    id("org.jetbrains.compose")
    id("com.android.kotlin.multiplatform.library")
    id("dev.detekt")
}

repositories {
    mavenCentral()
    google()
}

val versionResource = tasks.register("versionResource") {
    val version = version.toString()
    val out = layout.buildDirectory.dir("generated/version")
    inputs.property("version", version)
    outputs.dir(out)
    doLast { out.get().file("version.properties").asFile.writeText("version=$version\n") }
}

kotlin {
    jvm("desktop")
    android {
        namespace = "baron.core"
        compileSdk = 37
        minSdk = 26
    }
    jvmToolchain {
        languageVersion = JavaLanguageVersion.of(25)
        vendor = JvmVendorSpec.ADOPTIUM
    }
    sourceSets {
        // the JVM and Android share the sources: a common source set would not see the JDK
        named("desktopMain") {
            kotlin.srcDir("src/main/kotlin")
            resources.srcDir("src/main/resources")
            resources.srcDir(versionResource)
            dependencies {
                api(compose.runtime)
                api(compose.ui)
                api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
                api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
                api("org.slf4j:slf4j-api:2.0.20")
                implementation("org.xerial:sqlite-jdbc:3.54.1.0")
                implementation("com.github.javakeyring:java-keyring:1.0.4")
            }
        }
        named("androidMain") {
            kotlin.srcDir("src/main/kotlin")
            resources.srcDir("src/main/resources")
            resources.srcDir(versionResource)
            dependencies {
                api(compose.runtime)
                api(compose.ui)
                api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
                api("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
                api("org.slf4j:slf4j-api:2.0.20")
            }
        }
        named("desktopTest") {
            kotlin.srcDir("src/test/kotlin")
            dependencies {
                implementation(kotlin("test"))
            }
        }
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("detekt.yml"))
    source.setFrom("src")
}

dependencies {
    detektPlugins("io.nlopez.compose.rules:detekt:0.6.9")
}

tasks.withType<Test>().configureEach {
    useJUnit()
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    doFirst { environment("BARON_HOME", temporaryDir.resolve("baron-${System.currentTimeMillis()}").path) }
}
