// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

// AGP 9 compiles Kotlin itself (built-in Kotlin). The Kotlin Android plugin
// must not be applied here too. The Compose compiler plugin stays.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val licenseAssetsDir = layout.buildDirectory.dir("generated/licenseAssets")
val copyLicenseAssets = tasks.register<Copy>("copyLicenseAssets") {
    from(rootProject.file("LICENSE"))
    from(rootProject.file("NOTICE.md"))
    from(rootProject.file("LICENSES")) {
        into("licenses")
    }
    into(licenseAssetsDir)
}

// Gradle never signs a release build and never reads a keystore. The release
// APK from this project is always UNSIGNED. The release pipeline signs it in a
// separate job that has no access to the repository code.

android {
    namespace = "org.mkvforge.mobile"
    // Compose BOM 2026.12.00 needs compileSdk 37.1 or newer.
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "org.mkvforge.mobile"
        minSdk = 28
        targetSdk = 36
        versionCode = 41
        versionName = "2.3.16"

        ndk {
            abiFilters += "arm64-v8a"
        }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // No signing config: the output is app-release-unsigned.apk.
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // AGP 9 does not accept Provider instances in the Android source set API.
    // Resolve the generated folder to a plain directory.
    sourceSets.getByName("main").assets.srcDir(layout.buildDirectory.dir("generated/licenseAssets").get().asFile)

    packaging {
        jniLibs {
            // The bundled tools load their libraries from the extracted folder,
            // so legacy (extracted) packaging must stay on.
            useLegacyPackaging = true
            pickFirsts += "**/*.so"
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.jvmArgs("-Xmx2g", "-Drobolectric.graphicsMode=NATIVE")
            }
        }
    }
}

tasks.named("preBuild").configure { dependsOn(copyLicenseAssets) }

tasks.matching { it.name == "assembleRelease" }.configureEach {
    doFirst {
        logger.lifecycle("Release signing is off: Gradle always writes an UNSIGNED release APK. The release pipeline signs it in a separate job that has no repository code. The debug key is never used for a release build.")
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)

    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.documentfile:documentfile:1.1.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    // Full MediaInfo library (MediaInfoLib + ZenLib, BSD-2-Clause) for the Inspect screen.
    implementation("io.github.marlboro-advance:mediainfo-android:1.0.2")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20261213")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation(platform("androidx.compose:compose-bom:2026.12.00"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
}
