plugins {
    alias(himonx.plugins.android.library)
    alias(himonx.plugins.spotless)

    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.allanabiud.himon.core.metadata"
}

dependencies {
    implementation(projects.extensionApi)

    implementation(libs.bundles.serialization)
}
