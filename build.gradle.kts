plugins {
    kotlin("jvm") version "2.4.21" apply false
    kotlin("multiplatform") version "2.4.21" apply false
    kotlin("plugin.compose") version "2.4.21" apply false
    kotlin("plugin.serialization") version "2.4.21" apply false
    id("org.jetbrains.compose") version "1.12.2" apply false
    id("com.android.application") version "9.5.3" apply false
    id("com.android.kotlin.multiplatform.library") version "9.5.3" apply false
    id("edu.sc.seis.launch4j") version "4.0.0" apply false
    id("dev.detekt") version "2.0.0-alpha.6" apply false
}

subprojects {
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

    tasks.matching { it.name == "check" }.configureEach { dependsOn(checkTestPackages) }
}
