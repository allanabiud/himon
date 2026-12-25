package com.allanabiud.himon.presentation.series

enum class DownloadAction {
    NEXT_1_ISSUE,
    NEXT_5_ISSUES,
    NEXT_10_ISSUES,
    NEXT_25_ISSUES,
    UNREAD_ISSUES,
    BOOKMARKED_ISSUES,
}

enum class EditCoverAction {
    EDIT,
    DELETE,
    ADD_TO_LIBRARY,
}

enum class SeriesScreenItem {
    INFO_BOX,
    ACTION_ROW,
    DESCRIPTION_WITH_TAG,
    ISSUE_HEADER,
    ISSUE,
}
