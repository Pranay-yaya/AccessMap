package com.accessmap.app.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import com.accessmap.app.database.HazardType
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

/**
 * Real Google AI Edge LiteRT (.tflite) classifier for campus path accessibility.
 * Expects `assets/accessmap_model.tflite` trained with classes in alphabetical order:
 * 0: clear_path, 1: obstacle, 2: ramp, 3: stairs
 */
class LiteRtPathClassifier(context: Context) {
    private var interpreter: Interpreter? = null
    private var inputHeight = 224
    private var inputWidth = 224
    private var isFloatInput = true

    val isModelLoaded: Boolean
        get() = interpreter != null

    init {
        runCatching {
            val afd = context.assets.openFd("accessmap_model.tflite")
            FileInputStream(afd.fileDescriptor).use { fis ->
                val channel = fis.channel
                val mapped = channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    afd.startOffset,
                    afd.declaredLength
                )
                val interp = Interpreter(mapped)
                val tensor = interp.getInputTensor(0)
                val shape = tensor.shape() // [1, H, W, 3]
                if (shape.size >= 4) {
                    inputHeight = shape[1]
                    inputWidth = shape[2]
                }
                isFloatInput = tensor.dataType() == DataType.FLOAT32
                interpreter = interp
            }
        }
    }

    fun classify(bitmap: Bitmap): DetectionResult? {
        val interp = interpreter ?: return null
        val scaled = Bitmap.createScaledBitmap(bitmap, inputWidth, inputHeight, true)
        val pixels = IntArray(inputWidth * inputHeight)
        scaled.getPixels(pixels, 0, inputWidth, 0, 0, inputWidth, inputHeight)

        val bytesPerChannel = if (isFloatInput) 4 else 1
        val inputBuffer = ByteBuffer.allocateDirect(1 * inputHeight * inputWidth * 3 * bytesPerChannel)
            .order(ByteOrder.nativeOrder())

        for (px in pixels) {
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            if (isFloatInput) {
                inputBuffer.putFloat(r / 255.0f)
                inputBuffer.putFloat(g / 255.0f)
                inputBuffer.putFloat(b / 255.0f)
            } else {
                inputBuffer.put(r.toByte())
                inputBuffer.put(g.toByte())
                inputBuffer.put(b.toByte())
            }
        }
        inputBuffer.rewind()

        val outputShape = interp.getOutputTensor(0).shape() // [1, numClasses]
        val numClasses = if (outputShape.size >= 2) outputShape[1] else 4
        val output = Array(1) { FloatArray(numClasses) }
        interp.run(inputBuffer, output)

        val probs = output[0]
        var bestIdx = 0
        var bestScore = -1f
        for (i in probs.indices) {
            if (probs[i] > bestScore) {
                bestScore = probs[i]
                bestIdx = i
            }
        }
        // Labels in alphabetical order (matches tf.keras.utils.image_dataset_from_directory)
        return when (bestIdx) {
            0 -> DetectionResult(
                title = "✅ Paved Level Pathway",
                confidence = bestScore.coerceIn(0f, 1f),
                description = "Flat, even, and clear walkway suitable for wheelchairs and walking aids.",
                isHazard = false,
                hazardType = null,
                badgeColor = Color(0xFF1565C0)
            )
            1 -> DetectionResult(
                title = "🚧 Pathway Obstacle / Debris",
                confidence = bestScore.coerceIn(0f, 1f),
                description = "Obstacle or construction detected narrowing the walkway. Pin to warn others.",
                isHazard = true,
                hazardType = HazardType.AI_CONFIRMED_OBSTACLE,
                badgeColor = Color(0xFFE65100)
            )
            2 -> DetectionResult(
                title = "♿ Accessible Ramp Detected",
                confidence = bestScore.coerceIn(0f, 1f),
                description = "Ramp incline detected. Barrier-free path for wheelchair navigation.",
                isHazard = false,
                hazardType = null,
                badgeColor = Color(0xFF2E7D32)
            )
            else -> DetectionResult(
                title = "🪜 Flight of Stairs Detected",
                confidence = bestScore.coerceIn(0f, 1f),
                description = "Stairs detected. Not wheelchair accessible — pin to map to warn others.",
                isHazard = true,
                hazardType = HazardType.AI_CONFIRMED_STAIRS,
                badgeColor = Color(0xFFC62828)
            )
        }
    }

    fun close() {
        interpreter?.close()
        interpreter = null
    }
}
