package com.example.domain.vault

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns

data class LocalFileInspection(
    val displayName: String,
    val sizeLabel: String,
    val previewText: String
)

object DocumentInspectionHelper {

    fun inspectUserSelectedUri(context: Context, uri: Uri): LocalFileInspection {
        var displayName = "Selected_Document"
        var sizeBytes = -1L

        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }

        val sizeLabel = if (sizeBytes > 0L) {
            when {
                sizeBytes >= 1_048_576L -> String.format("%.1f MB", sizeBytes / 1_048_576.0)
                sizeBytes >= 1024L -> "${sizeBytes / 1024L} KB"
                else -> "$sizeBytes B"
            }
        } else {
            "Linked via Android SAF"
        }

        val lower = displayName.lowercase()
        val preview = when {
            lower.endsWith(".pdf") -> inspectPdf(context, uri)
            lower.endsWith(".txt") || lower.endsWith(".csv") || lower.endsWith(".md") -> readTextPreview(context, uri)
            else -> "Locally linked via Android Storage Access Framework ($sizeLabel)."
        }

        return LocalFileInspection(
            displayName = displayName,
            sizeLabel = sizeLabel,
            previewText = preview
        )
    }

    private fun inspectPdf(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val pages = renderer.pageCount
                    "PDF verified locally ($pages page${if (pages == 1) "" else "s"}). Tap to open in device PDF viewer."
                }
            } ?: "PDF URI linked; unable to open file descriptor."
        }.getOrElse {
            "PDF linked via SAF (${it.localizedMessage ?: "viewer ready"})."
        }
    }

    private fun readTextPreview(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                val snippet = reader.readText().take(280).trim()
                if (snippet.isNotBlank()) snippet else "Empty text document."
            } ?: "Unable to read document stream."
        }.getOrElse {
            "Text document linked via SAF."
        }
    }
}
