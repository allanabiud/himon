package com.allanabiud.himon.domain.source.model

import kotlinx.serialization.Serializable

/** The icons to choose from for the local source of a folder. The names are saved. */
@Serializable
enum class LocalSourceIcon {
    FOLDER,
    SD_CARD,
    HARD_DRIVE,
    BOX,
    SHELVES,
    BOOK,
    OPEN_BOOK,
    COLLECTION,
    READER,
    STAR,
}
