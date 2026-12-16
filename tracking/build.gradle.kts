plugins {
    alias(libs.plugins.kommon.android.library)
}

android {
    namespace = "io.github.maniramezan.kommon.tracking"
}

dependencies {
    api(project(":foundation"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
}
