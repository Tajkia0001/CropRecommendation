
package com.test.croprecomendation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

private val GreenPrimary   = Color(0xFF2E7D32)
private val GreenLight     = Color(0xFF81C784)
private val GreenSurface   = Color(0xFFE8F5E9)
private val AmberAccent    = Color(0xFFFFA000)
private val TextDark       = Color(0xFF1B1B1B)
private val TextMuted      = Color(0xFF6D6D6D)

@Composable
fun CropScreen(
    modifier: Modifier = Modifier,
    viewModel: CropViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GreenSurface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            AppHeader()

            Spacer(modifier = Modifier.height(20.dp))

            if (uiState.errorMessage.isNotEmpty()) {
                ErrorBanner(message = uiState.errorMessage)
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (uiState.isLoading) {
                LoadingCard()
            } else {

                AnimatedContent(
                    targetState = uiState.currentStep,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "step_animation"
                ) { step ->
                    when (step) {
                        QuestionStep.SOIL_COLOR -> SoilColorQuestion(
                            onSelect = { viewModel.selectSoilColor(it) }
                        )
                        QuestionStep.WATER_DRAINAGE -> WaterDrainageQuestion(
                            onSelect = { viewModel.selectWaterDrainage(it) }
                        )
                        QuestionStep.WEATHER -> WeatherQuestion(
                            onSelect = { viewModel.selectWeather(it) }
                        )
                        QuestionStep.SOIL_TEXTURE -> SoilTextureQuestion(
                            onSelect = { viewModel.selectSoilTexture(it) }
                        )
                        QuestionStep.RESULT -> ResultScreen(
                            results = uiState.results,
                            onSpeakAgain = {
                                val topCrop = uiState.results.firstOrNull()?.cropName ?: ""
                                viewModel.speakResult(
                                    "আপনার জমির জন্য সবচেয়ে ভালো ফসল হলো $topCrop"
                                )
                            },
                            onStartOver = { viewModel.resetApp() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppHeader() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = GreenPrimary)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "🌾",
                fontSize = 40.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "ফসল সুপারিশ",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Crop Recommendation",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
fun StepIndicator(currentStep: Int, totalSteps: Int = 4) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        (1..totalSteps).forEach { step ->
            Box(
                modifier = Modifier
                    .size(if (step == currentStep) 12.dp else 8.dp)
                    .background(
                        color = if (step <= currentStep) GreenPrimary else GreenLight,
                        shape = RoundedCornerShape(50)
                    )
            )
            if (step < totalSteps) Spacer(modifier = Modifier.width(6.dp))
        }
    }
}

@Composable
fun QuestionCard(
    stepNumber: Int,
    emoji: String,
    questionBangla: String,
    questionEnglish: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            StepIndicator(currentStep = stepNumber)

            Spacer(modifier = Modifier.height(8.dp))

            Text(text = emoji, fontSize = 48.sp)

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = questionBangla,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark,
                textAlign = TextAlign.Center
            )

            Text(
                text = questionEnglish,
                fontSize = 13.sp,
                color = TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            options.forEach { (optionEmoji, label) ->
                OptionButton(
                    emoji = optionEmoji,
                    label = label,
                    onClick = { onSelect(label) }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
fun OptionButton(emoji: String, label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, GreenLight),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = TextDark
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = emoji, fontSize = 22.sp)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun SoilColorQuestion(onSelect: (String) -> Unit) {
    QuestionCard(
        stepNumber = 1,
        emoji = "🟫",
        questionBangla = "আপনার জমির মাটির রং কেমন?",
        questionEnglish = "What is your soil color?",
        options = listOf(
            "⚫" to "Dark/Black",
            "🟥" to "Red/Brown",
            "🟨" to "Light/Sandy",
            "⬜" to "Grey/White"
        ),
        onSelect = onSelect
    )
}

@Composable
fun WaterDrainageQuestion(onSelect: (String) -> Unit) {
    QuestionCard(
        stepNumber = 2,
        emoji = "💧",
        questionBangla = "বৃষ্টির পর জমিতে পানি কতক্ষণ থাকে?",
        questionEnglish = "How does water drain from your land?",
        options = listOf(
            "🌊" to "Water stays long (Waterlogged)",
            "🐢" to "Drains slowly",
            "✅" to "Drains normally",
            "⚡" to "Drains very fast (Dry)"
        ),
        onSelect = onSelect
    )
}

@Composable
fun WeatherQuestion(onSelect: (String) -> Unit) {
    QuestionCard(
        stepNumber = 3,
        emoji = "☀️",
        questionBangla = "আপনার এলাকার আবহাওয়া কেমন?",
        questionEnglish = "What is the weather like in your area?",
        options = listOf(
            "🔥" to "Very Hot & Dry",
            "🌡️" to "Hot & Humid",
            "🌤️" to "Warm & Moderate",
            "🌧️" to "Cool & Wet"
        ),
        onSelect = onSelect
    )
}

@Composable
fun SoilTextureQuestion(onSelect: (String) -> Unit) {
    QuestionCard(
        stepNumber = 4,
        emoji = "🤲",
        questionBangla = "মাটি হাতে নিলে কেমন লাগে?",
        questionEnglish = "What is your soil texture like?",
        options = listOf(
            "🏖️" to "Sandy (Loose, gritty)",
            "🌱" to "Loamy (Soft, crumbly)",
            "🧱" to "Clay (Hard, sticky)",
            "💨" to "Silty (Smooth, slippery)"
        ),
        onSelect = onSelect
    )
}

@Composable
fun ResultScreen(
    results: List<CropResult>,
    onSpeakAgain: () -> Unit,
    onStartOver: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        val topResult = results.firstOrNull()

        if (topResult != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = GreenPrimary),
                elevation = CardDefaults.cardElevation(6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = getCropEmoji(topResult.cropName),
                        fontSize = 56.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "সেরা ফসল",
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Text(
                        text = topResult.cropName,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "%.1f%% নিশ্চয়তা".format(topResult.confidence),
                        fontSize = 16.sp,
                        color = GreenLight
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "আরও সুপারিশ",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextDark,
            modifier = Modifier
                .align(Alignment.Start)
                .padding(start = 4.dp, bottom = 8.dp)
        )

        results.drop(1).forEach { result ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = getCropEmoji(result.cropName), fontSize = 28.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = result.cropName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextDark
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { result.confidence / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = GreenPrimary,
                            trackColor = GreenSurface
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "%.1f%%".format(result.confidence),
                        fontSize = 14.sp,
                        color = TextMuted,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onSpeakAgain,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AmberAccent)
        ) {
            Text(
                text = "🔊  আবার শুনুন",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onStartOver,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(2.dp, GreenPrimary)
        ) {
            Text(
                text = "🔄  নতুন করে শুরু করুন",
                fontSize = 16.sp,
                color = GreenPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}


@Composable
fun LoadingCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(
                color = GreenPrimary,
                modifier = Modifier.size(52.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "বিশ্লেষণ করা হচ্ছে...",
                fontSize = 16.sp,
                color = TextMuted
            )
            Text(
                text = "Analyzing your input...",
                fontSize = 13.sp,
                color = TextMuted.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun ErrorBanner(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
    ) {
        Text(
            text = "⚠️ $message",
            modifier = Modifier.padding(14.dp),
            color = Color(0xFFC62828),
            fontSize = 14.sp
        )
    }
}

fun getCropEmoji(cropName: String): String {
    return when (cropName.lowercase()) {
        "rice"        -> "🌾"
        "maize"       -> "🌽"
        "jute"        -> "🌿"
        "cotton"      -> "🤍"
        "coconut"     -> "🥥"
        "papaya"      -> "🍈"
        "orange"      -> "🍊"
        "apple"       -> "🍎"
        "muskmelon"   -> "🍈"
        "watermelon"  -> "🍉"
        "grapes"      -> "🍇"
        "mango"       -> "🥭"
        "banana"      -> "🍌"
        "pomegranate" -> "🔴"
        "lentil"      -> "🟤"
        "blackgram"   -> "🫘"
        "mungbean"    -> "🫘"
        "mothbeans"   -> "🫘"
        "pigeonpeas"  -> "🫛"
        "kidneybeans" -> "🫘"
        "chickpea"    -> "🟡"
        "coffee"      -> "☕"
        else          -> "🌱"
    }
}