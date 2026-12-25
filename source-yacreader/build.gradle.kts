plugins {
    alias(himonx.plugins.android.library)
    alias(himonx.plugins.spotless)

    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.allanabiud.himon.yacreader"
}

dependencies {
    implementation(projects.sourceApi)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.bundles.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test>().configureEach {
    // Runs YacReaderServerTest against a real server
    environment("YACREADER_URL", providers.gradleProperty("yacreader.url").getOrElse(""))
}
