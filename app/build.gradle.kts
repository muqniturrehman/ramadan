import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// ---- AdMob ids -------------------------------------------------------------
// Google's public TEST ids are used until real ids are supplied as Gradle
// properties (see gradle.properties). Never click your own live ads.
val testAppId = "ca-app-pub-3940256099942544~3347511713"
val testBannerId = "ca-app-pub-3940256099942544/9214589741"
val testInterstitialId = "ca-app-pub-3940256099942544/1033173712"
val admobAppId = (findProperty("ADMOB_APP_ID") as String?) ?: testAppId
val admobBannerId = (findProperty("ADMOB_BANNER_ID") as String?) ?: testBannerId
val admobInterstitialId = (findProperty("ADMOB_INTERSTITIAL_ID") as String?) ?: testInterstitialId
// Optional: a Facebook App ID lets "Instagram story" open the story editor directly (Meta requires one since 2023).
// Without it the image goes to Instagram's own share screen, where the user picks Story.
val facebookAppId = ((findProperty("FACEBOOK_APP_ID") as String?) ?: "").filter { it.isDigit() }

// ---- Groups (optional) ---------------------------------------------------------
// Private group leaderboards use Firebase (anonymous sign-in + Firestore). Put the google-services.json from
// your Firebase project in app/ (it is gitignored). Without it the app builds and works; groups are just hidden.
// The values are not secrets (Firebase says so), but this repository is public, so they stay out of git.
data class FirebaseConfig(val apiKey: String, val appId: String, val projectId: String)

val firebaseConfig: FirebaseConfig? = run {
    val f = file("google-services.json")
    if (!f.exists()) return@run null
    @Suppress("UNCHECKED_CAST")
    val json = groovy.json.JsonSlurper().parse(f) as Map<String, Any?>
    val projectId = (json["project_info"] as? Map<String, Any?>)?.get("project_id") as? String ?: return@run null
    val clients = (json["client"] as? List<Map<String, Any?>>).orEmpty()
    fun pkg(c: Map<String, Any?>) = ((c["client_info"] as? Map<String, Any?>)?.get("android_client_info") as? Map<String, Any?>)?.get("package_name")
    val client = clients.firstOrNull { pkg(it) == "com.ramadanrise.app" } ?: clients.firstOrNull() ?: return@run null
    val appId = (client["client_info"] as? Map<String, Any?>)?.get("mobilesdk_app_id") as? String ?: return@run null
    val apiKey = ((client["api_key"] as? List<Map<String, Any?>>)?.firstOrNull()?.get("current_key")) as? String ?: return@run null
    FirebaseConfig(apiKey, appId, projectId)
}

// ---- Release signing (optional) ----------------------------------------------
// Create keystore.properties in the project root (never commit it):
//   storeFile=C:/keys/ramadan-rise-upload.jks
//   storePassword=...
//   keyAlias=upload
//   keyPassword=...
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.ramadanrise.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.ramadanrise.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "2.0.0"

        manifestPlaceholders["admobAppId"] = admobAppId
        buildConfigField("String", "ADMOB_BANNER_ID", "\"$admobBannerId\"")
        buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"$admobInterstitialId\"")
        buildConfigField("boolean", "USING_TEST_ADS", (admobAppId == testAppId).toString())
        buildConfigField("String", "FACEBOOK_APP_ID", "\"$facebookAppId\"")
        buildConfigField("String", "FB_API_KEY", "\"${firebaseConfig?.apiKey ?: ""}\"")
        buildConfigField("String", "FB_APP_ID", "\"${firebaseConfig?.appId ?: ""}\"")
        buildConfigField("String", "FB_PROJECT_ID", "\"${firebaseConfig?.projectId ?: ""}\"")
    }

    signingConfigs {
        if (keystoreProps.isNotEmpty()) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-test"
            resValue("string", "app_name", "Ramadan Rise (test)")
            // Test builds always show Google's test ads, even when real ids are set,
            // so a live ad can never be shown (or clicked) on your own test phone.
            manifestPlaceholders["admobAppId"] = testAppId
            buildConfigField("String", "ADMOB_BANNER_ID", "\"$testBannerId\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"$testInterstitialId\"")
            buildConfigField("boolean", "USING_TEST_ADS", "true")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            resValue("string", "app_name", "Ramadan Rise")
            if (keystoreProps.isNotEmpty()) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        // The newer core-ktx / lifecycle releases need compileSdk 37 and AGP 9.1. Upgrade them
        // together with those, not one by one, so the build keeps working.
        disable += "GradleDependency"
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.isReturnDefaultValues = true
        unitTests.all {
            it.systemProperty("robolectric.graphicsMode", "NATIVE")
            it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")
            it.systemProperty("robolectric.dependency.repo.id", "google-maven-central")
            it.maxHeapSize = "3g"
        }
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // Versions are pinned to ones that work with compileSdk 36 and AGP 8.13 (see lint {} above).
    val composeBom = platform("androidx.compose:compose-bom:2026.06.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.18.0")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Prayer-time astronomy (MIT licence) - works fully offline.
    implementation("com.batoulapps.adhan:adhan:1.2.1")

    // Ads + consent (UK/EEA) - test ids until you add your own.
    implementation("com.google.android.gms:play-services-ads:25.6.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")

    // Private group leaderboards (only used when app/google-services.json is present).
    implementation(platform("com.google.firebase:firebase-bom:35.3.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")

    testImplementation("junit:junit:4.13.2")
    // Screenshot tests: render the real screens on the JVM (no emulator needed).
    testImplementation(composeBom)
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
