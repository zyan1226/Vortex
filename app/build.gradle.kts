import java.io.StringReader
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val secretsProperties = Properties().apply {
    val content = providers.fileContents(
        rootProject.layout.projectDirectory.file("secrets.properties")
    ).asText.orNull
    if (content != null) {
        load(StringReader(content))
    }
}

fun readSecret(name: String): String =
    secretsProperties.getProperty(name)?.trim().orEmpty()
        .ifEmpty { providers.environmentVariable(name).orNull?.trim().orEmpty() }

val amapApiKey = readSecret("AMAP_API_KEY")

val debugStoreFile = readSecret("DEBUG_STORE_FILE")
val debugStorePassword = readSecret("DEBUG_STORE_PASSWORD")
val debugKeyAlias = readSecret("DEBUG_KEY_ALIAS")
val debugKeyPassword = readSecret("DEBUG_KEY_PASSWORD")
val hasCustomDebugSigning = listOf(
    debugStoreFile,
    debugStorePassword,
    debugKeyAlias,
    debugKeyPassword
).all { it.isNotEmpty() }

val releaseStoreFile = readSecret("RELEASE_STORE_FILE")
val releaseStorePassword = readSecret("RELEASE_STORE_PASSWORD")
val releaseKeyAlias = readSecret("RELEASE_KEY_ALIAS")
val releaseKeyPassword = readSecret("RELEASE_KEY_PASSWORD")
val hasReleaseSigning = listOf(
    releaseStoreFile,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword
).all { it.isNotEmpty() }

android {
    signingConfigs {
        if (hasCustomDebugSigning) {
            getByName("debug") {
                storeFile = rootProject.file(debugStoreFile)
                storePassword = debugStorePassword
                keyAlias = debugKeyAlias
                keyPassword = debugKeyPassword
            }
        }
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseStoreFile)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }
    namespace = "cn.yzdoit.vortex"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        manifestPlaceholders += mapOf()
        applicationId = "cn.yzdoit.vortex"
        minSdk = 29
        targetSdk = 37
        versionCode = 3
        versionName = "1.0.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val escapedAmapApiKey = amapApiKey
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
        buildConfigField("String", "AMAP_API_KEY", "\"$escapedAmapApiKey\"")
        manifestPlaceholders["AMAP_API_KEY"] = amapApiKey
    }

    buildTypes {
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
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
    implementation(libs.kyant.backdrop)
    implementation(files("libs/Lite3DMap_1.3.2_AMapSearch_9.7.4_AMapLocation_6.4.9_20250521.jar"))
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}