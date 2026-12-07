package org.aalupaat.core

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.util.concurrent.CancellationException
import java.util.zip.ZipFile

/** Extract into a new private workspace. Caller receives its location only on success. */
object Archive {
    fun extract(archive: File, privateRoot: Path, limit: Long, maxEntries: Int = 2048,
                cancelled: () -> Boolean = { false }): Path {
        require(limit >= 0 && maxEntries in 1..8192)
        if (archive.length() > 256L * 1024 * 1024) throw IOException("Archive input exceeds 256 MiB")
        val directory = Files.createTempDirectory(privateRoot, "extract-")
        try {
            var total = 0L
            ZipFile(archive).use { zip ->
                if (zip.size() > maxEntries) throw IOException("Too many archive entries")
                val seen = HashSet<Path>()
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    if (cancelled()) throw CancellationException()
                    val entry = entries.nextElement()
                    val parts = entry.name.removeSuffix("/").split('/')
                    if (parts.size > 32 || parts.any { !Storage.safeName(it) || ':' in it }) throw IOException("Invalid archive path")
                    val dest = parts.fold(directory) { path, name -> path.resolve(name) }
                    if (!seen.add(dest)) throw IOException("Duplicate archive entry")
                    if (entry.isDirectory) {
                        Files.createDirectories(dest)
                    } else {
                        if (entry.size < 0 || entry.size > limit-total) throw IOException("Archive exceeds limit")
                        Files.createDirectories(dest.parent)
                        val crc = java.util.zip.CRC32()
                        val receipt = zip.getInputStream(entry).use { raw ->
                            val verified = java.util.zip.CheckedInputStream(raw, crc)
                            Files.newOutputStream(dest, StandardOpenOption.CREATE_NEW).use { output ->
                                Transfer.copy(verified, output, limit-total, cancelled)
                            }
                        }
                        if (receipt.bytes != entry.size || crc.value != entry.crc) throw IOException("Damaged entry")
                        total += receipt.bytes
                    }
                }
            }
            return directory
        } catch (failure: Throwable) {
            if (!directory.toFile().deleteRecursively()) failure.addSuppressed(IOException("Could not clear incomplete extraction"))
            throw failure
        }
    }
}
