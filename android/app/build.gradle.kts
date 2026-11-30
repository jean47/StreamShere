import java.util.Base64
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Signature de release. Deux sources, dans cet ordre :
//   1. les secrets GitHub (STREAMSPHERE_KEYSTORE_BASE64, …) pour la CI ;
//   2. keystore/keystore.properties en local, jamais committé.
// Sans aucune des deux, `assembleRelease` produit un APK non signé.
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore/keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun signingValue(env: String, property: String): String? =
    System.getenv(env)?.takeIf { it.isNotBlank() } ?: keystoreProperties.getProperty(property)

val ciKeystoreFile = System.getenv("STREAMSPHERE_KEYSTORE_BASE64")
    ?.takeIf { it.isNotBlank() }
    ?.let { encoded ->
        rootProject.layout.buildDirectory.file("ci-keystore.jks").get().asFile.also { file ->
            file.parentFile.mkdirs()
            file.writeBytes(Base64.getDecoder().decode(encoded))
        }
    }

val releaseKeystoreFile: File? = ciKeystoreFile
    ?: keystoreProperties.getProperty("storeFile")?.let { rootProject.file(it) }?.takeIf { it.exists() }

val hasReleaseKey = releaseKeystoreFile != null &&
    signingValue("STREAMSPHERE_KEYSTORE_PASSWORD", "storePassword") != null

android {
    namespace = "com.streamshere.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.streamshere.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 20
        versionName = "0.9.7"
    }

    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = signingValue("STREAMSPHERE_KEYSTORE_PASSWORD", "storePassword")
                keyAlias = signingValue("STREAMSPHERE_KEY_ALIAS", "keyAlias")
                keyPassword = signingValue("STREAMSPHERE_KEY_PASSWORD", "keyPassword")
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            // Installation côte à côte avec la 0.9.6 : identifiant distinct, même
            // namespace. Les autorités du FileProvider suivent l'applicationId.
            applicationIdSuffix = ".v2"
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasReleaseKey) signingConfig = signingConfigs.getByName("release")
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

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

// Les captures Robolectric tiennent plusieurs écrans en mémoire : le tas par défaut (512 Mo)
// suffit à la compilation mais pas à la suite complète.
tasks.withType<Test>().configureEach {
    maxHeapSize = "2g"
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.4")
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-ui:1.4.1")
    implementation("androidx.media3:media3-transformer:1.4.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.camera:camera-core:1.4.0")
    implementation("androidx.camera:camera-camera2:1.4.0")
    implementation("androidx.camera:camera-lifecycle:1.4.0")
    implementation("androidx.camera:camera-view:1.4.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("androidx.test.ext:junit:1.2.1")
}
