plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
    alias(libs.plugins.navigation.safeargs)
}

// Without the Firebase config file the app still builds and runs on the bundled catalog.
if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
    apply(plugin = libs.plugins.crashlytics.get().pluginId)
}

// Debug builds only ever request Google's test units: tapping a live ad can get the account banned.
val testUnits = mapOf(
    "BANNER" to "ca-app-pub-3940256099942544/9214589741",
    "NATIVE" to "ca-app-pub-3940256099942544/2247696110",
    "APP_OPEN" to "ca-app-pub-3940256099942544/9257395921",
    "REWARDED" to "ca-app-pub-3940256099942544/5224354917",
    "INTERSTITIAL" to "ca-app-pub-3940256099942544/1033173712",
    "REWARDED_INTERSTITIAL" to "ca-app-pub-3940256099942544/5354046379",
)

// An empty unit turns its format off in release; a test unit must never ship.
val liveUnits = mapOf(
    "BANNER" to "ca-app-pub-4945756407745123/5848173029",
    "NATIVE" to "ca-app-pub-4945756407745123/5656601337",
    "APP_OPEN" to "ca-app-pub-4945756407745123/6827725541",
    "REWARDED" to "ca-app-pub-4945756407745123/1908928013",
    "INTERSTITIAL" to "ca-app-pub-4945756407745123/1836262474",
    "REWARDED_INTERSTITIAL" to "",
)

android {
    namespace = "com.ls.entertainment.puzzleidol"
    // Lets Android 13+ offer a language of its own for this app.
    androidResources { generateLocaleConfig = true }
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.ls.entertainment.puzzleidol"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "com.ls.entertainment.puzzleidol.HiltTestRunner"

        val admobAppId = "ca-app-pub-4945756407745123~7280160841"
        manifestPlaceholders["admobAppId"] = admobAppId
        buildConfigField("String", "ADMOB_APP_ID", "\"$admobAppId\"")
    }

    buildTypes {
        debug {
            testUnits.forEach { (name, id) -> buildConfigField("String", "AD_$name", "\"$id\"") }
        }
        release {
            liveUnits.forEach { (name, id) -> buildConfigField("String", "AD_$name", "\"$id\"") }
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
        animationsDisabled = true
    }
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.splashscreen)
    implementation(libs.androidx.navigation.fragment)
    implementation(libs.androidx.navigation.ui)
    implementation(libs.material)
    implementation(libs.admob)
    implementation(libs.ump)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.room.runtime)
    implementation(libs.sqlite.bundled)
    ksp(libs.room.compiler)

    implementation(libs.coil)
    implementation(libs.coil.okhttp)
    implementation(libs.serialization.json)
    implementation(libs.coroutines.android)
    implementation(libs.coroutines.playServices)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.config)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)

    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.coroutines.test)
    androidTestImplementation(libs.hilt.testing)
    kspAndroidTest(libs.hilt.compiler)
}
