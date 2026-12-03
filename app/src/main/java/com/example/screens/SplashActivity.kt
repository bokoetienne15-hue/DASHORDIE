package com.example.screens

import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.utils.SoundManager
import kotlin.math.cos
import kotlin.math.sin

private data class LetterPathData(
    val fullPath: Path,
    val contourLengths: List<Float>,
    val totalLength: Float,
    val centerX: Float
)

@Composable
fun SplashActivity(
    soundManager: SoundManager? = null,
    onNavigateToHome: () -> Unit
) {
    val context = LocalContext.current
    val titleText = stringResource(R.string.app_name)
    val creatorText = stringResource(R.string.by_creator)

    val orbitronTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.orbitron) ?: Typeface.DEFAULT_BOLD
    }
    val bodyTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.DEFAULT
    }

    val timeline = remember { Animatable(0f) }

    var cachedSize by remember { mutableStateOf(Pair(0f, 0f)) }
    var cachedLetters by remember { mutableStateOf<List<LetterPathData>>(emptyList()) }
    var cachedTitleBounds by remember { mutableStateOf(Pair(0f, 0f)) } // startX, endX
    var cachedBaselineY by remember { mutableStateOf(0f) }
    var cachedFontSizePx by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        soundManager?.playIntro()
        timeline.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 3600, easing = LinearEasing)
        )
        onNavigateToHome()
    }

    val t = timeline.value
    // Pure black cinema intro stages:
    // 0.00..0.12 : Pitch black + single spark ignition pulse
    // 0.12..0.68 : Stroke-by-stroke vector writing of "DASH OR DIE" with laser stylus
    // 0.64..0.86 : Underline + "by ETIENNE MELANO" reveal beneath the name
    // 0.86..0.92 : Hold & subtle neon sheen sweep
    // 0.92..1.00 : Smooth cinema fade to black before Home screen
    val sparkPhase = (t / 0.12f).coerceIn(0f, 1f)
    val writePhase = ((t - 0.12f) / 0.56f).coerceIn(0f, 1f)
    val signaturePhase = ((t - 0.64f) / 0.22f).coerceIn(0f, 1f)
    val sheenPhase = ((t - 0.78f) / 0.14f).coerceIn(0f, 1f)
    val outroAlpha = if (t > 0.92f) 1f - ((t - 0.92f) / 0.08f).coerceIn(0f, 1f) else 1f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .graphicsLayer { alpha = outroAlpha }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            // Rebuild glyph vector paths only when canvas size changes
            if (cachedSize.first != w || cachedSize.second != h || cachedLetters.isEmpty()) {
                val measurePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = orbitronTypeface
                    textSkewX = -0.24f
                    letterSpacing = 0.06f
                    textSize = 100f
                }
                val refWidth = measurePaint.measureText(titleText).coerceAtLeast(1f)
                val targetWidth = w * 0.84f
                val fittedSize = (100f * (targetWidth / refWidth)).coerceIn(36f, 145f)
                measurePaint.textSize = fittedSize

                val totalTextWidth = measurePaint.measureText(titleText)
                val startX = (w - totalTextWidth) / 2f
                val baselineY = h * 0.47f

                val widths = FloatArray(titleText.length)
                measurePaint.getTextWidths(titleText, widths)

                val letters = mutableListOf<LetterPathData>()
                var cursorX = startX
                for (i in titleText.indices) {
                    val ch = titleText[i]
                    val charAdvance = widths[i]
                    if (!ch.isWhitespace()) {
                        val charPath = Path()
                        measurePaint.getTextPath(titleText, i, i + 1, cursorX, baselineY, charPath)
                        val pm = PathMeasure(charPath, false)
                        val lengths = mutableListOf<Float>()
                        var total = 0f
                        do {
                            val len = pm.length
                            if (len > 0f) {
                                lengths.add(len)
                                total += len
                            }
                        } while (pm.nextContour())

                        if (total > 0f) {
                            letters.add(
                                LetterPathData(
                                    fullPath = charPath,
                                    contourLengths = lengths,
                                    totalLength = total,
                                    centerX = cursorX + charAdvance / 2f
                                )
                            )
                        }
                    }
                    cursorX += charAdvance
                }

                cachedSize = Pair(w, h)
                cachedLetters = letters
                cachedTitleBounds = Pair(startX, startX + totalTextWidth)
                cachedBaselineY = baselineY
                cachedFontSizePx = fittedSize
            }

            // Pure black background
            drawRect(color = Color.Black)

            val letters = cachedLetters
            if (letters.isEmpty()) return@Canvas

            val firstLetterX = cachedTitleBounds.first
            val lastLetterX = cachedTitleBounds.second
            val baselineY = cachedBaselineY

            // Stage 1 (0.00..0.12): Ignition spark moving from center to first letter
            if (t < 0.14f) {
                val ix = w / 2f + (firstLetterX - w / 2f) * sparkPhase
                val iy = (h / 2f) + ((baselineY - cachedFontSizePx * 0.35f) - h / 2f) * sparkPhase
                val pulse = 0.6f + 0.4f * sin(sparkPhase * 12f)
                drawCircle(
                    color = Color(0xFF00D4FF).copy(alpha = 0.35f * pulse),
                    radius = 28f * pulse,
                    center = Offset(ix, iy)
                )
                drawCircle(
                    color = Color.White,
                    radius = 6f,
                    center = Offset(ix, iy)
                )
            }

            // Stage 2 (0.12..0.68): Trace each letter's actual vector strokes sequentially
            val count = letters.size
            val overlap = 0.25f
            val step = 1f / (count + overlap)

            var activeTip: Offset? = null

            for (idx in letters.indices) {
                val letter = letters[idx]
                val startT = idx * step
                val duration = step * (1f + overlap)
                val localP = ((writePhase - startT) / duration).coerceIn(0f, 1f)
                if (localP <= 0f) continue

                if (localP >= 1f) {
                    // Letter stroke finished -> smoothly fill interior + glowing crisp outline
                    val fillAlpha = ((writePhase - (startT + duration)) / (step * 1.4f))
                        .coerceIn(0f, 1f)
                        .let { if (t > 0.68f) 1f else it }

                    val composePath = letter.fullPath.asComposePath()
                    if (fillAlpha > 0f) {
                        drawPath(
                            path = composePath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = fillAlpha),
                                    Color(0xFF00D4FF).copy(alpha = fillAlpha * 0.95f),
                                    Color(0xFFFFD700).copy(alpha = fillAlpha * 0.9f)
                                ),
                                startY = baselineY - cachedFontSizePx,
                                endY = baselineY + cachedFontSizePx * 0.15f
                            )
                        )
                    }
                    drawPath(
                        path = composePath,
                        color = Color(0xFF00D4FF).copy(alpha = 0.35f),
                        style = Stroke(width = 7f, cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = composePath,
                        color = Color.White.copy(alpha = 0.9f),
                        style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                    )
                } else {
                    // Currently writing this letter contour-by-contour
                    val targetDistance = letter.totalLength * localP
                    val partialPath = Path()
                    val pm = PathMeasure(letter.fullPath, false)
                    var remaining = targetDistance
                    val pos = FloatArray(2)

                    do {
                        val len = pm.length
                        if (len <= 0f) continue
                        if (remaining >= len) {
                            pm.getSegment(0f, len, partialPath, true)
                            remaining -= len
                        } else {
                            pm.getSegment(0f, remaining, partialPath, true)
                            pm.getPosTan(remaining, pos, null)
                            activeTip = Offset(pos[0], pos[1])
                            break
                        }
                    } while (pm.nextContour())

                    val partialCompose = partialPath.asComposePath()
                    // 3-pass neon glow laser trace
                    drawPath(
                        path = partialCompose,
                        color = Color(0xFF00D4FF).copy(alpha = 0.28f),
                        style = Stroke(width = 12f, cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = partialCompose,
                        color = Color(0xFF00D4FF).copy(alpha = 0.85f),
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = partialCompose,
                        color = Color.White,
                        style = Stroke(width = 2.4f, cap = StrokeCap.Round)
                    )
                }
            }

            // Laser stylus spark right at the exact pen tip tracing the current letter
            activeTip?.let { tip ->
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White,
                            Color(0xFF00D4FF).copy(alpha = 0.7f),
                            Color(0xFFFFD700).copy(alpha = 0.25f),
                            Color.Transparent
                        ),
                        center = tip,
                        radius = 36f
                    ),
                    radius = 36f,
                    center = tip
                )
                drawCircle(
                    color = Color.White,
                    radius = 5.5f,
                    center = tip
                )
                for (s in 0..4) {
                    val angle = s * 1.3f + t * 42f
                    val dist = 10f + s * 4.5f
                    drawCircle(
                        color = if (s % 2 == 0) Color(0xFFFFD700) else Color(0xFF00D4FF),
                        radius = 2.4f,
                        center = Offset(tip.x - cos(angle) * dist, tip.y + sin(angle) * dist)
                    )
                }
            }

            // Stage 3 (0.64..0.86): Glowing underline + "by ETIENNE MELANO" revealed underneath
            if (signaturePhase > 0f) {
                val lineY = baselineY + cachedFontSizePx * 0.34f
                val span = (lastLetterX - firstLetterX) * 0.78f * signaturePhase
                val cx = w / 2f

                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color(0xFFFFD700),
                            Color(0xFF00D4FF),
                            Color.Transparent
                        )
                    ),
                    start = Offset(cx - span / 2f, lineY),
                    end = Offset(cx + span / 2f, lineY),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )

                val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = Typeface.create(bodyTypeface, Typeface.BOLD_ITALIC)
                    textSize = (cachedFontSizePx * 0.28f).coerceIn(22f, 44f)
                    letterSpacing = 0.22f
                    textAlign = Paint.Align.CENTER
                    color = Color(0xFFFFD700).copy(alpha = signaturePhase).toArgb()
                    setShadowLayer(14f, 0f, 0f, Color(0xFFFFD700).copy(alpha = 0.65f * signaturePhase).toArgb())
                }
                val sigY = lineY + sigPaint.textSize * 1.65f - (1f - signaturePhase) * 14f
                drawContext.canvas.nativeCanvas.drawText(creatorText, cx, sigY, sigPaint)
            }

            // Stage 4 (0.78..0.92): Subtle cinema light sheen sweeping across the completed logo
            if (sheenPhase in 0.01f..0.99f) {
                val sheenX = firstLetterX + (lastLetterX - firstLetterX) * sheenPhase
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.32f), Color.Transparent)
                    ),
                    start = Offset(sheenX - 45f, baselineY - cachedFontSizePx * 1.05f),
                    end = Offset(sheenX + 45f, baselineY + cachedFontSizePx * 0.25f),
                    strokeWidth = 36f
                )
            }
        }
    }
}
