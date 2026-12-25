plugins {
    alias(himonx.plugins.android.library)
    alias(himonx.plugins.compose)

    alias(himonx.plugins.spotless)

    alias(libs.plugins.valkyrie)
}

android {
    namespace = "com.allanabiud.himon.icons.simpleicons"
}

spotless {
    format("svg") {
        target("src/**/*.svg")
        trimTrailingWhitespace()
        endWithNewline()
    }
}

valkyrie {
    packageName = "com.allanabiud.himon.icons.simpleicons"
    generateAtSync = true

    imageVector {
        suppressUnusedReceiverWarning = true
    }

    iconPack {
        name = "SimpleIcons"
        targetSourceSet = "main"
    }
}

dependencies {
    api(libs.androidx.compose.ui)
}
