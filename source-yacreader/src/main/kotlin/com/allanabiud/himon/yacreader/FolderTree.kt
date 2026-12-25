package com.allanabiud.himon.yacreader

/**
 * What is directly at a location of a library.
 *
 * @property folders those that have others in them, by their location.
 */
internal class FolderLevel(val folders: Map<String, List<Folder>>, val series: List<Folder>)

internal fun List<Folder>.under(location: String): List<Folder> =
    filter { it.location == location || it.location.startsWith("$location/") }

internal fun List<Folder>.levelAt(location: String): FolderLevel {
    val (own, deeper) = under(location).partition { it.location == location }
    val children = deeper.groupBy {
        "$location/" + it.location.removePrefix("$location/").substringBefore('/')
    }
    // A series that also has folders in it is only shown inside
    val (series, folders) = children.entries.partition { (child, inside) -> inside.all { it.location == child } }
    return FolderLevel(
        folders = folders.associate { it.key to it.value },
        series = own + series.flatMap { it.value },
    )
}
