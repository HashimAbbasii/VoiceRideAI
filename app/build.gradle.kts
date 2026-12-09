plugins {
    id("com.android.application")
}

android {
    namespace = "com.voiceride.ai"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.voiceride.ai"
        minSdk = 29
        targetSdk = 37
        versionCode = 10
        versionName = "0.10-beta"
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
