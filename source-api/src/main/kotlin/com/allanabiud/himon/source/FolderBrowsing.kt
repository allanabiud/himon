package com.allanabiud.himon.source

import com.allanabiud.himon.source.model.FolderContent
import com.allanabiud.himon.source.model.Listing

/**
 * A [Source] whose series are sorted into folders.
 */
interface FolderBrowsing {

    /**
     * @param listing of a shelf that has folders.
     */
    suspend fun getFolder(listing: Listing): FolderContent
}
