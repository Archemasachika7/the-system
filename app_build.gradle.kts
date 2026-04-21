plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.thesystem"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.thesystem"
        minSdk = 30  // Android 11+
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0-season1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }

        // Supabase config — injected from GitHub Secrets via CI/CD
        buildConfigField("String", "SUPABASE_URL", "\"${project.findProperty("SUPABASE_URL") ?: ""}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${project.findProperty("SUPABASE_ANON_KEY") ?: ""}\"")
        buildConfigField("String", "GEMMA_API_KEY", "\"${project.findProperty("GEMMA_API_KEY") ?: ""}\"")
        buildConfigField("String", "COMPANION_BASE_URL", "\"${project.findProperty("COMPANION_BASE_URL") ?: ""}\"")
    }

    signingConfigs {
        create("release") {
            // Keystore injected from GitHub Secrets
            storeFile = file(project.findProperty("KEYSTORE_PATH") ?: "keystore/debug.jks")
            storePassword = project.findProperty("KEYSTORE_PASSWORD") as String? ?: ""
            keyAlias = project.findProperty("KEY_ALIAS") as String? ?: ""
            keyPassword = project.findProperty("KEY_PASSWORD") as String? ?: ""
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
            signingConfig = signingConfigs.getByName("release")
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

    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = Versions.compose_compiler
    }

    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

dependencies {
    // Kotlin
    implementation(Deps.kotlin_stdlib)
    implementation(Deps.coroutines_core)
    implementation(Deps.coroutines_android)

    // AndroidX Core
    implementation(Deps.core_ktx)
    implementation(Deps.lifecycle_runtime)
    implementation(Deps.lifecycle_viewmodel)
    implementation(Deps.activity_compose)
    implementation(Deps.datastore)
    implementation(Deps.security_crypto)

    // WorkManager
    implementation(Deps.work_manager)
    implementation(Deps.hilt_work)
    ksp(Deps.hilt_work_compiler)

    // Compose
    val composeBom = platform(Deps.compose_bom)
    implementation(composeBom)
    implementation(Deps.compose_ui)
    implementation(Deps.compose_ui_graphics)
    implementation(Deps.compose_ui_tooling)
    implementation(Deps.compose_material3)
    implementation(Deps.compose_icons)
    implementation(Deps.navigation_compose)
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Glance (home widget)
    implementation(Deps.glance)
    implementation(Deps.glance_material)

    // Room (local DB — offline-first source of truth)
    implementation(Deps.room_runtime)
    implementation(Deps.room_ktx)
    ksp(Deps.room_compiler)

    // Supabase (remote sync, auth, storage, realtime)
    implementation(Deps.supabase_postgrest)
    implementation(Deps.supabase_auth)
    implementation(Deps.supabase_storage)
    implementation(Deps.supabase_realtime)
    implementation(Deps.ktor_android)
    implementation(Deps.ktor_logging)

    // Hilt DI
    implementation(Deps.hilt_android)
    ksp(Deps.hilt_compiler)
    implementation(Deps.hilt_navigation)

    // Networking (Codeforces API + Companion API)
    implementation(Deps.okhttp)
    implementation(Deps.okhttp_logging)
    implementation(Deps.retrofit)
    implementation(Deps.retrofit_moshi)
    implementation(Deps.moshi_kotlin)
    ksp(Deps.moshi_codegen)

    // Image loading
    implementation(Deps.coil)

    // HTML scraping (CodeChef)
    implementation(Deps.jsoup)

    // Testing
    testImplementation(Deps.junit)
    testImplementation(Deps.mockk)
    testImplementation(Deps.coroutines_test)
    testImplementation(Deps.turbine)
    testImplementation(Deps.room_testing)
    testImplementation(Deps.work_testing)
    androidTestImplementation(Deps.junit_ext)
    androidTestImplementation(Deps.espresso)
    androidTestImplementation(composeBom)
    androidTestImplementation(Deps.compose_test)
}
