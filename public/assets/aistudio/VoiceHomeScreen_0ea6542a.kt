package com.example.ui.voice

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.graphics.TransformOrigin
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
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random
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
    hasError: Boolean = false,
    gesture: VaniGesture = VaniGesture.NONE,
    micLevel: () -> Float = { 0f },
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

    // Neck sway and hand movement (-1..1, each on its own rhythm so nothing moves in lockstep).
    val neck by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "neck"
    )
    val swing by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "swing"
    )
    val swingLeft by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "swingLeft"
    )
    // Head posture and hand energy follow what Vani is doing.
    val headLean by animateFloatAsState(
        targetValue = when {
            hasError && !isSpeaking && !isThinking && !isListening -> 3f   // head drops a little
            isThinking -> -4f                                               // tilts, considering
            isListening -> 3.5f                                             // leans toward you
            else -> 0f
        },
        animationSpec = tween(500),
        label = "headLean"
    )
    val headDrop by animateFloatAsState(
        targetValue = if (hasError && !isSpeaking && !isThinking && !isListening) 4f else 0f,
        animationSpec = tween(500),
        label = "headDrop"
    )
    // Gestures: NAMASTE and SALUTE are built from the current hands and head until pose art exists.
    val rightLift by animateFloatAsState(
        targetValue = when (gesture) {
            VaniGesture.WAVE -> 40f
            VaniGesture.THUMBS_UP -> 28f
            VaniGesture.SALUTE -> 110f
            VaniGesture.NAMASTE -> 20f
            else -> 0f
        },
        animationSpec = tween(380),
        label = "rightLift"
    )
    val rightExtraSwing by animateFloatAsState(
        targetValue = if (gesture == VaniGesture.WAVE) 18f else 0f,
        animationSpec = tween(300),
        label = "rightExtraSwing"
    )
    val rightTilt by animateFloatAsState(
        targetValue = when (gesture) {
            VaniGesture.SALUTE -> -10f
            VaniGesture.THUMBS_UP -> -6f
            else -> 0f
        },
        animationSpec = tween(380),
        label = "rightTilt"
    )
    val leftLift by animateFloatAsState(
        targetValue = if (gesture == VaniGesture.NAMASTE) 22f else 0f,
        animationSpec = tween(380),
        label = "leftLift"
    )
    val nodAmp by animateFloatAsState(
        targetValue = when (gesture) {
            VaniGesture.NOD_YES -> 5f
            VaniGesture.THUMBS_UP -> 3.5f
            else -> 0f
        },
        animationSpec = tween(300),
        label = "nodAmp"
    )
    val bow by animateFloatAsState(
        targetValue = if (gesture == VaniGesture.NAMASTE) 7f else 0f,
        animationSpec = tween(450),
        label = "bow"
    )
    val gestureTilt by animateFloatAsState(
        targetValue = if (gesture == VaniGesture.SALUTE) 3f else 0f,
        animationSpec = tween(450),
        label = "gestureTilt"
    )
    val rightHandAmp by animateFloatAsState(
        targetValue = if (isSpeaking) 14f else if (isListening) 3f else 6f,
        animationSpec = tween(400),
        label = "rightHandAmp"
    )
    val leftHandBob by animateFloatAsState(
        targetValue = if (isListening) 6f else 3.5f,
        animationSpec = tween(400),
        label = "leftHandBob"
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

        // Mascot with orbit rings
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Square area centred in the (now full-width) mascot space.
                val d = minOf(size.width, size.height)
                val left = (size.width - d) / 2f
                val top = (size.height - d) / 2f
                if (active) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.10f + 0.12f * wave), Color.Transparent),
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
                            alpha = if (active) 0.9f else 0.45f,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = float * density
                        rotationZ = float * 0.25f
                        val breathe = 1f + (float + 6f) / 12f * 0.015f
                        scaleX = breathe
                        scaleY = breathe
                    }
            ) {
                // The art is split into body, head and two hands that share one canvas size.
                // This inner box has exactly the art's proportions, so the pivots below map exactly.
                Box(modifier = Modifier.align(Alignment.Center).aspectRatio(435f / 450f)) {
                    MascotLayer(R.drawable.vani_body)
                    // Left hand (holding the mic): bobs gently, more while listening.
                    MascotLayer(
                        R.drawable.vani_hand_left,
                        Modifier.graphicsLayer {
                            transformOrigin = TransformOrigin(142f / 435f, 400f / 450f)
                            rotationZ = swingLeft * 3.5f
                            translationY = swingLeft * leftHandBob * density - leftLift * (size.height / 450f)
                        }
                    )
                    // Right hand (thumbs up): sways, and waves more while speaking.
                    MascotLayer(
                        R.drawable.vani_hand_right,
                        Modifier.graphicsLayer {
                            transformOrigin = TransformOrigin(336f / 435f, 392f / 450f)
                            rotationZ = swing * (rightHandAmp + rightExtraSwing) + rightTilt
                            translationY = -rightLift * (size.height / 450f)
                        }
                    )
                    // Head pivots at the neck; the animated face rides on it.
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(230f / 435f, 296f / 450f)
                                rotationZ = neck * 2.2f + headLean + gestureTilt
                                translationY = (headDrop + bow + swing * nodAmp +
                                    (if (isSpeaking) wave * 2.5f else 0f)) * density
                            }
                    ) {
                        MascotLayer(R.drawable.vani_head)
                        VaniFace(
                            isListening = isListening,
                            isThinking = isThinking,
                            isSpeaking = isSpeaking,
                            wave = { wave },
                            hasError = hasError,
                            micLevel = micLevel,
                            modifier = Modifier.matchParentSize()
                        )
                    }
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

/**
 * Animated face drawn over the face-less mascot image (vani_mascot_base).
 * Coordinates are in the source image's pixel space (435 x 450), scaled to fit.
 *
 * Alive details: blinks (sometimes twice), occasional wink, eyes that wander and
 * settle back on the user, eyes that breathe, a smile that moves slightly, speech with
 * irregular syllable-like mouth movement, wider eyes when listening, looking up and
 * around when thinking. The ear mic, the floating mic and the chest pulse glow in time
 * with what Vani is doing.
 */
@Composable
private fun VaniFace(
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    wave: () -> Float,
    hasError: Boolean,
    micLevel: () -> Float,
    modifier: Modifier = Modifier
) {
    val happyState = remember { mutableStateOf(false) }
    val wasSpeaking = remember { mutableStateOf(false) }
    // Smile happily for a moment after finishing a reply without an error.
    LaunchedEffect(isSpeaking) {
        if (isSpeaking) happyState.value = false
        if (wasSpeaking.value && !isSpeaking && !hasError) {
            happyState.value = true
            delay(2500)
            happyState.value = false
        }
        wasSpeaking.value = isSpeaking
    }
    val blink = remember { Animatable(1f) }
    val wink = remember { Animatable(1f) }
    val wanderX = remember { Animatable(0f) }
    val wanderY = remember { Animatable(0f) }
    val clock = remember { mutableFloatStateOf(0f) }

    // Seconds since the screen appeared; drives the continuous, non-repeating motion.
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { clock.floatValue = (it - start) / 1_000_000_000f }
        }
    }
    LaunchedEffect(Unit) {
        var n = 0
        while (true) {
            delay(2200L + Random.nextLong(0L, 2200L))
            when {
                n % 6 == 5 -> {
                    wink.animateTo(0.08f, tween(110))
                    delay(260)
                    wink.animateTo(1f, tween(150))
                }
                n % 5 == 2 -> { // double blink
                    repeat(2) {
                        blink.animateTo(0.08f, tween(70))
                        blink.animateTo(1f, tween(100))
                        delay(60)
                    }
                }
                else -> {
                    blink.animateTo(0.08f, tween(80))
                    blink.animateTo(1f, tween(120))
                }
            }
            n++
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(900L + Random.nextLong(0L, 1800L))
            if (Random.nextInt(4) == 0) { // glance back at the user
                wanderX.animateTo(0f, tween(180))
                wanderY.animateTo(0f, tween(180))
            } else {
                wanderX.animateTo(Random.nextFloat() * 12f - 6f, tween(160))
                wanderY.animateTo(Random.nextFloat() * 8f - 4f, tween(160))
            }
        }
    }
    Canvas(modifier = modifier) {
        // Read animation values here so only drawing (not recomposition) runs each frame.
        val waveValue = wave()
        val t = clock.floatValue
        val s = minOf(size.width / 435f, size.height / 450f)
        val ox = (size.width - 435f * s) / 2f
        val oy = (size.height - 450f * s) / 2f
        val level = micLevel()
        // Mood: sad after an error (until the next try), happy right after a good reply.
        val sad = hasError && !isSpeaking && !isThinking && !isListening
        val happy = happyState.value && !sad
        val eyeColor = if (sad) Color(0xFF6FA8C7) else Color(0xFF2EE6F6)
        val violet = Color(0xFFA855F7)
        val eyeScale = when {
            sad -> 0.78f
            happy -> 0.55f
            isListening -> 1.1f + 0.35f * level   // eyes widen with the user's voice
            else -> 1f
        }

        // Irregular, syllable-like mouth openness 0..1 while speaking.
        val talk = if (isSpeaking) {
            val a = 0.5f + 0.5f * sin(t * 17f)
            val b = 0.6f + 0.4f * sin(t * 5.3f)
            val c = 0.15f * sin(t * 29f)
            (a * b + c).coerceIn(0f, 1f)
        } else 0f

        // Glows on the artwork: ear mic, floating mic, chest pulse.
        fun glow(cx: Float, cy: Float, r: Float, color: Color, alpha: Float) {
            val c = Offset(ox + cx * s, oy + cy * s)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = alpha.coerceIn(0f, 1f)), Color.Transparent),
                    center = c,
                    radius = r * s
                ),
                radius = r * s,
                center = c
            )
        }
        val slow = 0.5f + 0.5f * sin(t * 1.6f)
        val heartbeat = sin(t * 2.4f).coerceAtLeast(0f).pow(6)
        glow(42f, 203f, 40f, violet, if (isListening) 0.20f + 0.45f * level else 0.06f + 0.06f * slow)
        glow(75f, 328f, 62f, eyeColor, if (isListening) 0.18f + 0.40f * level else 0.05f + 0.07f * slow)
        glow(265f, 369f, 46f, eyeColor, if (isSpeaking) 0.12f + 0.30f * talk else 0.05f + 0.22f * heartbeat)

        // Gaze: wandering eyes, plus looking up and around while thinking.
        val calm = if (isListening) 0.25f else if (sad) 0.3f else 1f
        val gazeX = wanderX.value * calm + if (isThinking) (waveValue * 2f - 1f) * 7f else 0f
        val gazeY = wanderY.value * calm + if (isThinking) -6f else if (sad) 4f else 0f
        val breathe = 1f + 0.03f * sin(t * 2.1f)
        val bounce = -1.6f * talk

        fun eye(cx: Float, cy: Float, w: Float, h: Float) {
            val ww = w * s
            val hh = h * s
            val x = ox + cx * s - ww / 2f
            val y = oy + cy * s - hh / 2f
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

        val squint = 1f - 0.12f * talk
        eye(196f + gazeX * 0.6f, 198f + gazeY + bounce, 30f, 36f * eyeScale * breathe * squint * blink.value * wink.value)
        eye(303f + gazeX, 222f + gazeY + bounce, 28f, 40f * eyeScale * breathe * squint * blink.value)

        when {
            isSpeaking -> {
                val openH = (4f + 24f * talk) * s
                drawOval(
                    color = eyeColor,
                    topLeft = Offset(ox + (248f - 17f) * s, oy + 254f * s - openH / 2f),
                    size = Size((30f + 8f * talk) * s, openH)
                )
            }
            isThinking -> {
                drawOval(
                    color = eyeColor,
                    topLeft = Offset(ox + (248f - 7f) * s, oy + (252f - 5f) * s),
                    size = Size(14f * s, 10f * s)
                )
            }
            else -> {
                // Smile that breathes, and widens now and then.
                val lift = when {
                    sad -> -16f
                    happy -> 38f
                    else -> 24f + 4f * sin(t * 1.2f) + 4f * sin(t * 0.37f).coerceAtLeast(0f)
                }
                val baseY = if (sad) 256f else 246f
                val smile = Path().apply {
                    moveTo(ox + 224f * s, oy + baseY * s)
                    quadraticBezierTo(ox + 248f * s, oy + (baseY + lift) * s, ox + 272f * s, oy + baseY * s)
                }
                drawPath(
                    path = smile,
                    color = eyeColor,
                    style = Stroke(width = (if (happy) 6.5f else 5f) * s, cap = StrokeCap.Round)
                )
            }
        }
    }
}

/** One full-canvas layer of the mascot art. All layers are the same size so they line up. */
@Composable
private fun BoxScope.MascotLayer(@DrawableRes id: Int, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.matchParentSize().then(modifier)
    )
}
