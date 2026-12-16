plugins {
    alias(libs.plugins.kommon.android.library)
}

android {
    namespace = "io.github.maniramezan.kommon.testing"
}

dependencies {
    // Test utilities are meant to be on a consumer's test classpath, so expose deps as api.
    api(project(":foundation"))
    api(project(":sync"))
    api(project(":authsession"))
    api(project(":analytics-core"))
    api(project(":tracking"))
    api(project(":remoteconfig"))
    api(project(":speech"))
    api(libs.kotlinx.coroutines.test)
    api(libs.mockk)
    api(libs.turbine)
    api(libs.junit)
    api(libs.testcommons.core)

    testImplementation(libs.kotlin.test.junit)
}
