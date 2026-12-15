plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.chaquopy)
}

val generatedPythonDir = layout.buildDirectory.dir("generated/python")

/**
 * Keep the repository Python Core as the single source of truth.
 * Only .py files are copied, so local __pycache__ directories never enter the APK.
 */
val syncPythonCore by tasks.registering(Sync::class) {
    from(rootProject.projectDir.resolve("../src")) {
        include("campus_nav/**/*.py")
    }
    into(generatedPythonDir.get().asFile)
}

tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn(syncPythonCore)
}

// Chaquopy's generated tasks may not run through preBuild on every AGP version.
// Make every Python-named task depend on the generated core as well.
tasks.configureEach {
    if (name != "syncPythonCore" && name.contains("Python", ignoreCase = true)) {
        dependsOn(syncPythonCore)
    }
}

android {
    namespace = "com.hcmus.campusnav"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.hcmus.campusnav"
        minSdk = 24
        targetSdk = 36
        versionCode = 7
        versionName = "0.1.6"

        // Chaquopy requires explicit ABIs. Python 3.12+ is 64-bit only.
        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    sourceSets {
        getByName("main") {
            // Bundles both the synthetic demo fixture and verified real surveyed campus data.
            assets.srcDir(rootProject.projectDir.resolve("../data/synthetic"))
            assets.srcDir(rootProject.projectDir.resolve("../data/surveyed"))
        }
    }
}

chaquopy {
    defaultConfig {
        // Current Chaquopy 17.2 supports Python 3.10-3.15.
        // 3.13 is 64-bit only, matching the ABI filters above.
        version = "3.13"

        // Keep Python tracebacks readable during UI development.
        // Re-enable bytecode compilation for release builds after verification.
        pyc {
            src = false
        }
    }

    sourceSets {
        getByName("main") {
            // Generated from ../src by syncPythonCore, excluding __pycache__.
            srcDir(generatedPythonDir.get().asFile.absolutePath)
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
}
