package com.example.ui.voice

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val Cyan = Color(0xFF22D3EE)
private val Violet = Color(0xFFA855F7)
private val Rose = Color(0xFFF472B6)
private val Gold = Color(0xFFFBBF24)

/** The voice-first home: all 21 dedicated Vani poses, 3D orbit rings, hologram stand, live waveform and a reactive mic. */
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
    val active = isListening || isThinking || isSpeaking
    val showErrorPose = hasError && !active

    // Mouth follows the real voice: it moves only while sound is playing, one opening per spoken word.
    val speakingNow = isSpeaking && voicePlaying
    val mouthIsOpen = speakingNow && mouthOpen()

    // Latest state snapshots for the continuous frame-clock accumulator (never restarts on state change, so zero jumps).
    val currentListening by rememberUpdatedState(isListening)
    val currentThinking by rememberUpdatedState(isThinking)
    val currentSpeaking by rememberUpdatedState(isSpeaking)
    val currentVoicePlaying by rememberUpdatedState(voicePlaying)
    val currentGesture by rememberUpdatedState(gesture)
    val currentMicLevel by rememberUpdatedState(micLevel)
    val currentMouthOpen by rememberUpdatedState(mouthOpen)

    var orbitAngle1 by remember { mutableFloatStateOf(0f) }
    var orbitAngle2 by remember { mutableFloatStateOf(140f) }
    var wavePhase by remember { mutableFloatStateOf(0f) }
    var floatPhase by remember { mutableFloatStateOf(0f) }
    var swayPhase by remember { mutableFloatStateOf(0f) }
    var ripplePhase by remember { mutableFloatStateOf(0f) }
    var moteClock by remember { mutableFloatStateOf(0f) }
    var smoothMic by remember { mutableFloatStateOf(0f) }
    var speakEnergy by remember { mutableFloatStateOf(0f) }
    var orbitSpeed1 by remember { mutableFloatStateOf(36f) }
    var orbitSpeed2 by remember { mutableFloatStateOf(-52f) }
    var activeMix by remember { mutableFloatStateOf(0f) }

    // Single frame-synchronized physics loop: smooth speed ramps, zero abrupt resets, no per-frame recompositions.
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now

                val g = currentGesture
                val listening = currentListening
                val thinking = currentThinking
                val speaking = currentSpeaking && currentVoicePlaying
                val anyActive = listening || thinking || currentSpeaking

                val targetMix = if (anyActive || g != VaniGesture.NONE) 1f else 0f
                activeMix += (targetMix - activeMix) * minOf(1f, dt * 6f)

                val rawMic = if (listening) currentMicLevel().coerceIn(0f, 1f) else 0f
                smoothMic += (rawMic - smoothMic) * minOf(1f, dt * 16f)

                val targetSpeak = if (speaking) (if (currentMouthOpen()) 1f else 0.45f) else 0f
                speakEnergy += (targetSpeak - speakEnergy) * minOf(1f, dt * 18f)

                val targetSpeed1 = when {
                    thinking || g == VaniGesture.SEARCH -> 165f
                    g == VaniGesture.CELEBRATE -> 130f
                    speaking || listening -> 88f
                    g == VaniGesture.SLEEPY -> 20f
                    else -> 36f
                }
                val targetSpeed2 = when {
                    thinking || g == VaniGesture.SEARCH -> -215f
                    g == VaniGesture.CELEBRATE -> -170f
                    speaking || listening -> -118f
                    g == VaniGesture.SLEEPY -> -26f
                    else -> -52f
                }
                orbitSpeed1 += (targetSpeed1 - orbitSpeed1) * minOf(1f, dt * 4.5f)
                orbitSpeed2 += (targetSpeed2 - orbitSpeed2) * minOf(1f, dt * 4.5f)

                orbitAngle1 = (orbitAngle1 + orbitSpeed1 * dt) % 360f
                orbitAngle2 = ((orbitAngle2 + orbitSpeed2 * dt) % 360f + 360f) % 360f

                val floatRate = if (g == VaniGesture.SLEEPY) 1.55f else 2.25f
                floatPhase = (floatPhase + floatRate * dt) % (2f * PI.toFloat())

                val swayRate = when (g) {
                    VaniGesture.WAVE, VaniGesture.CELEBRATE -> 7.2f
                    VaniGesture.MUSIC -> 6.4f
                    VaniGesture.NOD_YES -> 6.8f
                    VaniGesture.SLEEPY -> 1.4f
                    else -> 2.1f
                }
                swayPhase = (swayPhase + swayRate * dt) % (2f * PI.toFloat())

                val waveRate = when {
                    speaking || g == VaniGesture.MUSIC -> 10.5f
                    listening -> 7.8f
                    thinking -> 6.2f
                    else -> 2.4f
                }
                wavePhase = (wavePhase + waveRate * dt) % (2f * PI.toFloat() * 10f)

                val rippleRate = if (anyActive) 0.85f else 0.45f
                ripplePhase = (ripplePhase + rippleRate * dt) % 1f

                val moteRate = 0.65f + 0.9f * maxOf(smoothMic, speakEnergy)
                moteClock += moteRate * dt
            }
        }
    }

    // Soft spring entrance + one-shot burst when Vani triggers an expressive gesture.
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enter.animateTo(1f, spring(dampingRatio = 0.70f, stiffness = 155f))
    }

    val gestureBurst = remember { Animatable(1f) }
    val gestureImpact = remember { Animatable(1f) }
    var lastBurstGesture by remember { mutableStateOf(VaniGesture.NONE) }
    LaunchedEffect(gesture) {
        if (gesture != VaniGesture.NONE && gesture != lastBurstGesture) {
            lastBurstGesture = gesture
            gestureBurst.snapTo(0f)
            gestureBurst.animateTo(1f, tween(820, easing = FastOutSlowInEasing))
        } else if (gesture == VaniGesture.NONE) {
            lastBurstGesture = VaniGesture.NONE
        }
    }
    LaunchedEffect(gesture) {
        if (gesture != VaniGesture.NONE) {
            gestureImpact.snapTo(1.07f)
            gestureImpact.animateTo(1f, spring(dampingRatio = 0.44f, stiffness = 310f))
        }
    }

    val targetAccent = when {
        gesture == VaniGesture.LOVE || gesture == VaniGesture.SHY -> Rose
        gesture == VaniGesture.CELEBRATE || gesture == VaniGesture.IDEA || gesture == VaniGesture.MUSIC -> Cyan
        showErrorPose || gesture == VaniGesture.SORRY -> Violet.copy(alpha = 0.88f)
        isListening -> Cyan
        isThinking || gesture == VaniGesture.SEARCH || gesture == VaniGesture.READ -> Violet
        isSpeaking -> Cyan
        else -> Cyan.copy(alpha = 0.72f)
    }
    val accent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "accent"
    )
    val secondaryAccent by animateColorAsState(
        targetValue = when {
            gesture == VaniGesture.CELEBRATE || gesture == VaniGesture.IDEA -> Gold
            gesture == VaniGesture.LOVE || gesture == VaniGesture.SHY -> Violet
            else -> Violet
        },
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "secondaryAccent"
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
            gesture == VaniGesture.SALUTE -> -2.4f
            gesture == VaniGesture.NAMASTE -> 2.0f
            gesture == VaniGesture.PROUD -> -1.8f
            gesture == VaniGesture.SORRY -> 3.0f
            gesture == VaniGesture.SLEEPY -> 4.0f
            isThinking -> -2.8f
            showErrorPose -> 3.2f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 240f),
        label = "poseTilt"
    )
    val bowDrop by animateFloatAsState(
        targetValue = when {
            gesture == VaniGesture.NAMASTE -> 6f
            gesture == VaniGesture.SLEEPY -> 9f
            gesture == VaniGesture.SORRY -> 5.5f
            gesture == VaniGesture.SURPRISED || gesture == VaniGesture.IDEA -> -6f
            showErrorPose -> 4f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 240f),
        label = "bowDrop"
    )
    val gesturePop by animateFloatAsState(
        targetValue = when (gesture) {
            VaniGesture.SURPRISED -> 1.06f
            VaniGesture.IDEA, VaniGesture.PROUD, VaniGesture.CELEBRATE -> 1.04f
            VaniGesture.SLEEPY -> 0.98f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 280f),
        label = "gesturePop"
    )

    val beamPath = remember { Path() }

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
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = "✨ Your AI Companion",
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(8.dp))
        Crossfade(
            targetState = statusText,
            animationSpec = tween(180),
            label = "status"
        ) { status ->
            Text(
                text = status,
                color = accent,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Mascot poses with 3D orbit rings, gesture burst, rising motes & hologram stand
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val d = minOf(size.width, size.height)
                val top = (size.height - d) / 2f
                val energy = maxOf(smoothMic, speakEnergy)
                val floatDp = sin(floatPhase) * 6f

                // Ambient halo behind Vani that breathes with voice and activity
                val auraAlpha = 0.05f + 0.08f * activeMix + 0.14f * energy
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = auraAlpha),
                            secondaryAccent.copy(alpha = auraAlpha * 0.45f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = d * (0.48f + 0.08f * energy)
                    ),
                    radius = d * 0.56f
                )

                // One-shot expanding burst ring & staggered radial sparkle motes when a gesture fires
                val burst = gestureBurst.value
                if (burst < 0.99f) {
                    val easeOut = 1f - (1f - burst) * (1f - burst)
                    val burstAlpha = (1f - burst) * (1f - burst)
                    val ringRadius = d * (0.16f + 0.36f * easeOut)
                    drawCircle(
                        color = accent.copy(alpha = burstAlpha * 0.65f),
                        radius = ringRadius,
                        center = Offset(size.width / 2f, top + d * 0.48f),
                        style = Stroke(width = (3.5f * (1f - burst * 0.6f)).dp.toPx())
                    )
                    for (k in 0 until 8) {
                        val angle = k * (PI.toFloat() / 4f) + burst * 0.45f
                        val dist = d * (0.14f + (0.28f + (k % 2) * 0.10f) * easeOut)
                        val sx = size.width / 2f + cos(angle) * dist
                        val sy = top + d * 0.48f + sin(angle) * dist
                        val sparkColor = if (k % 2 == 0) accent else secondaryAccent
                        val sr = ((if (k % 2 == 0) 6.0f else 4.2f) * (1f - burst * 0.4f)).dp.toPx()
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = burstAlpha * 0.92f),
                                    sparkColor.copy(alpha = burstAlpha * 0.55f),
                                    Color.Transparent
                                ),
                                center = Offset(sx, sy),
                                radius = sr * 2.2f
                            ),
                            radius = sr * 2.2f,
                            center = Offset(sx, sy)
                        )
                    }
                }

                // Orbit rings, far side: pass behind Vani
                drawOrbits(
                    d = d,
                    top = top,
                    angle1 = orbitAngle1,
                    angle2 = orbitAngle2,
                    accent = accent,
                    secondary = secondaryAccent,
                    energy = energy,
                    front = false,
                    strong = active || gesture != VaniGesture.NONE
                )

                // Glowing round stand under Vani (hologram speaker) + dynamic hover shadow + rising motes
                val idleStand = if (isThinking) 0.38f else 0.14f
                val level = (if (isListening) 0.22f + 0.78f * smoothMic else maxOf(idleStand, speakEnergy)).coerceIn(0f, 1f)
                val cx = size.width / 2f
                val rw = d * 0.30f
                val rh = rw * 0.23f
                val th = d * 0.035f
                val cy = minOf(top + d * 0.99f, size.height - rh - th - 6.dp.toPx())

                // Beam of light going up toward Vani (reused Path avoids per-frame allocations)
                beamPath.reset()
                beamPath.moveTo(cx - rw * 0.55f, cy)
                beamPath.lineTo(cx - rw * 0.96f, cy - d * 0.44f)
                beamPath.lineTo(cx + rw * 0.96f, cy - d * 0.44f)
                beamPath.lineTo(cx + rw * 0.55f, cy)
                beamPath.close()
                val beamPeak = 0.07f + 0.22f * level
                drawPath(
                    path = beamPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            accent.copy(alpha = beamPeak * 0.42f),
                            accent.copy(alpha = beamPeak)
                        ),
                        startY = cy - d * 0.44f,
                        endY = cy
                    )
                )

                // Rising hologram light motes inside the cone
                for (i in 0 until 10) {
                    val seed = i * 0.618034f
                    val progress = (moteClock * (0.16f + (i % 3) * 0.055f) + seed) % 1f
                    val halfW = rw * (0.48f + 0.38f * progress)
                    val mx = cx + sin(progress * 5.2f + i * 2.1f) * halfW * 0.85f
                    val my = cy - progress * d * 0.42f
                    val fade = sin(progress * PI.toFloat()) * (0.22f + 0.65f * level)
                    val mr = (1.6f + (i % 3) * 0.85f).dp.toPx() * (0.75f + 0.35f * level)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = fade),
                                accent.copy(alpha = fade * 0.5f),
                                Color.Transparent
                            ),
                            center = Offset(mx, my),
                            radius = mr * 2.6f
                        ),
                        radius = mr * 2.6f,
                        center = Offset(mx, my)
                    )
                }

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
                    color = secondaryAccent.copy(alpha = 0.35f + 0.42f * level),
                    topLeft = Offset(cx - rw, cy + th - rh),
                    size = Size(rw * 2f, rh * 2f),
                    style = Stroke(width = 2.dp.toPx())
                )
                // Top surface: dark rim, bright glowing core
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.58f + 0.38f * level),
                            accent.copy(alpha = 0.52f + 0.40f * level),
                            accent.copy(alpha = 0.16f + 0.16f * level),
                            Color(0xFF0A0818)
                        ),
                        center = Offset(cx, cy),
                        radius = rw
                    ),
                    topLeft = Offset(cx - rw, cy - rh),
                    size = Size(rw * 2f, rh * 2f)
                )
                // Dynamic hover contact glow synchronized with Vani's float height
                val heightNorm = ((floatDp + 6f) / 12f).coerceIn(0f, 1f)
                val shadowScale = 0.46f + 0.08f * (1f - heightNorm)
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.32f + 0.28f * heightNorm + 0.20f * level),
                            accent.copy(alpha = 0.18f * level),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = rw * shadowScale
                    ),
                    topLeft = Offset(cx - rw * shadowScale, cy - rh * shadowScale),
                    size = Size(rw * 2f * shadowScale, rh * 2f * shadowScale)
                )
                // Soft bloom spilling out around the core
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.25f + 0.38f * level), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = rw * 1.28f
                    ),
                    topLeft = Offset(cx - rw * 1.28f, cy - rh * 2.2f),
                    size = Size(rw * 2.56f, rh * 4.4f)
                )
                drawOval(
                    color = accent.copy(alpha = 0.58f + 0.42f * level),
                    topLeft = Offset(cx - rw, cy - rh),
                    size = Size(rw * 2f, rh * 2f),
                    style = Stroke(width = (2f + 1.5f * level).dp.toPx())
                )
                // Steady rings on the top surface
                for (i in 1..3) {
                    val f = i * 0.24f
                    drawOval(
                        color = accent.copy(alpha = 0.26f + 0.55f * level),
                        topLeft = Offset(cx - rw * f, cy - rh * f),
                        size = Size(rw * f * 2f, rh * f * 2f),
                        style = Stroke(width = (1f + 1.5f * level).dp.toPx())
                    )
                }
                // Ripples spreading outward with voice
                if (level > 0.14f) {
                    for (i in 0..2) {
                        val k = (ripplePhase + i / 3f) % 1f
                        val f = 0.15f + 1.05f * k
                        drawOval(
                            color = accent.copy(alpha = (1f - k) * 0.85f * level),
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
                        val floatDp = sin(floatPhase) * 6f
                        val sway = sin(swayPhase)
                        val bounceHop = when (gesture) {
                            VaniGesture.CELEBRATE -> -abs(sway) * 15f
                            VaniGesture.MUSIC -> -abs(sway) * 8.5f
                            else -> 0f
                        }
                        val speakBob = if (speakingNow) (speakEnergy - 0.5f) * 5.5f else 0f
                        val nodHop = if (gesture == VaniGesture.NOD_YES) sway * 6.5f else 0f
                        val gestureRock = when (gesture) {
                            VaniGesture.WAVE -> sway * 5.0f
                            VaniGesture.CELEBRATE, VaniGesture.MUSIC -> sway * 4.0f
                            VaniGesture.LOVE, VaniGesture.SHY -> sway * 2.8f
                            VaniGesture.THUMBS_UP -> sway * 2.2f
                            VaniGesture.SLEEPY -> sway * 1.6f
                            else -> sway * 0.8f
                        }
                        val breathe = gesturePop * gestureImpact.value +
                            (floatDp + 6f) / 12f * 0.018f +
                            smoothMic * 0.045f +
                            speakEnergy * 0.018f

                        val e = enter.value
                        val enterDrop = (1f - e) * 24f
                        transformOrigin = TransformOrigin(0.5f, 0.72f)
                        translationY = (floatDp + bowDrop + bounceHop + speakBob + nodHop + enterDrop) * density
                        rotationZ = poseTilt + gestureRock
                        alpha = e.coerceIn(0f, 1f)
                        scaleX = breathe * (0.88f + 0.12f * e)
                        scaleY = breathe * (0.88f + 0.12f * e)
                    },
                contentAlignment = Alignment.Center
            ) {
                Crossfade(
                    targetState = poseRes,
                    animationSpec = tween(if (speakingNow) 85 else 240, easing = FastOutSlowInEasing),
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

            // Orbit rings, near side: sweep in front of Vani with glowing sparks and comet trails
            Canvas(modifier = Modifier.fillMaxSize()) {
                val d = minOf(size.width, size.height)
                val top = (size.height - d) / 2f
                val energy = maxOf(smoothMic, speakEnergy)
                drawOrbits(
                    d = d,
                    top = top,
                    angle1 = orbitAngle1,
                    angle2 = orbitAngle2,
                    accent = accent,
                    secondary = secondaryAccent,
                    energy = energy,
                    front = true,
                    strong = active || gesture != VaniGesture.NONE
                )
            }
        }

        // Center-weighted symmetric multi-harmonic live waveform
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(56.dp)
        ) {
            val bars = 28
            val gap = size.width / bars
            val barW = gap * 0.44f
            for (i in 0 until bars) {
                val x = (i - (bars - 1) / 2f) / ((bars - 1) / 2f)
                val envelope = (1f - 0.62f * x * x).coerceIn(0.22f, 1f)
                val h1 = 0.5f + 0.5f * sin(wavePhase + x * 4.2f)
                val h2 = 0.5f + 0.5f * cos(wavePhase * 1.65f - x * 7.1f)
                val harmonic = h1 * 0.62f + h2 * 0.38f

                val level = when {
                    isListening -> 0.09f + 0.91f * envelope * (0.18f + 0.82f * smoothMic) * (0.35f + 0.65f * harmonic)
                    speakingNow -> 0.12f + 0.88f * envelope * (0.45f + 0.55f * speakEnergy) * (0.28f + 0.72f * harmonic)
                    isThinking -> {
                        val s = 0.5f + 0.5f * sin(wavePhase * 0.95f - i * 0.45f)
                        0.12f + 0.64f * envelope * (s * s)
                    }
                    gesture == VaniGesture.MUSIC -> 0.16f + 0.80f * envelope * harmonic
                    else -> 0.07f + 0.08f * envelope * (0.5f + 0.5f * sin(wavePhase * 0.4f + x * 2.4f))
                }
                val barH = size.height * level
                val barColor = lerp(accent, secondaryAccent, abs(x) * 0.55f)
                val barAlpha = if (active || gesture == VaniGesture.MUSIC) 0.92f else 0.36f + 0.16f * envelope
                drawRoundRect(
                    color = barColor.copy(alpha = barAlpha),
                    topLeft = Offset(i * gap + (gap - barW) / 2f, (size.height - barH) / 2f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Big reactive mic with dual staggered pulse rings, rotating halo, and tactile spring
        val micInteraction = remember { MutableInteractionSource() }
        val micPressed by micInteraction.collectIsPressedAsState()
        val micScale by animateFloatAsState(
            targetValue = if (micPressed) 0.91f else 1f,
            animationSpec = spring(dampingRatio = 0.45f, stiffness = 460f),
            label = "micScale"
        )
        Box(
            modifier = Modifier
                .size(92.dp)
                .graphicsLayer {
                    val voicePulse = if (isListening) smoothMic * 0.07f else speakEnergy * 0.03f
                    scaleX = micScale + voicePulse
                    scaleY = micScale + voicePulse
                }
                .drawBehind {
                    val energy = maxOf(smoothMic, speakEnergy)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = if (active) 0.42f + 0.22f * energy else 0.18f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension / 2f + (16f + 16f * energy).dp.toPx()
                        ),
                        radius = size.minDimension / 2f + (16f + 16f * energy).dp.toPx()
                    )
                    // Staggered ripples expanding from the mic
                    val ringCount = if (active) 2 else 1
                    for (rIdx in 0 until ringCount) {
                        val p = (ripplePhase + rIdx * 0.5f) % 1f
                        drawCircle(
                            color = accent.copy(alpha = (1f - p) * (if (active) 0.58f else 0.26f)),
                            radius = size.minDimension / 2f + (4f + 28f * p).dp.toPx(),
                            style = Stroke(width = (2.2f - 0.8f * p).dp.toPx())
                        )
                    }
                    // Rotating luminous border highlight when active
                    if (activeMix > 0.05f) {
                        rotate(orbitAngle1) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    listOf(
                                        accent.copy(alpha = 0.95f * activeMix),
                                        secondaryAccent.copy(alpha = 0.65f * activeMix),
                                        Color.Transparent,
                                        accent.copy(alpha = 0.95f * activeMix)
                                    )
                                ),
                                radius = size.minDimension / 2f + 2.dp.toPx(),
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }
                    }
                }
                .clip(CircleShape)
                .background(ChatGptSurface)
                .border(2.dp, accent, CircleShape)
                .clickable(
                    interactionSource = micInteraction,
                    indication = LocalIndication.current,
                    onClick = onMicClick
                )
                .testTag("voice_home_mic_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = if (isListening) "Stop listening" else "Start listening",
                tint = accent,
                modifier = Modifier
                    .size(40.dp)
                    .graphicsLayer {
                        val iconPulse = 1f + smoothMic * 0.12f + speakEnergy * 0.05f
                        scaleX = iconPulse
                        scaleY = iconPulse
                    }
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
 * Two tilted 3D orbit rings around Vani. The far half draws behind her and the near half in front,
 * with glowing energy sparks and smooth comet trails orbiting seamlessly in opposing directions.
 */
private fun DrawScope.drawOrbits(
    d: Float,
    top: Float,
    angle1: Float,
    angle2: Float,
    accent: Color,
    secondary: Color,
    energy: Float,
    front: Boolean,
    strong: Boolean
) {
    val cx = size.width / 2f
    val cy = top + d * 0.50f
    val baseAlpha = (if (strong) 0.76f else 0.40f) + 0.14f * energy
    val frontFactor = if (front) 0.84f else 0.52f
    val breatheRadius = 1f + 0.025f * energy

    val rings = listOf(
        Triple(-14f, 0.47f * breatheRadius, secondary),
        Triple(12f, 0.40f * breatheRadius, accent)
    )
    rings.forEachIndexed { i, (tilt, radius, color) ->
        val a = d * radius
        val b = a * 0.30f
        val angleDeg = if (i == 0) angle1.toDouble() else angle2.toDouble()
        val direction = if (i == 0) 1.0 else -1.0

        rotate(tilt, pivot = Offset(cx, cy)) {
            drawArc(
                color = color.copy(alpha = (baseAlpha * frontFactor).coerceIn(0f, 1f)),
                startAngle = if (front) 0f else 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - a, cy - b),
                size = Size(a * 2f, b * 2f),
                style = Stroke(width = (if (front) 2.5f else 1.9f).dp.toPx(), cap = StrokeCap.Round)
            )

            // Comet tail (7 trailing sparks fading behind the leading orb, occluded accurately by front/back)
            val headTheta = Math.toRadians(angleDeg)
            for (step in 7 downTo 1) {
                val tailTheta = headTheta - direction * step * 0.085
                val tsy = sin(tailTheta).toFloat()
                if ((tsy > 0f) == front) {
                    val tx = cx + a * cos(tailTheta).toFloat()
                    val ty = cy + b * tsy
                    val fade = (1f - step / 8f)
                    val tr = ((if (front) 4.8f else 3.4f) * fade).dp.toPx()
                    drawCircle(
                        color = color.copy(alpha = 0.48f * fade * fade),
                        radius = tr,
                        center = Offset(tx, ty)
                    )
                }
            }

            // Leading glowing spark
            val sy = sin(headTheta).toFloat()
            if ((sy > 0f) == front) {
                val px = cx + a * cos(headTheta).toFloat()
                val py = cy + b * sy
                val r = ((if (front) 6.8f else 4.6f) + 1.4f * energy).dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.98f),
                            color.copy(alpha = 0.62f),
                            Color.Transparent
                        ),
                        center = Offset(px, py),
                        radius = r * 2.5f
                    ),
                    radius = r * 2.5f,
                    center = Offset(px, py)
                )
            }
        }
    }
}
