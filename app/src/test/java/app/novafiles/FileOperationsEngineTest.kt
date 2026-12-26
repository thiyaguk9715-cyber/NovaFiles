package app.novafiles

import app.novafiles.core.engine.FileOperationsEngine
import app.novafiles.core.model.ConflictPolicy
import app.novafiles.core.model.FileCategory
import app.novafiles.core.model.OperationOutcome
import app.novafiles.core.model.SortOption
import app.novafiles.core.model.SortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileOperationsEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val engine = FileOperationsEngine()

    @Test
    fun listAndSort_groupsFoldersFirstAndRespectsHidden() {
        val root = tempFolder.newFolder("browse")
        File(root, "zebra.txt").writeText("a")
        File(root, "alpha.txt").writeText("longer content")
        File(root, ".secret").writeText("hidden")
        File(root, "Docs").mkdir()
        File(root, "Apps").mkdir()

        val visible = engine.listDirectory(root, showHidden = false, SortOption.NAME, SortOrder.ASC)
        assertEquals(listOf("Apps", "Docs", "alpha.txt", "zebra.txt"), visible.map { it.name })

        val withHidden = engine.listDirectory(root, showHidden = true, SortOption.NAME, SortOrder.ASC)
        assertTrue(withHidden.any { it.name == ".secret" })

        val bySizeDesc = engine.listDirectory(root, showHidden = false, SortOption.SIZE, SortOrder.DESC)
        assertEquals(listOf("Apps", "Docs", "alpha.txt", "zebra.txt"), bySizeDesc.map { it.name })

        val mixedAlpha = engine.listDirectory(root, showHidden = false, SortOption.NAME, SortOrder.ASC, foldersFirst = false)
        assertEquals(listOf("alpha.txt", "Apps", "Docs", "zebra.txt"), mixedAlpha.map { it.name })
    }

    @Test
    fun createRenameCopyMove_workSafely() {
        val root = tempFolder.newFolder("ops")
        val created = engine.createFolder(root, "Projects")
        assertTrue(created is OperationOutcome.Success)
        val projectsDir = File(root, "Projects")
        assertTrue(projectsDir.isDirectory)

        val src = File(root, "note.txt").apply { writeText("Hello NovaFiles!") }
        val dupFolder = engine.createFolder(root, "Projects")
        assertTrue(dupFolder is OperationOutcome.Failure)

        // Copy file
        val copyRes = engine.copy(src, projectsDir)
        assertTrue(copyRes is OperationOutcome.Success)
        val copiedFile = File(projectsDir, "note.txt")
        assertTrue(copiedFile.exists())
        assertEquals("Hello NovaFiles!", copiedFile.readText())

        // Copy again with KEEP_BOTH creates note (1).txt
        val keepBoth = engine.copy(src, projectsDir, ConflictPolicy.KEEP_BOTH)
        assertTrue(keepBoth is OperationOutcome.Success)
        assertTrue(File(projectsDir, "note (1).txt").exists())

        // Copy with SKIP leaves existing content untouched
        src.writeText("Modified")
        val skipped = engine.copy(src, projectsDir, ConflictPolicy.SKIP)
        assertTrue(skipped is OperationOutcome.Success)
        assertEquals("Hello NovaFiles!", copiedFile.readText())

        // Copy with OVERWRITE replaces existing content
        val overwritten = engine.copy(src, projectsDir, ConflictPolicy.OVERWRITE)
        assertTrue(overwritten is OperationOutcome.Success)
        assertEquals("Modified", copiedFile.readText())

        // Rename
        val renamed = engine.rename(copiedFile, "renamed.txt")
        assertTrue(renamed is OperationOutcome.Success)
        assertFalse(copiedFile.exists())
        assertTrue(File(projectsDir, "renamed.txt").exists())

        // Move folder into itself must fail
        val sub = engine.createFolder(projectsDir, "Sub") as OperationOutcome.Success
        val illegalMove = engine.move(projectsDir, File(sub.value.path))
        assertTrue(illegalMove is OperationOutcome.Failure)

        // Move file out of Projects
        val target = engine.createFolder(root, "Archive") as OperationOutcome.Success
        val moved = engine.move(File(projectsDir, "renamed.txt"), File(target.value.path))
        assertTrue(moved is OperationOutcome.Success)
        assertFalse(File(projectsDir, "renamed.txt").exists())
        assertTrue(File(target.value.path, "renamed.txt").exists())
    }

    @Test
    fun searchAndDetails_findNestedFilesAndComputeChecksum() {
        val root = tempFolder.newFolder("search")
        val nested = File(root, "a/b/c").apply { mkdirs() }
        val photo = File(nested, "vacation_sunset.jpg").apply { writeBytes(byteArrayOf(1, 2, 3, 4, 5)) }
        File(nested, "notes.txt").writeText("ignore me")

        val results = engine.search(root, "sunset", categoryFilter = FileCategory.IMAGES)
        assertEquals(1, results.size)
        assertEquals("vacation_sunset.jpg", results.first().name)

        val details = engine.buildDetails(photo, computeChecksum = true)
        assertEquals(5L, details.computedTotalSize)
        assertNotNull(details.sha256)
        assertEquals(64, details.sha256!!.length)
    }
}
