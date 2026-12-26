package app.novafiles.core.engine

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import app.novafiles.core.model.FileCategory
import app.novafiles.core.model.FileItem
import app.novafiles.core.model.StorageInfo
import app.novafiles.core.util.FileClassifier
import java.io.File
import java.util.Locale

class AndroidStorageHelper(
    private val context: Context,
    private val fileOps: FileOperationsEngine = FileOperationsEngine()
) {

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun buildAllFilesSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            } catch (_: Exception) {
                Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
    }

    fun primaryStorageRoot(): File {
        return Environment.getExternalStorageDirectory()
    }

    fun getTrashDirectory(): File {
        // Prefer external storage trash so same-volume renames are instant & atomic
        return if (hasAllFilesAccess()) {
            val externalTrash = File(primaryStorageRoot(), RecycleBinEngine.TRASH_DIR_NAME)
            if (externalTrash.exists() || externalTrash.mkdirs()) {
                // Create .nomedia so Android MediaStore never indexes trashed photos/videos
                runCatching { File(externalTrash, ".nomedia").createNewFile() }
                externalTrash
            } else {
                File(context.filesDir, RecycleBinEngine.TRASH_DIR_NAME)
            }
        } else {
            File(context.filesDir, RecycleBinEngine.TRASH_DIR_NAME)
        }
    }

    fun getStorageVolumes(): List<StorageInfo> {
        val result = mutableListOf<StorageInfo>()
        val primary = primaryStorageRoot()
        buildStorageInfo("Internal storage", primary, isPrimary = true)?.let(result::add)

        // Discover optional removable SD / USB volumes via app external dirs
        context.getExternalFilesDirs(null).forEach { dir ->
            if (dir == null) return@forEach
            val path = dir.absolutePath
            val marker = "/Android/data/"
            if (marker in path) {
                val rootPath = path.substringBefore(marker)
                val rootFile = File(rootPath)
                if (rootFile.canonicalPath != primary.canonicalPath && rootFile.exists()) {
                    buildStorageInfo("External storage (${rootFile.name})", rootFile, isPrimary = false)
                        ?.let(result::add)
                }
            }
        }
        return result
    }

    private fun buildStorageInfo(name: String, root: File, isPrimary: Boolean): StorageInfo? {
        return try {
            val stat = StatFs(root.absolutePath)
            StorageInfo(
                name = name,
                rootPath = root.absolutePath,
                totalBytes = stat.totalBytes,
                freeBytes = stat.availableBytes,
                isPrimary = isPrimary
            )
        } catch (_: Exception) {
            null
        }
    }

    fun quickCategoryFolders(): Map<FileCategory, File> {
        val root = primaryStorageRoot()
        return mapOf(
            FileCategory.IMAGES to File(root, Environment.DIRECTORY_PICTURES),
            FileCategory.VIDEOS to File(root, Environment.DIRECTORY_MOVIES),
            FileCategory.AUDIO to File(root, Environment.DIRECTORY_MUSIC),
            FileCategory.DOCUMENTS to File(root, Environment.DIRECTORY_DOCUMENTS)
        )
    }

    fun downloadsFolder(): File = File(primaryStorageRoot(), Environment.DIRECTORY_DOWNLOADS)
    fun dcimFolder(): File = File(primaryStorageRoot(), Environment.DIRECTORY_DCIM)

    fun loadRecentFiles(limit: Int = 20): List<FileItem> {
        if (!hasAllFilesAccess()) return emptyList()
        val collected = mutableListOf<FileItem>()
        // Query MediaStore for blazing fast recent files without full disk walk
        try {
            val uri = MediaStore.Files.getContentUri("external")
            val projection = arrayOf(
                MediaStore.Files.FileColumns.DATA,
                MediaStore.Files.FileColumns.SIZE,
                MediaStore.Files.FileColumns.DATE_MODIFIED
            )
            val selection = "${MediaStore.Files.FileColumns.SIZE} > 0"
            val sortOrder = "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
            context.contentResolver.query(uri, projection, selection, null, sortOrder)?.use { cursor ->
                val dataIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                while (cursor.moveToNext() && collected.size < limit) {
                    val path = if (dataIdx >= 0) cursor.getString(dataIdx) else null
                    if (path.isNullOrBlank()) continue
                    if (path.contains(RecycleBinEngine.TRASH_DIR_NAME)) continue
                    if (path.contains("/Android/data/") || path.contains("/Android/obb/")) continue
                    val f = File(path)
                    if (!f.exists() || f.isDirectory || f.name.startsWith(".")) continue
                    collected.add(fileOps.toFileItem(f))
                }
            }
        } catch (_: Exception) {
            // fallback to Downloads + DCIM top files
        }
        if (collected.isEmpty()) {
            listOf(downloadsFolder(), dcimFolder(), File(primaryStorageRoot(), Environment.DIRECTORY_DOCUMENTS))
                .filter { it.exists() && it.isDirectory }
                .flatMap { it.listFiles()?.toList().orEmpty() }
                .filter { it.isFile && !it.name.startsWith(".") }
                .sortedByDescending { it.lastModified() }
                .take(limit)
                .map { fileOps.toFileItem(it) }
                .let(collected::addAll)
        }
        return collected
    }

    fun queryCategoryFiles(category: FileCategory, limit: Int = 500): List<FileItem> {
        if (!hasAllFilesAccess()) return emptyList()
        if (category == FileCategory.ALL) return loadRecentFiles(limit)
        val results = mutableListOf<FileItem>()
        try {
            val uri = MediaStore.Files.getContentUri("external")
            val projection = arrayOf(MediaStore.Files.FileColumns.DATA)
            val sortOrder = "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
            context.contentResolver.query(uri, projection, null, null, sortOrder)?.use { cursor ->
                val dataIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                while (cursor.moveToNext() && results.size < limit) {
                    val path = if (dataIdx >= 0) cursor.getString(dataIdx) else null
                    if (path.isNullOrBlank()) continue
                    if (path.contains(RecycleBinEngine.TRASH_DIR_NAME)) continue
                    val f = File(path)
                    if (!f.exists() || f.isDirectory || f.name.startsWith(".")) continue
                    val ext = f.extension.lowercase(Locale.ROOT)
                    if (FileClassifier.classifyExtension(ext) == category) {
                        results.add(fileOps.toFileItem(f))
                    }
                }
            }
        } catch (_: Exception) {
            // ignore
        }
        return results
    }

    fun shareFiles(files: List<File>): Boolean {
        val valid = files.filter { it.exists() && it.isFile }
        if (valid.isEmpty()) return false
        return try {
            val authority = "${context.packageName}.fileprovider"
            val intent = if (valid.size == 1) {
                val uri = FileProvider.getUriForFile(context, authority, valid.first())
                val mime = FileClassifier.mimeTypeForExtension(valid.first().extension)
                Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                val uris = ArrayList(valid.map { FileProvider.getUriForFile(context, authority, it) })
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            val chooser = Intent.createChooser(intent, "Share via").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openExternal(file: File): Boolean {
        if (!file.exists()) return false
        return try {
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, file)
            val mime = FileClassifier.mimeTypeForExtension(file.extension)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open with").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        } catch (_: Exception) {
            false
        }
    }

    fun createUriForFile(file: File): Uri = Uri.fromFile(file)
}
