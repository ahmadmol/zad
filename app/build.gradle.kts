import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val physicalQa = providers.gradleProperty("ihsanPhysicalQa").orNull == "true"
val releaseVersion = Properties().apply {
    rootProject.file("version.properties").inputStream().use(::load)
}
val buildId = providers.environmentVariable("IHSAN_BUILD_ID")
    .orElse(providers.environmentVariable("GITHUB_SHA"))
    .map { it.take(16).filter { char -> char.isLetterOrDigit() || char == '-' } }
    .orElse("local")

android {
    namespace = "com.example.mol"
    compileSdk = 36

    defaultConfig {
        // Store identity (Google Play). The Kotlin/R namespace intentionally stays "com.example.mol":
        // changing it would move R/BuildConfig and every class package with no user-visible benefit.
        applicationId = if (physicalQa) {
            "com.ihsan.app.referenceqa"
        } else {
            "com.ihsan.app"
        }
        minSdk = 25
        targetSdk = 36
        versionCode = releaseVersion.getProperty("versionCode").toInt()
        versionName = "${releaseVersion.getProperty("versionName")}+${buildId.get()}"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        multiDexEnabled = true
    }

    signingConfigs {
        create("release") {
            val localProps = Properties().apply {
                val f = rootProject.file("local.properties")
                if (f.exists()) f.inputStream().use { load(it) }
            }
            fun prop(name: String): String? =
                System.getenv(name) ?: localProps.getProperty(name)

            val storeFilePath = prop("IHSAN_KEYSTORE_PATH") ?: prop("IHSAN_STORE_FILE")
            val storePasswordValue = prop("IHSAN_KEYSTORE_PASSWORD") ?: prop("IHSAN_STORE_PASSWORD")
            val keyAliasValue = prop("IHSAN_KEY_ALIAS")
            val keyPasswordValue = prop("IHSAN_KEY_PASSWORD")

            if (!storeFilePath.isNullOrBlank() &&
                !storePasswordValue.isNullOrBlank() &&
                !keyAliasValue.isNullOrBlank() &&
                !keyPasswordValue.isNullOrBlank()
            ) {
                storeFile = file(storeFilePath)
                storePassword = storePasswordValue
                keyAlias = keyAliasValue
                keyPassword = keyPasswordValue
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // QA has its own package and certificate, even on a machine with production keys.
            signingConfig = signingConfigs.getByName(if (physicalQa) "debug" else "release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        // Release-speed build for testing on a phone: R8-optimized and non-debuggable like release,
        // but signed with the debug key so it installs over a debug build and keeps the user's data.
        // Debug builds run Compose 2–3x slower, so performance must be judged on this variant.
        create("qa") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            isDebuggable = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions.managedDevices.localDevices {
        create("ihsanSmokeApi34") {
            device = "Pixel 2"
            apiLevel = 34
            systemImageSource = "google"
        }
    }
}

// Fail before compiling a production Release when its identity has not been provisioned.
// Debug and explicit QA builds remain available without production secrets.
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    doFirst {
        check(physicalQa || android.signingConfigs.getByName("release").storeFile != null) {
            "Production Release requires locally provisioned IHSAN signing credentials. " +
                "For internal QA use -PihsanPhysicalQa=true (com.ihsan.app.referenceqa)."
        }
    }
}

dependencies {
    implementation(project(":designsystem"))
    implementation(project(":feature"))

    coreLibraryDesugaring(libs.desugar.jdk.libs)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)

    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.accompanist.permissions)
    implementation(libs.adhan)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.datastore.preferences)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
