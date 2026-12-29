package com.geomineral.ai.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object ImageStorageHelper {

    fun createSampleFile(context: Context): File {
        val dir = File(context.filesDir, "samples").apply { mkdirs() }
        return File(dir, "sample_${System.currentTimeMillis()}.jpg")
    }

    fun copyUriToSampleFile(context: Context, uri: Uri): File? {
        return try {
            val dest = createSampleFile(context)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            }
            dest
        } catch (_: Exception) {
            null
        }
    }

    fun loadScaledBitmap(filePath: String, maxSize: Int = 1280): Bitmap? {
        val file = File(filePath)
        if (!file.exists()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(filePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxSize || bounds.outHeight / sampleSize > maxSize) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeFile(filePath, decodeOpts)
    }
}
