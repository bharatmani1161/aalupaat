package org.aalupaat.core

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

/** Implementations leave ownership of caller-supplied streams with the caller. */
interface ObjectProvider {
    fun availableBytes(): Long
    fun put(name: String, source: InputStream, receipt: Transfer.Receipt, cancelled: () -> Boolean): Transfer.Receipt
    fun read(name: String, destination: OutputStream, limit: Long, cancelled: () -> Boolean): Transfer.Receipt
}

/** Offline test adapter. Its root must be a private directory on a hard-link-capable filesystem. */
class LocalTestProvider(private val root: Path) : ObjectProvider {
    init { Files.createDirectories(root) }

    private fun target(name: String): Path {
        require(Storage.safeName(name) && !name.startsWith(".stage-"))
        return root.resolve(name)
    }

    override fun availableBytes(): Long = Files.getFileStore(root).usableSpace

    override fun put(name: String, source: InputStream, receipt: Transfer.Receipt, cancelled: () -> Boolean): Transfer.Receipt {
        val destination = target(name)
        if (!Storage.canCopy(availableBytes(), receipt.bytes)) throw IOException("Insufficient space")
        val stage = Files.createTempFile(root, ".stage-", ".part")
        try {
            val written = Files.newOutputStream(stage).use { Transfer.copy(source, it, receipt.bytes, cancelled) }
            if (written != receipt) throw IOException("Source integrity mismatch")
            val verified = Files.newInputStream(stage).use { Transfer.copy(it, discard, receipt.bytes, cancelled) }
            if (verified != receipt) throw IOException("Staged integrity mismatch")
            if (cancelled()) throw java.util.concurrent.CancellationException()
            Files.createLink(destination, stage)
            return verified
        } finally {
            Files.deleteIfExists(stage)
        }
    }

    override fun read(name: String, destination: OutputStream, limit: Long, cancelled: () -> Boolean): Transfer.Receipt =
        Files.newInputStream(target(name), StandardOpenOption.READ, java.nio.file.LinkOption.NOFOLLOW_LINKS).use {
            Transfer.copy(it, destination, limit, cancelled)
        }

    private val discard = object : OutputStream() {
        override fun write(b: Int) = Unit
        override fun write(b: ByteArray, off: Int, len: Int) = Unit
    }
}
