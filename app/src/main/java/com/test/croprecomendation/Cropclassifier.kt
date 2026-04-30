package com.test.croprecomendation

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

data class CropResult(
    val cropName: String,
    val confidence: Float
)

class CropClassifier(private val context: Context) {

    private var interpreter: Interpreter? = null
    private var classNames: List<String> = emptyList()
    private var meanValues: List<Double> = emptyList()
    private var scaleValues: List<Double> = emptyList()

    companion object {
        private const val TAG = "CropClassifier"
        private const val MODEL_FILE = "crop_model.tflite"
        private const val CLASS_NAMES_FILE = "class_names.json"
        private const val SCALER_FILE = "scaler_params.json"
        private const val NUM_FEATURES = 7
    }

    init {
        loadModel()
        loadClassNames()
        loadScalerParams()
    }

    private fun loadModel() {
        try {
            val assetFileDescriptor = context.assets.openFd(MODEL_FILE)
            val fileInputStream = FileInputStream(assetFileDescriptor.fileDescriptor)
            val fileChannel = fileInputStream.channel
            val startOffset = assetFileDescriptor.startOffset
            val declaredLength = assetFileDescriptor.declaredLength
            val modelBuffer = fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)

            val options = Interpreter.Options()
            options.setNumThreads(2)
            interpreter = Interpreter(modelBuffer, options)

            Log.d(TAG, "Model loaded successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error loading model: ${e.message}")
        }
    }

    private fun loadClassNames() {
        try {
            val json = context.assets.open(CLASS_NAMES_FILE)
                .bufferedReader()
                .use { it.readText() }
            val type = object : TypeToken<List<String>>() {}.type
            classNames = Gson().fromJson(json, type)
            Log.d(TAG, "Class names loaded: ${classNames.size} crops")
        } catch (e: Exception) {
            Log.e(TAG, "Error loading class names: ${e.message}")
        }
    }

    private fun loadScalerParams() {
        try {
            val json = context.assets.open(SCALER_FILE)
                .bufferedReader()
                .use { it.readText() }
            val type = object : TypeToken<Map<String, List<Double>>>() {}.type
            val params: Map<String, List<Double>> = Gson().fromJson(json, type)
            meanValues = params["mean"] ?: emptyList()
            scaleValues = params["scale"] ?: emptyList()
            Log.d(TAG, "Scaler params loaded")
        } catch (e: Exception) {
            Log.e(TAG, "Error loading scaler params: ${e.message}")
        }
    }

    private fun normalize(features: FloatArray): FloatArray {
        return FloatArray(NUM_FEATURES) { i ->
            ((features[i] - meanValues[i]) / scaleValues[i]).toFloat()
        }
    }

    fun predict(features: FloatArray): List<CropResult> {
        if (interpreter == null || classNames.isEmpty()) {
            Log.e(TAG, "Classifier not ready")
            return emptyList()
        }

        val normalizedFeatures = normalize(features)

        val inputBuffer = ByteBuffer.allocateDirect(NUM_FEATURES * 4)
        inputBuffer.order(ByteOrder.nativeOrder())
        normalizedFeatures.forEach { inputBuffer.putFloat(it) }

        val outputBuffer = ByteBuffer.allocateDirect(classNames.size * 4)
        outputBuffer.order(ByteOrder.nativeOrder())

        interpreter?.run(inputBuffer, outputBuffer)

        outputBuffer.rewind()
        val probabilities = FloatArray(classNames.size) { outputBuffer.float }

        val softmaxProbs = softmax(probabilities)

        val results = classNames.mapIndexed { index, name ->
            CropResult(
                cropName = name.replaceFirstChar { it.uppercase() },
                confidence = softmaxProbs[index] * 100f
            )
        }

        return results.sortedByDescending { it.confidence }.take(3)
    }

    private fun softmax(logits: FloatArray): FloatArray {
        val maxVal = logits.max()
        val expValues = logits.map { Math.exp((it - maxVal).toDouble()).toFloat() }
        val sumExp = expValues.sum()
        return expValues.map { it / sumExp }.toFloatArray()
    }

    fun close() {
        interpreter?.close()
    }
}