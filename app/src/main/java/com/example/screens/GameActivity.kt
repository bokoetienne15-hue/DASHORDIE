package com.example.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.game.GameView
import com.example.ui.theme.OrbitronFontFamily
import com.example.utils.AdManager
import com.example.utils.PrefsManager
import com.example.utils.SoundManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun GameActivity(
    prefsManager: PrefsManager,
    adManager: AdManager,
    soundManager: SoundManager,
    onSaveScore: (score: Int, durationSeconds: Int) -> Unit,
    onNavigateHome: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    var currentScore by remember { mutableIntStateOf(0) }
    var gameViewRef by remember { mutableStateOf<GameView?>(null) }
    val bestScore by prefsManager.bestScoreFlow.collectAsState(initial = 0)
    val selectedSkin by prefsManager.selectedSkinFlow.collectAsState(initial = 0)
    val soundEnabled by prefsManager.soundEnabledFlow.collectAsState(initial = true)

    var isGameOver by remember { mutableStateOf(false) }
    var finalScore by remember { mutableIntStateOf(0) }
    val adNotReadyText = stringResource(R.string.ad_not_ready_toast)

    LaunchedEffect(Unit) {
        adManager.preloadAll()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> gameViewRef?.resume()
                Lifecycle.Event.ON_PAUSE -> gameViewRef?.pause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            gameViewRef?.pause()
        }
    }

    LaunchedEffect(isGameOver) {
        if (!isGameOver) {
            while (isActive) {
                gameViewRef?.let {
                    currentScore = it.gameManager.score
                }
                delay(80)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                GameView(ctx, soundManager) { score, durationSeconds ->
                    finalScore = score
                    onSaveScore(score, durationSeconds)
                    val deaths = gameViewRef?.gameManager?.deathCount ?: 0

                    // Show interstitial ad automatically every 2 consecutive losses
                    if (deaths > 0 && deaths % 2 == 0) {
                        adManager.showInterstitialIfReady(activity) {
                            isGameOver = true
                        }
                    } else {
                        isGameOver = true
                    }
                }.also {
                    gameViewRef = it
                    it.setSkinVariant(selectedSkin)
                }
            },
            update = { view ->
                view.setSkinVariant(selectedSkin)
            },
            onRelease = { view ->
                view.pause()
            }
        )

        // HUD Overlay with status bar safe insets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                SoundToggleButton(
                    enabled = soundEnabled,
                    onToggle = {
                        val next = !soundEnabled
                        soundManager.isSoundEnabled = next
                        if (next) {
                            soundManager.playClick()
                            if (gameViewRef?.gameManager?.gameState == com.example.game.GameState.PLAYING) {
                                soundManager.startGameMusic()
                            }
                        }
                        coroutineScope.launch {
                            prefsManager.saveSoundEnabled(next)
                        }
                    }
                )
            }

            Text(
                text = "$currentScore",
                color = Color.White,
                fontFamily = OrbitronFontFamily,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.hud_best_score, bestScore),
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.End
            )
        }

        if (isGameOver) {
            GameOverActivity(
                score = finalScore,
                bestScore = maxOf(finalScore, bestScore),
                soundManager = soundManager,
                onReviveWithAd = {
                    adManager.showRewarded(
                        activity = activity,
                        onUserEarnedReward = {
                            isGameOver = false
                            gameViewRef?.gameManager?.revive()
                        },
                        onClosedWithoutReward = {
                            if (!adManager.isRewardedReady.value) {
                                Toast.makeText(context, adNotReadyText, Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                },
                onReplay = {
                    isGameOver = false
                    gameViewRef?.gameManager?.resetForReplay()
                },
                onHome = {
                    onNavigateHome()
                }
            )
        }
    }
}
