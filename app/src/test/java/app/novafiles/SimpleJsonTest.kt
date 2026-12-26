package app.novafiles

import app.novafiles.core.model.TrashEntry
import app.novafiles.core.util.SimpleJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpleJsonTest {

    @Test
    fun roundTrip_preservesSpecialCharsAndUnicode() {
        val entries = listOf(
            TrashEntry(
                id = "abc-123",
                originalPath = "/tmp/my \"quoted\" folder/café\tfile.txt",
                originalName = "café\tfile.txt",
                trashPath = "/tmp/.trash/abc-123_cafe.txt",
                isDirectory = false,
                size = 42_000L,
                deletedAtMillis = 1_735_000_000_000L
            ),
            TrashEntry(
                id = "dir-456",
                originalPath = "/tmp/Backslash\\Dir",
                originalName = "Backslash\\Dir",
                trashPath = "/tmp/.trash/dir-456_Backslash_Dir",
                isDirectory = true,
                size = 123_456_789L,
                deletedAtMillis = 1_735_100_000_000L
            )
        )
        val encoded = SimpleJson.encodeTrashEntries(entries)
        val decoded = SimpleJson.decodeTrashEntries(encoded)
        assertEquals(entries, decoded)
    }

    @Test
    fun decodeEmpty_returnsEmptyList() {
        assertTrue(SimpleJson.decodeTrashEntries("").isEmpty())
        assertTrue(SimpleJson.decodeTrashEntries("[]").isEmpty())
    }
}
