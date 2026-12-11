plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.android_pomodoro"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.android_pomodoro"
        minSdk = 33
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.recyclerview)

    implementation(libs.androidx.room.runtime)
    annotationProcessor(libs.androidx.room.compiler)
}
