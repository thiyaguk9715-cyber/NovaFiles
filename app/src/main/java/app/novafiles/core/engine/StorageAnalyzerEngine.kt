package app.novafiles.core.engine

import app.novafiles.core.model.CategoryStat
import app.novafiles.core.model.DuplicateGroup
import app.novafiles.core.model.FileCategory
import app.novafiles.core.model.FileItem
import app.novafiles.core.model.FolderSizeStat
import app.novafiles.core.model.StorageAnalysisReport
import app.novafiles.core.util.FileClassifier
import app.novafiles.core.util.HashUtils
import java.io.File
import java.util.Locale

class StorageAnalyzerEngine(
    private val fileOps: FileOperationsEngine = FileOperationsEngine()
) {

    fun analyzeStorage(
        root: File,
        excludedPaths: Set<String> = emptySet(),
        isCancelled: () -> Boolean = { false }
    ): StorageAnalysisReport {
        val counts = mutableMapOf<FileCategory, Int>()
        val sizes = mutableMapOf<FileCategory, Long>()
        var totalBytes = 0L
        var totalFiles = 0
        var totalFolders = 0
        val topLevelStats = mutableListOf<FolderSizeStat>()

        if (!root.exists() || !root.isDirectory) {
            return StorageAnalysisReport(
                scannedAtMillis = System.currentTimeMillis(),
                totalScannedBytes = 0L,
                totalFiles = 0,
                totalFolders = 0,
                categories = emptyList(),
                topFolders = emptyList()
            )
        }

        val topChildren = try {
            root.listFiles() ?: emptyArray()
        } catch (_: SecurityException) {
            emptyArray()
        }

        for (child in topChildren) {
            if (isCancelled()) break
            if (child.absolutePath in excludedPaths) continue
            if (child.name == RecycleBinEngine.TRASH_DIR_NAME) continue
            if (child.isDirectory) {
                totalFolders++
                var folderBytes = 0L
                var folderFiles = 0
                val stack = ArrayDeque<File>()
                stack.add(child)
                while (stack.isNotEmpty() && !isCancelled()) {
                    val current = stack.removeFirst()
                    val children = try {
                        current.listFiles() ?: continue
                    } catch (_: SecurityException) {
                        continue
                    }
                    for (entry in children) {
                        if (isCancelled()) break
                        if (entry.absolutePath in excludedPaths) continue
                        if (entry.name == RecycleBinEngine.TRASH_DIR_NAME) continue
                        if (entry.isDirectory) {
                            totalFolders++
                            stack.addLast(entry)
                        } else {
                            val len = entry.length()
                            val cat = FileClassifier.classifyExtension(entry.extension.lowercase(Locale.ROOT))
                            counts[cat] = (counts[cat] ?: 0) + 1
                            sizes[cat] = (sizes[cat] ?: 0L) + len
                            totalBytes += len
                            totalFiles++
                            folderBytes += len
                            folderFiles++
                        }
                    }
                }
                if (folderBytes > 0L || folderFiles > 0) {
                    topLevelStats.add(
                        FolderSizeStat(
                            name = child.name,
                            path = child.absolutePath,
                            totalBytes = folderBytes,
                            fileCount = folderFiles
                        )
                    )
                }
            } else {
                val len = child.length()
                val cat = FileClassifier.classifyExtension(child.extension.lowercase(Locale.ROOT))
                counts[cat] = (counts[cat] ?: 0) + 1
                sizes[cat] = (sizes[cat] ?: 0L) + len
                totalBytes += len
                totalFiles++
            }
        }

        val categoryStats = FileCategory.entries
            .filter { it != FileCategory.ALL }
            .map { cat ->
                CategoryStat(
                    category = cat,
                    count = counts[cat] ?: 0,
                    totalBytes = sizes[cat] ?: 0L
                )
            }
            .filter { it.count > 0 }
            .sortedByDescending { it.totalBytes }

        return StorageAnalysisReport(
            scannedAtMillis = System.currentTimeMillis(),
            totalScannedBytes = totalBytes,
            totalFiles = totalFiles,
            totalFolders = totalFolders,
            categories = categoryStats,
            topFolders = topLevelStats.sortedByDescending { it.totalBytes }.take(12)
        )
    }

    fun findLargeFiles(
        root: File,
        minSizeBytes: Long,
        maxResults: Int = 250,
        excludedPaths: Set<String> = emptySet(),
        isCancelled: () -> Boolean = { false }
    ): List<FileItem> {
        if (!root.exists() || !root.isDirectory) return emptyList()
        val found = mutableListOf<FileItem>()
        val stack = ArrayDeque<File>()
        stack.add(root)
        while (stack.isNotEmpty() && !isCancelled()) {
            val current = stack.removeFirst()
            if (current.absolutePath in excludedPaths) continue
            if (current.name == RecycleBinEngine.TRASH_DIR_NAME) continue
            val children = try {
                current.listFiles() ?: continue
            } catch (_: SecurityException) {
                continue
            }
            for (child in children) {
                if (isCancelled()) break
                if (child.absolutePath in excludedPaths) continue
                if (child.name == RecycleBinEngine.TRASH_DIR_NAME) continue
                if (child.isDirectory) {
                    stack.addLast(child)
                } else if (child.length() >= minSizeBytes) {
                    found.add(fileOps.toFileItem(child))
                }
            }
        }
        return found.sortedByDescending { it.size }.take(maxResults)
    }

    /**
     * Three-stage duplicate detection for speed and accuracy:
     * 1. Group by exact file byte size (only sizes with 2+ files advance).
     * 2. Group by partial SHA-256 (first + last 128 KB).
     * 3. Confirm with full-file SHA-256.
     */
    fun findDuplicates(
        root: File,
        minSizeBytes: Long = 1L,
        excludedPaths: Set<String> = emptySet(),
        onProgress: ((String) -> Unit)? = null,
        isCancelled: () -> Boolean = { false }
    ): List<DuplicateGroup> {
        if (!root.exists() || !root.isDirectory) return emptyList()
        onProgress?.invoke("Scanning files…")
        val bySize = mutableMapOf<Long, MutableList<File>>()
        val stack = ArrayDeque<File>()
        stack.add(root)
        while (stack.isNotEmpty() && !isCancelled()) {
            val current = stack.removeFirst()
            if (current.absolutePath in excludedPaths) continue
            if (current.name == RecycleBinEngine.TRASH_DIR_NAME) continue
            val children = try {
                current.listFiles() ?: continue
            } catch (_: SecurityException) {
                continue
            }
            for (child in children) {
                if (isCancelled()) break
                if (child.absolutePath in excludedPaths) continue
                if (child.name == RecycleBinEngine.TRASH_DIR_NAME) continue
                if (child.isDirectory) {
                    stack.addLast(child)
                } else {
                    val len = child.length()
                    if (len >= minSizeBytes && child.canRead()) {
                        bySize.getOrPut(len) { mutableListOf() }.add(child)
                    }
                }
            }
        }

        val sizeCandidates = bySize.values.filter { it.size >= 2 }
        if (sizeCandidates.isEmpty() || isCancelled()) return emptyList()

        onProgress?.invoke("Comparing fingerprints…")
        val byPartial = mutableMapOf<String, MutableList<File>>()
        for (group in sizeCandidates) {
            if (isCancelled()) return emptyList()
            for (file in group) {
                if (isCancelled()) return emptyList()
                try {
                    val partial = HashUtils.partialSha256(file)
                    byPartial.getOrPut(partial) { mutableListOf() }.add(file)
                } catch (_: Exception) {
                    // skip unreadable files
                }
            }
        }

        val partialCandidates = byPartial.values.filter { it.size >= 2 }
        if (partialCandidates.isEmpty() || isCancelled()) return emptyList()

        onProgress?.invoke("Verifying SHA-256 checksums…")
        val byFull = mutableMapOf<String, MutableList<File>>()
        for (group in partialCandidates) {
            if (isCancelled()) return emptyList()
            for (file in group) {
                if (isCancelled()) return emptyList()
                try {
                    val full = HashUtils.fullSha256(file)
                    byFull.getOrPut(full) { mutableListOf() }.add(file)
                } catch (_: Exception) {
                    // skip unreadable files
                }
            }
        }

        return byFull.entries
            .filter { it.value.size >= 2 }
            .map { (hash, files) ->
                val items = files.map { fileOps.toFileItem(it) }
                    .sortedByDescending { it.lastModified }
                DuplicateGroup(
                    sha256 = hash,
                    fileSize = items.first().size,
                    files = items
                )
            }
            .sortedByDescending { it.wastedBytes }
    }
}
