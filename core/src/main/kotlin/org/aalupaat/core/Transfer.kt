package org.aalupaat.core

import java.io.InputStream
import java.io.OutputStream
import java.io.IOException
import java.security.MessageDigest

/** Bounded streaming transfer. Caller owns streams and must discard incomplete output. */
object Transfer {
    data class Receipt(val bytes: Long, val sha256: String)
    fun copy(input: InputStream, output: OutputStream, limit: Long, cancelled: () -> Boolean = { false }): Receipt {
        require(limit >= 0)
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(32768)
        var total = 0L
        while (true) {
            if (cancelled()) throw java.util.concurrent.CancellationException("Transfer cancelled")
            val n = input.read(buffer)
            if (n == -1) break
            if (n <= 0 || n > buffer.size) throw IOException("Invalid stream read")
            if (n.toLong() > limit - total) throw IOException("Transfer limit exceeded")
            output.write(buffer, 0, n)
            digest.update(buffer, 0, n)
            total += n
        }
        output.flush()
        return Receipt(total, digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) })
    }
}
