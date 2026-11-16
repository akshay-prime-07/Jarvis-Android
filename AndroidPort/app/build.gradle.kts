import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val localProps = Properties()
val localPropsFile = rootProject.file("local.properties")
if (localPropsFile.exists()) localPropsFile.inputStream().use { localProps.load(it) }
val geminiKey = localProps.getProperty("GEMINI_API_KEY", System.getenv("GEMINI_API_KEY") ?: "")

android {
    namespace = "com.akshay.jarvis"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.akshay.jarvis"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1-android-starter"
        buildConfigField("String", "GEMINI_API_KEY", "\"${geminiKey.replace("\\", "\\\\").replace("\"", "\\\"")}\"")
        buildConfigField("String", "GEMINI_MODEL", "\"gemini-2.5-flash\"")
    }
    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
}
