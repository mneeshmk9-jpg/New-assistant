package com.example.ui.voice

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlin.math.abs
import kotlin.math.sin

private val Cyan = Color(0xFF22D3EE)
private val Violet = Color(0xFFA855F7)

/** The voice-first home: dedicated Vani pose artwork, orbit rings, live waveform and a big mic. */
@Composable
fun VoiceHomeScreen(
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    statusText: String,
    onMicClick: () -> Unit,
    onKeyboardClick: () -> Unit,
    onShareClick: () -> Unit,
    hasError: Boolean = false,
    gesture: VaniGesture = VaniGesture.NONE,
    micLevel: () -> Float = { 0f },
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "vani-home")

    val float by transition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            tween(2600, easing = FastOutSlowInEasing),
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
    val sway by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(if (gesture == VaniGesture.WAVE || gesture == VaniGesture.CELEBRATE) 420 else 1800, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "sway"
    )

    val active = isListening || isThinking || isSpeaking
    val showErrorPose = hasError && !active

    // Pick the dedicated full-body pose illustration for the active gesture or state.
    val poseRes = when {
        gesture == VaniGesture.NAMASTE -> R.drawable.vani_pose_namaste
        gesture == VaniGesture.SALUTE -> R.drawable.vani_pose_salute
        gesture == VaniGesture.WAVE -> R.drawable.vani_pose_wave
        gesture == VaniGesture.THUMBS_UP -> R.drawable.vani_pose_thumbs
        gesture == VaniGesture.CELEBRATE -> R.drawable.vani_pose_celebrate
        isSpeaking -> R.drawable.vani_pose_speak
        isThinking -> R.drawable.vani_pose_think
        isListening -> R.drawable.vani_pose_listen
        showErrorPose -> R.drawable.vani_pose_confused
        else -> R.drawable.vani_pose_idle
    }

    val poseTilt by animateFloatAsState(
        targetValue = when {
            gesture == VaniGesture.SALUTE -> -2.2f
            gesture == VaniGesture.NAMASTE -> 1.8f
            isThinking -> -2.5f
            showErrorPose -> 3f
            else -> 0f
        },
        animationSpec = tween(380),
        label = "poseTilt"
    )
    val bowDrop by animateFloatAsState(
        targetValue = when {
            gesture == VaniGesture.NAMASTE -> 6f
            showErrorPose -> 4f
            else -> 0f
        },
        animationSpec = tween(380),
        label = "bowDrop"
    )

    val accent = when {
        gesture == VaniGesture.CELEBRATE -> Cyan
        showErrorPose -> Violet.copy(alpha = 0.85f)
        isListening -> Cyan
        isThinking -> Violet
        isSpeaking -> Cyan
        else -> Cyan.copy(alpha = 0.6f)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ChatGptDarkBg)
            .padding(vertical = 12.dp),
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

        // Mascot poses with orbit rings
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val d = minOf(size.width, size.height)
                val left = (size.width - d) / 2f
                val top = (size.height - d) / 2f
                if (active || gesture != VaniGesture.NONE) {
                    val glowBoost = if (isListening) 0.14f * micLevel() else 0.12f * wave
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.10f + glowBoost), Color.Transparent),
                            center = center,
                            radius = d * 0.5f
                        ),
                        radius = d * 0.5f
                    )
                }
                for (i in 0..1) {
                    rotate(ringSpin * (if (i == 0) 1f else -0.6f)) {
                        drawOval(
                            brush = Brush.sweepGradient(listOf(Violet, Cyan, Violet)),
                            topLeft = Offset(left + d * (0.04f + i * 0.04f), top + d * (0.24f + i * 0.04f)),
                            size = Size(d * (0.92f - i * 0.08f), d * (0.52f - i * 0.08f)),
                            alpha = if (active || gesture != VaniGesture.NONE) 0.9f else 0.45f,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp)
                    .graphicsLayer {
                        val mic = if (isListening) micLevel() else 0f
                        val celebrateHop = if (gesture == VaniGesture.CELEBRATE) -abs(sway) * 14f else 0f
                        val speakBob = if (isSpeaking) (wave - 0.5f) * 5f else 0f
                        val nodHop = if (gesture == VaniGesture.NOD_YES) sway * 6f else 0f
                        val gestureRock = when (gesture) {
                            VaniGesture.WAVE -> sway * 4.5f
                            VaniGesture.CELEBRATE -> sway * 3.5f
                            VaniGesture.THUMBS_UP -> sway * 2f
                            else -> sway * 0.6f
                        }
                        val breathe = 1f + (float + 6f) / 12f * 0.016f + mic * 0.04f

                        transformOrigin = TransformOrigin(0.5f, 0.72f)
                        translationY = (float + bowDrop + celebrateHop + speakBob + nodHop) * density
                        rotationZ = poseTilt + gestureRock
                        scaleX = breathe
                        scaleY = breathe
                    },
                contentAlignment = Alignment.Center
            ) {
                Crossfade(
                    targetState = poseRes,
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    modifier = Modifier.fillMaxSize(),
                    label = "vani-pose"
                ) { resId ->
                    val desc = when (resId) {
                        R.drawable.vani_pose_namaste -> "Vani greeting with namaste"
                        R.drawable.vani_pose_salute -> "Vani giving a salute"
                        R.drawable.vani_pose_wave -> "Vani waving goodbye"
                        R.drawable.vani_pose_thumbs -> "Vani giving a thumbs up"
                        R.drawable.vani_pose_celebrate -> "Vani celebrating"
                        R.drawable.vani_pose_speak -> "Vani speaking"
                        R.drawable.vani_pose_think -> "Vani thinking"
                        R.drawable.vani_pose_listen -> "Vani listening"
                        R.drawable.vani_pose_confused -> "Vani looking confused"
                        else -> "Vani ready to assist"
                    }
                    Image(
                        painter = painterResource(resId),
                        contentDescription = desc,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("voice_home_mascot_pose")
                    )
                }
            }
        }

        // Live waveform
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(56.dp)
        ) {
            val bars = 28
            val mic = micLevel()
            val gap = size.width / bars
            val barW = gap * 0.45f
            for (i in 0 until bars) {
                val phase = (i % 7) / 7f
                val level = when {
                    isListening -> 0.10f + 0.90f * (mic * (0.5f + 0.5f * sin((wave + phase) * 6.28f)))
                    active -> 0.25f + 0.75f * (0.5f + 0.5f * sin((wave + phase) * 6.28f))
                    else -> 0.08f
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
