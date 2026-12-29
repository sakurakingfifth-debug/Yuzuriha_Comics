package com.yuzuriha.inori.comics.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Builds a PDF with one image per page, matching Flutter's Rust exporter:
 * fixed page width 595pt, page height proportional to the image, natural
 * order over chapter folders / images, unreadable images skipped.
 */
object ComicPdfExporter {
    private const val PAGE_WIDTH = 595f
    private const val MAX_DECODE_EDGE = 4096

    fun exportPdf(sourceFolder: File, outputPdf: File) {
        val images = collectImages(sourceFolder)
        if (images.isEmpty()) throw IOException("没有可导出的图片")
        outputPdf.parentFile?.let { parent -> if (!parent.exists()) parent.mkdirs() }
        val document = PdfDocument()
        try {
            var pageNumber = 1
            for (image in images) {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(image.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    AppLog.w("Export PDF skipped invalid image", image.relativeTo(sourceFolder).path)
                    continue
                }
                var sample = 1
                while (
                    bounds.outWidth / sample > MAX_DECODE_EDGE ||
                    bounds.outHeight / sample > MAX_DECODE_EDGE
                ) {
                    sample *= 2
                }
                val bitmap: Bitmap = BitmapFactory.decodeFile(
                    image.absolutePath,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                ) ?: run {
                    AppLog.w("Export PDF skipped undecodable image", image.name)
                    continue
                }
                val width = bitmap.width.toFloat()
                val height = bitmap.height.toFloat()
                if (width <= 0f || height <= 0f) {
                    bitmap.recycle()
                    continue
                }
                val displayHeight = PAGE_WIDTH * height / width
                val pageInfo = PdfDocument.PageInfo.Builder(
                    PAGE_WIDTH.toInt(),
                    displayHeight.roundToInt().coerceAtLeast(1),
                    pageNumber,
                ).create()
                val page = document.startPage(pageInfo)
                val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                page.canvas.drawBitmap(
                    bitmap,
                    null,
                    RectF(0f, 0f, PAGE_WIDTH, displayHeight),
                    paint,
                )
                document.finishPage(page)
                bitmap.recycle()
                pageNumber++
            }
            if (pageNumber == 1) throw IOException("没有可导出的图片")
            FileOutputStream(outputPdf).use { output -> document.writeTo(output) }
        } finally {
            document.close()
        }
    }

    private fun collectImages(sourceFolder: File): List<File> {
        if (!sourceFolder.isDirectory) return emptyList()
        val result = mutableListOf<File>()
        fun walk(directory: File) {
            directory.listFiles()?.forEach { child ->
                if (child.isDirectory) {
                    walk(child)
                } else if (child.isFile && isImage(child.name)) {
                    result += child
                }
            }
        }
        walk(sourceFolder)
        return result.sortedWith { a, b ->
            DownloadUtils.naturalCompare(
                a.relativeTo(sourceFolder).path.lowercase(Locale.ROOT),
                b.relativeTo(sourceFolder).path.lowercase(Locale.ROOT),
            )
        }
    }

    private fun isImage(name: String): Boolean =
        name.substringAfterLast('.', "").lowercase(Locale.ROOT) in setOf("jpg", "jpeg", "png", "webp")
}
