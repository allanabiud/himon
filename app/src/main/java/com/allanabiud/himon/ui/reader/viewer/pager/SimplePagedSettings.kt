package com.allanabiud.himon.ui.reader.viewer.pager

import com.allanabiud.himon.ui.reader.setting.ReaderPreferences
import com.allanabiud.himon.ui.reader.viewer.DualPageSettings

/**
 * Settings only the pager viewers use, all of them part of what the pages are made with.
 */
data class SimplePagedSettings(
    val pagePairs: ReaderPreferences.PagePairs,
    override val dualPageSplit: Boolean,
    override val dualPageInvert: Boolean,
    override val dualPageRotateToFit: Boolean,
    override val dualPageRotateToFitInvert: Boolean,
) : DualPageSettings
