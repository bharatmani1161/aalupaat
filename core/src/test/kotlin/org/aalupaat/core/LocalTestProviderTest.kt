package org.aalupaat.core

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.util.concurrent.CancellationException
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocalTestProviderTest {
    @get:Rule val temp = TemporaryFolder()
    private val data = ByteArray(90000) { it.toByte() }
    private val receipt = Transfer.copy(data.inputStream(), ByteArrayOutputStream(), data.size.toLong())

    @Test fun roundTripAndConflict() {
        val root = temp.root.toPath()
        val provider = LocalTestProvider(root)
        provider.put("फाइल", data.inputStream(), receipt) { false }
        assertThrows(FileAlreadyExistsException::class.java) {
            provider.put("फाइल", data.inputStream(), receipt) { false }
        }
        val output = ByteArrayOutputStream()
        assertEquals(receipt, provider.read("फाइल", output, receipt.bytes) { false })
        assertArrayEquals(data, output.toByteArray())
    }

    @Test fun integrityFailureAndCancellationDiscardPartialWrites() {
        val root = temp.root.toPath()
        val provider = LocalTestProvider(root)
        assertThrows(IOException::class.java) {
            provider.put("object", data.inputStream(), receipt.copy(sha256 = "incorrect")) { false }
        }
        var chunks = 0
        assertThrows(CancellationException::class.java) {
            provider.put("object", data.inputStream(), receipt) { ++chunks > 1 }
        }
        assertTrue(Files.list(root).use { it.count() == 0L })
    }

    @Test fun concurrentPublicationHasExactlyOneWinner() {
        val provider=LocalTestProvider(temp.root.toPath())
        val start=java.util.concurrent.CountDownLatch(1)
        val pool=java.util.concurrent.Executors.newFixedThreadPool(2)
        try {
            val results=(1..2).map {
                pool.submit<Boolean> {
                    start.await()
                    try { provider.put("shared",data.inputStream(),receipt){false}; true }
                    catch(e:FileAlreadyExistsException){ false }
                }
            }
            start.countDown()
            assertEquals(1,results.count { it.get(10,java.util.concurrent.TimeUnit.SECONDS) })
            assertArrayEquals(data,temp.root.resolve("shared").readBytes())
        } finally { pool.shutdownNow() }
    }

    @Test fun rejectsOutsideNames() {
        val provider = LocalTestProvider(temp.root.toPath())
        for (name in listOf("../escape", ".stage-private", "/absolute")) {
            assertThrows(IllegalArgumentException::class.java) {
                provider.put(name, data.inputStream(), receipt) { false }
            }
        }
    }
}
