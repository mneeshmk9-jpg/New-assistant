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
import androidx.compose.ui.graphics.Path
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

/** The voice-first home: all 21 dedicated Vani poses, orbit rings, live waveform and a big mic. */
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
    voicePlaying: Boolean = false,
    mouthOpen: () -> Boolean = { false },
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "vani-home")

    val float by transition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            tween(if (gesture == VaniGesture.SLEEPY) 3400 else 2600, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "float"
    )
    val ringSpin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(if (isThinking || gesture == VaniGesture.SEARCH) 2000 else 9000, easing = LinearEasing),
            RepeatMode.Restart
        ),
        label = "rings"
    )
    val wave by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(if (isSpeaking || gesture == VaniGesture.MUSIC) 260 else 700, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "wave"
    )
    val swayDuration = when (gesture) {
        VaniGesture.WAVE, VaniGesture.CELEBRATE -> 420
        VaniGesture.MUSIC -> 480
        VaniGesture.SLEEPY -> 2600
        else -> 1800
    }
    val sway by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(swayDuration, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "sway"
    )

    val active = isListening || isThinking || isSpeaking
    val showErrorPose = hasError && !active

    // Mouth follows the real voice: it moves only while sound is playing, one opening per spoken word.
    val speakingNow = isSpeaking && voicePlaying
    val mouthIsOpen = speakingNow && mouthOpen()

    // Ripples under Vani, like sound spreading out from a speaker below her.
    val ripple by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "ripple"
    )
    val ringBase by animateFloatAsState(
        targetValue = when {
            speakingNow -> if (mouthIsOpen) 1f else 0.55f
            isThinking -> 0.35f
            else -> 0.12f
        },
        animationSpec = tween(110),
        label = "ringBase"
    )

    // Pick the dedicated full-body pose illustration for the active gesture or state.
    val poseRes = when {
        gesture == VaniGesture.NAMASTE -> R.drawable.vani_pose_namaste
        gesture == VaniGesture.SALUTE -> R.drawable.vani_pose_salute
        gesture == VaniGesture.WAVE -> R.drawable.vani_pose_wave
        gesture == VaniGesture.THUMBS_UP -> R.drawable.vani_pose_thumbs
        gesture == VaniGesture.CELEBRATE -> R.drawable.vani_pose_celebrate
        gesture == VaniGesture.PROUD -> R.drawable.vani_pose_proud
        gesture == VaniGesture.SURPRISED -> R.drawable.vani_pose_surprised
        gesture == VaniGesture.READ -> R.drawable.vani_pose_read
        gesture == VaniGesture.SHY -> R.drawable.vani_pose_shy
        gesture == VaniGesture.LOVE -> R.drawable.vani_pose_love
        gesture == VaniGesture.SLEEPY -> R.drawable.vani_pose_sleepy
        gesture == VaniGesture.IDEA -> R.drawable.vani_pose_idea
        gesture == VaniGesture.SORRY -> R.drawable.vani_pose_sorry
        gesture == VaniGesture.MUSIC -> R.drawable.vani_pose_music
        gesture == VaniGesture.SEARCH -> R.drawable.vani_pose_search
        gesture == VaniGesture.OFFER -> R.drawable.vani_pose_offer
        speakingNow -> if (mouthIsOpen) R.drawable.vani_pose_speak else R.drawable.vani_pose_idle
        isThinking -> R.drawable.vani_pose_think
        isListening -> R.drawable.vani_pose_listen
        showErrorPose -> R.drawable.vani_pose_confused
        else -> R.drawable.vani_pose_idle
    }

    val poseTilt by animateFloatAsState(
        targetValue = when {
            gesture == VaniGesture.SALUTE -> -2.2f
            gesture == VaniGesture.NAMASTE -> 1.8f
            gesture == VaniGesture.PROUD -> -1.5f
            gesture == VaniGesture.SORRY -> 2.8f
            gesture == VaniGesture.SLEEPY -> 3.5f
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
            gesture == VaniGesture.SLEEPY -> 8f
            gesture == VaniGesture.SORRY -> 5f
            showErrorPose -> 4f
            else -> 0f
        },
        animationSpec = tween(380),
        label = "bowDrop"
    )
    val gesturePop by animateFloatAsState(
        targetValue = when (gesture) {
            VaniGesture.SURPRISED -> 1.05f
            VaniGesture.IDEA, VaniGesture.PROUD -> 1.03f
            else -> 1f
        },
        animationSpec = tween(260),
        label = "gesturePop"
    )

    val accent = when {
        gesture == VaniGesture.LOVE || gesture == VaniGesture.SHY -> Violet
        gesture == VaniGesture.CELEBRATE || gesture == VaniGesture.IDEA || gesture == VaniGesture.MUSIC -> Cyan
        showErrorPose || gesture == VaniGesture.SORRY -> Violet.copy(alpha = 0.85f)
        isListening -> Cyan
        isThinking || gesture == VaniGesture.SEARCH || gesture == VaniGesture.READ -> Violet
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

                // Glowing round stand under Vani (like a hologram speaker). Its rings brighten and
                // ripple outward with her voice, and a soft beam of light rises from it.
                val level = (if (isListening) 0.2f + 0.8f * micLevel() else ringBase).coerceIn(0f, 1f)
                val cx = size.width / 2f
                val cy = top + d * 0.89f
                val rw = d * 0.30f
                val rh = rw * 0.23f
                val th = d * 0.035f

                // Beam of light going up toward Vani
                val beam = Path().apply {
                    moveTo(cx - rw * 0.55f, cy)
                    lineTo(cx - rw * 0.95f, cy - d * 0.42f)
                    lineTo(cx + rw * 0.95f, cy - d * 0.42f)
                    lineTo(cx + rw * 0.55f, cy)
                    close()
                }
                drawPath(
                    path = beam,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, accent.copy(alpha = 0.06f + 0.20f * level)),
                        startY = cy - d * 0.42f,
                        endY = cy
                    )
                )
                // Stand: dark glass side, glowing lower edge, then the top surface
                drawOval(
                    color = Color(0xFF14102A),
                    topLeft = Offset(cx - rw, cy + th - rh),
                    size = Size(rw * 2f, rh * 2f)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF241A4A), Color(0xFF0C0A1C)),
                        startY = cy,
                        endY = cy + th
                    ),
                    topLeft = Offset(cx - rw, cy),
                    size = Size(rw * 2f, th)
                )
                drawOval(
                    color = Violet.copy(alpha = 0.35f + 0.4f * level),
                    topLeft = Offset(cx - rw, cy + th - rh),
                    size = Size(rw * 2f, rh * 2f),
                    style = Stroke(width = 2.dp.toPx())
                )
                // Top surface: dark at the rim, with a bright pure-glow core in the middle
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.55f + 0.40f * level),
                            accent.copy(alpha = 0.50f + 0.40f * level),
                            accent.copy(alpha = 0.16f + 0.14f * level),
                            Color(0xFF0A0818)
                        ),
                        center = Offset(cx, cy),
                        radius = rw
                    ),
                    topLeft = Offset(cx - rw, cy - rh),
                    size = Size(rw * 2f, rh * 2f)
                )
                // Soft bloom of light spilling out around the core
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.25f + 0.35f * level), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = rw * 1.25f
                    ),
                    topLeft = Offset(cx - rw * 1.25f, cy - rh * 2.2f),
                    size = Size(rw * 2.5f, rh * 4.4f)
                )
                drawOval(
                    color = accent.copy(alpha = 0.55f + 0.45f * level),
                    topLeft = Offset(cx - rw, cy - rh),
                    size = Size(rw * 2f, rh * 2f),
                    style = Stroke(width = (2f + 1.5f * level).dp.toPx())
                )
                // Steady rings on the top surface
                for (i in 1..3) {
                    val f = i * 0.24f
                    drawOval(
                        color = accent.copy(alpha = 0.25f + 0.55f * level),
                        topLeft = Offset(cx - rw * f, cy - rh * f),
                        size = Size(rw * f * 2f, rh * f * 2f),
                        style = Stroke(width = (1f + 1.5f * level).dp.toPx())
                    )
                }
                // Ripples spreading out from the centre with every spoken word
                if (level > 0.15f) {
                    for (i in 0..2) {
                        val k = (ripple + i / 3f) % 1f
                        val f = 0.15f + 1.0f * k
                        drawOval(
                            color = accent.copy(alpha = (1f - k) * 0.8f * level),
                            topLeft = Offset(cx - rw * f, cy - rh * f),
                            size = Size(rw * f * 2f, rh * f * 2f),
                            style = Stroke(width = 2.dp.toPx())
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
                        val bounceHop = when (gesture) {
                            VaniGesture.CELEBRATE -> -abs(sway) * 14f
                            VaniGesture.MUSIC -> -abs(sway) * 8f
                            else -> 0f
                        }
                        val speakBob = if (isSpeaking) (wave - 0.5f) * 5f else 0f
                        val nodHop = if (gesture == VaniGesture.NOD_YES) sway * 6f else 0f
                        val gestureRock = when (gesture) {
                            VaniGesture.WAVE -> sway * 4.5f
                            VaniGesture.CELEBRATE, VaniGesture.MUSIC -> sway * 3.5f
                            VaniGesture.LOVE, VaniGesture.SHY -> sway * 2.4f
                            VaniGesture.THUMBS_UP -> sway * 2f
                            VaniGesture.SLEEPY -> sway * 1.5f
                            else -> sway * 0.6f
                        }
                        val breathe = gesturePop + (float + 6f) / 12f * 0.016f + mic * 0.04f

                        transformOrigin = TransformOrigin(0.5f, 0.72f)
                        translationY = (float + bowDrop + bounceHop + speakBob + nodHop) * density
                        rotationZ = poseTilt + gestureRock
                        scaleX = breathe
                        scaleY = breathe
                    },
                contentAlignment = Alignment.Center
            ) {
                Crossfade(
                    targetState = poseRes,
                    animationSpec = tween(if (speakingNow) 90 else 260, easing = FastOutSlowInEasing),
                    modifier = Modifier.fillMaxSize(),
                    label = "vani-pose"
                ) { resId ->
                    val desc = when (resId) {
                        R.drawable.vani_pose_namaste -> "Vani greeting with namaste"
                        R.drawable.vani_pose_salute -> "Vani giving a salute"
                        R.drawable.vani_pose_wave -> "Vani waving goodbye"
                        R.drawable.vani_pose_thumbs -> "Vani giving a thumbs up"
                        R.drawable.vani_pose_celebrate -> "Vani celebrating"
                        R.drawable.vani_pose_proud -> "Vani looking proud"
                        R.drawable.vani_pose_surprised -> "Vani looking surprised"
                        R.drawable.vani_pose_read -> "Vani reading"
                        R.drawable.vani_pose_shy -> "Vani feeling shy"
                        R.drawable.vani_pose_love -> "Vani showing love"
                        R.drawable.vani_pose_sleepy -> "Vani feeling sleepy"
                        R.drawable.vani_pose_idea -> "Vani having an idea"
                        R.drawable.vani_pose_sorry -> "Vani apologizing"
                        R.drawable.vani_pose_music -> "Vani enjoying music"
                        R.drawable.vani_pose_search -> "Vani searching"
                        R.drawable.vani_pose_offer -> "Vani offering help"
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
                    active || gesture == VaniGesture.MUSIC -> 0.25f + 0.75f * (0.5f + 0.5f * sin((wave + phase) * 6.28f))
                    else -> 0.08f
                }
                val barH = size.height * level
                drawRoundRect(
                    color = accent.copy(alpha = if (active || gesture == VaniGesture.MUSIC) 0.95f else 0.35f),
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
