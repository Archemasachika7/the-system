object Versions {
    const val kotlin = "1.9.22"
    const val agp = "8.2.2"
    const val compose_bom = "2024.02.00"
    const val compose_compiler = "1.5.8"

    // AndroidX
    const val core_ktx = "1.12.0"
    const val lifecycle = "2.7.0"
    const val activity_compose = "1.8.2"
    const val navigation = "2.7.6"
    const val work_manager = "2.9.0"
    const val datastore = "1.0.0"
    const val security_crypto = "1.1.0-alpha06"

    // Room
    const val room = "2.6.1"

    // Supabase
    const val supabase = "2.1.4"
    const val ktor = "2.3.8"

    // Hilt
    const val hilt = "2.50"
    const val hilt_navigation = "1.1.0"

    // Networking
    const val okhttp = "4.12.0"
    const val retrofit = "2.9.0"
    const val moshi = "1.15.1"

    // Coroutines
    const val coroutines = "1.7.3"

    // Coil
    const val coil = "2.5.0"

    // Jsoup (CodeChef scraper)
    const val jsoup = "1.17.2"

    // Glance (home widget)
    const val glance = "1.0.0"

    // Testing
    const val junit = "4.13.2"
    const val junit_ext = "1.1.5"
    const val espresso = "3.5.1"
    const val mockk = "1.13.9"
    const val turbine = "1.0.0"
}

object Deps {
    // Kotlin
    val kotlin_stdlib = "org.jetbrains.kotlin:kotlin-stdlib:${Versions.kotlin}"
    val coroutines_core = "org.jetbrains.kotlinx:kotlinx-coroutines-core:${Versions.coroutines}"
    val coroutines_android = "org.jetbrains.kotlinx:kotlinx-coroutines-android:${Versions.coroutines}"

    // AndroidX Core
    val core_ktx = "androidx.core:core-ktx:${Versions.core_ktx}"
    val lifecycle_runtime = "androidx.lifecycle:lifecycle-runtime-ktx:${Versions.lifecycle}"
    val lifecycle_viewmodel = "androidx.lifecycle:lifecycle-viewmodel-compose:${Versions.lifecycle}"
    val activity_compose = "androidx.activity:activity-compose:${Versions.activity_compose}"
    val work_manager = "androidx.work:work-runtime-ktx:${Versions.work_manager}"
    val datastore = "androidx.datastore:datastore-preferences:${Versions.datastore}"
    val security_crypto = "androidx.security:security-crypto:${Versions.security_crypto}"

    // Compose BOM
    val compose_bom = "androidx.compose:compose-bom:${Versions.compose_bom}"
    val compose_ui = "androidx.compose.ui:ui"
    val compose_ui_graphics = "androidx.compose.ui:ui-graphics"
    val compose_ui_tooling = "androidx.compose.ui:ui-tooling-preview"
    val compose_material3 = "androidx.compose.material3:material3"
    val compose_icons = "androidx.compose.material:material-icons-extended"
    val navigation_compose = "androidx.navigation:navigation-compose:${Versions.navigation}"

    // Glance (home screen widget)
    val glance = "androidx.glance:glance-appwidget:${Versions.glance}"
    val glance_material = "androidx.glance:glance-material3:${Versions.glance}"

    // Room
    val room_runtime = "androidx.room:room-runtime:${Versions.room}"
    val room_ktx = "androidx.room:room-ktx:${Versions.room}"
    val room_compiler = "androidx.room:room-compiler:${Versions.room}"

    // Supabase
    val supabase_postgrest = "io.github.jan-tennert.supabase:postgrest-kt:${Versions.supabase}"
    val supabase_auth = "io.github.jan-tennert.supabase:gotrue-kt:${Versions.supabase}"
    val supabase_storage = "io.github.jan-tennert.supabase:storage-kt:${Versions.supabase}"
    val supabase_realtime = "io.github.jan-tennert.supabase:realtime-kt:${Versions.supabase}"
    val ktor_android = "io.ktor:ktor-client-android:${Versions.ktor}"
    val ktor_logging = "io.ktor:ktor-client-logging:${Versions.ktor}"

    // Hilt
    val hilt_android = "com.google.dagger:hilt-android:${Versions.hilt}"
    val hilt_compiler = "com.google.dagger:hilt-compiler:${Versions.hilt}"
    val hilt_navigation = "androidx.hilt:hilt-navigation-compose:${Versions.hilt_navigation}"
    val hilt_work = "androidx.hilt:hilt-work:${Versions.hilt_navigation}"
    val hilt_work_compiler = "androidx.hilt:hilt-compiler:${Versions.hilt_navigation}"

    // Networking (CF API, Companion API)
    val okhttp = "com.squareup.okhttp3:okhttp:${Versions.okhttp}"
    val okhttp_logging = "com.squareup.okhttp3:logging-interceptor:${Versions.okhttp}"
    val retrofit = "com.squareup.retrofit2:retrofit:${Versions.retrofit}"
    val retrofit_moshi = "com.squareup.retrofit2:converter-moshi:${Versions.retrofit}"
    val moshi_kotlin = "com.squareup.moshi:moshi-kotlin:${Versions.moshi}"
    val moshi_codegen = "com.squareup.moshi:moshi-kotlin-codegen:${Versions.moshi}"

    // Image loading
    val coil = "io.coil-kt:coil-compose:${Versions.coil}"

    // Scraping
    val jsoup = "org.jsoup:jsoup:${Versions.jsoup}"

    // Testing
    val junit = "junit:junit:${Versions.junit}"
    val junit_ext = "androidx.test.ext:junit:${Versions.junit_ext}"
    val espresso = "androidx.test.espresso:espresso-core:${Versions.espresso}"
    val compose_test = "androidx.compose.ui:ui-test-junit4"
    val mockk = "io.mockk:mockk:${Versions.mockk}"
    val coroutines_test = "org.jetbrains.kotlinx:kotlinx-coroutines-test:${Versions.coroutines}"
    val turbine = "app.cash.turbine:turbine:${Versions.turbine}"
    val room_testing = "androidx.room:room-testing:${Versions.room}"
    val work_testing = "androidx.work:work-testing:${Versions.work_manager}"
}
