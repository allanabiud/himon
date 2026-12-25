package com.allanabiud.himon.ui.reader.loader

import com.allanabiud.himon.core.archive.ArchiveReader
import com.allanabiud.himon.core.common.util.system.ImageUtil
import com.allanabiud.himon.data.page.Page
import com.allanabiud.himon.ui.reader.model.ReaderPage
import com.allanabiud.himon.util.lang.compareToCaseInsensitiveNaturalOrder

/**
 * Loader used to load an issue from an archive file.
 */
internal class ArchivePageLoader(private val reader: ArchiveReader) : PageLoader() {
    override var isLocal: Boolean = true

    override suspend fun getPages(): List<ReaderPage> = reader.useEntries { entries ->
        entries
            .filter { it.isFile && ImageUtil.isImage(it.name) { reader.getInputStream(it.name)!! } }
            .sortedWith { f1, f2 -> f1.name.compareToCaseInsensitiveNaturalOrder(f2.name) }
            .mapIndexed { i, entry ->
                ReaderPage(i).apply {
                    stream = { reader.getInputStream(entry.name)!! }
                    status = Page.State.Ready
                }
            }
            .toList()
    }

    override suspend fun loadPage(page: ReaderPage) {
        check(!isRecycled)
    }

    override fun recycle() {
        super.recycle()
        reader.close()
    }
}
