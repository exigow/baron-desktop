plugins {
    id("com.android.application")
    kotlin("plugin.compose")
    id("dev.detekt")
}

repositories {
    mavenCentral()
    google()
}

val release = version.toString()

// the release is signed with the key in BARON_KEYSTORE; without it, with the debug key of the machine
val keystore = providers.environmentVariable("BARON_KEYSTORE")

android {
    namespace = "baron.android"
    compileSdk = 37
    defaultConfig {
        applicationId = "io.github.exigow.baron"
        minSdk = 26
        targetSdk = 36
        versionName = release
        versionCode = release.split('.').fold(0) { code, part -> code * 100 + part.toInt() }
    }
    signingConfigs {
        register("release") {
            storeFile = keystore.map { file(it) }.orNull
            storePassword = providers.environmentVariable("BARON_KEYSTORE_PASSWORD").orNull
            keyAlias = providers.environmentVariable("BARON_KEY_ALIAS").orNull
            keyPassword = providers.environmentVariable("BARON_KEY_PASSWORD").orNull
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName(if (keystore.isPresent) "release" else "debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    sourceSets.named("main") {
        resources.directories += rootProject.file("desktop/build/generated/themeColors").path
    }
    sourceSets.named("test") {
        // the UI tests are unit tests that run on Robolectric, kept apart to be left out of the fast tests
        kotlin.directories += "src/testUiSandbox/kotlin"
        kotlin.directories += rootProject.file("testing/sandbox/kotlin").path
        resources.directories += rootProject.file("testing/sandbox/resources").path
    }
}

dependencies {
    implementation(project(":core"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.material3:material3:1.5.0")
    implementation("androidx.compose.material:material-icons-core:1.7.8")
    runtimeOnly("com.github.tony19:logback-android:3.0.0")
    detektPlugins("io.nlopez.compose.rules:detekt:0.6.9")
    testImplementation(kotlin("test-junit"))
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.compose.ui:ui-test-junit4:1.12.1")
    debugImplementation("androidx.compose.ui:ui-test-manifest:1.12.1")
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("detekt.yml"))
    source.setFrom("src/main", "src/test")
}

tasks.named("preBuild") { dependsOn(":desktop:exportThemeColors") }

tasks.withType<Test>().configureEach {
    if (name != "testUiSandbox") filter.excludeTestsMatching("*UiTest")
}

tasks.register<Test>("testUiSandbox") {
    description = "Runs the UI tests against the inFakt sandbox."
    group = "verification"
    val unitTests = tasks.named<Test>("testDebugUnitTest")
    testClassesDirs = files(unitTests.map { it.testClassesDirs })
    classpath = files(unitTests.map { it.classpath })
    filter.includeTestsMatching("*UiTest")
    environment("BARON_INFAKT_URL", "https://api.sandbox-infakt.pl/api/v3")
    inputs.property("sandboxApiKeySet", providers.environmentVariable("INFAKT_SANDBOX_KEY").map { true }.orElse(false))
    outputs.upToDateWhen { false }
}
