plugins {
    alias(himonx.plugins.android.library)
    alias(himonx.plugins.compose)
    alias(himonx.plugins.spotless)

    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.allanabiud.himon.core.navigation"
}

dependencies {
    implementation(projects.presentationCore)
    implementation(libs.bundles.androidx.navigation3)

    api(libs.composeMaterialMotion)
    api(libs.androidx.compose.ui)
}
