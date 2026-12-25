plugins {
    alias(himonx.plugins.android.library)
    alias(himonx.plugins.spotless)

    `maven-publish`
}

android {
    namespace = "com.allanabiud.himon.source"

    defaultConfig {
        consumerProguardFiles("consumer-proguard.pro")
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

dependencies {
    api(libs.okhttp.core)

    testImplementation(libs.bundles.test)
    testImplementation(libs.kotlinx.coroutines.core)
    testRuntimeOnly(libs.junit.platform.launcher)
}

publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = "com.allanabiud.himon"
            artifactId = "extension-api"
            // The same number as ExtensionApi.VERSION
            version = "2"

            afterEvaluate { from(components["release"]) }
        }
    }
    repositories {
        maven {
            name = "extensions"
            url = uri(layout.settingsDirectory.dir("../himon-extensions/maven"))
        }
    }
}
