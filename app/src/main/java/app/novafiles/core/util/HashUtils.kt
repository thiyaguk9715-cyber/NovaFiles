package app.novafiles.core.util

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

object HashUtils {
    private const val BUFFER_SIZE = 64 * 1024
    private const val PARTIAL_BYTES = 128L * 1024L

    /**
     * Computes SHA-256 over the first 128 KB and last 128 KB (plus total file length)
     * to rapidly filter candidate duplicates before computing a full hash.
     */
    fun partialSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val length = file.length()
        digest.update(length.toString().toByteArray())
        FileInputStream(file).use { input ->
            val buffer = ByteArray(BUFFER_SIZE)
            var remaining = PARTIAL_BYTES
            while (remaining > 0L) {
                val read = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                if (read <= 0) break
                digest.update(buffer, 0, read)
                remaining -= read
            }
        }
        if (length > PARTIAL_BYTES * 2) {
            java.io.RandomAccessFile(file, "r").use { raf ->
                raf.seek(length - PARTIAL_BYTES)
                val buffer = ByteArray(BUFFER_SIZE)
                var remaining = PARTIAL_BYTES
                while (remaining > 0L) {
                    val read = raf.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                    remaining -= read
                }
            }
        }
        return digest.digest().toHex()
    }

    fun fullSha256(file: File, onProgress: ((Long) -> Unit)? = null): String {
        val digest = MessageDigest.getInstance("SHA-256")
        var processed = 0L
        FileInputStream(file).use { input ->
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
                processed += read
                onProgress?.invoke(processed)
            }
        }
        return digest.digest().toHex()
    }

    private fun ByteArray.toHex(): String = buildString(size * 2) {
        for (b in this@toHex) {
            val v = b.toInt() and 0xFF
            append("0123456789abcdef"[v ushr 4])
            append("0123456789abcdef"[v and 0x0F])
        }
    }
}
