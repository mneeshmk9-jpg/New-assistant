package com.example.ui.voice

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ChatGptDarkBg
import com.example.ui.theme.ChatGptSurface
import kotlin.math.sin

private val Cyan = Color(0xFF22D3EE)
private val Violet = Color(0xFFA855F7)

/** The voice-first home: mascot, orbit rings, live waveform and a big mic. */
@Composable
fun VoiceHomeScreen(
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    statusText: String,
    onMicClick: () -> Unit,
    onKeyboardClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "vani-home")
    // Gentle float for the mascot, faster rings while thinking.
    val float by transition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            tween(2600, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "float"
    )
    val ringSpin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(if (isThinking) 2000 else 9000, easing = LinearEasing),
            RepeatMode.Restart
        ),
        label = "rings"
    )
    val wave by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(if (isSpeaking) 260 else 700, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "wave"
    )

    val accent = when {
        isListening -> Cyan
        isThinking -> Violet
        isSpeaking -> Cyan
        else -> Cyan.copy(alpha = 0.6f)
    }
    val active = isListening || isThinking || isSpeaking

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ChatGptDarkBg)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Text(
            text = "Hey Vani",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(ChatGptSurface)
                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = "✨ Your AI Companion",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = statusText,
            color = accent,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        // Mascot with orbit rings
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(310.dp)) {
                val w = size.width
                val h = size.height
                for (i in 0..1) {
                    rotate(ringSpin * (if (i == 0) 1f else -0.6f)) {
                        drawOval(
                            brush = Brush.sweepGradient(listOf(Violet, Cyan, Violet)),
                            topLeft = Offset(w * (0.04f + i * 0.04f), h * (0.24f + i * 0.04f)),
                            size = Size(w * (0.92f - i * 0.08f), h * (0.52f - i * 0.08f)),
                            alpha = if (active) 0.9f else 0.45f,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }
            }
            Image(
                painter = painterResource(R.drawable.vani_mascot),
                contentDescription = "Vani mascot",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(260.dp)
                    .offset(y = float.dp)
            )
        }

        // Live waveform
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            val bars = 28
            val gap = size.width / bars
            val barW = gap * 0.45f
            for (i in 0 until bars) {
                val phase = (i % 7) / 7f
                val level = if (active) {
                    0.25f + 0.75f * (0.5f + 0.5f * sin((wave + phase) * 6.28f))
                } else {
                    0.08f
                }
                val barH = size.height * level
                drawRoundRect(
                    color = accent.copy(alpha = if (active) 0.95f else 0.35f),
                    topLeft = Offset(i * gap + (gap - barW) / 2, (size.height - barH) / 2),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Big mic with glow
        Box(
            modifier = Modifier
                .size(92.dp)
                .drawBehind {
                    drawCircle(
                        color = accent.copy(alpha = if (active) 0.35f else 0.15f),
                        radius = size.minDimension / 2 + 10.dp.toPx()
                    )
                }
                .clip(CircleShape)
                .background(ChatGptSurface)
                .border(2.dp, accent, CircleShape)
                .clickable(onClick = onMicClick)
                .testTag("voice_home_mic_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = if (isListening) "Stop listening" else "Start listening",
                tint = accent,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onKeyboardClick,
                modifier = Modifier.testTag("voice_home_keyboard_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Keyboard,
                    contentDescription = "Type a message",
                    tint = Color.White.copy(alpha = 0.85f)
                )
            }
            IconButton(
                onClick = onShareClick,
                modifier = Modifier.testTag("voice_home_share_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share",
                    tint = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        Text(
            text = "Bolo… Aur Paao Smart Zindagi!",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
