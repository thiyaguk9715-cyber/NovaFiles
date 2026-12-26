package app.novafiles

import app.novafiles.core.engine.ArchiveEngine
import app.novafiles.core.model.OperationOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ArchiveEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val engine = ArchiveEngine()

    @Test
    fun createPreviewAndExtractZip_roundTripsNestedStructure() {
        val src = tempFolder.newFolder("src")
        val folder = File(src, "bundle").apply { mkdirs() }
        File(folder, "readme.txt").writeText("NovaFiles ZIP test content".repeat(20))
        val sub = File(folder, "sub").apply { mkdirs() }
        File(sub, "data.json").writeText("{\"ok\":true}")

        val outZip = File(tempFolder.root, "bundle.zip")
        val created = engine.createZip(listOf(folder), outZip)
        assertTrue(created is OperationOutcome.Success)
        assertTrue(outZip.exists() && outZip.length() > 0)

        val preview = engine.listZipEntries(outZip)
        assertTrue(preview is OperationOutcome.Success)
        val entries = (preview as OperationOutcome.Success).value
        assertTrue(entries.any { it.name.endsWith("readme.txt") })
        assertTrue(entries.any { it.name.endsWith("data.json") })

        val extractDir = File(tempFolder.root, "extracted")
        val extracted = engine.extractZip(outZip, extractDir)
        assertTrue(extracted is OperationOutcome.Success)
        assertTrue(File(extractDir, "bundle/readme.txt").exists())
        assertEquals("{\"ok\":true}", File(extractDir, "bundle/sub/data.json").readText())

        // Single entry extract
        val singleDir = File(tempFolder.root, "single")
        val jsonEntry = entries.first { it.name.endsWith("data.json") }
        val singleRes = engine.extractSingleEntry(outZip, jsonEntry.name, singleDir)
        assertTrue(singleRes is OperationOutcome.Success)
        assertEquals("{\"ok\":true}", (singleRes as OperationOutcome.Success).value.readText())
    }

    @Test
    fun extractZip_blocksZipSlipTraversal() {
        val evilZip = File(tempFolder.root, "evil.zip")
        ZipOutputStream(FileOutputStream(evilZip)).use { zos ->
            zos.putNextEntry(ZipEntry("../../escaped.txt"))
            zos.write("pwned".toByteArray())
            zos.closeEntry()
        }
        val dest = File(tempFolder.root, "safe_dest")
        val result = engine.extractZip(evilZip, dest)
        assertTrue(result is OperationOutcome.Failure)
        assertFalse(File(tempFolder.root, "escaped.txt").exists())
    }
}
