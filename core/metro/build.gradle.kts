plugins {
    alias(himonx.plugins.android.library)
    alias(himonx.plugins.spotless)

    alias(libs.plugins.metro)
}

android {
    namespace = "com.allanabiud.himon.core.metro"
}

dependencies {
    implementation(libs.metro.runtime)
}
