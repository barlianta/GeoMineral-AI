package com.geomineral.ai.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/**
 * Jalur LiteRT / TensorFlow Lite untuk model offline lokal hasil konversi PyTorch.
 * Letakkan file model di: app/src/main/assets/geomineral_model.tflite
 * Jika model belum dibundel, sistem otomatis menggunakan Local Computer Vision + Geological Knowledge Engine.
 */
class LiteRtModelRunner(private val context: Context) {

    private var interpreter: Interpreter? = null
    val isModelAvailable: Boolean
        get() = interpreter != null

    init {
        try {
            val buffer = loadModelFile("geomineral_model.tflite")
            if (buffer != null) {
                interpreter = Interpreter(buffer)
            }
        } catch (_: Exception) {
            interpreter = null
        }
    }

    private fun loadModelFile(assetName: String): MappedByteBuffer? {
        return try {
            val fileDescriptor = context.assets.openFd(assetName)
            FileInputStream(fileDescriptor.fileDescriptor).use { inputStream ->
                val fileChannel = inputStream.channel
                fileChannel.map(
                    FileChannel.MapMode.READ_ONLY,
                    fileDescriptor.startOffset,
                    fileDescriptor.declaredLength
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Menjalankan inferensi TFLite standar 224x224 RGB jika model tersedia.
     * Mengembalikan array probabilitas per kelas batuan.
     */
    fun predictRockProbabilities(bitmap: Bitmap, numClasses: Int): FloatArray? {
        val tflite = interpreter ?: return null
        return try {
            val scaled = Bitmap.createScaledBitmap(bitmap, 224, 224, true)
            val inputBuffer = ByteBuffer.allocateDirect(4 * 224 * 224 * 3)
                .order(ByteOrder.nativeOrder())
            val pixels = IntArray(224 * 224)
            scaled.getPixels(pixels, 0, 224, 0, 0, 224, 224)
            for (p in pixels) {
                inputBuffer.putFloat(Color.red(p) / 255f)
                inputBuffer.putFloat(Color.green(p) / 255f)
                inputBuffer.putFloat(Color.blue(p) / 255f)
            }
            val output = Array(1) { FloatArray(numClasses) }
            tflite.run(inputBuffer, output)
            if (scaled != bitmap) scaled.recycle()
            output[0]
        } catch (_: Exception) {
            null
        }
    }
}
