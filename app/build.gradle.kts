plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// CI passes these; a local build gets the defaults.
val versionCodeProp = (findProperty("versionCode") as String?)?.toInt() ?: 1
val versionNameProp = (findProperty("versionName") as String?) ?: "0.1-dev"

android {
    namespace = "net.tamasoft.saywhatyouwant"
    compileSdk = 36

    defaultConfig {
        applicationId = "net.tamasoft.saywhatyouwant"
        minSdk = 28
        targetSdk = 36
        versionCode = versionCodeProp
        versionName = versionNameProp
    }

    // The release key lives only in GitHub's secrets; see .github/workflows/build.yml.
    val keystore = System.getenv("KEYSTORE_FILE")
    signingConfigs {
        if (keystore != null) {
            create("release") {
                storeFile = file(keystore)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (keystore != null) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    // The screens are tested on the build machine, in a simulated phone.
    testOptions { unitTests { isIncludeAndroidResources = true } }
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2025.10.01")
    implementation(bom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")
    testImplementation("junit:junit:4.13.2")
    testImplementation(bom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.test.ext:junit:1.3.0")
    testImplementation("org.robolectric:robolectric:4.16")
    // An empty screen to put one piece of the app on, in the test copy only.
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
