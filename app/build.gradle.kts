plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.kimbo.buddy"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kimbo.buddy"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1-stage1"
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
    testImplementation("junit:junit:4.13.2")
}
