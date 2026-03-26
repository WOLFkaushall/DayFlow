plugins {
    alias(libs.plugins.android.application)
    // This plugin is required for Firebase to work
    id("com.google.gms.google-services")
}

android {
    signingConfigs {
        create("release") {
            storeFile = file("K:\\My Files\\NGP Project Traker app\\App Build\\DayFlow_2026New")
            storePassword = "wolf@1234"
            keyAlias = "key0"
        }
    }
    namespace = "com.example.dayflow"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.focusquest"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        signingConfig = signingConfigs.getByName("release")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    // --- Firebase Setup ---
    // The BoM allows you to use Firebase libraries without specifying versions
    implementation(platform("com.google.firebase:firebase-bom:32.7.1"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-database") // Version handled by BoM
    implementation("com.google.android.gms:play-services-auth:20.7.0")

    // --- Location & Maps ---
    implementation("com.google.android.gms:play-services-location:21.0.1")
    implementation("org.osmdroid:osmdroid-android:6.1.18")

    // --- UI & Material Design ---
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.10.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.recyclerview:recyclerview:1.3.2") // Added for Leaderboard/Quests
    implementation("androidx.cardview:cardview:1.0.0")       // Added for UI styling

    // --- JSON Parsing ---
    implementation("com.google.code.gson:gson:2.10.1")

    // --- Testing ---
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}