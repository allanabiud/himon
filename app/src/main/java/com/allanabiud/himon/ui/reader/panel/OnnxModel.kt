package com.allanabiud.himon.ui.reader.panel

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.channels.FileChannel

/**
 * A model in the app's assets that takes a picture of [width] and [height] and runs on the device. It's loaded when
 * it's first used.
 */
internal class OnnxModel(
    private val context: Context,
    private val name: String,
    private val width: Int,
    private val height: Int,
) : AutoCloseable {

    private var session: OrtSession? = null
    private val input = ByteBuffer.allocateDirect(width * height * 3 * Float.SIZE_BYTES)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    /** Runs it on [values], which are a plane for each color, and returns its outputs. */
    fun run(values: FloatArray): List<FloatArray> {
        input.rewind()
        input.put(values)
        input.rewind()
        val session = session ?: load().also { session = it }
        val shape = longArrayOf(1, 3, height.toLong(), width.toLong())
        return OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), input, shape).use { tensor ->
            session.run(mapOf(session.inputNames.single() to tensor)).use { result ->
                result.map { (_, output) -> (output as OnnxTensor).floatBuffer.toArray() }
            }
        }
    }

    override fun close() {
        session?.close()
        session = null
    }

    private fun load(): OrtSession {
        val model = context.assets.openFd(name).use { asset ->
            FileInputStream(asset.fileDescriptor).use {
                it.channel.map(FileChannel.MapMode.READ_ONLY, asset.startOffset, asset.declaredLength)
            }
        }
        return OrtSession.SessionOptions().use { options ->
            options.setIntraOpNumThreads(THREADS)
            // Keeps hundreds of MB between pages
            options.setCPUArenaAllocator(false)
            // Its threads would otherwise keep the processor busy while waiting for more work
            options.addConfigEntry("session.intra_op.allow_spinning", "0")
            OrtEnvironment.getEnvironment().createSession(model, options)
        }
    }

    private fun FloatBuffer.toArray() = FloatArray(remaining()).also { get(it) }

    private companion object {
        const val THREADS = 4
    }
}
