plugins {
    id("com.android.application")
}

android {
    namespace = "clowk.onebillion.example"
    compileSdk = 36

    defaultConfig {
        applicationId = "clowk.onebillion.example"
        minSdk = 24
        targetSdk = 36
    }
}

dependencies {
    implementation(project(":push"))
    implementation("androidx.activity:activity-ktx:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
}
