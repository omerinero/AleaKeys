import kotlinx.validation.KotlinApiBuildTask
import kotlinx.validation.KotlinApiCompareTask
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

buildscript {
    dependencies {
        // The Android Gradle Plugin compiles Kotlin itself. This selects the Kotlin version it uses.
        classpath(libs.kotlin.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.api.validator) apply false
}

subprojects {
    group = "io.github.omerinero"
    version = "1.0.0"
}

// Public API dumps: `apiDump` writes `api/<module>.api`, and `check` fails if it is outdated. The
// validator does not recognize the Kotlin support built into the Android Gradle Plugin, so its tasks
// are connected to the release classes here.
configure(listOf(project(":aleakeys-core"), project(":aleakeys-compose"))) {
    val validator = configurations.create("apiValidator") { isCanBeConsumed = false }
    dependencies {
        validator(rootProject.libs.asm.tree)
        validator(rootProject.libs.kotlin.metadata)
    }
    val dump = layout.projectDirectory.file("api/$name.api")
    val apiBuild = tasks.register<KotlinApiBuildTask>("apiBuild") {
        val compile = tasks.withType<KotlinJvmCompile>().named { it == "compileReleaseKotlin" }
        inputClassesDirs.from(provider { compile.map { it.destinationDirectory } })
        outputApiFile = layout.buildDirectory.file("api/${project.name}.api")
        ignoredPackages.add("io.github.omerinero.aleakeys.internal")
        runtimeClasspath.from(validator)
    }
    tasks.register<Copy>("apiDump") {
        from(apiBuild)
        into(dump.asFile.parentFile)
    }
    val apiCheck = tasks.register<KotlinApiCompareTask>("apiCheck") {
        projectApiFile = dump
        generatedApiFile = apiBuild.flatMap { it.outputApiFile }
    }
    tasks.named { it == "check" }.configureEach { dependsOn(apiCheck) }
}
