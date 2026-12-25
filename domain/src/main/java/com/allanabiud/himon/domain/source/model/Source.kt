package com.allanabiud.himon.domain.source.model

import com.allanabiud.himon.source.Source as ExtensionSource

data class Source(
    val id: Long,
    val lang: String,
    val name: String,
    val isStub: Boolean,
    val isPinned: Boolean = false,
    /** Of the folder a local source reads, if it was added by the user. */
    val path: String? = null,
    /** Of a local source. */
    val localIcon: LocalSourceIcon = LocalSourceIcon.FOLDER,
) {

    val visualName: String
        get() = if (hasLanguage) "$name (${lang.uppercase()})" else name

    /** Whether [lang] names a language, rather than standing for several or none. */
    val hasLanguage: Boolean
        get() = lang !in setOf("", "all", "other")
}

/** Its name, with its language if that tells it apart. */
val ExtensionSource.visualName: String
    get() = Source(id = id, lang = language, name = name.ifBlank { id.toString() }, isStub = false).visualName
