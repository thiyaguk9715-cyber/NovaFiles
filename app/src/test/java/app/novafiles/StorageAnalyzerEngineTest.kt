package app.novafiles

import app.novafiles.core.engine.StorageAnalyzerEngine
import app.novafiles.core.model.FileCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class StorageAnalyzerEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val analyzer = StorageAnalyzerEngine()

    @Test
    fun analyzeStorage_aggregatesCategoriesAndFolders() {
        val root = tempFolder.newFolder("disk")
        File(root, "Photos").mkdir()
        File(root, "Photos/a.jpg").writeBytes(ByteArray(1000))
        File(root, "Photos/b.png").writeBytes(ByteArray(2000))
        File(root, "Docs").mkdir()
        File(root, "Docs/file.pdf").writeBytes(ByteArray(500))

        val report = analyzer.analyzeStorage(root)
        assertEquals(3500L, report.totalScannedBytes)
        assertEquals(3, report.totalFiles)
        assertEquals(2, report.totalFolders)
        assertEquals(FileCategory.IMAGES, report.categories.first().category)
        assertEquals(3000L, report.categories.first().totalBytes)
        assertEquals("Photos", report.topFolders.first().name)
    }

    @Test
    fun findLargeFiles_filtersByThresholdAndSortsDescending() {
        val root = tempFolder.newFolder("large")
        File(root, "small.bin").writeBytes(ByteArray(100))
        File(root, "medium.bin").writeBytes(ByteArray(2048))
        File(root, "huge.bin").writeBytes(ByteArray(4096))

        val results = analyzer.findLargeFiles(root, minSizeBytes = 1024)
        assertEquals(listOf("huge.bin", "medium.bin"), results.map { it.name })
    }

    @Test
    fun findDuplicates_matchesExactContentAndIgnoresSameSizeDifferentContent() {
        val root = tempFolder.newFolder("dupes")
        val contentA = "NovaFiles identical payload 12345".toByteArray()
        val contentB = "NovaFiles DIFFERENT payload 12345".toByteArray()
        assertEquals(contentA.size, contentB.size)

        File(root, "sub1").mkdir()
        File(root, "sub2").mkdir()
        File(root, "sub1/a_copy1.txt").writeBytes(contentA)
        File(root, "sub2/a_copy2.txt").writeBytes(contentA)
        File(root, "sub1/b_unique.txt").writeBytes(contentB)

        val groups = analyzer.findDuplicates(root)
        assertEquals(1, groups.size)
        assertEquals(2, groups.first().files.size)
        assertEquals(contentA.size.toLong(), groups.first().wastedBytes)
        assertTrue(groups.first().files.none { it.name == "b_unique.txt" })
    }
}
