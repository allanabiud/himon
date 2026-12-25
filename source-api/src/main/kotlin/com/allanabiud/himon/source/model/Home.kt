package com.allanabiud.himon.source.model

/**
 * What the page of a source opens with. Himon names, orders and draws the parts, so that all sources look alike. Empty
 * ones aren't shown.
 *
 * @property reading the issues left partway, with the one opened last first. Himon uses its own history for sources
 * that don't implement `ProgressSync`.
 * @property recentlyAdded one item for each series.
 * @property everything shown on the page itself without any [libraries].
 */
class SourceHome(
    val everything: Shelf,
    val reading: HomeRow? = null,
    val recentlyAdded: HomeRow? = null,
    val libraries: List<Shelf> = emptyList(),
    val favorites: Shelf? = null,
    val lists: Shelf? = null,
)

/**
 * The start of a [listing].
 */
class HomeRow(val listing: Listing, val items: List<HomeItem>)

/**
 * @property issue what is new in the series or was left partway, if known.
 * @property pageIndex the last page read.
 */
class HomeItem(val series: SourceSeries, val issue: SourceIssue? = null, val pageIndex: Int = 0)

/**
 * A [listing] with a cover, like a library or a folder.
 *
 * @property count of its series.
 * @property covers a few of them, passed to the source's `imageRequest`.
 * @property hasFolders whether the source, which has to implement `FolderBrowsing`, has folders to show in it.
 */
class Shelf(
    val listing: Listing,
    val count: Int,
    val covers: List<String> = emptyList(),
    val hasFolders: Boolean = false,
)

/**
 * @property series only those directly in the folder.
 */
class FolderContent(val folders: List<Shelf>, val series: List<SourceSeries>)
