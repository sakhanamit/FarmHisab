import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp") version "2.3.6" // Matches Kotlin 2.0+
}

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) {
        keystorePropsFile.inputStream().use { load(it) }
    }
}

fun resolveSigningValue(propKey: String, envKey: String): String? =
    keystoreProps.getProperty(propKey)?.takeIf { it.isNotBlank() }
        ?: System.getenv(envKey)?.takeIf { it.isNotBlank() }

android {
    namespace = "com.farm.hisab"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.farm.hisab"
        minSdk = 26
        targetSdk = 35
        versionCode = 15
        versionName = "4.8"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    val storePath = resolveSigningValue("KEYSTORE_FILE", "FARMHISAB_KEYSTORE_FILE")
    val storePass = resolveSigningValue("KEYSTORE_PASSWORD", "FARMHISAB_KEYSTORE_PASSWORD")
    val alias = resolveSigningValue("KEY_ALIAS", "FARMHISAB_KEY_ALIAS")
    val keyPass = resolveSigningValue("KEY_PASSWORD", "FARMHISAB_KEY_PASSWORD")
    val missingSigningKeys = buildList {
        if (storePath == null) add("KEYSTORE_FILE / FARMHISAB_KEYSTORE_FILE")
        if (storePass == null) add("KEYSTORE_PASSWORD / FARMHISAB_KEYSTORE_PASSWORD")
        if (alias == null) add("KEY_ALIAS / FARMHISAB_KEY_ALIAS")
        if (keyPass == null) add("KEY_PASSWORD / FARMHISAB_KEY_PASSWORD")
    }
    val resolvedKeystoreFile = storePath?.let { file(it) }

    signingConfigs {
        if (missingSigningKeys.isEmpty() && resolvedKeystoreFile != null) {
            create("release") {
                storeFile = resolvedKeystoreFile
                storePassword = storePass
                keyAlias = alias
                keyPassword = keyPass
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
            signingConfig = signingConfigs.findByName("release")
        }
    }

    val keystoreExists = resolvedKeystoreFile?.exists() == true
    val missingKeysSnapshot = missingSigningKeys.joinToString(", ")
    val keystorePathSnapshot = resolvedKeystoreFile?.path.orEmpty()
    tasks.matching {
        it.name == "validateSigningRelease" ||
            it.name == "packageRelease" ||
            it.name == "assembleRelease" ||
            it.name == "bundleRelease"
    }.configureEach {
        doFirst {
            if (missingKeysSnapshot.isNotEmpty()) {
                throw GradleException(
                    "Release signing is not configured. Missing: $missingKeysSnapshot. " +
                        "Copy keystore.properties.example to keystore.properties (ignored by git) " +
                        "or set the FARMHISAB_* environment variables."
                )
            }
            if (!keystoreExists) {
                throw GradleException(
                    "Release keystore file not found: $keystorePathSnapshot"
                )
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
}

dependencies {
    // Standard Compose & AndroidX
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Room Database (Offline Storage)
    val roomVersion = "2.8.5"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // Google Play Services Auth (OAuth 2.0 AuthorizationClient for Drive appDataFolder)
    implementation("com.google.android.gms:play-services-auth:21.3.0")

    // Unit Testing
    testImplementation("junit:junit:4.13.2")
}
