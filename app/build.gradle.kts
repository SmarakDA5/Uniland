plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.smarak.uniland"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.smarak.uniland"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    buildFeatures {
        compose = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(project(":core:common"))
    implementation(project(":core:communication"))
    implementation(project(":core:datastore"))
    implementation(project(":core:design"))
    implementation(project(":core:permissions"))
    implementation(project(":core:rust"))
    implementation(project(":feature:overlay"))
    implementation(project(":feature:media"))
    implementation(project(":feature:notifications"))
    implementation(project(":feature:calls"))
    implementation(project(":feature:dragdrop"))
    implementation(project(":feature:settings"))
}
