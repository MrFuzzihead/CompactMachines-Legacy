// Extra build configuration for the GTNH/RFG build.
//
// This file wires up the automated test harness:
//  - JaCoCo coverage for the headless JUnit suite in src/test/java
//  - a separate, non-shipped `gameTest` source set with an in-game @Mod used by gameTestServer/gameTestClient
//
// It mirrors the approach used by MrFuzzihead/PeripheralsPlusPlus and MrFuzzihead/OpenPeripheral.

import java.math.BigDecimal

import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
import org.gradle.testing.jacoco.plugins.JacocoPluginExtension
import org.gradle.testing.jacoco.plugins.JacocoTaskExtension
import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification
import org.gradle.testing.jacoco.tasks.JacocoReport

// ---------------------------------------------------------------------------------------------------------
// Unit tests + coverage
// ---------------------------------------------------------------------------------------------------------

apply(plugin = "jacoco")

project.extensions.configure(JacocoPluginExtension::class.java) {
    toolVersion = "0.8.16"
}

tasks.withType<Test>().configureEach {
    extensions.configure(JacocoTaskExtension::class.java) {
        isEnabled = true
    }
    // The mod targets Java 8 bytecode; run the suite on the same JVM generation the mod supports. Mockito 4's
    // inline mock maker also behaves best there.
    javaLauncher.set(
        project.extensions.getByType(JavaToolchainService::class.java).launcherFor {
            languageVersion.set(JavaLanguageVersion.of(8))
        }
    )
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

// Tests need the compileOnly dependencies too: several production classes reference compileOnly supertypes
// (AE2, CoFH, Mekanism, ...), so a test cannot even name those classes without them on its classpath.
val mainSourceSet = project.extensions.getByType(SourceSetContainer::class.java).getByName("main")
configurations.named("testCompileClasspath") {
    extendsFrom(configurations.getByName("compileOnly"))
}
configurations.named("testRuntimeClasspath") {
    extendsFrom(configurations.getByName("compileOnly"))
}

// Only the unit test run feeds the JUnit coverage report. The in-game run is a boot/behaviour check; a Forge 1.7.10
// dev launch round-trips every class through ASL, so its execution ids do not match the class files on disk.
val jacocoExecFiles = project.files(project.layout.buildDirectory.file("jacoco/test.exec"))

fun jacocoClassDirs() = project.files(mainSourceSet.output.classesDirs).asFileTree.matching {
    // Generated version holder, client rendering code, and vendored third-party code are not
    // meaningfully unit-testable headless; measuring them would only dilute the number.
    exclude(
        "org/dave/CompactMachines/Tags.class",
        "org/dave/CompactMachines/client/**",
        "org/dave/CompactMachines/thirdparty/**"
    )
}

tasks.named<JacocoReport>("jacocoTestReport") {
    group = "verification"
    description = "Generates HTML and XML JaCoCo coverage reports from the unit test run"
    dependsOn(tasks.named("test"))

    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }

    classDirectories.setFrom(jacocoClassDirs())
    sourceDirectories.setFrom(mainSourceSet.allJava.srcDirs)
    executionData.setFrom(jacocoExecFiles)
}

tasks.named<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    group = "verification"
    description = "Fails the build when unit test coverage drops below the configured floor"
    dependsOn(tasks.named("test"))

    classDirectories.setFrom(jacocoClassDirs())
    sourceDirectories.setFrom(mainSourceSet.allJava.srcDirs)
    executionData.setFrom(jacocoExecFiles)

    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                // Regression guard at the current baseline, not a target. The mod ships a large optional-integration
                // surface that cannot be bootstrapped headless; see jacocoClassDirs for what is measured.
                minimum = BigDecimal("0.10")
            }
            limit {
                counter = "BRANCH"
                value = "COVEREDRATIO"
                minimum = BigDecimal("0.08")
            }
        }
    }
}

// `check` runs the tests, produces the report and enforces the floor, so CI catches coverage regressions.
tasks.named("check").configure {
    dependsOn(tasks.named("jacocoTestCoverageVerification"))
    dependsOn(tasks.named("jacocoTestReport"))
}

// ---------------------------------------------------------------------------------------------------------
// In-game test mod (never shipped)
// ---------------------------------------------------------------------------------------------------------

val gameTestSourceSet = project.extensions.getByType(SourceSetContainer::class.java).create("gameTest")

configurations.getByName(gameTestSourceSet.compileClasspathConfigurationName)
    .extendsFrom(configurations.getByName("compileClasspath"))
configurations.getByName(gameTestSourceSet.runtimeClasspathConfigurationName)
    .extendsFrom(configurations.getByName("runtimeClasspath"))
gameTestSourceSet.compileClasspath += mainSourceSet.output
gameTestSourceSet.compileClasspath += mainSourceSet.compileClasspath
gameTestSourceSet.runtimeClasspath += mainSourceSet.output
gameTestSourceSet.runtimeClasspath += mainSourceSet.runtimeClasspath
// The game-test mod is plain Java 8. Leaving Jabel's compiler plugin on this source set's classpath makes javac
// auto-load it through ServiceLoader, which then needs ByteBuddy's agent (not present here).
gameTestSourceSet.compileClasspath = gameTestSourceSet.compileClasspath
    .filter { !it.name.contains("jabel") }

val isGameTestRun = project.hasProperty("gameTest") ||
    gradle.startParameter.taskNames.any { it.contains("gameTestServer") || it.contains("gameTestClient") }

// ComputerCraft 3.7.x requires lwjgl3ify/Java 17+; the default Java 8 runServer/runClient tasks
// (including the reusable CI server smoke run) must not load the devOnly ComputerCraft jar.
// Modern runClient17/21/25 and runServer17/21/25 keep it for live cross-mod testing.
tasks.withType<JavaExec>().configureEach {
    if (name == "runServer" || name == "runClient") {
        classpath = classpath.filter { !it.name.startsWith("Computercraft-Legacy-") }
    }
}

if (isGameTestRun) {
    tasks.withType<JavaExec>().configureEach {
        if (name.startsWith("runServer") || name.startsWith("runClient")) {
            classpath += gameTestSourceSet.output
            // ComputerCraft 3.7.0 requires lwjgl3ify/Java 17+ and cannot boot in the Java 8 game-test runtime.
            // Normal dev runs still receive the devOnly dependency; the reflection-free integration is covered by
            // unit fixtures and the cross-mod game tests live in ComputerCraft-Legacy.
            classpath = classpath.filter { !it.name.startsWith("Computercraft-Legacy-") }
            systemProperty("compactmachines.gameTest", "true")
            // A reused dev world may reference blocks from mods that are no longer installed; the game test is not
            // about that, so answer FML's "continue anyway?" prompt up front instead of blocking on stdin.
            systemProperty("fml.queryResult", "confirm")
        }
    }
}

tasks.named("check").configure {
    dependsOn(gameTestSourceSet.classesTaskName)
}

tasks.register("gameTestServer") {
    group = "verification"
    description = "Boots a dedicated server, runs the in-game game test mod, and exits with its result"
    if (isGameTestRun && tasks.names.contains("runServer")) dependsOn(tasks.named("runServer"))

    // The game calls System.exit(0) after a crash in some failure modes, so the process exit code alone is not enough.
    // The harness prints this marker only after every assertion passed. Forge 1.7.10 writes mod stdout to
    // fml-server-latest.log; latest.log only carries the vanilla server output.
    val log = project.file(
        "${findProperty("runServerWorkingDirectory") ?: "run/server"}/logs/fml-server-latest.log"
    )
    doLast {
        if (!log.isFile) throw GradleException("gameTestServer wrote no log at ${log.absolutePath}")
        val text = log.readText()
        if (!text.contains("CM_GAMETEST_OK") || text.contains("CM_GAMETEST_FAILED")) {
            throw GradleException("gameTestServer did not report CM_GAMETEST_OK; see ${log.absolutePath}")
        }
    }
}

tasks.register("gameTestClient") {
    group = "verification"
    description = "Boots the client, runs the in-game client game test mod, and exits with its result"
    if (isGameTestRun && tasks.names.contains("runClient")) dependsOn(tasks.named("runClient"))

    val log = project.file(
        "${findProperty("runClientWorkingDirectory") ?: "run/client"}/logs/fml-client-latest.log"
    )
    doLast {
        if (!log.isFile) throw GradleException("gameTestClient wrote no log at ${log.absolutePath}")
        val text = log.readText()
        if (!text.contains("CM_GAMETEST_OK") || text.contains("CM_GAMETEST_FAILED")) {
            throw GradleException("gameTestClient did not report CM_GAMETEST_OK; see ${log.absolutePath}")
        }
    }
}
