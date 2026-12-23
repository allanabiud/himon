import app.himon.gradle.extensions.alias
import app.himon.gradle.extensions.libs
import app.himon.gradle.extensions.mihonx
import app.himon.gradle.extensions.plugins
import org.gradle.api.Plugin
import org.gradle.api.Project

@Suppress("UNUSED")
class PluginAndroidLibrary : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        plugins {
            alias(libs.plugins.android.library)
            alias(mihonx.plugins.android.base)
        }
    }
}
