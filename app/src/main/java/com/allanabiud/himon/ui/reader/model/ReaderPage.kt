package com.allanabiud.himon.ui.reader.model

import com.allanabiud.himon.data.page.Page
import java.io.InputStream

open class ReaderPage(
    index: Int,
    imageUrl: String? = null,
    var stream: (() -> InputStream)? = null,
) : Page(index, imageUrl) {

    open lateinit var issue: ReaderIssue

    /** Set by a viewer before the download; filled during [Page.State.DownloadImage]. */
    @Volatile
    var downloadStream: DownloadStream? = null
}
