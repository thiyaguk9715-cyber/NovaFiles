package app.novafiles.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.ThumbnailUtils
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import app.novafiles.core.model.FileItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 100% offline in-memory LRU thumbnail cache for images and video frames.
 * Zero network dependencies, safe downsampling, and EXIF rotation aware.
 */
object LocalThumbnailCache {
    private val maxKb = (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceIn(4096, 32768)
    private val cache = object : LruCache<String, Bitmap>(maxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    fun get(key: String): Bitmap? = cache.get(key)

    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }

    fun clear() {
        cache.evictAll()
    }

    fun loadBitmap(path: String, isVideo: Boolean, targetPx: Int = 256): Bitmap? {
        val cacheKey = "${if (isVideo) "v" else "i"}:${targetPx}:$path"
        cache.get(cacheKey)?.let { return it }
        val file = File(path)
        if (!file.exists() || !file.canRead()) return null

        val bmp = try {
            if (isVideo) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ThumbnailUtils.createVideoThumbnail(file, Size(targetPx, targetPx), null)
                } else {
                    @Suppress("DEPRECATION")
                    ThumbnailUtils.createVideoThumbnail(
                        path,
                        android.provider.MediaStore.Video.Thumbnails.MINI_KIND
                    )
                }
            } else {
                decodeSampledImage(path, targetPx)
            }
        } catch (_: Throwable) {
            null
        }
        if (bmp != null) {
            cache.put(cacheKey, bmp)
        }
        return bmp
    }

    fun decodeSampledImage(path: String, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxSide / (sampleSize * 2) >= maxDimension) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = BitmapFactory.decodeFile(path, opts) ?: return null
        return rotateIfNeeded(decoded, path)
    }

    private fun rotateIfNeeded(bitmap: Bitmap, path: String): Bitmap {
        return try {
            val exif = ExifInterface(path)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees == 0f) return bitmap
            val matrix = Matrix().apply { postRotate(degrees) }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated !== bitmap) bitmap.recycle()
            rotated
        } catch (_: Throwable) {
            bitmap
        }
    }
}

@Composable
fun LocalFileThumbnail(
    item: FileItem,
    modifier: Modifier = Modifier,
    targetPx: Int = 220,
    contentScale: ContentScale = ContentScale.Crop,
    fallback: @Composable () -> Unit
) {
    val canThumb = item.isImage || item.isVideo
    if (!canThumb) {
        fallback()
        return
    }
    var imageBitmap by remember(item.path, item.lastModified, targetPx) {
        val key = "${if (item.isVideo) "v" else "i"}:${targetPx}:${item.path}"
        mutableStateOf<ImageBitmap?>(LocalThumbnailCache.get(key)?.asImageBitmap())
    }
    LaunchedEffect(item.path, item.lastModified, targetPx) {
        if (imageBitmap == null) {
            val loaded = withContext(Dispatchers.IO) {
                LocalThumbnailCache.loadBitmap(item.path, item.isVideo, targetPx)
            }
            imageBitmap = loaded?.asImageBitmap()
        }
    }
    val bmp = imageBitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = item.name,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        fallback()
    }
}
