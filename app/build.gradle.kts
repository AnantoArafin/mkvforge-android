// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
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

// Release signing comes from environment variables only. The keystore is never
// stored in the repository. Without these variables the release APK is unsigned.
val releaseStoreFile = System.getenv("MKVFORGE_STORE_FILE")
val releaseStorePassword = System.getenv("MKVFORGE_STORE_PASSWORD")
val releaseKeyAlias = System.getenv("MKVFORGE_KEY_ALIAS")
val releaseKeyPassword = System.getenv("MKVFORGE_KEY_PASSWORD")
val hasReleaseSigning = !releaseStoreFile.isNullOrBlank() &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()

android {
    namespace = "org.mkvforge.mobile"
    compileSdk = 36

    defaultConfig {
        applicationId = "org.mkvforge.mobile"
        minSdk = 28
        targetSdk = 36
        versionCode = 11
        versionName = "1.0.10"

        ndk {
            abiFilters += "arm64-v8a"
        }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                storeType = "pkcs12"
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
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

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    sourceSets.getByName("main").assets.srcDir(licenseAssetsDir)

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
        if (hasReleaseSigning) {
            logger.lifecycle("Release signing: PKCS12 key from MKVFORGE_* environment variables (v1, v2 and v3 signatures).")
        } else {
            logger.lifecycle("Release signing is off: MKVFORGE_STORE_FILE, MKVFORGE_STORE_PASSWORD, MKVFORGE_KEY_ALIAS or MKVFORGE_KEY_PASSWORD is missing. The release APK will be UNSIGNED. The debug key is never used for a release build.")
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.12.01")
    implementation(composeBom)

    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.documentfile:documentfile:1.1.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
