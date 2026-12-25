package com.allanabiud.himon.presentation.components

import androidx.compose.ui.graphics.vector.ImageVector
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.custommaterialsymbols.CustomMaterialSymbols
import com.allanabiud.himon.icons.custommaterialsymbols.rounded.Yacreader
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
import com.allanabiud.himon.icons.materialsymbols.rounded.Storage
import com.allanabiud.himon.source.SourceSymbol
import dev.icerock.moko.resources.StringResource

val SourceSymbol.imageVector: ImageVector
    get() = when (this) {
        SourceSymbol.FOLDER -> MaterialSymbols.Rounded.Folder
        SourceSymbol.SD_CARD -> MaterialSymbols.Rounded.SdCard
        SourceSymbol.HARD_DRIVE -> MaterialSymbols.Rounded.HardDrive
        SourceSymbol.BOX -> MaterialSymbols.Rounded.Inventory2
        SourceSymbol.SHELVES -> MaterialSymbols.Rounded.Shelves
        SourceSymbol.BOOK -> MaterialSymbols.Rounded.Book
        SourceSymbol.OPEN_BOOK -> MaterialSymbols.Rounded.AutoStories
        SourceSymbol.COLLECTION -> MaterialSymbols.Rounded.CollectionsBookmark
        SourceSymbol.READER -> MaterialSymbols.Rounded.LocalLibrary
        SourceSymbol.STAR -> MaterialSymbols.Rounded.Star
        SourceSymbol.SERVER -> MaterialSymbols.Rounded.Storage
        SourceSymbol.YACREADER -> CustomMaterialSymbols.Rounded.Yacreader
    }

val SourceSymbol.labelRes: StringResource
    get() = when (this) {
        SourceSymbol.FOLDER -> MR.strings.source_icon_folder
        SourceSymbol.SD_CARD -> MR.strings.source_icon_sd_card
        SourceSymbol.HARD_DRIVE -> MR.strings.source_icon_hard_drive
        SourceSymbol.BOX -> MR.strings.source_icon_box
        SourceSymbol.SHELVES -> MR.strings.source_icon_shelves
        SourceSymbol.BOOK -> MR.strings.source_icon_book
        SourceSymbol.OPEN_BOOK -> MR.strings.source_icon_open_book
        SourceSymbol.COLLECTION -> MR.strings.source_icon_collection
        SourceSymbol.READER -> MR.strings.source_icon_reader
        SourceSymbol.STAR -> MR.strings.source_icon_star
        SourceSymbol.SERVER -> MR.strings.source_icon_server
        SourceSymbol.YACREADER -> MR.strings.source_icon_yacreader
    }
