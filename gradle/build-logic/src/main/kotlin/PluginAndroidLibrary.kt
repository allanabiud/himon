import com.allanabiud.himon.gradle.extensions.alias
import com.allanabiud.himon.gradle.extensions.himonx
import com.allanabiud.himon.gradle.extensions.libs
import com.allanabiud.himon.gradle.extensions.plugins
import org.gradle.api.Plugin
import org.gradle.api.Project

@Suppress("UNUSED")
class PluginAndroidLibrary : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        plugins {
            alias(libs.plugins.android.library)
            alias(himonx.plugins.android.base)
        }
    }
}
