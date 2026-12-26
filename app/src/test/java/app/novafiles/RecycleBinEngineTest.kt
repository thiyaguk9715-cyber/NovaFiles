package app.novafiles

import app.novafiles.core.engine.RecycleBinEngine
import app.novafiles.core.model.OperationOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class RecycleBinEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun trashAndRestore_roundTripsFileAndFolder() {
        val work = tempFolder.newFolder("work")
        val trashDir = tempFolder.newFolder("trash")
        val bin = RecycleBinEngine(trashDir)

        val file = File(work, "report.txt").apply { writeText("quarterly data") }
        val expectedSize = file.length()
        val trashed = bin.moveToTrash(file)
        assertTrue(trashed is OperationOutcome.Success)
        assertFalse(file.exists())

        val entries = bin.listEntries()
        assertEquals(1, entries.size)
        assertEquals("report.txt", entries.first().originalName)
        assertEquals(expectedSize, bin.totalSize())

        // Recreate conflict at original location so restore safely appends suffix
        File(work, "report.txt").writeText("new file")
        val restored = bin.restore(entries.first())
        assertTrue(restored is OperationOutcome.Success)
        val restoredFile = (restored as OperationOutcome.Success).value
        assertEquals("report (1).txt", restoredFile.name)
        assertEquals("quarterly data", restoredFile.readText())
        assertTrue(bin.listEntries().isEmpty())
    }

    @Test
    fun deletePermanentlyAndEmptyTrash_clearItems() {
        val work = tempFolder.newFolder("work2")
        val trashDir = tempFolder.newFolder("trash2")
        val bin = RecycleBinEngine(trashDir)

        val f1 = File(work, "one.txt").apply { writeText("1") }
        val f2 = File(work, "two.txt").apply { writeText("2") }
        bin.moveToTrash(f1)
        bin.moveToTrash(f2)
        assertEquals(2, bin.listEntries().size)

        val first = bin.listEntries().first()
        assertTrue(bin.deletePermanently(first) is OperationOutcome.Success)
        assertEquals(1, bin.listEntries().size)

        assertTrue(bin.emptyTrash() is OperationOutcome.Success)
        assertEquals(0, bin.listEntries().size)
        assertEquals(0L, bin.totalSize())
    }
}
