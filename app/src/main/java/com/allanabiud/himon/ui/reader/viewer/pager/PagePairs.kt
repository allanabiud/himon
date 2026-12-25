package com.allanabiud.himon.ui.reader.viewer.pager

import com.allanabiud.himon.ui.reader.model.PagePair
import com.allanabiud.himon.ui.reader.model.ReaderPage

/**
 * [items], in reading order, with pages of the same issue put together two by two like in a printed comic. The cover
 * and the pages that [standAlone], such as wide ones, aren't paired.
 */
fun pairPages(items: List<Any>, standAlone: (ReaderPage) -> Boolean): List<Any> = buildList {
    var index = 0
    while (index < items.size) {
        val item = items[index]
        val next = items.getOrNull(index + 1)
        if (item is ReaderPage && next is ReaderPage && item.issue === next.issue &&
            item.index != 0 && !standAlone(item) && !standAlone(next)
        ) {
            add(PagePair(item, next))
            index += 2
        } else {
            add(item)
            index++
        }
    }
}
