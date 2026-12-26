package com.example.data.media

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.ui.state.AttachmentKind
import com.example.ui.state.MediaAttachment
import com.example.ui.util.ImageLoaderUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

private const val MAX_INLINE_BYTES = 18 * 1024 * 1024 // < 20 Mo inline Gemini limit
private const val MAX_TEXT_CHARS = 32_000

object AttachmentProcessor {
    private val textExtensions = setOf(
        "txt", "md", "csv", "json", "xml", "kt", "java", "py", "js", "ts",
        "html", "css", "sql", "c", "cpp", "h", "sh", "yaml", "yml", "gradle", "kts"
    )

    suspend fun processUri(context: Context, uri: Uri): Result<MediaAttachment> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileName = resolveFileName(context, uri)
                val detectedMime = context.contentResolver.getType(uri)
                    ?.takeIf { it.isNotBlank() && it != "application/octet-stream" }
                    ?: inferMimeFromName(fileName)

                when {
                    detectedMime.startsWith("image/") -> {
                        val savedPath = ImageLoaderUtil.persistAndCompressImage(context, uri)
                            ?: error("Impossible de lire ou compresser cette image.")
                        val size = runCatching { File(savedPath).length() }.getOrDefault(0L)
                        MediaAttachment(
                            uriString = uri.toString(),
                            displayName = fileName,
                            mimeType = "image/jpeg",
                            sizeBytes = size,
                            kind = AttachmentKind.IMAGE,
                            localImagePath = savedPath
                        )
                    }

                    detectedMime == "application/pdf" -> {
                        val bytes = readBytesLimited(context, uri, MAX_INLINE_BYTES)
                            ?: error("Ce PDF dépasse la limite de 18 Mo.")
                        MediaAttachment(
                            uriString = uri.toString(),
                            displayName = fileName,
                            mimeType = "application/pdf",
                            sizeBytes = bytes.size.toLong(),
                            kind = AttachmentKind.PDF,
                            inlineBytes = bytes
                        )
                    }

                    detectedMime.startsWith("text/") ||
                        detectedMime in setOf("application/json", "application/xml") ||
                        fileName.substringAfterLast('.', "").lowercase() in textExtensions -> {
                        val bytes = readBytesLimited(context, uri, 2 * 1024 * 1024)
                            ?: error("Ce fichier texte dépasse la limite de 2 Mo.")
                        val text = bytes.toString(Charsets.UTF_8).take(MAX_TEXT_CHARS)
                        MediaAttachment(
                            uriString = uri.toString(),
                            displayName = fileName,
                            mimeType = detectedMime,
                            sizeBytes = bytes.size.toLong(),
                            kind = AttachmentKind.CODE_OR_TEXT,
                            extractedText = text
                        )
                    }

                    else -> error("Format non pris en charge ($detectedMime). Choisissez une image, un PDF ou un fichier texte/code.")
                }
            }
        }

    private fun readBytesLimited(context: Context, uri: Uri, maxBytes: Int): ByteArray? {
        return context.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBytes) return null
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        }
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        val queried = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
                    } else null
                }
        }.getOrNull()
        return queried ?: uri.lastPathSegment?.substringAfterLast('/') ?: "document"
    }

    private fun inferMimeFromName(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when {
            ext == "pdf" -> "application/pdf"
            ext in textExtensions -> "text/plain"
            ext == "jpg" || ext == "jpeg" -> "image/jpeg"
            ext == "heic" -> "image/heic"
            ext == "heif" -> "image/heif"
            ext in setOf("png", "webp", "gif") -> "image/$ext"
            else -> "application/octet-stream"
        }
    }
}
