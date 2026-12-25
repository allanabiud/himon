package com.allanabiud.himon.local.image

import android.content.Context
import com.allanabiud.himon.core.common.storage.nameWithoutExtension
import com.allanabiud.himon.core.common.util.system.ImageUtil
import com.allanabiud.himon.local.io.LocalSourceFileSystem
import com.allanabiud.himon.util.storage.DiskUtil
import com.hippo.unifile.UniFile
import java.io.InputStream

private const val DEFAULT_COVER_NAME = "cover.jpg"

internal class LocalCoverManager(
    private val context: Context,
    private val fileSystem: LocalSourceFileSystem,
) {

    fun find(seriesUrl: String): UniFile? {
        return fileSystem.getFilesInSeriesDirectory(seriesUrl)
            // Get all file whose names start with "cover"
            .filter { it.isFile && it.nameWithoutExtension.equals("cover", ignoreCase = true) }
            // Get the first actual image
            .firstOrNull { ImageUtil.isImage(it.name) { it.openInputStream() } }
    }

    fun update(
        seriesUrl: String,
        inputStream: InputStream,
    ): UniFile? {
        val directory = fileSystem.getSeriesDirectory(seriesUrl)
        if (directory == null) {
            inputStream.close()
            return null
        }

        val targetFile = find(seriesUrl) ?: directory.createFile(DEFAULT_COVER_NAME)!!

        inputStream.use { input ->
            targetFile.openOutputStream().use { output ->
                input.copyTo(output)
            }
        }

        DiskUtil.createNoMediaFile(directory, context)

        return targetFile
    }
}
