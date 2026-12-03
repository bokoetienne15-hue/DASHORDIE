package com.example.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.utils.Constants
import com.example.utils.PrefsManager
import com.example.utils.SoundManager
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import kotlinx.coroutines.launch

@Composable
fun HomeActivity(
    prefsManager: PrefsManager,
    soundManager: SoundManager,
    onPlay: () -> Unit,
    onScores: () -> Unit,
    onSkins: () -> Unit
) {
    val bestScore by prefsManager.bestScoreFlow.collectAsState(initial = 0)
    val soundEnabled by prefsManager.soundEnabledFlow.collectAsState(initial = true)
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Sound toggle button in top-right safe area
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 68.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.app_name),
                color = Color(0xFFFFD700),
                textAlign = TextAlign.Center,
                style = TextStyle(
                    fontSize = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    shadow = Shadow(
                        color = Color(0xFFFFD700),
                        blurRadius = 30f,
                        offset = Offset(0f, 0f)
                    )
                )
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.best_score_label, bestScore),
                color = Color(0xFF7B2FBE),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(52.dp))

            NeonButton(
                text = stringResource(R.string.play_button),
                neonColor = Color(0xFFFFD700),
                fontSize = 24,
                modifier = Modifier
                    .widthIn(min = 200.dp)
                    .testTag("play_button"),
                onClick = {
                    soundManager.playClick()
                    onPlay()
                }
            )
            Spacer(modifier = Modifier.height(20.dp))
            NeonButton(
                text = stringResource(R.string.scores_button),
                neonColor = Color(0xFF00D4FF),
                fontSize = 18,
                modifier = Modifier
                    .widthIn(min = 200.dp)
                    .testTag("scores_button"),
                onClick = {
                    soundManager.playClick()
                    onScores()
                }
            )
            Spacer(modifier = Modifier.height(16.dp))
            NeonButton(
                text = stringResource(R.string.skins_button),
                neonColor = Color(0xFF7B2FBE),
                fontSize = 18,
                modifier = Modifier
                    .widthIn(min = 200.dp)
                    .testTag("skins_button"),
                onClick = {
                    soundManager.playClick()
                    onSkins()
                }
            )
        }

        // AdMob Banner Ad (Test Unit ID) anchored safely above system navigation bar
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
            .background(Color(0xFF111111))
            .border(1.5.dp, accent, CircleShape)
            .semantics { contentDescription = toggleDesc }
            .testTag("sound_toggle_button")
            .clickable(role = Role.Button) { onToggle() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            // Speaker body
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
                    size = androidx.compose.ui.geometry.Size(w * 0.42f, h * 0.50f),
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
    val activeColor = if (enabled) neonColor else neonColor.copy(alpha = 0.38f)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0A0A0A))
            .border(2.dp, activeColor, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, role = Role.Button) { onClick() }
            .padding(horizontal = 28.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = activeColor,
            textAlign = TextAlign.Center,
            style = TextStyle(
                fontSize = fontSize.sp,
                fontWeight = FontWeight.Bold,
                shadow = if (enabled) {
                    Shadow(color = neonColor, blurRadius = 15f)
                } else {
                    Shadow.None
                }
            )
        )
    }
}
