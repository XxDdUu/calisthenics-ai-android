package com.calisthenics.ai.data.remote.api

import okhttp3.MediaType
import okhttp3.RequestBody
import okio.Buffer
import okio.BufferedSink
import okio.source
import java.io.File

/**
 * Streams a local file in fixed-size chunks directly into OkHttp's BufferedSink
 * without buffering the payload into JVM heap memory.
 */
class StreamingFileRequestBody(
    private val file: File,
    private val mediaType: MediaType?,
    private val chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE_BYTES,
    private val onProgress: ((bytesWritten: Long, totalBytes: Long) -> Unit)? = null
) : RequestBody() {

    override fun contentType(): MediaType? = mediaType

    override fun contentLength(): Long = file.length()

    override fun isOneShot(): Boolean = false

    override fun writeTo(sink: BufferedSink) {
        val totalBytes = contentLength()
        var bytesWritten = 0L
        var lastReportedPercent = -1
        var lastReportNano = 0L

        file.source().use { source ->
            val chunk = Buffer()
            while (true) {
                val read = source.read(chunk, chunkSizeBytes)
                if (read == -1L) break
                sink.write(chunk, read)
                bytesWritten += read

                val callback = onProgress ?: continue
                val percent = if (totalBytes > 0L) {
                    ((bytesWritten * 100L) / totalBytes).toInt().coerceIn(0, 100)
                } else {
                    0
                }
                val nowNano = System.nanoTime()
                val intervalElapsed = (nowNano - lastReportNano) >= PROGRESS_INTERVAL_NANOS
                if (bytesWritten == totalBytes || percent != lastReportedPercent || intervalElapsed) {
                    lastReportedPercent = percent
                    lastReportNano = nowNano
                    callback(bytesWritten, totalBytes)
                }
            }
        }
    }

    companion object {
        const val DEFAULT_CHUNK_SIZE_BYTES = 64L * 1024L
        private const val PROGRESS_INTERVAL_NANOS = 150_000_000L
    }
}
