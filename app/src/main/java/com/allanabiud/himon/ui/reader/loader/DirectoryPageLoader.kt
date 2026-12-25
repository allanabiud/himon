package com.allanabiud.himon.ui.reader.loader

import com.allanabiud.himon.core.common.util.system.ImageUtil
import com.allanabiud.himon.data.page.Page
import com.allanabiud.himon.ui.reader.model.ReaderPage
import com.allanabiud.himon.util.lang.compareToCaseInsensitiveNaturalOrder
import com.hippo.unifile.UniFile

/**
 * Loader used to load an issue from a directory given on [file].
 */
internal class DirectoryPageLoader(val file: UniFile) : PageLoader() {

    override var isLocal: Boolean = true

    override suspend fun getPages(): List<ReaderPage> {
        return file.listFiles()
            ?.filter { !it.isDirectory && ImageUtil.isImage(it.name) { it.openInputStream() } }
            ?.sortedWith { f1, f2 -> f1.name.orEmpty().compareToCaseInsensitiveNaturalOrder(f2.name.orEmpty()) }
            ?.mapIndexed { i, file ->
                val streamFn = { file.openInputStream() }
                ReaderPage(i).apply {
                    stream = streamFn
                    status = Page.State.Ready
                }
            }
            .orEmpty()
    }
}
