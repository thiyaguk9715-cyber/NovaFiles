package app.novafiles.core.engine

import app.novafiles.core.model.ArchiveEntry
import app.novafiles.core.model.OperationOutcome
import app.novafiles.core.util.Formatters
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Pure JVM ZIP archive engine using java.util.zip with strict Zip Slip path traversal
 * protection for safe extraction and archive preview.
 */
class ArchiveEngine {

    fun listZipEntries(zipFile: File): OperationOutcome<List<ArchiveEntry>> {
        if (!zipFile.exists() || !zipFile.isFile) {
            return OperationOutcome.Failure("Archive not found.")
        }
        return try {
            val entries = mutableListOf<ArchiveEntry>()
            ZipFile(zipFile).use { zf ->
                val enumEntries = zf.entries()
                while (enumEntries.hasMoreElements()) {
                    val ze = enumEntries.nextElement()
                    entries.add(
                        ArchiveEntry(
                            name = ze.name,
                            isDirectory = ze.isDirectory,
                            compressedSize = ze.compressedSize.coerceAtLeast(0L),
                            uncompressedSize = ze.size.coerceAtLeast(0L),
                            lastModified = ze.time.coerceAtLeast(0L),
                            crc = ze.crc
                        )
                    )
                }
            }
            OperationOutcome.Success(
                entries.sortedWith(compareBy<ArchiveEntry> { !it.isDirectory }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
            )
        } catch (e: Exception) {
            OperationOutcome.Failure("Could not read archive: ${e.message ?: "Invalid ZIP"}", e)
        }
    }

    fun createZip(
        sources: List<File>,
        outputZip: File,
        onProgress: ((currentName: String, done: Int, total: Int) -> Unit)? = null,
        isCancelled: () -> Boolean = { false }
    ): OperationOutcome<File> {
        val validSources = sources.filter { it.exists() }
        if (validSources.isEmpty()) {
            return OperationOutcome.Failure("No valid files selected to compress.")
        }
        val target = Formatters.uniqueTarget(outputZip)
        target.parentFile?.let { if (!it.exists()) it.mkdirs() }

        val filesToPack = mutableListOf<Pair<File, String>>()
        for (src in validSources) {
            if (src.isDirectory) {
                val base = src.parentFile?.canonicalPath ?: src.canonicalPath
                src.walkTopDown().forEach { entry ->
                    if (entry.canonicalPath == target.canonicalPath) return@forEach
                    val rel = entry.canonicalPath.removePrefix(base).trimStart(File.separatorChar)
                        .replace(File.separatorChar, '/')
                    if (rel.isEmpty()) return@forEach
                    filesToPack.add(entry to if (entry.isDirectory) "$rel/" else rel)
                }
            } else {
                if (src.canonicalPath != target.canonicalPath) {
                    filesToPack.add(src to src.name)
                }
            }
        }

        if (filesToPack.isEmpty()) {
            return OperationOutcome.Failure("No files to compress.")
        }

        return try {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(target))).use { zos ->
                val buffer = ByteArray(64 * 1024)
                filesToPack.forEachIndexed { index, (file, entryName) ->
                    if (isCancelled()) throw IOException("Compression cancelled.")
                    onProgress?.invoke(file.name, index, filesToPack.size)
                    val ze = ZipEntry(entryName).apply {
                        time = file.lastModified()
                    }
                    zos.putNextEntry(ze)
                    if (file.isFile) {
                        BufferedInputStream(FileInputStream(file)).use { bis ->
                            while (true) {
                                if (isCancelled()) throw IOException("Compression cancelled.")
                                val read = bis.read(buffer)
                                if (read <= 0) break
                                zos.write(buffer, 0, read)
                            }
                        }
                    }
                    zos.closeEntry()
                }
            }
            OperationOutcome.Success(target, "Created ${target.name}")
        } catch (e: Exception) {
            target.delete()
            OperationOutcome.Failure("ZIP creation failed: ${e.message ?: "I/O error"}", e)
        }
    }

    fun extractZip(
        zipFile: File,
        destinationDir: File,
        onProgress: ((currentName: String, count: Int) -> Unit)? = null,
        isCancelled: () -> Boolean = { false }
    ): OperationOutcome<File> {
        if (!zipFile.exists() || !zipFile.isFile) {
            return OperationOutcome.Failure("Archive not found.")
        }
        val targetRoot = Formatters.uniqueTarget(destinationDir)
        if (!targetRoot.exists() && !targetRoot.mkdirs()) {
            return OperationOutcome.Failure("Could not create extraction folder.")
        }
        val canonicalRoot = targetRoot.canonicalPath + File.separator

        return try {
            var count = 0
            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    if (isCancelled()) throw IOException("Extraction cancelled.")
                    val entry = zis.nextEntry ?: break
                    val outFile = safeResolve(targetRoot, canonicalRoot, entry.name)
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
                        BufferedOutputStream(FileOutputStream(outFile)).use { bos ->
                            while (true) {
                                if (isCancelled()) throw IOException("Extraction cancelled.")
                                val read = zis.read(buffer)
                                if (read <= 0) break
                                bos.write(buffer, 0, read)
                            }
                        }
                        if (entry.time > 0) {
                            outFile.setLastModified(entry.time)
                        }
                    }
                    count++
                    onProgress?.invoke(entry.name, count)
                    zis.closeEntry()
                }
            }
            OperationOutcome.Success(
                targetRoot,
                "Extracted ${Formatters.formatCount(count, "entry", "entries")} to ${targetRoot.name}"
            )
        } catch (e: SecurityException) {
            OperationOutcome.Failure("Blocked unsafe archive entry (path traversal detected).", e)
        } catch (e: Exception) {
            OperationOutcome.Failure("Extraction failed: ${e.message ?: "Corrupt archive"}", e)
        }
    }

    fun extractSingleEntry(
        zipFile: File,
        entryName: String,
        destinationDir: File
    ): OperationOutcome<File> {
        if (!zipFile.exists() || !zipFile.isFile) {
            return OperationOutcome.Failure("Archive not found.")
        }
        if (!destinationDir.exists() && !destinationDir.mkdirs()) {
            return OperationOutcome.Failure("Could not create destination folder.")
        }
        return try {
            ZipFile(zipFile).use { zf ->
                val ze = zf.getEntry(entryName)
                    ?: return OperationOutcome.Failure("Entry not found inside archive.")
                if (ze.isDirectory) {
                    return OperationOutcome.Failure("Cannot preview a folder entry directly.")
                }
                val simpleName = ze.name.trimEnd('/').substringAfterLast('/')
                if (!Formatters.isValidFileName(simpleName)) {
                    throw SecurityException("Unsafe entry name: ${ze.name}")
                }
                val target = Formatters.uniqueTarget(File(destinationDir, simpleName))
                zf.getInputStream(ze).use { input ->
                    BufferedOutputStream(FileOutputStream(target)).use { output ->
                        input.copyTo(output, bufferSize = 64 * 1024)
                    }
                }
                OperationOutcome.Success(target, "Extracted ${target.name}")
            }
        } catch (e: Exception) {
            OperationOutcome.Failure("Could not extract entry: ${e.message ?: "I/O error"}", e)
        }
    }

    private fun safeResolve(root: File, canonicalRootWithSep: String, entryName: String): File {
        val candidate = File(root, entryName)
        val canonicalCandidate = candidate.canonicalPath
        if (canonicalCandidate != root.canonicalPath && !canonicalCandidate.startsWith(canonicalRootWithSep)) {
            throw SecurityException("Zip Slip detected for entry: $entryName")
        }
        return candidate
    }
}
