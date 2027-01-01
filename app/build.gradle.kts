plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android { namespace="com.bashkastudio.nobel"; compileSdk=35
 defaultConfig { applicationId="com.bashkastudio.nobel"; minSdk=26; targetSdk=35; versionCode=21; versionName="2.1" }
 compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget="17" } }
