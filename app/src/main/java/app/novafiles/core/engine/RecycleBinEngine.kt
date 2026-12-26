package app.novafiles.core.engine

import app.novafiles.core.model.OperationOutcome
import app.novafiles.core.model.TrashEntry
import app.novafiles.core.util.Formatters
import app.novafiles.core.util.SimpleJson
import java.io.File
import java.util.UUID

/**
 * Local Recycle Bin backed by a dedicated directory and a JSON manifest so deleted
 * files and folders can be cleanly inspected, restored to their original location,
 * or permanently deleted.
 */
class RecycleBinEngine(
    private val trashRoot: File,
    private val fileOps: FileOperationsEngine = FileOperationsEngine()
) {
    private val manifestFile: File get() = File(trashRoot, MANIFEST_NAME)

    init {
        ensureReady()
    }

    @Synchronized
    fun moveToTrash(source: File): OperationOutcome<TrashEntry> {
        ensureReady()
        if (!source.exists()) {
            return OperationOutcome.Failure("\"${source.name}\" no longer exists.")
        }
        // Prevent trashing the trash directory itself
        if (source.canonicalPath.startsWith(trashRoot.canonicalPath)) {
            return OperationOutcome.Failure("Item is already inside the Recycle Bin.")
        }
        val id = UUID.randomUUID().toString()
        val size = fileOps.computeSize(source)
        val storedFile = File(trashRoot, "${id}_${source.name.replace(File.separatorChar, '_')}")

        val moved = if (source.renameTo(storedFile)) {
            true
        } else {
            val copyResult = fileOps.copy(source, trashRoot)
            if (copyResult is OperationOutcome.Success) {
                val copied = File(copyResult.value.path)
                if (copied.renameTo(storedFile)) {
                    source.deleteRecursively()
                } else {
                    copied.deleteRecursively()
                    false
                }
            } else {
                false
            }
        }

        if (!moved) {
            return OperationOutcome.Failure("Could not move \"${source.name}\" to Recycle Bin.")
        }

        val entry = TrashEntry(
            id = id,
            originalPath = source.absolutePath,
            originalName = source.name,
            trashPath = storedFile.absolutePath,
            isDirectory = storedFile.isDirectory,
            size = size,
            deletedAtMillis = System.currentTimeMillis()
        )
        val current = readManifest().toMutableList()
        current.add(0, entry)
        writeManifest(current)
        return OperationOutcome.Success(entry, "Moved \"${source.name}\" to Recycle Bin")
    }

    @Synchronized
    fun listEntries(): List<TrashEntry> {
        ensureReady()
        val raw = readManifest()
        val valid = raw.filter { File(it.trashPath).exists() }
        if (valid.size != raw.size) {
            writeManifest(valid)
        }
        return valid.sortedByDescending { it.deletedAtMillis }
    }

    @Synchronized
    fun totalSize(): Long = listEntries().sumOf { it.size }

    @Synchronized
    fun restore(entry: TrashEntry): OperationOutcome<File> {
        ensureReady()
        val trashFile = File(entry.trashPath)
        if (!trashFile.exists()) {
            removeFromManifest(entry.id)
            return OperationOutcome.Failure("Item is no longer in Recycle Bin.")
        }
        val originalTarget = File(entry.originalPath)
        val parent = originalTarget.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        val safeTarget = Formatters.uniqueTarget(originalTarget)

        val restored = if (trashFile.renameTo(safeTarget)) {
            true
        } else if (parent != null) {
            val copyResult = fileOps.copy(trashFile, parent)
            if (copyResult is OperationOutcome.Success) {
                val copied = File(copyResult.value.path)
                val renamed = if (copied.absolutePath != safeTarget.absolutePath) {
                    copied.renameTo(safeTarget)
                } else true
                if (renamed) {
                    trashFile.deleteRecursively()
                } else false
            } else false
        } else false

        if (!restored) {
            return OperationOutcome.Failure("Could not restore \"${entry.originalName}\".")
        }
        removeFromManifest(entry.id)
        val message = if (safeTarget.name != entry.originalName) {
            "Restored as \"${safeTarget.name}\""
        } else {
            "Restored \"${entry.originalName}\""
        }
        return OperationOutcome.Success(safeTarget, message)
    }

    @Synchronized
    fun restoreAll(): OperationOutcome<Int> {
        val entries = listEntries()
        var restoredCount = 0
        for (entry in entries) {
            if (restore(entry) is OperationOutcome.Success) restoredCount++
        }
        return OperationOutcome.Success(
            restoredCount,
            "Restored ${Formatters.formatCount(restoredCount, "item")}"
        )
    }

    @Synchronized
    fun deletePermanently(entry: TrashEntry): OperationOutcome<Unit> {
        ensureReady()
        val trashFile = File(entry.trashPath)
        val deleted = !trashFile.exists() || trashFile.deleteRecursively()
        if (!deleted) {
            return OperationOutcome.Failure("Could not permanently delete \"${entry.originalName}\".")
        }
        removeFromManifest(entry.id)
        return OperationOutcome.Success(Unit, "Permanently deleted \"${entry.originalName}\"")
    }

    @Synchronized
    fun emptyTrash(): OperationOutcome<Int> {
        ensureReady()
        val entries = readManifest()
        var deletedCount = 0
        trashRoot.listFiles()?.forEach { child ->
            if (child.name == MANIFEST_NAME) return@forEach
            if (child.deleteRecursively()) deletedCount++
        }
        writeManifest(emptyList())
        return OperationOutcome.Success(
            entries.size.coerceAtLeast(deletedCount),
            "Recycle Bin emptied"
        )
    }

    private fun removeFromManifest(id: String) {
        writeManifest(readManifest().filterNot { it.id == id })
    }

    private fun readManifest(): List<TrashEntry> {
        if (!manifestFile.exists()) return emptyList()
        return try {
            SimpleJson.decodeTrashEntries(manifestFile.readText(Charsets.UTF_8))
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeManifest(entries: List<TrashEntry>) {
        ensureReady()
        val tmp = File(trashRoot, "$MANIFEST_NAME.tmp")
        tmp.writeText(SimpleJson.encodeTrashEntries(entries), Charsets.UTF_8)
        if (!tmp.renameTo(manifestFile)) {
            manifestFile.writeText(SimpleJson.encodeTrashEntries(entries), Charsets.UTF_8)
            tmp.delete()
        }
    }

    private fun ensureReady() {
        if (!trashRoot.exists()) {
            trashRoot.mkdirs()
        }
    }

    companion object {
        const val TRASH_DIR_NAME = ".novafiles_trash"
        private const val MANIFEST_NAME = "manifest.json"
    }
}
