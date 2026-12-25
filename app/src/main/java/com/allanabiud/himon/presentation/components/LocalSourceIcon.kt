package com.allanabiud.himon.presentation.components

import androidx.compose.ui.graphics.vector.ImageVector
import com.allanabiud.himon.domain.source.model.LocalSourceIcon
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.AutoStories
import com.allanabiud.himon.icons.materialsymbols.rounded.Book
import com.allanabiud.himon.icons.materialsymbols.rounded.CollectionsBookmark
import com.allanabiud.himon.icons.materialsymbols.rounded.Folder
import com.allanabiud.himon.icons.materialsymbols.rounded.HardDrive
import com.allanabiud.himon.icons.materialsymbols.rounded.Inventory2
import com.allanabiud.himon.icons.materialsymbols.rounded.LocalLibrary
import com.allanabiud.himon.icons.materialsymbols.rounded.SdCard
import com.allanabiud.himon.icons.materialsymbols.rounded.Shelves
import com.allanabiud.himon.icons.materialsymbols.rounded.Star
import com.allanabiud.himon.local.LocalSource
import com.allanabiud.himon.source.Source
import dev.icerock.moko.resources.StringResource

val LocalSourceIcon.imageVector: ImageVector
    get() = when (this) {
        LocalSourceIcon.FOLDER -> MaterialSymbols.Rounded.Folder
        LocalSourceIcon.SD_CARD -> MaterialSymbols.Rounded.SdCard
        LocalSourceIcon.HARD_DRIVE -> MaterialSymbols.Rounded.HardDrive
        LocalSourceIcon.BOX -> MaterialSymbols.Rounded.Inventory2
        LocalSourceIcon.SHELVES -> MaterialSymbols.Rounded.Shelves
        LocalSourceIcon.BOOK -> MaterialSymbols.Rounded.Book
        LocalSourceIcon.OPEN_BOOK -> MaterialSymbols.Rounded.AutoStories
        LocalSourceIcon.COLLECTION -> MaterialSymbols.Rounded.CollectionsBookmark
        LocalSourceIcon.READER -> MaterialSymbols.Rounded.LocalLibrary
        LocalSourceIcon.STAR -> MaterialSymbols.Rounded.Star
    }

val LocalSourceIcon.labelRes: StringResource
    get() = when (this) {
        LocalSourceIcon.FOLDER -> MR.strings.source_icon_folder
        LocalSourceIcon.SD_CARD -> MR.strings.source_icon_sd_card
        LocalSourceIcon.HARD_DRIVE -> MR.strings.source_icon_hard_drive
        LocalSourceIcon.BOX -> MR.strings.source_icon_box
        LocalSourceIcon.SHELVES -> MR.strings.source_icon_shelves
        LocalSourceIcon.BOOK -> MR.strings.source_icon_book
        LocalSourceIcon.OPEN_BOOK -> MR.strings.source_icon_open_book
        LocalSourceIcon.COLLECTION -> MR.strings.source_icon_collection
        LocalSourceIcon.READER -> MR.strings.source_icon_reader
        LocalSourceIcon.STAR -> MR.strings.source_icon_star
    }

/** The icon chosen for a local source, where others have none. */
val Source.localIcon: LocalSourceIcon
    get() = (this as? LocalSource)?.icon ?: LocalSourceIcon.FOLDER
