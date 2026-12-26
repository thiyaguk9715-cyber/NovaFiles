package app.novafiles

import app.novafiles.core.model.FileCategory
import app.novafiles.core.util.FileClassifier
import app.novafiles.core.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattersAndClassifierTest {

    @Test
    fun formatBytes_scalesUnitsCorrectly() {
        assertEquals("0 B", Formatters.formatBytes(0))
        assertEquals("512 B", Formatters.formatBytes(512))
        assertEquals("1 KB", Formatters.formatBytes(1024))
        assertEquals("1.5 MB", Formatters.formatBytes((1.5 * 1024 * 1024).toLong()))
        assertEquals("2 GB", Formatters.formatBytes(2L * 1024 * 1024 * 1024))
    }

    @Test
    fun formatDuration_formatsMinutesAndHours() {
        assertEquals("0:00", Formatters.formatDuration(0))
        assertEquals("1:05", Formatters.formatDuration(65_000))
        assertEquals("1:01:01", Formatters.formatDuration(3_661_000))
    }

    @Test
    fun isValidFileName_rejectsUnsafeNames() {
        assertTrue(Formatters.isValidFileName("Nova Notes.pdf"))
        assertTrue(Formatters.isValidFileName("archive_v1.2.zip"))
        assertFalse(Formatters.isValidFileName(""))
        assertFalse(Formatters.isValidFileName("   "))
        assertFalse(Formatters.isValidFileName("."))
        assertFalse(Formatters.isValidFileName(".."))
        assertFalse(Formatters.isValidFileName("bad/name"))
        assertFalse(Formatters.isValidFileName("bad\\name"))
    }

    @Test
    fun classifyExtension_mapsKnownTypes() {
        assertEquals(FileCategory.IMAGES, FileClassifier.classifyExtension("JPG"))
        assertEquals(FileCategory.IMAGES, FileClassifier.classifyExtension("heic"))
        assertEquals(FileCategory.VIDEOS, FileClassifier.classifyExtension("mkv"))
        assertEquals(FileCategory.AUDIO, FileClassifier.classifyExtension("flac"))
        assertEquals(FileCategory.PDFS, FileClassifier.classifyExtension("pdf"))
        assertEquals(FileCategory.DOCUMENTS, FileClassifier.classifyExtension("md"))
        assertEquals(FileCategory.ARCHIVES, FileClassifier.classifyExtension("zip"))
        assertEquals(FileCategory.APKS, FileClassifier.classifyExtension("apk"))
        assertEquals(FileCategory.OTHER, FileClassifier.classifyExtension("bin"))
    }

    @Test
    fun friendlyPath_formatsPrimaryRoot() {
        assertEquals("Internal storage", Formatters.friendlyPath("/storage/emulated/0", "/storage/emulated/0"))
        assertEquals(
            "Internal storage / Downloads / Books",
            Formatters.friendlyPath("/storage/emulated/0/Downloads/Books", "/storage/emulated/0")
        )
    }
}
