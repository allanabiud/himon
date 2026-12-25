package com.allanabiud.himon.source

import kotlinx.serialization.Serializable

/** The icons of sources. The user picks one for a folder or a server. The names are saved. */
@Serializable
enum class SourceSymbol {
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
    SERVER,
    YACREADER,
}
