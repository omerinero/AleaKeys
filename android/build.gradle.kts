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
    version = "1.5.0"
}

// Maven Central: `publishAllPublicationsToStagingRepository` writes the artifacts, their checksums, and,
// when `signingKey` is set, their signatures to `build/staging-deploy`. The release workflow uploads
// that folder to the Central Portal.
configure(listOf(project(":aleakeys-core"), project(":aleakeys-compose"))) {
    apply(plugin = "maven-publish")
    apply(plugin = "signing")
    extensions.configure<PublishingExtension> {
        publications.withType<MavenPublication>().configureEach {
            pom {
                name.set(project.name)
                description.set(provider { project.description })
                url.set("https://github.com/omerinero/AleaKeys")
                licenses {
                    license {
                        name.set("Apache License 2.0")
                        url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                    }
                }
                developers {
                    developer {
                        id.set("omerinero")
                        name.set("Oriol Merinero")
                        url.set("https://github.com/omerinero")
                    }
                }
                scm {
                    url.set("https://github.com/omerinero/AleaKeys")
                    connection.set("scm:git:https://github.com/omerinero/AleaKeys.git")
                    developerConnection.set("scm:git:ssh://git@github.com/omerinero/AleaKeys.git")
                }
            }
        }
        repositories {
            maven {
                name = "staging"
                url = rootProject.layout.buildDirectory.dir("staging-deploy").get().asFile.toURI()
            }
        }
    }
    extensions.configure<SigningExtension> {
        val key = providers.gradleProperty("signingKey").orNull
        isRequired = key != null
        if (key != null) {
            useInMemoryPgpKeys(key, providers.gradleProperty("signingPassword").orNull)
            sign(extensions.getByType<PublishingExtension>().publications)
        }
    }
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
