import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use { load(it) }
    }
}

val supabaseDefaultUrl = "https://tobvpcvvlivuqrgozspf.supabase.co"
val supabaseDefaultAnonKey = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InRvYnZwY3Z2bGl2dXFyZ296c3BmIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTMwOTU1NTAsImV4cCI6MjEwODY3MTU1MH0.puUufsp6K73zsb259WnZGRFqsjhI3PPpb9HoYZNTb_Q"

// Prioritas pembacaan konfigurasi Supabase:
// 1. local.properties (konfigurasi lokal jika ada)
// 2. gradle.properties (tersimpan di Git agar otomatis terbaca di semua device)
// 3. Fallback default
val supabaseUrl = localProperties.getProperty("SUPABASE_URL")
    ?: (project.findProperty("SUPABASE_URL") as? String)
    ?: supabaseDefaultUrl

val supabaseAnonKey = localProperties.getProperty("SUPABASE_ANON_KEY")
    ?: (project.findProperty("SUPABASE_ANON_KEY") as? String)
    ?: supabaseDefaultAnonKey

android {
    namespace = "com.kosin.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.kosin.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$supabaseAnonKey\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    // Compose Material 3
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui.text.google.fonts)
    implementation(libs.androidx.navigation.compose)

    // Hilt DI
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    // Supabase SDK
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.auth)
    implementation(libs.supabase.storage)
    implementation(libs.supabase.realtime)
    implementation(libs.ktor.client.cio)

    // Coroutines & Serialization
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    // Coil & OSMDroid
    implementation(libs.coil.compose)
    implementation(libs.osmdroid.android)

    // DataStore Preferences
    implementation(libs.androidx.datastore.preferences)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
