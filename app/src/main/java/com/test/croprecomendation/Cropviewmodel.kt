package com.test.croprecomendation

import android.app.Application
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

enum class QuestionStep {
    SOIL_COLOR,
    WATER_DRAINAGE,
    WEATHER,
    SOIL_TEXTURE,
    RESULT
}

data class CropUiState(
    val currentStep: QuestionStep = QuestionStep.SOIL_COLOR,
    val soilColor: String = "",
    val waterDrainage: String = "",
    val weather: String = "",
    val soilTexture: String = "",
    val results: List<CropResult> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String = ""
)

class CropViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CropUiState())
    val uiState: StateFlow<CropUiState> = _uiState

    private var classifier: CropClassifier = CropClassifier(application)
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    companion object {
        private const val TAG = "CropViewModel"
    }

    init {
        initTTS()
    }

    private fun initTTS() {
        tts = TextToSpeech(getApplication()) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val locale = Locale("bn", "BD")
                val result = tts?.setLanguage(locale)
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA
                        && result != TextToSpeech.LANG_NOT_SUPPORTED
                if (!ttsReady) {

                    tts?.language = Locale.getDefault()
                    ttsReady = true
                    Log.w(TAG, "Bangla TTS not supported, using device default")
                } else {
                    Log.d(TAG, "Bangla TTS initialized successfully")
                }
            }
        }
    }

    fun speakResult(text: String) {
        if (ttsReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "crop_result")
        }
    }

    fun selectSoilColor(choice: String) {
        _uiState.value = _uiState.value.copy(
            soilColor = choice,
            currentStep = QuestionStep.WATER_DRAINAGE
        )
    }

    fun selectWaterDrainage(choice: String) {
        _uiState.value = _uiState.value.copy(
            waterDrainage = choice,
            currentStep = QuestionStep.WEATHER
        )
    }

    fun selectWeather(choice: String) {
        _uiState.value = _uiState.value.copy(
            weather = choice,
            currentStep = QuestionStep.SOIL_TEXTURE
        )
    }

    fun selectSoilTexture(choice: String) {
        _uiState.value = _uiState.value.copy(
            soilTexture = choice,
            isLoading = true
        )
        runPrediction(choice)
    }

    private fun mapAnswersToFeatures(
        soilColor: String,
        waterDrainage: String,
        weather: String,
        soilTexture: String
    ): FloatArray {

        val (nitrogen, ph) = when (soilColor) {
            "Dark/Black"  -> Pair(80f, 6.5f)
            "Red/Brown"   -> Pair(40f, 5.8f)
            "Light/Sandy" -> Pair(20f, 7.2f)
            "Grey/White"  -> Pair(30f, 7.8f)
            else          -> Pair(50f, 6.5f)
        }

        val (phosphorus, potassium, rainfall) = when (waterDrainage) {
            "Water stays long (Waterlogged)" -> Triple(45f, 40f, 200f)
            "Drains slowly"                  -> Triple(55f, 45f, 150f)
            "Drains normally"                -> Triple(53f, 48f, 100f)
            "Drains very fast (Dry)"         -> Triple(35f, 35f, 60f)
            else                             -> Triple(50f, 45f, 103f)
        }

        val (temperature, humidity) = when (weather) {
            "Very Hot & Dry"    -> Pair(38f, 35f)
            "Hot & Humid"       -> Pair(32f, 80f)
            "Warm & Moderate"   -> Pair(25f, 65f)
            "Cool & Wet"        -> Pair(18f, 85f)
            else                -> Pair(25f, 71f)
        }

        val adjustedK = when (soilTexture) {
            "Sandy (Loose, gritty)"    -> potassium * 0.8f
            "Loamy (Soft, crumbly)"    -> potassium * 1.1f
            "Clay (Hard, sticky)"      -> potassium * 1.2f
            "Silty (Smooth, slippery)" -> potassium * 1.0f
            else                       -> potassium
        }

        return floatArrayOf(nitrogen, phosphorus, adjustedK, temperature, humidity, ph, rainfall)
    }

    private fun runPrediction(soilTexture: String) {
        val features = mapAnswersToFeatures(
            _uiState.value.soilColor,
            _uiState.value.waterDrainage,
            _uiState.value.weather,
            soilTexture
        )

        Log.d(TAG, "Input features: ${features.toList()}")

        val results = classifier.predict(features)

        if (results.isEmpty()) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                errorMessage = "Prediction failed. Please try again."
            )
            return
        }

        _uiState.value = _uiState.value.copy(
            results = results,
            isLoading = false,
            currentStep = QuestionStep.RESULT,
            errorMessage = ""
        )

        val topCrop = results.first()
        val banglaText = buildBanglaSpeech(topCrop.cropName, results)
        speakResult(banglaText)
    }

    private fun buildBanglaSpeech(topCrop: String, results: List<CropResult>): String {
        val banglaCropName = getBanglaCropName(topCrop)
        val second = results.getOrNull(1)?.let { getBanglaCropName(it.cropName) } ?: ""
        val third = results.getOrNull(2)?.let { getBanglaCropName(it.cropName) } ?: ""

        return "আপনার জমির জন্য সবচেয়ে ভালো ফসল হলো $banglaCropName। " +
                "এছাড়াও $second এবং $third চাষ করতে পারেন।"
    }

    private fun getBanglaCropName(englishName: String): String {
        return when (englishName.lowercase()) {
            "rice"         -> "ধান"
            "maize"        -> "ভুট্টা"
            "jute"         -> "পাট"
            "cotton"       -> "তুলা"
            "coconut"      -> "নারকেল"
            "papaya"       -> "পেঁপে"
            "orange"       -> "কমলা"
            "apple"        -> "আপেল"
            "muskmelon"    -> "বাঙ্গি"
            "watermelon"   -> "তরমুজ"
            "grapes"       -> "আঙুর"
            "mango"        -> "আম"
            "banana"       -> "কলা"
            "pomegranate"  -> "ডালিম"
            "lentil"       -> "মসুর ডাল"
            "blackgram"    -> "কালো ডাল"
            "mungbean"     -> "মুগ ডাল"
            "mothbeans"    -> "মোথ বীন"
            "pigeonpeas"   -> "অড়হর ডাল"
            "kidneybeans"  -> "রাজমা"
            "chickpea"     -> "ছোলা"
            "coffee"       -> "কফি"
            else           -> englishName
        }
    }

    fun resetApp() {
        tts?.stop()
        _uiState.value = CropUiState()
    }

    override fun onCleared() {
        super.onCleared()
        tts?.stop()
        tts?.shutdown()
        classifier.close()
    }
}