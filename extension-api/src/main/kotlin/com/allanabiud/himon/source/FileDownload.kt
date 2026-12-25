package com.allanabiud.himon.source

import com.allanabiud.himon.source.model.SourceIssue
import okhttp3.Request

/**
 * A [Source] that can send an issue as a single file, which is downloaded instead of its pages.
 *
 * Since version 2.
 */
interface FileDownload {

    /** The request for the issue's CBZ file, or null to download its pages, as when the file has another format. */
    suspend fun getFileRequest(issue: SourceIssue): Request?
}
