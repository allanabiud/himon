plugins {
    alias(himonx.plugins.android.library)
    alias(himonx.plugins.spotless)

    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "app.himon.core.archive"
}

dependencies {
    implementation(libs.jsoup)
    implementation(libs.archive)
    implementation(libs.unifile)
}
