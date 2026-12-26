package app.novafiles.core.util

import app.novafiles.core.model.FileCategory
import java.io.File
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val sizeUnits = arrayOf("B", "KB", "MB", "GB", "TB")
    private val decimalFormat = DecimalFormat("#,##0.#")

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        var value = bytes.toDouble()
        var unitIndex = 0
        while (value >= 1024.0 && unitIndex < sizeUnits.lastIndex) {
            value /= 1024.0
            unitIndex++
        }
        return if (unitIndex == 0) {
            "${bytes} B"
        } else {
            "${decimalFormat.format(value)} ${sizeUnits[unitIndex]}"
        }
    }

    fun formatDate(timestampMillis: Long): String {
        if (timestampMillis <= 0L) return "Unknown"
        val formatter = SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault())
        return formatter.format(Date(timestampMillis))
    }

    fun formatShortDate(timestampMillis: Long): String {
        if (timestampMillis <= 0L) return "—"
        val now = System.currentTimeMillis()
        val diff = now - timestampMillis
        val oneMinute = 60_000L
        val oneHour = 3_600_000L
        val oneDay = 86_400_000L
        return when {
            diff in 0 until oneMinute -> "Just now"
            diff in oneMinute until oneHour -> "${diff / oneMinute}m ago"
            diff in oneHour until oneDay -> "${diff / oneHour}h ago"
            diff in oneDay until (oneDay * 7) -> "${diff / oneDay}d ago"
            else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestampMillis))
        }
    }

    fun formatDuration(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0L) / 1000L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatCount(count: Int, singular: String, plural: String = "${singular}s"): String {
        return "$count ${if (count == 1) singular else plural}"
    }

    fun isValidFileName(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed == "." || trimmed == "..") return false
        val illegal = charArrayOf('/', '\\', '\u0000')
        return trimmed.none { it in illegal }
    }

    fun uniqueTarget(target: File): File {
        if (!target.exists()) return target
        val parent = target.parentFile ?: return target
        val isDir = target.isDirectory
        val name = target.name
        val dotIndex = if (!isDir) name.lastIndexOf('.') else -1
        val base = if (dotIndex > 0) name.substring(0, dotIndex) else name
        val ext = if (dotIndex > 0) name.substring(dotIndex) else ""
        var counter = 1
        while (counter < 10_000) {
            val candidate = File(parent, "$base ($counter)$ext")
            if (!candidate.exists()) return candidate
            counter++
        }
        return File(parent, "${base}_${System.currentTimeMillis()}$ext")
    }

    fun friendlyPath(path: String, primaryRoot: String?): String {
        if (!primaryRoot.isNullOrBlank() && path.startsWith(primaryRoot)) {
            val rel = path.removePrefix(primaryRoot).trimStart('/')
            return if (rel.isEmpty()) "Internal storage" else "Internal storage / ${rel.replace("/", " / ")}"
        }
        return path
    }
}

object FileClassifier {
    private val imageExts = setOf(
        "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "avif", "dng", "svg"
    )
    private val videoExts = setOf(
        "mp4", "mkv", "mov", "avi", "webm", "flv", "wmv", "m4v", "3gp", "ts"
    )
    private val audioExts = setOf(
        "mp3", "wav", "flac", "aac", "ogg", "m4a", "opus", "wma", "amr", "mid", "midi"
    )
    private val documentExts = setOf(
        "txt", "md", "doc", "docx", "rtf", "odt", "xls", "xlsx", "ods", "csv",
        "ppt", "pptx", "odp", "json", "xml", "yaml", "yml", "log", "html", "htm",
        "kt", "java", "py", "js", "ts", "c", "cpp", "h", "sh", "gradle", "properties", "epub"
    )
    private val archiveExts = setOf(
        "zip", "rar", "7z", "tar", "gz", "tgz", "bz2", "xz", "iso"
    )
    private val apkExts = setOf("apk", "apks", "xapk", "aab")

    fun classifyExtension(extension: String): FileCategory {
        val ext = extension.lowercase(Locale.ROOT)
        return when {
            ext == "pdf" -> FileCategory.PDFS
            ext in imageExts -> FileCategory.IMAGES
            ext in videoExts -> FileCategory.VIDEOS
            ext in audioExts -> FileCategory.AUDIO
            ext in documentExts -> FileCategory.DOCUMENTS
            ext in archiveExts -> FileCategory.ARCHIVES
            ext in apkExts -> FileCategory.APKS
            else -> FileCategory.OTHER
        }
    }

    fun mimeTypeForExtension(extension: String): String {
        return when (extension.lowercase(Locale.ROOT)) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "bmp" -> "image/bmp"
            "heic", "heif" -> "image/heif"
            "avif" -> "image/avif"
            "svg" -> "image/svg+xml"
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "mov" -> "video/quicktime"
            "avi" -> "video/x-msvideo"
            "webm" -> "video/webm"
            "3gp" -> "video/3gpp"
            "mp3" -> "audio/mpeg"
            "wav" -> "audio/wav"
            "flac" -> "audio/flac"
            "aac" -> "audio/aac"
            "ogg", "opus" -> "audio/ogg"
            "m4a" -> "audio/mp4"
            "pdf" -> "application/pdf"
            "zip" -> "application/zip"
            "rar" -> "application/vnd.rar"
            "7z" -> "application/x-7z-compressed"
            "tar" -> "application/x-tar"
            "gz", "tgz" -> "application/gzip"
            "apk" -> "application/vnd.android.package-archive"
            "txt", "md", "log", "kt", "java", "py", "sh", "gradle", "properties" -> "text/plain"
            "csv" -> "text/csv"
            "html", "htm" -> "text/html"
            "json" -> "application/json"
            "xml" -> "application/xml"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "ppt" -> "application/vnd.ms-powerpoint"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "epub" -> "application/epub+zip"
            else -> "*/*"
        }
    }

    fun isTextPreviewable(extension: String): Boolean {
        val ext = extension.lowercase(Locale.ROOT)
        return ext in setOf(
            "txt", "md", "json", "xml", "yaml", "yml", "csv", "log",
            "kt", "java", "py", "js", "ts", "c", "cpp", "h", "sh", "gradle", "properties", "html", "htm"
        )
    }
}
