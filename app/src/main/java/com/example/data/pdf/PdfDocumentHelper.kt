package com.example.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.PdfMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface PreparedPdfPayload {
    data class RawPdfBytes(
        val bytes: ByteArray,
        val displayName: String,
        val totalPages: Int,
        val startPage: Int,
        val endPage: Int
    ) : PreparedPdfPayload

    data class RenderedPageBitmaps(
        val pages: List<Bitmap>,
        val displayName: String,
        val totalPages: Int,
        val startPage: Int,
        val endPage: Int
    ) : PreparedPdfPayload
}

class PdfDocumentHelper(private val context: Context) {

    companion object {
        // Keep well below Firebase AI Logic 20MB inline payload cap
        private const val MAX_INLINE_PDF_BYTES = 14L * 1024L * 1024L
        private const val MAX_RENDERED_PAGES = 16
        private const val TARGET_RENDER_WIDTH_PX = 1080
    }

    suspend fun inspectPdf(uri: Uri): Result<PdfMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            var displayName = "Document.pdf"
            var sizeBytes = 0L

            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIndex >= 0) {
                        displayName = cursor.getString(nameIndex) ?: displayName
                    }
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                        sizeBytes = cursor.getLong(sizeIndex)
                    }
                }
            }

            val pageCount = context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                if (sizeBytes <= 0L && pfd.statSize > 0L) {
                    sizeBytes = pfd.statSize
                }
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            } ?: throw IllegalStateException("Unable to open the selected PDF file.")

            if (pageCount <= 0) {
                throw IllegalStateException("The selected PDF contains no readable pages.")
            }

            PdfMetadata(
                uriString = uri.toString(),
                displayName = displayName,
                pageCount = pageCount,
                sizeBytes = sizeBytes
            )
        }
    }

    suspend fun preparePdfForGemini(
        uri: Uri,
        metadata: PdfMetadata,
        startPage: Int,
        endPage: Int
    ): PreparedPdfPayload = withContext(Dispatchers.IO) {
        val safeStart = startPage.coerceIn(1, metadata.pageCount)
        val safeEnd = endPage.coerceIn(safeStart, metadata.pageCount)

        // If file is within safe inline size, send native PDF bytes so Gemini reads vector text & tables directly.
        if (metadata.sizeBytes in 1L..MAX_INLINE_PDF_BYTES) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Failed to read PDF contents.")
            if (bytes.size <= MAX_INLINE_PDF_BYTES) {
                return@withContext PreparedPdfPayload.RawPdfBytes(
                    bytes = bytes,
                    displayName = metadata.displayName,
                    totalPages = metadata.pageCount,
                    startPage = safeStart,
                    endPage = safeEnd
                )
            }
        }

        // For oversized PDFs (> 14 MB), render strictly the requested page range into crisp page bitmaps.
        val effectiveEnd = minOf(safeEnd, safeStart + MAX_RENDERED_PAGES - 1)
        val bitmaps = mutableListOf<Bitmap>()

        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                for (pageNumber in safeStart..effectiveEnd) {
                    renderer.openPage(pageNumber - 1).use { page ->
                        val scale = TARGET_RENDER_WIDTH_PX.toFloat() / page.width.coerceAtLeast(1)
                        val width = TARGET_RENDER_WIDTH_PX
                        val height = (page.height * scale).toInt().coerceIn(300, 1800)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bitmap)
                    }
                }
            }
        } ?: throw IllegalStateException("Could not open PDF for page rendering.")

        if (bitmaps.isEmpty()) {
            throw IllegalStateException("No pages could be rendered from the selected PDF range.")
        }

        PreparedPdfPayload.RenderedPageBitmaps(
            pages = bitmaps,
            displayName = metadata.displayName,
            totalPages = metadata.pageCount,
            startPage = safeStart,
            endPage = effectiveEnd
        )
    }
}
