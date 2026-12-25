package com.allanabiud.himon.ui.reader.model

data class ViewerIssues(
    val currIssue: ReaderIssue,
    val prevIssue: ReaderIssue?,
    val nextIssue: ReaderIssue?,
) {

    fun ref() {
        currIssue.ref()
        prevIssue?.ref()
        nextIssue?.ref()
    }

    fun unref() {
        currIssue.unref()
        prevIssue?.unref()
        nextIssue?.unref()
    }
}
