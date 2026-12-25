import com.allanabiud.himon.gradle.configurations.configureKotlin
import com.allanabiud.himon.gradle.extensions.android
import com.allanabiud.himon.gradle.extensions.configureTest
import com.allanabiud.himon.gradle.extensions.coreLibraryDesugaring
import com.allanabiud.himon.gradle.extensions.himonx
import com.allanabiud.himon.gradle.extensions.libs
import com.allanabiud.himon.gradle.extensions.release
import com.android.build.api.dsl.ApplicationDefaultConfig
import com.android.build.api.dsl.CommonExtension
import com.android.build.api.dsl.CompileOptions
import com.android.build.api.dsl.DefaultConfig
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

@Suppress("UNUSED")
class PluginAndroidBase : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        configureKotlin()
        configureTest()

        android {
            defaultConfig {
                minSdk = himonx.versions.android.sdk.min.get().toInt()
                if (this is ApplicationDefaultConfig) {
                    targetSdk = himonx.versions.android.sdk.target.get().toInt()
                }

                ndkVersion = himonx.versions.android.ndk.get()
            }

            compileSdk {
                version = release(himonx.versions.android.sdk.compile)
            }

            compileOptions {
                isCoreLibraryDesugaringEnabled = true
            }
        }

        dependencies {
            coreLibraryDesugaring(libs.android.desugar)
        }
    }
}

private fun CommonExtension.defaultConfig(block: DefaultConfig.() -> Unit) {
    defaultConfig.apply(block)
}

private fun CommonExtension.compileOptions(block: CompileOptions.() -> Unit) {
    compileOptions.apply(block)
}
