import app.himon.gradle.extensions.alias
import app.himon.gradle.extensions.himonx
import app.himon.gradle.extensions.libs
import app.himon.gradle.extensions.plugins
import org.gradle.api.Plugin
import org.gradle.api.Project

@Suppress("UNUSED")
class PluginAndroidApplication : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        plugins {
            alias(libs.plugins.android.application)
            alias(himonx.plugins.android.base)
        }
    }
}
