package com.allanabiud.himon.feature.common.utils

import com.allanabiud.himon.domain.migration.models.MigrationFlag
import com.allanabiud.himon.i18n.MR
import dev.icerock.moko.resources.StringResource

fun MigrationFlag.getLabel(): StringResource {
    return when (this) {
        MigrationFlag.ISSUE -> MR.strings.issues
        MigrationFlag.CATEGORY -> MR.strings.categories
        MigrationFlag.CUSTOM_COVER -> MR.strings.custom_cover
        MigrationFlag.NOTES -> MR.strings.action_notes
        MigrationFlag.REMOVE_DOWNLOAD -> MR.strings.delete_downloaded
    }
}
