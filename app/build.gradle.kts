plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Release signing is never stored in the repository. Values come from user-level Gradle
// properties (~/.gradle/gradle.properties) or environment variables. The existing keystore
// (CN=Kamil, SHA-256 3c29c1416dd992a95212772ab2a6c3b2671bc546ef6465fe08c35c190d3f351c)
// must be reused so installed builds can be updated in place.
fun signingValue(name: String): String? =
    providers.gradleProperty(name).orNull ?: providers.environmentVariable(name).orNull

val releaseSigning = listOf(
    "FEEDBLOCKER_KEYSTORE_PATH",
    "FEEDBLOCKER_KEYSTORE_PASSWORD",
    "FEEDBLOCKER_KEY_ALIAS",
    "FEEDBLOCKER_KEY_PASSWORD",
).associateWith { signingValue(it) }
val missingReleaseSigning = releaseSigning.filterValues { it.isNullOrBlank() }.keys
val releaseTasksRequested = gradle.startParameter.taskNames.any { task ->
    Regex("(?i)(assemble|bundle|package|install|sign).*release")
        .containsMatchIn(task.substringAfterLast(':'))
}
// Explicit, self-describing opt-in for a local unsigned build whose only purpose is inspecting
// the compiled manifest. It is never a release artifact and gets a distinct output file name.
val unsignedVerificationOnly = providers.gradleProperty("FEEDBLOCKER_UNSIGNED_VERIFICATION_ONLY")
    .orNull?.equals("true", ignoreCase = true) == true

if (releaseTasksRequested && missingReleaseSigning.isNotEmpty() && !unsignedVerificationOnly) {
    throw GradleException(
        "Release signing is not configured (missing: ${missingReleaseSigning.joinToString()}). " +
            "Put FEEDBLOCKER_KEYSTORE_PATH, FEEDBLOCKER_KEY_ALIAS, FEEDBLOCKER_KEYSTORE_PASSWORD " +
            "and FEEDBLOCKER_KEY_PASSWORD in the user-level ~/.gradle/gradle.properties or in " +
            "environment variables. A release build is never produced unsigned or with debug signing."
    )
}

android {
    namespace = "com.example.feedblocker"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.feedblocker"
        minSdk = 26
        targetSdk = 36
        versionCode = 7
        versionName = "1.7.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            val storePath = releaseSigning.getValue("FEEDBLOCKER_KEYSTORE_PATH")
            if (!storePath.isNullOrBlank()) {
                storeFile = file(storePath)
                storePassword = releaseSigning.getValue("FEEDBLOCKER_KEYSTORE_PASSWORD")
                keyAlias = releaseSigning.getValue("FEEDBLOCKER_KEY_ALIAS")
                keyPassword = releaseSigning.getValue("FEEDBLOCKER_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            if (missingReleaseSigning.isEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
androidComponents {
    onVariants(selector().all()) { variant ->
        variant.outputs.forEach { output ->
            // Fixed release file name, never the old v1.7 artifact.
            output.outputFileName.set(
                if (unsignedVerificationOnly && missingReleaseSigning.isNotEmpty()) {
                    "FeedBlocker_v1.7.0-UNSIGNED-verification-only.apk"
                } else {
                    "FeedBlocker_v1.7.0.apk"
                }
            )
        }
    }
}
