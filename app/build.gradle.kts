plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.iot.lux"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.iot.lux"
        minSdk = 33
        targetSdk = 36
        versionCode = 1
        versionName = "50.01 Torchwood corp"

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

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    // === Базові бібліотеки (з Version Catalog) ===
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.lifecycle.livedata.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)

    // === Material 3 (Явна версія 1.12.0 для гарантії) ===
    implementation("com.google.android.material:material:1.12.0")

    // === Додаткові корисні бібліотеки ===
    implementation("androidx.fragment:fragment-ktx:1.6.2") // Трохи новіша версія
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2") // Для lifecycleScope

    // Меню для FAB (Speed Dial)
    implementation("com.leinardi.android:speed-dial:3.3.0")

    // === Для 3D Каруселі ефектів ===
    implementation("androidx.viewpager2:viewpager2:1.1.0") // Оновлена стабільна версія

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")


}