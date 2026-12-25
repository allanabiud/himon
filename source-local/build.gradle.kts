plugins {
    alias(himonx.plugins.android.library)
    alias(himonx.plugins.spotless)

    alias(libs.plugins.metro)
}

android {
    namespace = "com.allanabiud.himon.local"
}

kotlin {
    compilerOptions {
        optIn.add("kotlinx.serialization.ExperimentalSerializationApi")
    }
}

dependencies {
    implementation(projects.extensionApi)
    implementation(projects.i18n)

    implementation(projects.core.archive)
    implementation(projects.core.common)
    implementation(projects.coreMetadata)
    implementation(projects.domain)

    implementation(libs.metro.runtime)

    implementation(libs.unifile)
    implementation(libs.bundles.serialization)

    implementation(libs.jsoup)
}
