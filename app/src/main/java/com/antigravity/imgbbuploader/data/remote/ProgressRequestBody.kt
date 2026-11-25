package com.antigravity.imgbbuploader.data.remote

import okhttp3.MediaType
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.File

class ProgressRequestBody(
    private val file: File,
    private val contentType: MediaType?,
    private val onProgress: (bytesWritten: Long, totalBytes: Long, percent: Int) -> Unit
) : RequestBody() {

    override fun contentType(): MediaType? = contentType

    override fun contentLength(): Long = file.length()

    override fun writeTo(sink: BufferedSink) {
        val fileLength = file.length()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var uploaded: Long = 0

        file.inputStream().use { input ->
            var read: Int
            var lastPercent = -1
            while (input.read(buffer).also { read = it } != -1) {
                sink.write(buffer, 0, read)
                uploaded += read
                val percent = if (fileLength > 0) {
                    ((uploaded * 100) / fileLength).toInt().coerceIn(0, 100)
                } else {
                    0
                }
                if (percent != lastPercent) {
                    lastPercent = percent
                    onProgress(uploaded, fileLength, percent)
                }
            }
        }
    }
}
