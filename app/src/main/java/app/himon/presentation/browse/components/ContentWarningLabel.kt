package app.himon.presentation.browse.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import app.himon.domain.extension.model.ContentWarning
import app.himon.i18n.MR
import dev.icerock.moko.resources.StringResource

internal data class ContentWarningLabel(
    val title: StringResource,
    val description: StringResource,
    val color: Color,
)

internal val ContentWarning.label: ContentWarningLabel?
    @Composable
    @ReadOnlyComposable
    get() = when (this) {
        ContentWarning.SAFE -> null
        ContentWarning.MIXED -> ContentWarningLabel(
            title = MR.strings.ext_content_warning_mixed,
            description = MR.strings.ext_content_warning_mixed_description,
            color = MaterialTheme.colorScheme.primary,
        )
        ContentWarning.NSFW -> ContentWarningLabel(
            title = MR.strings.ext_content_warning_nsfw,
            description = MR.strings.ext_content_warning_nsfw_description,
            color = MaterialTheme.colorScheme.error,
        )
    }
