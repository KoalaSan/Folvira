import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "com.aiyu.findex"

    packaging {
        jniLibs {
            // core/src/main/jniLibs ships a 16 KB-aligned rebuild (development/scripts/build-7zip-jbinding.sh);
            // project libs merge before the AAR's 4 KB-aligned copies, so pickFirst keeps ours.
            pickFirsts += "**/lib7-Zip-JBinding.so"
            // Compress .so in the APK: ~40% smaller download, extracted once at install.
            useLegacyPackaging = true
        }
        resources {
            // BouncyCastle post-quantum Picnic tables (~1.2 MB); smbj never uses Picnic.
            excludes += "org/bouncycastle/pqc/crypto/picnic/**"
            excludes += "META-INF/**/LICENSE*"
        }
    }
    compileSdk = 37

    defaultConfig {
        applicationId = "es.koalasan.folvira"
        minSdk = 26
        targetSdk = 35
        // Independent Folvira version, maintained in version.properties.
        val version = Properties().apply { rootProject.file("version.properties").inputStream().use(::load) }
        versionCode = version.getProperty("build").toInt()
        versionName = version.getProperty("version")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Ship only the languages Findex is translated into (see AppLocale.tags); drops other library translations.
    androidResources {
        localeFilters += listOf(
            "en", "hi", "es", "pt-rBR", "in", "ar", "fr", "ru", "de",
            "tr", "ja", "ko", "it", "vi", "th", "zh-rCN", "zh-rTW", "pl", "bn",
            "ta", "te", "mr", "gu", "kn", "ml", "pa", "ur"
        )
        generateLocaleConfig = true // manifest localeConfig built from the values-* folders: powers Settings → App languages
    }

    // The app switches language at runtime, so Play must ship every language in one APK set, not split by device locale.
    bundle {
        language {
            enableSplit = false
        }
    }

    val keystorePropertiesFile = rootProject.file("keystore.properties")
    val keystoreProperties = Properties()
    if (keystorePropertiesFile.exists()) {
        keystoreProperties.load(FileInputStream(keystorePropertiesFile))
    }

    val releaseStorePath = System.getenv("ANDROID_KEYSTORE_FILE")
        ?: keystoreProperties.getProperty("storeFile").orEmpty()
    val releaseStorePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
        ?: keystoreProperties.getProperty("storePassword").orEmpty()
    val releaseKeyAlias = System.getenv("ANDROID_KEY_ALIAS")
        ?: keystoreProperties.getProperty("keyAlias").orEmpty()
    val releaseKeyPassword = System.getenv("ANDROID_KEY_PASSWORD")
        ?: keystoreProperties.getProperty("keyPassword").orEmpty()
    val releaseStoreFile = releaseStorePath.takeIf { it.isNotBlank() }?.let { rootProject.file(it) }
    val releaseSigningReady = releaseStoreFile?.isFile == true &&
        releaseStorePassword.isNotEmpty() && releaseKeyAlias.isNotEmpty() && releaseKeyPassword.isNotEmpty()

    // Explicit, credential-free CI check of the real production variant. This is not installable
    // and is never published. The signed release entry point forces the property to false.
    val unsignedProductionValidation = providers.gradleProperty("folviraUnsignedProductionValidation")
        .map { it == "true" }.orElse(false).get()

    signingConfigs {
        create("release") {
            if (releaseSigningReady) {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    // Debug/test tasks do not require a release key or attempt to resolve an empty path.
    // Packaging a production release must fail rather than accidentally emit an unsigned APK/AAB.
    tasks.configureEach {
        if (name in setOf("validateSigningRelease", "packageRelease", "packageReleaseBundle", "signReleaseBundle", "bundleRelease")) {
            doFirst {
                check(releaseSigningReady || unsignedProductionValidation) { "Folvira release signing requires a valid keystore and all signing credentials." }
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // 32-bit x86 has no real devices left; x86_64 stays for emulators and baseline profiles.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
            signingConfig = if (unsignedProductionValidation) null else signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
            isDebuggable = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        optIn.addAll(
            "androidx.compose.material3.ExperimentalMaterial3Api",
            "androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
        )
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":ui"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.work.runtime.ktx)
    // Installs the generated baseline profile on sideloaded/non-Play installs too.
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baselineprofile"))

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.kotlin.metadata.jvm)


    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.uiautomator)
}
