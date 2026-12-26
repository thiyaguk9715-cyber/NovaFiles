package app.novafiles.core.model

enum class ClipboardMode {
    COPY,
    MOVE
}

data class ClipboardState(
    val paths: List<String>,
    val mode: ClipboardMode
) {
    val count: Int get() = paths.size
    val label: String get() = if (mode == ClipboardMode.COPY) "Copy" else "Move"
}

data class TransferProgress(
    val title: String,
    val currentFile: String,
    val completedItems: Int,
    val totalItems: Int,
    val bytesProcessed: Long = 0L,
    val totalBytes: Long = 0L
) {
    val fraction: Float
        get() = when {
            totalBytes > 0L -> (bytesProcessed.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            totalItems > 0 -> (completedItems.toFloat() / totalItems.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
}

sealed interface OperationOutcome<out T> {
    data class Success<T>(val value: T, val message: String? = null) : OperationOutcome<T>
    data class Failure(val message: String, val cause: Throwable? = null) : OperationOutcome<Nothing>
}
