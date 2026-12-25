package com.allanabiud.himon.yacreader

/** Like `#1 - The Zoo`, or the file name of a comic without metadata. */
internal val Item.displayName: String
    get() = listOfNotNull(number?.ifBlank { null }?.let { "#$it" }, title?.ifBlank { null })
        .joinToString(" - ")
        .ifEmpty { fileName.substringBeforeLast('.') }

/** A list has comics of many series, so theirs is part of the name. */
internal val Item.displayNameInList: String
    get() = listOfNotNull(series?.ifBlank { null }, displayName).joinToString(" ")

internal fun isList(path: String): Boolean = "/folder/" !in path

/** Favorites are comics of their own, not the series they're in. */
internal fun isComic(path: String): Boolean = "/comic/" in path

internal fun comicPath(folderPath: String, comic: Item): String = "${libraryPath(folderPath)}/comic/${comic.id}"

internal fun coverPath(folderPath: String, comic: Item): String = "/v3${libraryPath(
    folderPath,
)}/cover/${comic.hash}.jpg"

/** Every path starts with `/library/` and the library's id. */
private fun libraryPath(path: String): String = path.split('/').take(3).joinToString("/")
