package com.example.musicapp

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.abs

val JungleGreen get() = AppDesign.primaryColor

fun formatTime(ms: Long): String {
    return platformFormatTime(ms)
}

fun String.fuzzyMatches(query: String): Boolean {
    if (query.isEmpty()) return true
    val s = this.lowercase()
    val q = query.lowercase()
    if (s.contains(q)) return true
    
    val words = q.split(" ").filter { it.isNotEmpty() }
    return words.all { word -> s.contains(word) }
}

@Composable
fun NowPlayingAnimation(
    modifier: Modifier = Modifier,
    color: Color = JungleGreen,
    barWidth: Dp = 2.dp,
    barHeight: Dp = 12.dp
) {
    val transition = rememberInfiniteTransition()
    
    val height1 by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )
    val height2 by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )
    val height3 by transition.animateFloat(
        initialValue = 0.1f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Row(
        modifier = modifier.height(barHeight),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Box(Modifier.width(barWidth).fillMaxHeight(height1).background(color))
        Box(Modifier.width(barWidth).fillMaxHeight(height2).background(color))
        Box(Modifier.width(barWidth).fillMaxHeight(height3).background(color))
    }
}

@Composable
fun BackgroundVisualizer(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    opacity: Float = 0.3f,
    barCount: Int = 40,
    data: List<Float>? = null
) {
    val transition = rememberInfiniteTransition()
    
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(barCount) { i ->
            // Разнообразяваме скоростта на анимацията за всяка лента
            val duration = 400 + (i * 123) % 900
            val delay = (i * 50) % 500
            
            val animatedHeight by transition.animateFloat(
                initialValue = 0.05f,
                targetValue = 0.2f + (if (i % 2 == 0) 0.5f else 0.8f) * (1f - (abs(i - barCount / 2f) / (barCount / 2f))),
                animationSpec = infiniteRepeatable(
                    animation = tween(duration, delayMillis = delay, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                )
            )
            
            // Използваме реалните данни ако са налични, иначе анимацията
            val rawHeight = if (data != null && i < data.size) data[i] else animatedHeight
            // Правим вълните малко по-агресивни в центъра
            val finalHeight = (rawHeight * (0.5f + (1f - abs(i - barCount / 2f) / (barCount / 2f)) * 0.5f)).coerceIn(0.02f, 1f)
            
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(finalHeight)
                    .background(
                        color.copy(alpha = opacity * (0.5f + finalHeight * 0.5f)), 
                        RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomStartPercent = 50, bottomEndPercent = 50)
                    )
            )
        }
    }
}

@Composable
fun AnimatedMeshBackground(song: Song, isPlaying: Boolean) {
    // Ръчно управление на времето, за да можем да "замразяваме" анимацията
    var time by remember { mutableStateOf(0f) }
    
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            val startMillis = System.currentTimeMillis() - (time * 1000f).toLong()
            while (true) {
                withFrameNanos {
                    time = (System.currentTimeMillis() - startMillis) / 1000f
                }
            }
        }
    }
    
    // Изчисляваме офсетите и мащаба на базата на изминалото време
    val offset1 = IntOffset(
        x = (sin(time * 0.42f) * 120f).toInt(),
        y = (cos(time * 0.38f) * 120f).toInt()
    )
    val offset2 = IntOffset(
        x = (cos(time * 0.35f) * 180f).toInt(),
        y = (sin(time * 0.45f) * 180f).toInt()
    )
    val scale = 1.6f + sin(time * 0.25f) * 0.4f

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Първи движещ се слой
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { offset1 }
                .graphicsLayer(scaleX = scale, scaleY = scale, alpha = 0.5f)
                .blur(120.dp)
        ) {
            PlatformCircularImage(uri = song.customArt, fallbackIcon = Icons.Default.MusicNote, size = 800, isCircular = false, songUriForFallback = song.uri)
        }

        // Втори движещ се слой
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { offset2 }
                .graphicsLayer(scaleX = scale * 1.1f, scaleY = scale * 0.9f, alpha = 0.4f, rotationZ = time * 2f)
                .blur(150.dp)
        ) {
            PlatformCircularImage(uri = song.customArt, fallbackIcon = Icons.Default.MusicNote, size = 600, isCircular = false, songUriForFallback = song.uri)
        }

        // Тъмен филтър за контраст
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
    }
}
