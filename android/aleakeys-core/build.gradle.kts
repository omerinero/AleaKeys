import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    alias(libs.plugins.android.library)
    `maven-publish`
}

description = "In-app Android keyboard with randomized key positions, for Views."

/** Packages the layouts of the shared specification at the path that `LayoutSpec` reads. */
abstract class PackageLayouts : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val layouts: DirectoryProperty

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @get:Inject
    abstract val files: FileSystemOperations

    @TaskAction
    fun run() {
        files.sync {
            from(layouts)
            into(output.dir("io/github/omerinero/aleakeys/internal/spec"))
        }
    }
}

val packageLayouts = tasks.register<PackageLayouts>("packageLayouts") {
    layouts = layout.projectDirectory.dir("../../layouts")
}

androidComponents.onVariants { variant ->
    variant.sources.resources?.addGeneratedSourceDirectory(packageLayouts, PackageLayouts::output)
}

android {
    namespace = "io.github.omerinero.aleakeys"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }
    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        aarMetadata { minCompileSdk = libs.versions.coreMinCompileSdk.get().toInt() }
    }
    // The tests run the shared test vectors.
    sourceSets["test"].resources.directories.add("../../test-resources")
    sourceSets["androidTest"].resources.directories.add("../../test-resources")
    publishing {
        singleVariant("release") {
            withSourcesJar()
            withJavadocJar()
        }
    }
}

kotlin {
    explicitApi()
    // An app cannot read classes, or a standard library, compiled for a much newer Kotlin than its own.
    coreLibrariesVersion = libs.versions.kotlin.library.get()
    compilerOptions {
        languageVersion = KotlinVersion.fromVersion(libs.versions.kotlin.library.get().substringBeforeLast("."))
        apiVersion = languageVersion
        optIn.add("io.github.omerinero.aleakeys.internal.InternalAleaKeysApi")
    }
}

dependencies {
    constraints {
        // The Compose module uses the internals of this one: an app must have the same version of both.
        api(project(":aleakeys-compose"))
    }
    testImplementation(libs.junit)
    testImplementation(libs.json)
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.runner)
}

publishing {
    publications {
        register<MavenPublication>("release") {
            afterEvaluate { from(components["release"]) }
        }
    }
}
