package com.yuzuriha.inori.comics.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.IOException

/**
 * Saves exported archives to the public Downloads/HaKa folder, mirroring
 * Flutter's `AndroidDownloadSaver` (MediaStore on Android 10+, direct file
 * copy on Android 9 with a media scan broadcast).
 */
object DownloadExportSaver {
    fun saveToDownloads(
        context: Context,
        sourceFile: File,
        fileName: String,
        mimeType: String,
    ): Boolean {
        if (!sourceFile.exists() || sourceFile.length() <= 0L) return false
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveWithMediaStore(context, sourceFile, fileName, mimeType)
            } else {
                saveLegacy(context, sourceFile, fileName)
            }
        } catch (failure: Exception) {
            AppLog.e("Save export to Downloads failed", failure)
            false
        }
    }

    private fun saveWithMediaStore(
        context: Context,
        sourceFile: File,
        fileName: String,
        mimeType: String,
    ): Boolean {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/HaKa")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
        try {
            val output = resolver.openOutputStream(uri) ?: throw IOException("无法写入下载目录")
            output.use { stream ->
                sourceFile.inputStream().use { input -> input.copyTo(stream) }
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return true
        } catch (failure: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw failure
        }
    }

    private fun saveLegacy(context: Context, sourceFile: File, fileName: String): Boolean {
        val targetDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "HaKa",
        )
        if (!targetDir.exists() && !targetDir.mkdirs()) return false
        var target = File(targetDir, fileName)
        var index = 1
        while (target.exists()) {
            val base = fileName.substringBeforeLast('.', fileName)
            val extension = if (fileName.contains('.')) "." + fileName.substringAfterLast('.') else ""
            target = File(targetDir, "$base($index)$extension")
            index++
        }
        sourceFile.inputStream().use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        val intent = Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE).setData(Uri.fromFile(target))
        context.sendBroadcast(intent)
        return true
    }
}
