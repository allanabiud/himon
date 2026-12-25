package com.allanabiud.himon.ui.reader.loader

import com.allanabiud.himon.core.archive.EpubReader
import com.allanabiud.himon.data.page.Page
import com.allanabiud.himon.ui.reader.model.ReaderPage

/**
 * Loader used to load an issue from a .epub file.
 */
internal class EpubPageLoader(private val reader: EpubReader) : PageLoader() {

    override var isLocal: Boolean = true

    override suspend fun getPages(): List<ReaderPage> {
        return reader.getImagesFromPages().mapIndexed { i, path ->
            ReaderPage(i).apply {
                stream = { reader.getInputStream(path)!! }
                status = Page.State.Ready
            }
        }
    }

    override suspend fun loadPage(page: ReaderPage) {
        check(!isRecycled)
    }

    override fun recycle() {
        super.recycle()
        reader.close()
    }
}
