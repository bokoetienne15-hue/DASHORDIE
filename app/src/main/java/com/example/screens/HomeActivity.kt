package com.example.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.utils.Constants
import com.example.utils.PrefsManager
import com.example.utils.SoundManager
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun HomeActivity(
    prefsManager: PrefsManager,
    soundManager: SoundManager,
    onPlay: () -> Unit,
    onScores: () -> Unit,
    onSkins: () -> Unit
) {
    val bestScore by prefsManager.bestScoreFlow.collectAsState(initial = 0)
    val selectedSkin by prefsManager.selectedSkinFlow.collectAsState(initial = 0)
    val soundEnabled by prefsManager.soundEnabledFlow.collectAsState(initial = true)
    val coroutineScope = rememberCoroutineScope()

    val skinColor = availableSkins.getOrNull(selectedSkin)?.color ?: Color(0xFF7B2FBE)

    val infiniteTransition = rememberInfiniteTransition(label = "home_bg")
    val gridPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "grid_phase"
    )
    val orbFloat by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_float"
    )

    val stars = remember {
        val rng = Random(99)
        List(45) {
            Triple(rng.nextFloat(), rng.nextFloat() * 0.72f, rng.nextFloat() * 2.2f + 1f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF04040B))
    ) {
        // Animated synthwave horizon grid & starfield background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizonY = h * 0.68f

            // Subtle top neon nebula
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF090418),
                        Color(0xFF03030A),
                        Color(0xFF0B041A)
                    )
                )
            )

            // Twinkling stars
            for ((sx, sy, sr) in stars) {
                val twinkle = 0.4f + 0.55f * sin(gridPhase * 6.28f + sx * 12f)
                drawCircle(
                    color = Color.White.copy(alpha = twinkle.coerceIn(0.15f, 0.9f)),
                    radius = sr,
                    center = Offset(sx * w, sy * h)
                )
            }

            // Horizon glow line
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, Color(0xFF00D4FF), Color(0xFF7B2FBE), Color.Transparent)
                ),
                start = Offset(0f, horizonY),
                end = Offset(w, horizonY),
                strokeWidth = 3f
            )

            // Perspective vertical grid lines
            val centerX = w / 2f
            val bottomSpan = w * 1.9f
            for (i in -6..6) {
                val topX = centerX + i * (w * 0.045f)
                val botX = centerX + i * (bottomSpan / 12f)
                drawLine(
                    color = Color(0xFF7B2FBE).copy(alpha = 0.28f),
                    start = Offset(topX, horizonY),
                    end = Offset(botX, h),
                    strokeWidth = 1.5f
                )
            }

            // Moving perspective horizontal grid lines
            val rows = 7
            for (r in 0 until rows) {
                val progress = ((r.toFloat() + gridPhase) / rows)
                val y = horizonY + (h - horizonY) * (progress * progress)
                drawLine(
                    color = Color(0xFF00D4FF).copy(alpha = 0.12f + 0.25f * progress),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.5f
                )
            }
        }

        // Top bar: Sound toggle on top-right
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            SoundToggleButton(
                enabled = soundEnabled,
                onToggle = {
                    val next = !soundEnabled
                    soundManager.isSoundEnabled = next
                    if (next) soundManager.playClick()
                    coroutineScope.launch {
                        prefsManager.saveSoundEnabled(next)
                    }
                }
            )
        }

        // Center cockpit UI
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Floating Neon Ball Emblem reflecting equipped skin
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .graphicsLayer { translationY = orbFloat },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                skinColor.copy(alpha = 0.65f),
                                Color.Transparent
                            )
                        ),
                        radius = size.minDimension * 0.5f
                    )
                    drawCircle(
                        color = skinColor,
                        radius = size.minDimension * 0.28f
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.65f),
                        radius = size.minDimension * 0.1f,
                        center = Offset(size.width * 0.44f, size.height * 0.42f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Pro slanted italic game title
            Text(
                text = stringResource(R.string.app_name),
                textAlign = TextAlign.Center,
                modifier = Modifier.drawWithContent {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    drawContext.canvas.nativeCanvas.save()
                    drawContext.canvas.nativeCanvas.translate(cx, cy)
                    drawContext.canvas.nativeCanvas.skew(-0.22f, 0f)
                    drawContext.canvas.nativeCanvas.translate(-cx, -cy)
                    drawContent()
                    drawContext.canvas.nativeCanvas.restore()
                },
                style = TextStyle(
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    fontSize = 40.sp,
                    letterSpacing = 2.sp,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFD700), Color.White, Color(0xFF00D4FF))
                    ),
                    shadow = Shadow(
                        color = Color(0xFF00D4FF),
                        blurRadius = 24f,
                        offset = Offset(0f, 0f)
                    )
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.by_creator),
                color = Color(0xFFFFD700).copy(alpha = 0.85f),
                fontFamily = PlusJakartaFontFamily,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                letterSpacing = 2.5.sp
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Best Score neon pill card
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF121024).copy(alpha = 0.88f))
                    .border(
                        width = 1.5.dp,
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xFF7B2FBE), Color(0xFF00D4FF))
                        ),
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFD700))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.best_score_label, bestScore),
                    color = Color.White,
                    fontFamily = OrbitronFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            NeonButton(
                text = stringResource(R.string.play_button),
                neonColor = Color(0xFFFFD700),
                fontSize = 22,
                modifier = Modifier
                    .widthIn(min = 230.dp)
                    .testTag("play_button"),
                onClick = {
                    soundManager.playClick()
                    onPlay()
                }
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NeonButton(
                    text = stringResource(R.string.scores_button),
                    neonColor = Color(0xFF00D4FF),
                    fontSize = 16,
                    modifier = Modifier
                        .widthIn(min = 126.dp)
                        .testTag("scores_button"),
                    onClick = {
                        soundManager.playClick()
                        onScores()
                    }
                )
                NeonButton(
                    text = stringResource(R.string.skins_button),
                    neonColor = Color(0xFF7B2FBE),
                    fontSize = 16,
                    modifier = Modifier
                        .widthIn(min = 126.dp)
                        .testTag("skins_button"),
                    onClick = {
                        soundManager.playClick()
                        onSkins()
                    }
                )
            }
        }

        // Permanent AdMob Banner Ad (Test Unit ID) anchored at bottom
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { context ->
                    AdView(context).apply {
                        setAdSize(AdSize.BANNER)
                        adUnitId = Constants.BANNER_ID
                        loadAd(AdRequest.Builder().build())
                    }
                }
            )
        }
    }
}

@Composable
fun SoundToggleButton(
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toggleDesc = stringResource(R.string.sound_toggle_desc)
    val accent = if (enabled) Color(0xFF00D4FF) else Color(0xFF666666)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .background(Color(0xFF111120).copy(alpha = 0.9f))
            .border(1.5.dp, accent, CircleShape)
            .semantics { contentDescription = toggleDesc }
            .testTag("sound_toggle_button")
            .clickable(role = Role.Button) { onToggle() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            val speaker = Path().apply {
                moveTo(w * 0.12f, h * 0.36f)
                lineTo(w * 0.34f, h * 0.36f)
                lineTo(w * 0.58f, h * 0.16f)
                lineTo(w * 0.58f, h * 0.84f)
                lineTo(w * 0.34f, h * 0.64f)
                lineTo(w * 0.12f, h * 0.64f)
                close()
            }
            drawPath(path = speaker, color = accent)

            if (enabled) {
                drawArc(
                    color = accent,
                    startAngle = -45f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(w * 0.45f, h * 0.25f),
                    size = Size(w * 0.42f, h * 0.50f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            } else {
                drawLine(
                    color = Color(0xFFFF3333),
                    start = Offset(w * 0.66f, h * 0.30f),
                    end = Offset(w * 0.92f, h * 0.70f),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFFF3333),
                    start = Offset(w * 0.92f, h * 0.30f),
                    end = Offset(w * 0.66f, h * 0.70f),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun NeonButton(
    text: String,
    neonColor: Color,
    fontSize: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "btn_scale"
    )
    val activeColor = if (enabled) neonColor else neonColor.copy(alpha = 0.45f)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        activeColor.copy(alpha = 0.16f),
                        Color(0xFF0A0A14)
                    )
                )
            )
            .border(2.dp, activeColor, RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button
            ) { onClick() }
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = activeColor,
            textAlign = TextAlign.Center,
            style = TextStyle(
                fontFamily = OrbitronFontFamily,
                fontSize = fontSize.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                shadow = if (enabled) {
                    Shadow(color = neonColor, blurRadius = 16f)
                } else {
                    Shadow.None
                }
            )
        )
    }
}
