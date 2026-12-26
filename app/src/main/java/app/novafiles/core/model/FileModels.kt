package app.novafiles.core.model

import java.io.File

enum class FileCategory(val label: String) {
    ALL("All"),
    IMAGES("Images"),
    VIDEOS("Videos"),
    AUDIO("Audio"),
    DOCUMENTS("Documents"),
    PDFS("PDFs"),
    ARCHIVES("Archives"),
    APKS("APKs"),
    OTHER("Other")
}

enum class SortOption(val label: String) {
    NAME("Name"),
    DATE("Date modified"),
    SIZE("Size"),
    TYPE("Type")
}

enum class SortOrder(val label: String) {
    ASC("Ascending"),
    DESC("Descending")
}

enum class ViewMode(val label: String) {
    LIST("List"),
    GRID("Grid"),
    GALLERY("Gallery")
}

enum class ConflictPolicy {
    ASK,
    SKIP,
    OVERWRITE,
    KEEP_BOTH
}

enum class ThemeMode(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED Black")
}

data class FileItem(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long,
    val extension: String,
    val category: FileCategory,
    val mimeType: String,
    val childCount: Int = 0,
    val isHidden: Boolean = name.startsWith("."),
    val canRead: Boolean = true,
    val canWrite: Boolean = true
) {
    val file: File get() = File(path)
    val parentPath: String? get() = file.parent

    val isImage: Boolean get() = !isDirectory && category == FileCategory.IMAGES
    val isVideo: Boolean get() = !isDirectory && category == FileCategory.VIDEOS
    val isAudio: Boolean get() = !isDirectory && category == FileCategory.AUDIO
    val isPdf: Boolean get() = !isDirectory && category == FileCategory.PDFS
    val isArchive: Boolean get() = !isDirectory && extension.lowercase() == "zip"
}

data class StorageInfo(
    val name: String,
    val rootPath: String,
    val totalBytes: Long,
    val freeBytes: Long,
    val isPrimary: Boolean = true
) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0L)
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class CategoryStat(
    val category: FileCategory,
    val count: Int,
    val totalBytes: Long
)

data class FolderSizeStat(
    val name: String,
    val path: String,
    val totalBytes: Long,
    val fileCount: Int
)

data class StorageAnalysisReport(
    val scannedAtMillis: Long,
    val totalScannedBytes: Long,
    val totalFiles: Int,
    val totalFolders: Int,
    val categories: List<CategoryStat>,
    val topFolders: List<FolderSizeStat>
)

data class DuplicateGroup(
    val sha256: String,
    val fileSize: Long,
    val files: List<FileItem>
) {
    val wastedBytes: Long get() = if (files.size > 1) fileSize * (files.size - 1) else 0L
}

data class TrashEntry(
    val id: String,
    val originalPath: String,
    val originalName: String,
    val trashPath: String,
    val isDirectory: Boolean,
    val size: Long,
    val deletedAtMillis: Long
) {
    val originalParentPath: String get() = File(originalPath).parent ?: ""
    val extension: String
        get() = if (isDirectory) "" else originalName.substringAfterLast('.', "").lowercase()
}

data class ArchiveEntry(
    val name: String,
    val isDirectory: Boolean,
    val compressedSize: Long,
    val uncompressedSize: Long,
    val lastModified: Long,
    val crc: Long
) {
    val displayName: String
        get() = name.trimEnd('/').substringAfterLast('/')
    val compressionRatio: Int
        get() = if (uncompressedSize > 0L && compressedSize >= 0L) {
            ((1.0 - compressedSize.toDouble() / uncompressedSize.toDouble()) * 100.0)
                .toInt()
                .coerceIn(0, 99)
        } else 0
}

data class FileDetails(
    val item: FileItem,
    val folderFileCount: Int = 0,
    val folderSubdirCount: Int = 0,
    val computedTotalSize: Long = item.size,
    val permissionsText: String = "",
    val sha256: String? = null
)
