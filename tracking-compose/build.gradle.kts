plugins {
    alias(libs.plugins.kommon.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.maniramezan.kommon.tracking.compose"
    buildFeatures {
        compose = true
    }
}

dependencies {
    api(project(":tracking"))
    api(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.runtime.retain)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.androidx.compose.foundation)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.robolectric)
}
