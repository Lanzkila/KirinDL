package com.junkfood.seal.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * KirinDL's circular wave indicator.
 *
 * A null progress value displays an animated, indeterminate wave and rotating ring.
 * A known progress value fills the inner circle and advances the outer ring together.
 */
@Composable
fun KirinDLWaveProgressIndicator(
    progress: Float? = null,
    modifier: Modifier = Modifier,
    indicatorSize: Dp = 56.dp,
    strokeWidth: Dp = 4.dp,
    showPercentage: Boolean = true,
    contentDescription: String = "Loading",
) {
    val transition = rememberInfiniteTransition()
    val wavePhase by
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 1_800, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
        )
    val ringRotation by
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 1_600, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
        )
    val idleWaveLevel by
        transition.animateFloat(
            initialValue = 0.34f,
            targetValue = 0.54f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 1_500, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
        )

    val normalizedProgress = progress?.coerceIn(0f, 1f)
    val colors = MaterialTheme.colorScheme
    val semanticsModifier =
        Modifier.semantics {
            this.contentDescription = contentDescription
            progressBarRangeInfo =
                normalizedProgress?.let { ProgressBarRangeInfo(it, 0f..1f) }
                    ?: ProgressBarRangeInfo.Indeterminate
        }

    Box(
        modifier = modifier.size(indicatorSize).then(semanticsModifier),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasSize = this.size
            val diameter = minOf(canvasSize.width, canvasSize.height)
            if (diameter <= 0f) return@Canvas

            val center = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
            val stroke = strokeWidth.toPx().coerceAtMost(diameter / 5f)
            val outerRadius = (diameter / 2f) - (stroke / 2f)
            val innerRadius = (outerRadius - stroke * 1.1f).coerceAtLeast(0f)

            if (innerRadius > 0f) {
                val innerBounds =
                    Rect(
                        left = center.x - innerRadius,
                        top = center.y - innerRadius,
                        right = center.x + innerRadius,
                        bottom = center.y + innerRadius,
                    )
                val innerDiameter = innerRadius * 2f
                val baseLevel = normalizedProgress ?: idleWaveLevel
                val baseline = innerBounds.bottom - innerDiameter * baseLevel
                val amplitude = (innerRadius * 0.12f).coerceAtLeast(1f)
                val clippingPath = Path().apply { addOval(innerBounds) }

                fun createWavePath(phaseOffset: Float, amplitudeScale: Float): Path {
                    val path = Path()
                    val waveAmplitude = amplitude * amplitudeScale
                    val steps = 48

                    path.moveTo(innerBounds.left, innerBounds.bottom)
                    for (step in 0..steps) {
                        val fraction = step.toFloat() / steps
                        val x = innerBounds.left + innerDiameter * fraction
                        val angle = fraction * 2f * PI.toFloat() * 1.35f + phaseOffset
                        val y = baseline + sin(angle) * waveAmplitude
                        if (step == 0) {
                            path.lineTo(x, y)
                        } else {
                            path.lineTo(x, y)
                        }
                    }
                    path.lineTo(innerBounds.right, innerBounds.bottom)
                    path.close()
                    return path
                }

                clipPath(clippingPath) {
                    drawPath(
                        path = createWavePath(wavePhase + 2.2f, 0.72f),
                        color = colors.tertiary.copy(alpha = 0.13f),
                    )
                    drawPath(
                        path = createWavePath(wavePhase, 1f),
                        color = colors.primary.copy(alpha = 0.22f),
                    )
                }
            }

            drawCircle(
                color = colors.surfaceVariant.copy(alpha = 0.9f),
                radius = outerRadius,
                center = center,
                style = Stroke(width = stroke),
            )

            val arcBounds =
                Rect(
                    left = center.x - outerRadius,
                    top = center.y - outerRadius,
                    right = center.x + outerRadius,
                    bottom = center.y + outerRadius,
                )
            val arcSize = Size(arcBounds.width, arcBounds.height)

            if (normalizedProgress == null) {
                rotate(degrees = ringRotation, pivot = center) {
                    drawArc(
                        color = colors.primary,
                        startAngle = -90f,
                        sweepAngle = 245f,
                        useCenter = false,
                        topLeft = Offset(arcBounds.left, arcBounds.top),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
            } else if (normalizedProgress > 0f) {
                drawArc(
                    color = colors.primary,
                    startAngle = -90f,
                    sweepAngle = 360f * normalizedProgress,
                    useCenter = false,
                    topLeft = Offset(arcBounds.left, arcBounds.top),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }

        if (showPercentage && normalizedProgress != null) {
            Text(
                text = "${(normalizedProgress * 100f).roundToInt()}%",
                color = colors.onSurface,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}
