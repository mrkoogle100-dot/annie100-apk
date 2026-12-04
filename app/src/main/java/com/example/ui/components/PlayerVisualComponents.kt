package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.VisualizerStyle
import com.example.ui.theme.CoralOrange
import com.example.ui.theme.CoralPink
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.NeonCyan
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CircularSeekRing(
    progress: Float,
    accentColor: Color,
    accentSecondary: Color,
    onSeekProgress: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    // Arc starts at bottom-left (135 deg) and sweeps 270 deg clockwise to bottom-right (45 deg)
    val startAngle = 135f
    val maxSweep = 270f
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(progress) }
    val activeProgress = if (isDragging) dragProgress else progress.coerceIn(0f, 1f)

    fun angleToProgress(touch: Offset, size: Size): Float {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rawAngle = Math.toDegrees(atan2((touch.y - cy).toDouble(), (touch.x - cx).toDouble())).toFloat()
        val norm = (rawAngle + 360f) % 360f
        // Map [135..360) and [0..45] into [0..270]
        val offsetFromStart = (norm - startAngle + 360f) % 360f
        val clampedSweep = when {
            offsetFromStart <= maxSweep -> offsetFromStart
            offsetFromStart < 315f -> maxSweep
            else -> 0f
        }
        return (clampedSweep / maxSweep).coerceIn(0f, 1f)
    }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val p = angleToProgress(offset, Size(size.width.toFloat(), size.height.toFloat()))
                    onSeekProgress(p)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragProgress = angleToProgress(offset, Size(size.width.toFloat(), size.height.toFloat()))
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        dragProgress = angleToProgress(change.position, Size(size.width.toFloat(), size.height.toFloat()))
                    },
                    onDragEnd = {
                        isDragging = false
                        onSeekProgress(dragProgress)
                    },
                    onDragCancel = {
                        isDragging = false
                    }
                )
            }
    ) {
        val strokePx = 4.dp.toPx()
        val inset = 10.dp.toPx()
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        val topLeft = Offset(inset, inset)

        // Track arc
        drawArc(
            color = Color.White.copy(alpha = 0.22f),
            startAngle = startAngle,
            sweepAngle = maxSweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )

        val sweep = maxSweep * activeProgress
        if (sweep > 0.5f) {
            drawArc(
                brush = Brush.sweepGradient(listOf(accentColor, accentSecondary, accentColor)),
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx * 1.15f, cap = StrokeCap.Round)
            )
        }

        // Thumb indicator
        val thumbAngleRad = Math.toRadians((startAngle + sweep).toDouble())
        val radius = arcSize.width / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val thumbCenter = Offset(
            x = cx + (radius * cos(thumbAngleRad)).toFloat(),
            y = cy + (radius * sin(thumbAngleRad)).toFloat()
        )
        drawCircle(
            color = accentColor.copy(alpha = 0.35f),
            radius = 10.dp.toPx(),
            center = thumbCenter
        )
        drawCircle(
            color = accentColor,
            radius = 5.5.dp.toPx(),
            center = thumbCenter
        )
    }
}

@Composable
fun AudioVisualizerCanvas(
    style: VisualizerStyle,
    isPlaying: Boolean,
    fftBars: FloatArray,
    hasLiveFft: Boolean,
    accentColor: Color,
    accentSecondary: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "vis")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "visPhase"
    )

    val rainbowColors = remember(accentColor, accentSecondary) {
        listOf(
            EmeraldMint,
            NeonCyan,
            ElectricViolet,
            CoralPink,
            CoralOrange,
            accentColor,
            accentSecondary
        )
    }

    Canvas(modifier = modifier) {
        val count = 28
        val effectiveValues = FloatArray(count) { i ->
            if (!isPlaying) {
                0.08f + 0.04f * sin(i * 0.4f)
            } else if (hasLiveFft && i < fftBars.size) {
                fftBars[i].coerceIn(0.08f, 1f)
            } else {
                val wave1 = sin(phase + i * 0.42f) * 0.32f
                val wave2 = cos(phase * 1.7f - i * 0.25f) * 0.22f
                val envelope = 0.45f + 0.35f * sin((i.toFloat() / count) * PI.toFloat())
                (envelope + wave1 + wave2).coerceIn(0.1f, 0.95f)
            }
        }

        when (style) {
            VisualizerStyle.SPECTRUM_ANALYZER -> {
                val colWidth = size.width / count
                val gap = 2.5.dp.toPx()
                val segHeight = 4.dp.toPx()
                val segGap = 2.dp.toPx()
                for (i in 0 until count) {
                    val colColor = rainbowColors[(i * rainbowColors.size) / count]
                    val maxSegs = ((size.height * effectiveValues[i]) / (segHeight + segGap)).toInt().coerceAtLeast(1)
                    val x = i * colWidth + gap / 2f
                    val w = (colWidth - gap).coerceAtLeast(2f)
                    for (s in 0 until maxSegs) {
                        val y = size.height - (s + 1) * (segHeight + segGap)
                        if (y < 0f) break
                        drawRoundRect(
                            color = colColor.copy(alpha = 0.85f),
                            topLeft = Offset(x, y),
                            size = Size(w, segHeight),
                            cornerRadius = CornerRadius(2.dp.toPx())
                        )
                    }
                }
            }

            VisualizerStyle.EQUALIZER_BARS -> {
                val colWidth = size.width / count
                val gap = 4.dp.toPx()
                for (i in 0 until count) {
                    val h = size.height * effectiveValues[i]
                    val x = i * colWidth + gap / 2f
                    val w = (colWidth - gap).coerceAtLeast(3f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(accentColor, accentSecondary)),
                        topLeft = Offset(x, size.height - h),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(4.dp.toPx())
                    )
                }
            }

            VisualizerStyle.WAVEFORM -> {
                val path = Path()
                val midY = size.height / 2f
                val step = size.width / (count - 1).coerceAtLeast(1)
                for (i in 0 until count) {
                    val x = i * step
                    val amp = (effectiveValues[i] - 0.1f) * (size.height * 0.45f)
                    val y = if (i % 2 == 0) midY - amp else midY + amp
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(NeonCyan, accentColor, accentSecondary)),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            VisualizerStyle.CIRCULAR_RGB -> {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val baseRadius = (minOf(size.width, size.height) * 0.30f)
                val maxBarLen = minOf(size.width, size.height) * 0.18f
                for (i in 0 until count) {
                    val angle = (i.toFloat() / count) * 2f * PI.toFloat()
                    val len = effectiveValues[i] * maxBarLen
                    val start = Offset(
                        cx + baseRadius * cos(angle),
                        cy + baseRadius * sin(angle)
                    )
                    val end = Offset(
                        cx + (baseRadius + len) * cos(angle),
                        cy + (baseRadius + len) * sin(angle)
                    )
                    val colColor = rainbowColors[(i * rainbowColors.size) / count]
                    drawLine(
                        color = colColor,
                        start = start,
                        end = end,
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
fun VerticalEqSlider(
    freqLabel: String,
    levelDb: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (enabled) CoralPink else MaterialTheme.colorScheme.outline
    val fraction = ((levelDb + 15f) / 30f).coerceIn(0f, 1f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "${levelDb.roundToInt()}",
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) CoralOrange else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .width(44.dp)
                .weight(1f)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val f = 1f - (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                        onValueChange((f * 30f) - 15f)
                    }
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectDragGestures { change, _ ->
                        change.consume()
                        val f = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                        onValueChange((f * 30f) - 15f)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val padY = 10.dp.toPx()
                val trackTop = padY
                val trackBottom = size.height - padY
                val trackHeight = (trackBottom - trackTop).coerceAtLeast(1f)
                val thumbY = trackBottom - (fraction * trackHeight)

                // Inactive top track
                drawLine(
                    color = Color.White.copy(alpha = 0.18f),
                    start = Offset(cx, trackTop),
                    end = Offset(cx, trackBottom),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Active coral track from bottom up to thumb
                drawLine(
                    color = activeColor,
                    start = Offset(cx, trackBottom),
                    end = Offset(cx, thumbY),
                    strokeWidth = 4.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Outer coral ring thumb with dark center
                drawCircle(
                    color = Color(0xFF0C0D14),
                    radius = 9.dp.toPx(),
                    center = Offset(cx, thumbY)
                )
                drawCircle(
                    color = activeColor,
                    radius = 9.dp.toPx(),
                    center = Offset(cx, thumbY),
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = freqLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun RotaryKnob(
    label: String,
    value: Int, // 0..1000
    enabled: Boolean,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val fraction = (value / 1000f).coerceIn(0f, 1f)
    val startDeg = 135f
    val totalSweep = 270f

    fun updateFromOffset(offset: Offset, size: Size) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val raw = Math.toDegrees(atan2((offset.y - cy).toDouble(), (offset.x - cx).toDouble())).toFloat()
        val norm = (raw + 360f) % 360f
        val offsetFromStart = (norm - startDeg + 360f) % 360f
        val sweep = when {
            offsetFromStart <= totalSweep -> offsetFromStart
            offsetFromStart < 315f -> totalSweep
            else -> 0f
        }
        onValueChange(((sweep / totalSweep) * 1000f).roundToInt().coerceIn(0, 1000))
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(136.dp)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { pos ->
                        updateFromOffset(pos, Size(size.width.toFloat(), size.height.toFloat()))
                    }
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectDragGestures { change, _ ->
                        change.consume()
                        updateFromOffset(change.position, Size(size.width.toFloat(), size.height.toFloat()))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val outerR = size.minDimension / 2f - 4.dp.toPx()
                val innerR = outerR * 0.72f

                // Radial ticks around perimeter
                val tickCount = 36
                val activeTicks = (fraction * tickCount).roundToInt()
                for (i in 0..tickCount) {
                    val deg = startDeg + (i.toFloat() / tickCount) * totalSweep
                    val rad = Math.toRadians(deg.toDouble())
                    val p1 = Offset(
                        cx + (outerR - 9.dp.toPx()) * cos(rad).toFloat(),
                        cy + (outerR - 9.dp.toPx()) * sin(rad).toFloat()
                    )
                    val p2 = Offset(
                        cx + outerR * cos(rad).toFloat(),
                        cy + outerR * sin(rad).toFloat()
                    )
                    val tickColor = if (enabled && i <= activeTicks && value > 0) {
                        CoralPink
                    } else {
                        Color.White.copy(alpha = 0.25f)
                    }
                    drawLine(
                        color = tickColor,
                        start = p1,
                        end = p2,
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Inner deep indigo dial disc
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            DeepIndigo.copy(alpha = if (enabled) 1f else 0.5f),
                            Color(0xFF140B30).copy(alpha = if (enabled) 1f else 0.5f)
                        ),
                        center = Offset(cx, cy),
                        radius = innerR
                    ),
                    radius = innerR,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.12f),
                    radius = innerR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Indicator dot
                val dotDeg = startDeg + fraction * totalSweep
                val dotRad = Math.toRadians(dotDeg.toDouble())
                val dotDist = innerR * 0.65f
                drawCircle(
                    color = if (enabled) Color.White else Color.Gray,
                    radius = 4.dp.toPx(),
                    center = Offset(
                        cx + dotDist * cos(dotRad).toFloat(),
                        cy + dotDist * sin(dotRad).toFloat()
                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "${(value / 10)}%",
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) CoralOrange else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}
