package com.allanabiud.himon.local.io

import com.hippo.unifile.UniFile

internal class LocalSourceFileSystem(
    private val getFolder: () -> UniFile?,
) {

    fun getBaseDirectory(): UniFile? = getFolder()

    fun getFilesInBaseDirectory(): List<UniFile> {
        return getBaseDirectory()?.listFiles().orEmpty().toList()
    }

    fun getSeriesDirectory(name: String): UniFile? {
        return getBaseDirectory()
            ?.findFile(name)
            ?.takeIf { it.isDirectory }
    }

    fun getFilesInSeriesDirectory(name: String): List<UniFile> {
        return getSeriesDirectory(name)?.listFiles().orEmpty().toList()
    }
}
