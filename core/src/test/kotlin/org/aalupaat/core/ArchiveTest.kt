package org.aalupaat.core

import java.io.File
import java.io.IOException
import java.util.concurrent.CancellationException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ArchiveTest {
    @get:Rule val temp = TemporaryFolder()
    private fun zip(vararg paths:String):File = temp.newFile().also { file ->
        ZipOutputStream(file.outputStream()).use { stream ->
            for(path in paths) {
                stream.putNextEntry(ZipEntry(path))
                stream.write(ByteArray(100) { 42 })
                stream.closeEntry()
            }
        }
    }

    @Test fun extractsNestedUnicodeFilesExactlyAtLimit() {
        val root=Archive.extract(zip("फाइल/notes"),temp.root.toPath(),100)
        assertArrayEquals(ByteArray(100){42},root.resolve("फाइल/notes").toFile().readBytes())
    }

    @Test fun rejectsInvalidArchivePathsAndRollsBack() {
        val root=temp.newFolder()
        for(name in listOf("../outside","/outside","a/b/../../outside","a\\b","C:/file")) {
            assertThrows(IOException::class.java) { Archive.extract(zip("first",name),root.toPath(),200) }
            assertTrue(root.list()!!.isEmpty())
        }
    }

    @Test fun oversizedOrCancelledExtractionLeavesNoOutput() {
        val root=temp.newFolder()
        val archive=zip("first","second")
        assertThrows(IOException::class.java) { Archive.extract(archive,root.toPath(),199) }
        assertThrows(IOException::class.java) { Archive.extract(archive,root.toPath(),200,1) }
        var checks=0
        assertThrows(CancellationException::class.java) { Archive.extract(archive,root.toPath(),200){ ++checks > 2 } }
        assertTrue(root.list()!!.isEmpty())
    }
}
