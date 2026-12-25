package com.allanabiud.himon.ui.reader

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import com.allanabiud.himon.core.common.util.system.logcat
import com.allanabiud.himon.i18n.MR
import com.allanabiud.himon.util.system.toast
import logcat.LogPriority

/**
 * Opens a comic file picked in another app, such as a file manager, in the reader.
 */
class OpenFileActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        intent.data?.let(::openInReader)
        finish()
    }

    private fun openInReader(uri: Uri) {
        try {
            startActivity(ReaderActivity.newFileIntent(this, uri))
        } catch (e: SecurityException) {
            // The other app didn't give access to the file
            logcat(LogPriority.ERROR, e)
            toast(MR.strings.file_no_access)
        }
    }
}
