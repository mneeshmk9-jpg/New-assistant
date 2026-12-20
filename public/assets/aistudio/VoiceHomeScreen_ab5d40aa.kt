package com.example.ui.voice

import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.coroutines.delay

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
                if (active) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.10f + 0.12f * wave), Color.Transparent),
                            center = center,
                            radius = w * 0.5f
                        ),
                        radius = w * 0.5f
                    )
                }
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
            Box(
                modifier = Modifier
                    .size(260.dp)
                    .graphicsLayer {
                        translationY = float * density
                        rotationZ = float * 0.25f
                        val breathe = 1f + (float + 6f) / 12f * 0.015f
                        scaleX = breathe
                        scaleY = breathe
                    }
            ) {
                Image(
                    painter = painterResource(R.drawable.vani_mascot_base),
                    contentDescription = "Vani mascot",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.matchParentSize()
                )
                VaniFace(
                    isListening = isListening,
                    isThinking = isThinking,
                    isSpeaking = isSpeaking,
                    wave = { wave },
                    modifier = Modifier.matchParentSize()
                )
            }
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

/**
 * Animated face drawn over the face-less mascot image (vani_mascot_base).
 * Coordinates are in the source image's pixel space (435 x 450) and scaled to fit.
 * Idle: blinks, winks now and then, smiles. Listening: wider eyes. Thinking: eyes look
 * around, small mouth. Speaking: mouth opens and closes with the wave value.
 */
@Composable
private fun VaniFace(
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    wave: () -> Float,
    modifier: Modifier = Modifier
) {
    val blink = remember { Animatable(1f) }
    val wink = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        var n = 0
        while (true) {
            delay(2400L + (n % 3) * 800L)
            if (n % 4 == 3) {
                wink.animateTo(0.08f, tween(110))
                delay(260)
                wink.animateTo(1f, tween(150))
            } else {
                blink.animateTo(0.08f, tween(80))
                blink.animateTo(1f, tween(120))
            }
            n++
        }
    }
    val eyeScale = if (isListening) 1.15f else 1f

    Canvas(modifier = modifier) {
        // Read the animation value here so only drawing (not recomposition) runs each frame.
        val waveValue = wave()
        val gazeX = if (isThinking) (waveValue * 2f - 1f) * 7f else 0f
        val gazeY = if (isThinking) -6f else 0f
        val s = size.height / 450f
        val ox = (size.width - 435f * s) / 2f
        val eyeColor = Color(0xFF2EE6F6)

        fun eye(cx: Float, cy: Float, w: Float, h: Float) {
            val ww = w * s
            val hh = h * s
            val x = ox + cx * s - ww / 2f
            val y = cy * s - hh / 2f
            val pad = 8f * s
            drawRoundRect(
                color = eyeColor.copy(alpha = 0.16f),
                topLeft = Offset(x - pad, y - pad),
                size = Size(ww + 2f * pad, hh + 2f * pad),
                cornerRadius = CornerRadius(ww / 2f + pad)
            )
            drawRoundRect(
                color = eyeColor,
                topLeft = Offset(x, y),
                size = Size(ww, hh),
                cornerRadius = CornerRadius(minOf(ww, hh) / 2f)
            )
            if (hh > 14f * s) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = ww * 0.14f,
                    center = Offset(x + ww * 0.35f, y + hh * 0.26f)
                )
            }
        }

        eye(196f + gazeX * 0.6f, 198f + gazeY, 30f, 36f * eyeScale * blink.value * wink.value)
        eye(303f + gazeX, 222f + gazeY, 28f, 40f * eyeScale * blink.value)

        when {
            isSpeaking -> {
                val openH = (6f + 22f * waveValue) * s
                drawOval(
                    color = eyeColor,
                    topLeft = Offset(ox + (248f - 17f) * s, 254f * s - openH / 2f),
                    size = Size(34f * s, openH)
                )
            }
            isThinking -> {
                drawOval(
                    color = eyeColor,
                    topLeft = Offset(ox + (248f - 7f) * s, (252f - 5f) * s),
                    size = Size(14f * s, 10f * s)
                )
            }
            else -> {
                val smile = Path().apply {
                    moveTo(ox + 224f * s, 246f * s)
                    quadraticBezierTo(ox + 248f * s, 272f * s, ox + 272f * s, 246f * s)
                }
                drawPath(
                    path = smile,
                    color = eyeColor,
                    style = Stroke(width = 5f * s, cap = StrokeCap.Round)
                )
            }
        }
    }
}
