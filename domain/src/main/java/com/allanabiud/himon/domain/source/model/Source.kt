package com.allanabiud.himon.domain.source.model

import com.allanabiud.himon.source.SourceSymbol
import com.allanabiud.himon.source.Source as ApiSource

data class Source(
    val id: Long,
    val lang: String,
    val name: String,
    val isStub: Boolean,
    val isPinned: Boolean = false,
    /** The folder or address the user added. */
    val location: String? = null,
    val symbol: SourceSymbol = SourceSymbol.SERVER,
)

/** Its name, or its id if the name isn't known. */
val ApiSource.visualName: String
    get() = name.ifBlank { id.toString() }
