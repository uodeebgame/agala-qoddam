import com.github.triplet.gradle.androidpublisher.ReleaseStatus
import com.github.triplet.gradle.androidpublisher.ResolutionStrategy
import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
  alias(libs.plugins.triplet.play)
}

// AdMob ids: Google's test ids in debug, the live ids in release.
// The live ids can be overridden with -PADMOB_PROD_* gradle properties.
val admobTestAppId = "ca-app-pub-3940256099942544~3347511713"
val admobTestRewardedId = "ca-app-pub-3940256099942544/5224354917"
val admobTestInterstitialId = "ca-app-pub-3940256099942544/1033173712"
val admobTestBannerId = "ca-app-pub-3940256099942544/9214589741"

val admobProdAppId = (findProperty("ADMOB_PROD_APP_ID") as String?) ?: "ca-app-pub-4489770480754566~2448078556"
val admobProdRewardedId = (findProperty("ADMOB_PROD_REWARDED_ID") as String?) ?: "ca-app-pub-4489770480754566/7135833415"
val admobProdInterstitialId = (findProperty("ADMOB_PROD_INTERSTITIAL_ID") as String?) ?: "ca-app-pub-4489770480754566/5180908865"
val admobProdBannerId = (findProperty("ADMOB_PROD_BANNER_ID") as String?) ?: "ca-app-pub-4489770480754566/8826967843"

android {
  namespace = "com.egyphs.agalaqoddam"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.egyphs.agalaqoddam"
    minSdk = 24
    targetSdk = 36
    versionCode = providers.environmentVariable("PLAY_VERSION_CODE").orNull?.let { raw ->
      requireNotNull(raw.toIntOrNull()?.takeIf { it in 1..2_100_000_000 }) {
        "PLAY_VERSION_CODE must be a positive integer no higher than 2100000000"
      }
    } ?: 3
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    buildConfigField("String", "ADMOB_TEST_APP_ID", "\"$admobTestAppId\"")
    buildConfigField("String", "ADMOB_TEST_REWARDED_ID", "\"$admobTestRewardedId\"")
    buildConfigField("String", "ADMOB_TEST_INTERSTITIAL_ID", "\"$admobTestInterstitialId\"")
    buildConfigField("String", "ADMOB_TEST_BANNER_ID", "\"$admobTestBannerId\"")
    buildConfigField("String", "ADMOB_PROD_APP_ID", "\"$admobProdAppId\"")
    buildConfigField("String", "ADMOB_PROD_REWARDED_ID", "\"$admobProdRewardedId\"")
    buildConfigField("String", "ADMOB_PROD_INTERSTITIAL_ID", "\"$admobProdInterstitialId\"")
    buildConfigField("String", "ADMOB_PROD_BANNER_ID", "\"$admobProdBannerId\"")
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = providers.environmentVariable("KEY_ALIAS").orElse("upload").get()
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      // R8 must run on release: Android vitals flagged this app for 0% obfuscation
      // with minifyEnabled = false (total uncompressed DEX 53.7 MB).
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      // The build-only CI check produces an unsigned AAB. AI Studio signing stays unchanged.
      signingConfig = if (providers.environmentVariable("CI_UNSIGNED_AAB").orNull == "1") {
        null
      } else {
        signingConfigs.getByName("release")
      }
      buildConfigField("boolean", "IS_PRODUCTION", "true")
      manifestPlaceholders["admobAppId"] = admobProdAppId
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
      buildConfigField("boolean", "IS_PRODUCTION", "false")
      manifestPlaceholders["admobAppId"] = admobTestAppId
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

play {
  track.set("internal")
  defaultToAppBundles.set(true)
  useApplicationDefaultCredentials.set(true)
  releaseStatus.set(ReleaseStatus.DRAFT)
  resolutionStrategy.set(ResolutionStrategy.FAIL)
}

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  // Forces androidx.fragment up from the transitive 1.1.0 that Play flags as outdated.
  implementation(libs.androidx.fragment)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  implementation(libs.firebase.analytics)
  implementation(libs.play.services.ads)
  implementation(libs.billing.ktx)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
