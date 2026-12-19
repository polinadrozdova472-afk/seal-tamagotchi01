package com.example.sealtamagotchi

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

enum class Accessory(val label: String) {
    NONE("Без всего"),
    HAT("Шапочка"),
    SCARF("Шарфик"),
    GLASSES("Очки")
}

data class SealState(
    val hunger: Float = 0.75f,
    val energy: Float = 0.80f,
    val happiness: Float = 0.80f,
    val isSleeping: Boolean = false,
    val accessory: Accessory = Accessory.NONE,
    val phrase: String = "Привет! Погладь меня :)"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("seal_prefs", Context.MODE_PRIVATE)

        setContent {
            MaterialTheme {
                val initialState = remember {
                    SealState(
                        hunger = prefs.getFloat("hunger", 0.75f),
                        energy = prefs.getFloat("energy", 0.80f),
                        happiness = prefs.getFloat("happiness", 0.80f),
                        accessory = Accessory.entries.getOrElse(prefs.getInt("acc", 0)) { Accessory.NONE }
                    )
                }

                var state by remember { mutableStateOf(initialState) }
                var heartBurst by remember { mutableIntStateOf(0) }

                fun saveState(s: SealState) {
                    prefs.edit()
                        .putFloat("hunger", s.hunger)
                        .putFloat("energy", s.energy)
                        .putFloat("happiness", s.happiness)
                        .putInt("acc", s.accessory.ordinal)
                        .apply()
                }

                LaunchedEffect(state.isSleeping) {
                    while (true) {
                        delay(8000L)
                        state = if (state.isSleeping) {
                            state.copy(
                                energy = (state.energy + 0.08f).coerceAtMost(1f),
                                hunger = (state.hunger - 0.02f).coerceAtLeast(0f),
                                phrase = "Хрр... снятся рыбки"
                            )
                        } else {
                            state.copy(
                                hunger = (state.hunger - 0.03f).coerceAtLeast(0f),
                                energy = (state.energy - 0.02f).coerceAtLeast(0f)
                            )
                        }
                        saveState(state)
                    }
                }

                Scaffold(
                    containerColor = Color(0xFFEAF6FB)
                ) { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Тюленчик",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1B3B48)
                            )
                            StatBar("Сытость", state.hunger, Color(0xFF4BA3C3))
                            StatBar("Энергия", state.energy, Color(0xFF7B68EE))
                            StatBar("Настроение", state.happiness, Color(0xFFE57373))
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White
                            ) {
                                Text(
                                    text = if (heartBurst > 0) "${state.phrase}  ♥" else state.phrase,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    color = Color(0xFF1B3B48),
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Box(
                                modifier = Modifier
                                    .size(260.dp)
                                    .clip(RoundedCornerShape(36.dp))
                                    .background(Color(0xFFD6EEF8))
                                    .clickable {
                                        if (!state.isSleeping) {
                                            heartBurst++
                                            state = state.copy(
                                                happiness = (state.happiness + 0.08f).coerceAtMost(1f),
                                                phrase = "Мур-мур! Так тепло!"
                                            )
                                            saveState(state)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                SealCanvas(
                                    isSleeping = state.isSleeping,
                                    accessory = state.accessory,
                                    isHappy = state.happiness > 0.6f && state.hunger > 0.35f
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        state = state.copy(
                                            isSleeping = false,
                                            hunger = (state.hunger + 0.25f).coerceAtMost(1f),
                                            happiness = (state.happiness + 0.05f).coerceAtMost(1f),
                                            phrase = "Ням! Вкусная рыбка!"
                                        )
                                        saveState(state)
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text("Кормить")
                                }

                                Button(
                                    onClick = {
                                        val nextSleep = !state.isSleeping
                                        state = state.copy(
                                            isSleeping = nextSleep,
                                            phrase = if (nextSleep) "Пошёл спать..." else "Проснулся!"
                                        )
                                        saveState(state)
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Text(if (state.isSleeping) "Разбудить" else "Спать")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Accessory.entries.forEach { acc ->
                                    val selected = state.accessory == acc
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            state = state.copy(
                                                accessory = acc,
                                                phrase = "Примеряю: ${acc.label.lowercase()}"
                                            )
                                            saveState(state)
                                        },
                                        label = { Text(acc.label, fontSize = 12.sp) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBar(label: String, value: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 13.sp, color = Color(0xFF1B3B48))
            Text("${(value * 100).toInt()}%", fontSize = 13.sp, color = Color(0xFF1B3B48))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(Color.White)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(value.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun SealCanvas(
    isSleeping: Boolean,
    accessory: Accessory,
    isHappy: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "seal_breath")
    val breath by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isSleeping) 2200 else 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )

    Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        val w = size.width
        val h = size.height

        drawOval(
            color = Color(0xFF9AA7B2),
            topLeft = Offset(w * 0.16f, h * 0.34f * breath),
            size = Size(w * 0.68f, h * 0.48f / breath)
        )

        drawOval(
            color = Color(0xFFDCE3E8),
            topLeft = Offset(w * 0.28f, h * 0.46f),
            size = Size(w * 0.44f, h * 0.28f)
        )

        val headTop = h * 0.16f * breath
        drawOval(
            color = Color(0xFF9AA7B2),
            topLeft = Offset(w * 0.25f, headTop),
            size = Size(w * 0.50f, h * 0.34f)
        )

        val eyeY = headTop + h * 0.14f
        if (isSleeping) {
            drawLine(Color(0xFF233038), Offset(w * 0.36f, eyeY), Offset(w * 0.44f, eyeY), strokeWidth = 5f, cap = StrokeCap.Round)
            drawLine(Color(0xFF233038), Offset(w * 0.56f, eyeY), Offset(w * 0.64f, eyeY), strokeWidth = 5f, cap = StrokeCap.Round)
        } else {
            drawCircle(Color(0xFF233038), radius = w * 0.032f, center = Offset(w * 0.40f, eyeY))
            drawCircle(Color(0xFF233038), radius = w * 0.032f, center = Offset(w * 0.60f, eyeY))
            drawCircle(Color.White, radius = w * 0.011f, center = Offset(w * 0.39f, eyeY - w * 0.01f))
            drawCircle(Color.White, radius = w * 0.011f, center = Offset(w * 0.59f, eyeY - w * 0.01f))
        }

        val noseY = headTop + h * 0.20f
        drawOval(
            color = Color(0xFF3A4750),
            topLeft = Offset(w * 0.46f, noseY),
            size = Size(w * 0.08f, h * 0.05f)
        )
        if (isHappy && !isSleeping) {
            val smile = Path().apply {
                moveTo(w * 0.44f, noseY + h * 0.06f)
                quadraticTo(w * 0.50f, noseY + h * 0.10f, w * 0.56f, noseY + h * 0.06f)
            }
            drawPath(smile, color = Color(0xFF233038), style = Stroke(width = 4f, cap = StrokeCap.Round))
        }

        when (accessory) {
            Accessory.HAT -> {
                drawRoundRect(
                    color = Color(0xFFE57373),
                    topLeft = Offset(w * 0.31f, headTop - h * 0.05f),
                    size = Size(w * 0.38f, h * 0.11f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
            }
            Accessory.SCARF -> {
                drawRoundRect(
                    color = Color(0xFFF4A261),
                    topLeft = Offset(w * 0.27f, headTop + h * 0.30f),
                    size = Size(w * 0.46f, h * 0.07f),
                    cornerRadius = CornerRadius(20f, 20f)
                )
            }
            Accessory.GLASSES -> {
                drawRect(Color(0xFF233038), topLeft = Offset(w * 0.32f, eyeY - h * 0.03f), size = Size(w * 0.15f, h * 0.07f), style = Stroke(5f))
                drawRect(Color(0xFF233038), topLeft = Offset(w * 0.53f, eyeY - h * 0.03f), size = Size(w * 0.15f, h * 0.07f), style = Stroke(5f))
                drawLine(Color(0xFF233038), Offset(w * 0.47f, eyeY), Offset(w * 0.53f, eyeY), strokeWidth = 5f)
            }
            Accessory.NONE -> Unit
        }
    }
}
