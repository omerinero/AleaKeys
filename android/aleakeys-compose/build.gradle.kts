import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    `maven-publish`
}

description = "In-app Android keyboard with randomized key positions, for Jetpack Compose."

android {
    namespace = "io.github.omerinero.aleakeys.compose"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }
    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        aarMetadata { minCompileSdk = libs.versions.composeMinCompileSdk.get().toInt() }
    }
    buildFeatures {
        compose = true
    }
    publishing {
        singleVariant("release") {
            withSourcesJar()
            withJavadocJar()
        }
    }
    lint {
        // The lint checks of the libraries that the oldest supported Compose brings are older than lint.
        disable += "ObsoleteLintCustomCheck"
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
    api(project(":aleakeys-core"))
    // The oldest supported version, not the BOM: a BOM would raise every Compose library of the app.
    api(libs.compose.foundation.library)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.runner)
    // The version that the Compose test library brings may not support the latest Android.
    androidTestImplementation(libs.androidx.test.espresso)
    androidTestImplementation(libs.compose.ui.test)
    androidTestImplementation(libs.compose.ui.test.manifest)
}

publishing {
    publications {
        register<MavenPublication>("release") {
            afterEvaluate { from(components["release"]) }
        }
    }
}
