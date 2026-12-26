package app.novafiles.core.engine

import app.novafiles.core.model.ConflictPolicy
import app.novafiles.core.model.FileCategory
import app.novafiles.core.model.FileDetails
import app.novafiles.core.model.FileItem
import app.novafiles.core.model.OperationOutcome
import app.novafiles.core.model.SortOption
import app.novafiles.core.model.SortOrder
import app.novafiles.core.util.FileClassifier
import app.novafiles.core.util.Formatters
import app.novafiles.core.util.HashUtils
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale

class FileOperationsEngine {

    fun toFileItem(file: File): FileItem {
        val isDir = file.isDirectory
        val ext = if (isDir) "" else file.extension.lowercase(Locale.ROOT)
        val category = if (isDir) FileCategory.ALL else FileClassifier.classifyExtension(ext)
        val mime = if (isDir) "inode/directory" else FileClassifier.mimeTypeForExtension(ext)
        val childCount = if (isDir) {
            try {
                file.list()?.size ?: 0
            } catch (_: SecurityException) {
                0
            }
        } else 0
        return FileItem(
            path = file.absolutePath,
            name = file.name,
            isDirectory = isDir,
            size = if (isDir) 0L else file.length(),
            lastModified = file.lastModified(),
            extension = ext,
            category = category,
            mimeType = mime,
            childCount = childCount,
            isHidden = file.isHidden || file.name.startsWith("."),
            canRead = file.canRead(),
            canWrite = file.canWrite()
        )
    }

    fun listDirectory(
        directory: File,
        showHidden: Boolean = false,
        sortOption: SortOption = SortOption.NAME,
        sortOrder: SortOrder = SortOrder.ASC,
        categoryFilter: FileCategory = FileCategory.ALL,
        excludedDirNames: Set<String> = emptySet()
    ): List<FileItem> {
        if (!directory.exists() || !directory.isDirectory) return emptyList()
        val children = try {
            directory.listFiles() ?: emptyArray()
        } catch (_: SecurityException) {
            emptyArray()
        }
        val items = children.asSequence()
            .filter { showHidden || !it.name.startsWith(".") }
            .filter { it.name !in excludedDirNames }
            .map { toFileItem(it) }
            .filter { item ->
                categoryFilter == FileCategory.ALL || item.isDirectory || item.category == categoryFilter
            }
            .toList()
        return sortItems(items, sortOption, sortOrder)
    }

    fun sortItems(
        items: List<FileItem>,
        sortOption: SortOption,
        sortOrder: SortOrder
    ): List<FileItem> {
        val comparator: Comparator<FileItem> = when (sortOption) {
            SortOption.NAME -> compareBy<FileItem, String>(String.CASE_INSENSITIVE_ORDER) { it.name }
            SortOption.DATE -> compareBy<FileItem> { it.lastModified }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            SortOption.SIZE -> compareBy<FileItem> { it.size }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            SortOption.TYPE -> compareBy<FileItem> { it.extension.lowercase(Locale.ROOT) }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        }
        val ordered = if (sortOrder == SortOrder.ASC) comparator else comparator.reversed()
        // Always keep folders grouped before files for predictable file manager navigation
        return items.sortedWith(compareBy<FileItem> { !it.isDirectory }.then(ordered))
    }

    fun search(
        root: File,
        query: String,
        showHidden: Boolean = false,
        categoryFilter: FileCategory = FileCategory.ALL,
        maxResults: Int = 500,
        excludedPaths: Set<String> = emptySet(),
        isCancelled: () -> Boolean = { false }
    ): List<FileItem> {
        val trimmed = query.trim().lowercase(Locale.ROOT)
        if (trimmed.isEmpty() && categoryFilter == FileCategory.ALL) return emptyList()
        if (!root.exists() || !root.isDirectory) return emptyList()

        val results = mutableListOf<FileItem>()
        val stack = ArrayDeque<File>()
        stack.add(root)
        while (stack.isNotEmpty() && results.size < maxResults && !isCancelled()) {
            val current = stack.removeFirst()
            if (current.absolutePath in excludedPaths) continue
            val children = try {
                current.listFiles() ?: continue
            } catch (_: SecurityException) {
                continue
            }
            for (child in children) {
                if (isCancelled() || results.size >= maxResults) break
                if (!showHidden && child.name.startsWith(".")) continue
                if (child.absolutePath in excludedPaths) continue
                val isDir = child.isDirectory
                val ext = if (isDir) "" else child.extension.lowercase(Locale.ROOT)
                val cat = if (isDir) FileCategory.ALL else FileClassifier.classifyExtension(ext)
                val nameMatches = trimmed.isEmpty() || child.name.lowercase(Locale.ROOT).contains(trimmed)
                val catMatches = categoryFilter == FileCategory.ALL || (!isDir && cat == categoryFilter)
                if (nameMatches && catMatches) {
                    if (categoryFilter == FileCategory.ALL || !isDir) {
                        results.add(toFileItem(child))
                    }
                }
                if (isDir) {
                    stack.addLast(child)
                }
            }
        }
        return sortItems(results, SortOption.NAME, SortOrder.ASC)
    }

    fun createFolder(parent: File, name: String): OperationOutcome<FileItem> {
        val trimmed = name.trim()
        if (!Formatters.isValidFileName(trimmed)) {
            return OperationOutcome.Failure("Invalid folder name.")
        }
        if (!parent.exists() || !parent.isDirectory) {
            return OperationOutcome.Failure("Parent directory does not exist.")
        }
        val target = File(parent, trimmed)
        if (target.exists()) {
            return OperationOutcome.Failure("A file or folder named \"$trimmed\" already exists.")
        }
        return if (target.mkdir()) {
            OperationOutcome.Success(toFileItem(target), "Folder created")
        } else {
            OperationOutcome.Failure("Could not create folder \"$trimmed\".")
        }
    }

    fun rename(item: File, newName: String): OperationOutcome<FileItem> {
        val trimmed = newName.trim()
        if (!Formatters.isValidFileName(trimmed)) {
            return OperationOutcome.Failure("Invalid name.")
        }
        if (!item.exists()) {
            return OperationOutcome.Failure("Source no longer exists.")
        }
        if (item.name == trimmed) {
            return OperationOutcome.Success(toFileItem(item))
        }
        val parent = item.parentFile ?: return OperationOutcome.Failure("Cannot rename root directory.")
        val target = File(parent, trimmed)
        // Allow case-only renames on case-insensitive file systems
        val isCaseOnlyRename = item.name.equals(trimmed, ignoreCase = true)
        if (target.exists() && !isCaseOnlyRename) {
            return OperationOutcome.Failure("\"$trimmed\" already exists in this folder.")
        }
        val success = if (isCaseOnlyRename) {
            val temp = File(parent, ".novafiles_tmp_${System.nanoTime()}")
            item.renameTo(temp) && temp.renameTo(target)
        } else {
            item.renameTo(target)
        }
        return if (success) {
            OperationOutcome.Success(toFileItem(target), "Renamed to $trimmed")
        } else {
            OperationOutcome.Failure("Could not rename \"${item.name}\".")
        }
    }

    fun copy(
        source: File,
        destinationDir: File,
        conflictPolicy: ConflictPolicy = ConflictPolicy.KEEP_BOTH,
        onBytesCopied: ((Long) -> Unit)? = null,
        isCancelled: () -> Boolean = { false }
    ): OperationOutcome<FileItem> {
        if (!source.exists()) {
            return OperationOutcome.Failure("\"${source.name}\" does not exist.")
        }
        if (!destinationDir.exists() && !destinationDir.mkdirs()) {
            return OperationOutcome.Failure("Destination folder cannot be created.")
        }
        if (!destinationDir.isDirectory) {
            return OperationOutcome.Failure("Destination is not a folder.")
        }
        if (source.isDirectory && isDescendantOrSame(source, destinationDir)) {
            return OperationOutcome.Failure("Cannot copy a folder into itself.")
        }
        val rawTarget = File(destinationDir, source.name)
        val target = resolveConflictTarget(rawTarget, conflictPolicy)
            ?: return OperationOutcome.Success(toFileItem(rawTarget), "Skipped ${source.name}")

        return try {
            copyRecursive(source, target, conflictPolicy, onBytesCopied, isCancelled)
            OperationOutcome.Success(toFileItem(target), "Copied ${source.name}")
        } catch (e: CancellationException) {
            OperationOutcome.Failure("Copy cancelled.")
        } catch (e: Exception) {
            OperationOutcome.Failure("Copy failed: ${e.message ?: "I/O error"}", e)
        }
    }

    fun move(
        source: File,
        destinationDir: File,
        conflictPolicy: ConflictPolicy = ConflictPolicy.KEEP_BOTH,
        onBytesCopied: ((Long) -> Unit)? = null,
        isCancelled: () -> Boolean = { false }
    ): OperationOutcome<FileItem> {
        if (!source.exists()) {
            return OperationOutcome.Failure("\"${source.name}\" does not exist.")
        }
        if (!destinationDir.exists() && !destinationDir.mkdirs()) {
            return OperationOutcome.Failure("Destination folder cannot be created.")
        }
        if (!destinationDir.isDirectory) {
            return OperationOutcome.Failure("Destination is not a folder.")
        }
        if (source.isDirectory && isDescendantOrSame(source, destinationDir)) {
            return OperationOutcome.Failure("Cannot move a folder into itself.")
        }
        val sourceParent = source.parentFile?.canonicalPath
        val destCanonical = destinationDir.canonicalPath
        if (sourceParent == destCanonical) {
            return OperationOutcome.Success(toFileItem(source), "Already in destination folder")
        }
        val rawTarget = File(destinationDir, source.name)
        val target = resolveConflictTarget(rawTarget, conflictPolicy)
            ?: return OperationOutcome.Success(toFileItem(rawTarget), "Skipped ${source.name}")

        if (conflictPolicy == ConflictPolicy.OVERWRITE && target.exists() && target.canonicalPath != source.canonicalPath) {
            target.deleteRecursively()
        }

        // Fast atomic rename when on the same mount
        if (source.renameTo(target)) {
            return OperationOutcome.Success(toFileItem(target), "Moved ${source.name}")
        }

        // Cross-volume fallback: copy then delete source
        return try {
            copyRecursive(source, target, conflictPolicy, onBytesCopied, isCancelled)
            if (isCancelled()) {
                return OperationOutcome.Failure("Move cancelled.")
            }
            if (!source.deleteRecursively()) {
                return OperationOutcome.Failure("Copied to destination, but could not remove original \"${source.name}\".")
            }
            OperationOutcome.Success(toFileItem(target), "Moved ${source.name}")
        } catch (e: CancellationException) {
            OperationOutcome.Failure("Move cancelled.")
        } catch (e: Exception) {
            OperationOutcome.Failure("Move failed: ${e.message ?: "I/O error"}", e)
        }
    }

    fun hasConflicts(sources: List<File>, destinationDir: File): List<String> {
        return sources.mapNotNull { src ->
            val target = File(destinationDir, src.name)
            if (target.exists() && target.canonicalPath != src.canonicalPath) src.name else null
        }
    }

    fun buildDetails(item: File, computeChecksum: Boolean = false): FileDetails {
        val fileItem = toFileItem(item)
        var fileCount = 0
        var dirCount = 0
        var totalSize = fileItem.size
        if (item.isDirectory) {
            totalSize = 0L
            item.walkTopDown().forEach { entry ->
                if (entry == item) return@forEach
                if (entry.isDirectory) {
                    dirCount++
                } else {
                    fileCount++
                    totalSize += entry.length()
                }
            }
        }
        val perms = buildString {
            append(if (item.isDirectory) 'd' else '-')
            append(if (item.canRead()) 'r' else '-')
            append(if (item.canWrite()) 'w' else '-')
            append(if (item.canExecute()) 'x' else '-')
        }
        val hash = if (computeChecksum && item.isFile && item.canRead()) {
            try {
                HashUtils.fullSha256(item)
            } catch (_: Exception) {
                null
            }
        } else null
        return FileDetails(
            item = fileItem,
            folderFileCount = fileCount,
            folderSubdirCount = dirCount,
            computedTotalSize = totalSize,
            permissionsText = perms,
            sha256 = hash
        )
    }

    fun computeSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        var total = 0L
        try {
            file.walkTopDown().forEach { entry ->
                if (entry.isFile) total += entry.length()
            }
        } catch (_: SecurityException) {
            // ignore inaccessible children
        }
        return total
    }

    fun isDescendantOrSame(sourceDir: File, targetDir: File): Boolean {
        val srcPath = sourceDir.canonicalPath
        val dstPath = targetDir.canonicalPath
        return dstPath == srcPath || dstPath.startsWith(srcPath + File.separator)
    }

    private fun resolveConflictTarget(rawTarget: File, policy: ConflictPolicy): File? {
        if (!rawTarget.exists()) return rawTarget
        return when (policy) {
            ConflictPolicy.SKIP -> null
            ConflictPolicy.OVERWRITE -> rawTarget
            ConflictPolicy.KEEP_BOTH, ConflictPolicy.ASK -> Formatters.uniqueTarget(rawTarget)
        }
    }

    private fun copyRecursive(
        src: File,
        dst: File,
        policy: ConflictPolicy,
        onBytesCopied: ((Long) -> Unit)?,
        isCancelled: () -> Boolean
    ) {
        if (isCancelled()) throw CancellationException()
        if (src.isDirectory) {
            if (!dst.exists() && !dst.mkdirs()) {
                throw IOException("Failed to create directory ${dst.name}")
            }
            val children = src.listFiles() ?: return
            for (child in children) {
                if (isCancelled()) throw CancellationException()
                val rawChildDst = File(dst, child.name)
                val childDst = if (child.isDirectory) rawChildDst else {
                    resolveConflictTarget(rawChildDst, policy) ?: continue
                }
                copyRecursive(child, childDst, policy, onBytesCopied, isCancelled)
            }
        } else {
            dst.parentFile?.let { parent ->
                if (!parent.exists()) parent.mkdirs()
            }
            FileInputStream(src).use { input ->
                FileOutputStream(dst).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        if (isCancelled()) throw CancellationException()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        onBytesCopied?.invoke(read.toLong())
                    }
                    output.flush()
                }
            }
            dst.setLastModified(src.lastModified())
        }
    }

    private class CancellationException : RuntimeException()
}
