plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.smarak.uniland.feature.calls"
    compileSdk = 36

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(project(":core:common"))
    implementation(project(":core:communication"))
    implementation(project(":feature:notifications"))
}
