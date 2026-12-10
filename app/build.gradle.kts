import java.io.File
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val isWindowsHost = System.getProperty("os.name").orEmpty().lowercase().contains("win")
val localCustomBuildRoot = if (isWindowsHost) File("F:/apps/android-dev/wuwangwo-build") else null
if (localCustomBuildRoot != null && localCustomBuildRoot.parentFile?.exists() == true) {
    layout.buildDirectory.set(File(localCustomBuildRoot, "app"))
}

fun computeSemanticVersionCode(verName: String): Int {
    val nums = verName.trim()
        .removePrefix("v")
        .removePrefix("V")
        .substringBefore("-")
        .split(".")
        .map { it.toIntOrNull() ?: 0 }
    val major = nums.getOrElse(0) { 1 }
    val minor = nums.getOrElse(1) { 0 }
    val patch = nums.getOrElse(2) { 0 }
    return (major * 10000 + minor * 100 + patch).coerceAtLeast(1)
}

val appVersionName = "V1.2.1"
val appVersionCode = computeSemanticVersionCode(appVersionName)

val keystoreProps = Properties().apply {
    val propFile = rootProject.file("keystore.properties")
    if (propFile.exists()) {
        val cleanContent = propFile.readText(Charsets.UTF_8).removePrefix("\uFEFF")
        load(cleanContent.reader())
    }
}

val resolvedStoreFile: File? = run {
    val pathFromProp = keystoreProps.getProperty("storeFile")?.trim()
    val pathFromEnv = System.getenv("SIGNING_STORE_FILE")?.trim()
    val candidatePath = pathFromProp?.takeIf { it.isNotEmpty() } ?: pathFromEnv?.takeIf { it.isNotEmpty() }
    candidatePath?.let { raw ->
        val direct = File(raw)
        if (direct.isAbsolute) direct else rootProject.file(raw)
    }?.takeIf { it.exists() }
}
val resolvedStorePassword: String? =
    keystoreProps.getProperty("storePassword")?.takeIf { it.isNotBlank() }
        ?: System.getenv("SIGNING_STORE_PASSWORD")?.takeIf { it.isNotBlank() }
val resolvedKeyAlias: String? =
    keystoreProps.getProperty("keyAlias")?.takeIf { it.isNotBlank() }
        ?: System.getenv("SIGNING_KEY_ALIAS")?.takeIf { it.isNotBlank() }
val resolvedKeyPassword: String? =
    keystoreProps.getProperty("keyPassword")?.takeIf { it.isNotBlank() }
        ?: System.getenv("SIGNING_KEY_PASSWORD")?.takeIf { it.isNotBlank() }

val hasFormalReleaseSigning =
    resolvedStoreFile != null &&
        !resolvedStorePassword.isNullOrBlank() &&
        !resolvedKeyAlias.isNullOrBlank() &&
        !resolvedKeyPassword.isNullOrBlank()

android {
    namespace = "com.wuwangwo.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.wuwangwo.app"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        if (hasFormalReleaseSigning) {
            create("formalRelease") {
                storeFile = resolvedStoreFile
                storePassword = resolvedStorePassword
                keyAlias = resolvedKeyAlias
                keyPassword = resolvedKeyPassword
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
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (hasFormalReleaseSigning) {
                signingConfigs.getByName("formalRelease")
            } else {
                signingConfigs.getByName("debug")
            }
        }
        debug {
            applicationIdSuffix = ""
            if (hasFormalReleaseSigning) {
                signingConfig = signingConfigs.getByName("formalRelease")
            }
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

val schemaDir = if (localCustomBuildRoot != null && localCustomBuildRoot.parentFile?.exists() == true) {
    File(localCustomBuildRoot, "schemas").absolutePath
} else {
    File(projectDir, "schemas").absolutePath
}

ksp {
    arg("room.schemaLocation", schemaDir)
    arg("room.incremental", "true")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("com.google.android.material:material:1.12.0")

    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("cn.6tail:lunar:1.7.8")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
