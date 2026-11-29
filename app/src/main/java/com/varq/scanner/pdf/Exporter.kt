package com.varq.scanner.pdf

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.varq.scanner.data.Doc
import com.varq.scanner.data.DocRepository
import com.varq.scanner.data.SizePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class ExportFormat { PDF, JPG }

class ExportResult(val files: List<File>, val mime: String) {
    val bytes: Long get() = files.sumOf { it.length() }
}

/** Builds the files that leave the app: a PDF or JPEGs at the chosen size. */
class Exporter(private val context: Context, private val repo: DocRepository) {

    private val exportDir get() = File(context.cacheDir, "exports").apply { mkdirs() }

    suspend fun export(doc: Doc, preset: SizePreset, format: ExportFormat, fileName: String): ExportResult =
        withContext(Dispatchers.Default) {
            val safeName = safeFileName(fileName)
            val folder = File(exportDir, "${doc.id}_${preset.name}_${format.name}").apply {
                deleteRecursively()
                mkdirs()
            }
            val jpegs = doc.pages.indices.map { i ->
                val source = repo.pageFile(doc, i)
                if (preset == SizePreset.BEST) {
                    source.readBytes()
                } else {
                    Images.toJpeg(Images.decodeFile(source, preset.maxSide), preset.quality)
                }
            }
            when (format) {
                ExportFormat.PDF -> {
                    val file = File(folder, "$safeName.pdf")
                    file.outputStream().use { JpegPdfWriter.write(jpegs, it, fileName) }
                    ExportResult(listOf(file), "application/pdf")
                }
                ExportFormat.JPG -> {
                    val files = jpegs.mapIndexed { i, bytes ->
                        val suffix = if (jpegs.size > 1) " (${i + 1})" else ""
                        File(folder, "$safeName$suffix.jpg").apply { writeBytes(bytes) }
                    }
                    ExportResult(files, "image/jpeg")
                }
            }
        }

    fun shareIntent(result: ExportResult): Intent {
        val uris = ArrayList(result.files.map { uriFor(it) })
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris.first())
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        }
        intent.type = result.mime
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return Intent.createChooser(intent, null)
    }

    /** Copies the files into the phone's Downloads folder, where every file app can see them. */
    suspend fun saveToDownloads(result: ExportResult) = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        result.files.forEach { file ->
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                put(MediaStore.Downloads.MIME_TYPE, result.mime)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return@forEach
            resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
    }

    private fun uriFor(file: File): Uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)

    private fun safeFileName(name: String): String =
        name.trim().replace(Regex("[\\\\/:*?\"<>|]"), " ").replace(Regex("\\s+"), " ").take(60).ifBlank { "Varq scan" }
}

fun formatBytes(bytes: Long): String = when {
    bytes >= 1_000_000 -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1_000_000.0)
    bytes >= 1_000 -> "${bytes / 1_000} KB"
    else -> "$bytes B"
}
