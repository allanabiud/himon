package com.allanabiud.himon.ui.reader.setting

import androidx.compose.ui.graphics.vector.ImageVector
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.icons.materialsymbols.MaterialSymbols
import com.allanabiud.himon.icons.materialsymbols.rounded.ViewQuilt
import dev.icerock.moko.resources.StringResource

/**
 * How an issue is read, which the reader's bar switches between. Each of them but [PANELS] covers a few
 * [ReadingMode]s.
 */
enum class ReaderMode(val titleRes: StringResource) {
    PAGES(MR.strings.reader_mode_pages),
    PANELS(MR.strings.reader_mode_panels),
    SCROLL(MR.strings.reader_mode_scroll),
    ;

    /** Where [paged] is the mode that pages turn in. */
    fun icon(paged: ReadingMode): ImageVector = when (this) {
        PAGES -> paged.icon
        PANELS -> MaterialSymbols.Rounded.ViewQuilt
        SCROLL -> ReadingMode.WEBTOON.icon
    }

    companion object {
        /** [PANELS] needs the models it finds panels with. */
        fun available(hasModels: Boolean): List<ReaderMode> = entries.filter { hasModels || it != PANELS }
    }
}
