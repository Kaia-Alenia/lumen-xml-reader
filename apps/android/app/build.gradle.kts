import java.io.ByteArrayOutputStream

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

fun computeVersionCode(): Int {
    return try {
        val stdout = ByteArrayOutputStream()
        project.exec {
            commandLine("git", "rev-list", "--count", "HEAD")
            standardOutput = stdout
        }
        stdout.toString().trim().toIntOrNull()?.coerceAtLeast(1) ?: 1
    } catch (_: Exception) {
        1
    }
}

fun computeVersionName(): String {
    val envTag = System.getenv("GITHUB_REF_NAME")
    if (!envTag.isNullOrBlank() && envTag.startsWith("v")) {
        return envTag.removePrefix("v")
    }
    return try {
        val stdout = ByteArrayOutputStream()
        project.exec {
            commandLine("git", "describe", "--tags", "--always")
            standardOutput = stdout
        }
        val tag = stdout.toString().trim()
        if (tag.startsWith("v")) tag.substring(1) else tag
    } catch (_: Exception) {
        "1.1.0"
    }
}

android {
    namespace = "com.lumen.xmlreader"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lumen.xmlreader"
        minSdk = 26
        targetSdk = 36
        versionCode = computeVersionCode()
        versionName = computeVersionName()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        getByName("debug") {
            val sharedKeystore = file("lumen-debug.keystore")
            if (sharedKeystore.exists()) {
                storeFile = sharedKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debug")
            // GitHub/sideloaded build keeps the in-app self-updater.
            buildConfigField("boolean", "SELF_UPDATE_ENABLED", "true")
        }
        release {
            isMinifyEnabled = false
            // GitHub/sideloaded build keeps the in-app self-updater.
            buildConfigField("boolean", "SELF_UPDATE_ENABLED", "true")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        // Google Play build: same as release, but the in-app self-updater is
        // disabled (SELF_UPDATE_ENABLED = false) and the
        // REQUEST_INSTALL_PACKAGES permission is removed by the manifest in
        // src/play/AndroidManifest.xml. Play forbids self-updates; updates
        // for this build come through Play only.
        create("play") {
            initWith(getByName("release"))
            buildConfigField("boolean", "SELF_UPDATE_ENABLED", "false")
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
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.datastore:datastore-preferences:1.0.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.09.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
