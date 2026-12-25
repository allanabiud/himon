package com.allanabiud.himon.ui.reader.panel

import android.content.Context
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.channels.FileChannel

internal fun Context.loadModel(name: String): Interpreter {
    val model = assets.openFd(name).use { asset ->
        FileInputStream(asset.fileDescriptor).use {
            it.channel.map(FileChannel.MapMode.READ_ONLY, asset.startOffset, asset.declaredLength)
        }
    }
    return Interpreter(model, Interpreter.Options().setNumThreads(THREADS))
}

private const val THREADS = 4
