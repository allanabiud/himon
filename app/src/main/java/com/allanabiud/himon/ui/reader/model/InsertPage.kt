package com.allanabiud.himon.ui.reader.model

class InsertPage(val parent: ReaderPage) : ReaderPage(parent.index, parent.imageUrl) {

    override var issue: ReaderIssue = parent.issue

    init {
        status = State.Ready
        stream = parent.stream
    }
}
