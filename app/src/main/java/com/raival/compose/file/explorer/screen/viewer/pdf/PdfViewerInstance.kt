package com.raival.compose.file.explorer.screen.viewer.pdf

import android.graphics.pdf.LoadParams
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.text.format.Formatter
import android.util.Size
import com.anggrayudi.storage.extension.toDocumentFile
import com.raival.compose.file.explorer.App.Companion.globalClass
import com.raival.compose.file.explorer.App.Companion.logger
import com.raival.compose.file.explorer.R
import com.raival.compose.file.explorer.common.name
import com.raival.compose.file.explorer.common.toFormattedDate
import com.raival.compose.file.explorer.screen.viewer.ViewerInstance
import com.raival.compose.file.explorer.screen.viewer.pdf.misc.PdfMetadata
import com.raival.compose.file.explorer.screen.viewer.pdf.misc.PdfPageHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.sync.Mutex
import java.io.IOException

class PdfViewerInstance(
    override val uri: Uri,
    override val id: String
) : ViewerInstance {
    private var fileDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null

    val pages = arrayListOf<PdfPageHolder>()
    var defaultPageSize = Size(0, 0)
        private set

    private val scope = CoroutineScope(Dispatchers.IO)
    private val mutex = Mutex()
    private var isReady = false

    val metadata by lazy {
        PdfMetadata(
            name = uri.name ?: globalClass.getString(R.string.unknown),
            path = uri.toString(),
            size = uri.toDocumentFile(globalClass)?.length() ?: 0L,
            lastModified = uri.toDocumentFile(globalClass)?.lastModified() ?: 0L,
            pages = pdfRenderer?.pageCount ?: 0
        )
    }

    /**
     * Returns Pair(success, passwordRequired). On API 35+ PdfRenderer supports
     * password-protected PDFs through LoadParams. Reopen the descriptor on every
     * attempt because PdfRenderer takes ownership of a successful descriptor.
     */
    fun prepare(password: String? = null): Pair<Boolean, Boolean> {
        try {
            if (pdfRenderer == null) {
                val descriptor = globalClass.contentResolver.openFileDescriptor(uri, "r")
                    ?: return false to false

                try {
                    pdfRenderer = if (Build.VERSION.SDK_INT >= 35) {
                        PdfRenderer(
                            descriptor,
                            LoadParams.Builder().setPassword(password).build()
                        )
                    } else {
                        if (!password.isNullOrEmpty()) {
                            descriptor.close()
                            return false to false
                        }
                        PdfRenderer(descriptor)
                    }
                    fileDescriptor = descriptor
                } catch (error: SecurityException) {
                    descriptor.close()
                    if (Build.VERSION.SDK_INT >= 35) return false to true
                    logger.logError(error)
                    return false to false
                } catch (error: Exception) {
                    descriptor.close()
                    throw error
                }
            }

            if (!isReady) {
                val renderer = pdfRenderer ?: return false to false
                pages.clear()
                repeat(renderer.pageCount) { index ->
                    pages.add(PdfPageHolder(index = index))
                }

                if (pages.isEmpty()) return false to false
                val samplePageIndex = if (pages.size == 1) 0 else minOf(1, pages.size - 1)
                renderer.openPage(samplePageIndex).use { page ->
                    defaultPageSize = Size(page.width, page.height)
                }
                isReady = true
            }
            return true to false
        } catch (error: IOException) {
            logger.logError(error)
            return false to false
        } catch (error: Exception) {
            logger.logError(error)
            return false to false
        }
    }

    fun getInfo(): List<Pair<String, String>> = listOf(
        globalClass.getString(R.string.name) to metadata.name,
        globalClass.getString(R.string.page_count) to metadata.pages.toString(),
        globalClass.getString(R.string.size) to Formatter.formatFileSize(
            globalClass,
            metadata.size
        ),
        globalClass.getString(R.string.path) to metadata.path,
        globalClass.getString(R.string.last_modified) to metadata.lastModified.toFormattedDate()
    )

    fun renderPage(page: PdfPageHolder, scale: Float = 2f, onFinished: (PdfPageHolder) -> Unit) {
        pdfRenderer?.let { renderer ->
            page.render(scale, scope, mutex, renderer, onFinished = { onFinished(page) })
        }
    }

    fun recycle(page: PdfPageHolder) {
        page.recycle()
    }

    fun isValid(): Boolean = pdfRenderer != null

    override fun onClose() {
        try {
            scope.cancel()
            pages.forEach { it.recycle() }
            pdfRenderer?.close()
            pdfRenderer = null
            fileDescriptor = null
        } catch (error: Exception) {
            logger.logError(error)
            runCatching { fileDescriptor?.close() }
            fileDescriptor = null
        }
    }
}