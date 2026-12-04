plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.rig.ladder"
    compileSdk = 34
    defaultConfig { applicationId = "com.rig.ladder"; minSdk = 26; targetSdk = 34; versionCode = 1; versionName = "1.0" }
    signingConfigs { getByName("debug") { storeFile = file("ladder.keystore"); storePassword = "ladder123"; keyAlias = "ladder"; keyPassword = "ladder123" } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
