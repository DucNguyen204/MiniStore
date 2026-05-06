plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.example.ministore"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.ministore"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
    implementation(libs.cardview)
    
    // ViewPager2 for banner
    implementation("androidx.viewpager2:viewpager2:1.1.0")

    // Lifecycle/LiveData
    implementation(libs.lifecycle.livedata)
    implementation(libs.lifecycle.runtime)

    // Room
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)
    
    // Glide for image loading
    implementation("com.github.bumptech.glide:glide:4.16.0")
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")
    
    // MPAndroidChart for statistics charts
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")
    
    // OkHttp for backend API calls (VNPay integration)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    
    // Firebase BOM - quản lý version tự động
    implementation(platform("com.google.firebase:firebase-bom:34.6.0"))
    
    // Firebase Analytics
    implementation("com.google.firebase:firebase-analytics")
    
    // Firebase Firestore (database)
    implementation("com.google.firebase:firebase-firestore")
    

    
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}