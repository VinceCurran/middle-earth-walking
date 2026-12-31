import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.vincecurran.middleearthwalking"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "com.vincecurran.middleearthwalking"
        minSdk = 28
        targetSdk = 37
        versionCode = 13
        versionName = "0.10.1"

        // The Firebase project that fellowships use. Without this file, the app is built without them.
        val firebase = Properties().apply {
            val file = rootProject.file("firebase.properties")
            if (file.exists()) file.inputStream().use(::load) else logger.warn("No firebase.properties: building without fellowships")
        }
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${firebase.getProperty("projectId", "")}\"")
        buildConfigField("String", "FIREBASE_API_KEY", "\"${firebase.getProperty("apiKey", "")}\"")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":journey"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.health.connect)
    implementation(libs.androidx.work)
    testImplementation(libs.junit)
    // Android's own org.json is only a stub in unit tests.
    testImplementation(libs.json)
}

tasks.withType<Test>().configureEach {
    // The fellowship tests run only while the Firebase emulators are up, so run them again when that or the rules change.
    inputs.property("emulators", providers.environmentVariable("FIRESTORE_EMULATOR_HOST").orElse(""))
    inputs.file(rootProject.file("firestore.rules"))
}
