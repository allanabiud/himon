package com.allanabiud.himon.ui.reader.model

import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.domain.issue.model.Issue
import com.allanabiud.himon.ui.reader.loader.PageLoader
import kotlinx.coroutines.flow.MutableStateFlow

data class ReaderIssue(private val loadedIssue: Issue) {

    /**
     * The issue as it currently stands, which drifts from [loadedIssue] as the reader records
     * progress against it. Equality stays on the issue it was loaded with, so an issue held by
     * the viewers keeps comparing equal to itself while being read.
     */
    var issue: Issue = loadedIssue
        private set

    val stateFlow = MutableStateFlow<State>(State.Wait)
    var state: State
        get() = stateFlow.value
        set(value) {
            stateFlow.value = value
        }

    val pages: List<ReaderPage>?
        get() = (state as? State.Loaded)?.pages

    var pageLoader: PageLoader? = null

    var requestedPage: Int = 0

    private var references = 0

    fun update(transform: (Issue) -> Issue) {
        issue = transform(issue)
    }

    fun ref() {
        references++
    }

    fun unref() {
        references--
        if (references == 0) {
            if (pageLoader != null) {
                logcat { "Recycling issue ${issue.name}" }
            }
            pageLoader?.recycle()
            pageLoader = null
            state = State.Wait
        }
    }

    sealed interface State {
        data object Wait : State
        data object Loading : State
        data class Error(val error: Throwable) : State
        data class Loaded(val pages: List<ReaderPage>) : State
    }
}
