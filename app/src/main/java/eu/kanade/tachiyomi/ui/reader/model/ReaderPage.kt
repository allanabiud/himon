package eu.kanade.tachiyomi.ui.reader.model

import eu.kanade.tachiyomi.data.page.Page
import java.io.InputStream

open class ReaderPage(
    index: Int,
    imageUrl: String? = null,
    var stream: (() -> InputStream)? = null,
) : Page(index, imageUrl) {

    open lateinit var chapter: ReaderChapter

    /** Set by a viewer before the download; filled during [Page.State.DownloadImage]. */
    @Volatile
    var downloadStream: DownloadStream? = null
}
