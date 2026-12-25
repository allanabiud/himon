package com.allanabiud.himon.ui.reader.viewer.webtoon

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.allanabiud.himon.ui.reader.model.ReaderIssue
import com.allanabiud.himon.ui.reader.model.ViewerIssues
import com.allanabiud.himon.ui.reader.viewer.viewerItems

/**
 * Items of a webtoon viewer, where [ViewerIssues] updates are posted.
 */
class WebtoonItems {

    /**
     * List of currently set items.
     */
    var items: List<Any> by mutableStateOf(emptyList())
        private set

    var currentIssue: ReaderIssue? = null
        private set

    /**
     * Updates the items with the given [issues]. It handles setting a few pages of the
     * next/previous issue to allow seamless transitions.
     */
    fun setIssues(issues: ViewerIssues, forceTransition: Boolean) {
        currentIssue = issues.currIssue
        items = viewerItems(issues, forceTransition)
    }
}
