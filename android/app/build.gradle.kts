import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// ---- Release keystore (operator's signing) ---------------------------------
// Secrets live in GitHub repo secrets only; never committed. build.gradle.kts
// decodes KEYSTORE_BASE64 -> a temp .release.jks at configure time and falls back
// to debug signing when the secrets are unset (local dev / PR builds).
val keystoreB64: String? = System.getenv("KEYSTORE_BASE64")
val keystorePass: String? = System.getenv("KEYSTORE_PASSWORD")
val keyAlias: String? = System.getenv("KEY_ALIAS")
val keyPass: String? = System.getenv("KEY_PASSWORD")

val releaseKeystore: File? = if (!keystoreB64.isNullOrBlank()) {
    val f = File(buildDir, "release-keystore.jks")
    f.parentFile?.mkdirs()
    f.writeBytes(Base64.getDecoder().decode(keystoreB64))
    f
} else null

android {
    namespace = "com.zjx.gamebox"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.zjx.gamebox"
        minSdk = 23
        targetSdk = 35
        versionCode = 88
        versionName = "2.1.9"
    }

    signingConfigs {
        create("release") {
            if (releaseKeystore != null) {
                storeFile = releaseKeystore
                storePassword = keystorePass
                keyAlias = keyAlias
                keyPassword = keyPass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (releaseKeystore != null) {
                signingConfig = signingConfigs.getByName("release")
            } else {
                signingConfig = signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
}
