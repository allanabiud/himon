package com.allanabiud.himon.core.archive

import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import me.zhanghai.android.libarchive.ArchiveException
import java.io.Closeable
import java.io.IOException
import java.io.InputStream

/**
 * Reads an archive that stays in memory until this and every stream opened from it is closed.
 */
class ArchiveReader(pfd: ParcelFileDescriptor) : Closeable {
    private val size = pfd.statSize
    private val address = Os.mmap(0, size, OsConstants.PROT_READ, OsConstants.MAP_PRIVATE, pfd.fileDescriptor, 0)

    private val lock = Any()
    private var users = 1
    private var isClosed = false

    private fun open(): ArchiveInputStream {
        synchronized(lock) {
            if (users == 0) throw IOException("The archive is closed")
            users++
        }
        return ArchiveInputStream(address, size, onClosed = ::release)
    }

    // Unmapping while another thread still reads would crash the app
    private fun release() {
        val isUnused = synchronized(lock) { --users == 0 }
        if (isUnused) Os.munmap(address, size)
    }

    fun <T> useEntries(block: (Sequence<ArchiveEntry>) -> T): T = open().use {
        block(generateSequence { it.getNextEntry() })
    }

    fun getInputStream(entryName: String): InputStream? {
        val archive = open()
        try {
            while (true) {
                val entry = archive.getNextEntry() ?: break
                if (entry.name == entryName) {
                    return archive
                }
            }
        } catch (e: ArchiveException) {
            archive.close()
            throw e
        }
        archive.close()
        return null
    }

    override fun close() {
        synchronized(lock) {
            if (isClosed) return
            isClosed = true
        }
        release()
    }
}
