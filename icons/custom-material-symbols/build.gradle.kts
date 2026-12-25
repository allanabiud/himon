plugins {
    alias(himonx.plugins.android.library)
    alias(himonx.plugins.compose)

    alias(himonx.plugins.spotless)

    alias(libs.plugins.valkyrie)
}

android {
    namespace = "com.allanabiud.himon.icons.custommaterialsymbols"
}

spotless {
    format("svg") {
        target("src/**/*.svg")
        trimTrailingWhitespace()
        endWithNewline()
    }
}

valkyrie {
    packageName = "com.allanabiud.himon.icons.custommaterialsymbols"
    generateAtSync = true

    imageVector {
        suppressUnusedReceiverWarning = true
    }

    iconPack {
        name = "CustomMaterialSymbols"
        targetSourceSet = "main"

        nested {
            name = "Rounded"
            sourceFolder = "rounded"
            autoMirror = false
        }
    }
}

dependencies {
    api(libs.androidx.compose.ui)
}
