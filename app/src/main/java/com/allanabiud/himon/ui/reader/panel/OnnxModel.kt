package com.allanabiud.himon.ui.reader.panel

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.channels.FileChannel

/**
 * A model that takes a picture of [width] and [height] and runs on the device. Its file is loaded with [load] or when
 * it's first used.
 */
internal class OnnxModel(
    private val getFile: () -> File,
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
        val session = load()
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

    fun load(): OrtSession = session ?: createSession().also { session = it }

    private fun createSession(): OrtSession {
        val model = FileInputStream(getFile()).use {
            it.channel.map(FileChannel.MapMode.READ_ONLY, 0, it.channel.size())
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
