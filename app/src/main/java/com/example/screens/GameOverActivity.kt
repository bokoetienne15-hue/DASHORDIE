package com.example.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.utils.SoundManager

@Composable
fun GameOverActivity(
    score: Int,
    bestScore: Int,
    canRevive: Boolean,
    isRewardedReady: Boolean,
    soundManager: SoundManager,
    onReviveWithAd: () -> Unit,
    onReplay: () -> Unit,
    onHome: () -> Unit
) {
    val context = LocalContext.current

    val message = when (score) {
        in 0..3 -> "Tu peux faire mieux... \uD83D\uDE05"
        in 4..7 -> "Pas mal ! Continue ! \uD83D\uDCAA"
        in 8..12 -> "IMPRESSIONNANT ! \uD83D\uDD25"
        else -> "TU ES UNE LÉGENDE ! \uD83D\uDC51"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.92f))
            .safeDrawingPadding()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "MORT.",
                color = Color(0xFFFF3333),
                fontSize = 56.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Score : $score",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Meilleur : $bestScore",
                color = Color(0xFF7B2FBE),
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = message,
                color = Color.White,
                fontSize = 18.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(36.dp))

            if (canRevive) {
                NeonButton(
                    text = if (isRewardedReady) {
                        stringResource(R.string.revive_ad_button)
                    } else {
                        stringResource(R.string.revive_ad_loading)
                    },
                    neonColor = Color(0xFF00FF88),
                    fontSize = 18,
                    enabled = isRewardedReady,
                    modifier = Modifier
                        .widthIn(min = 240.dp)
                        .testTag("revive_ad_button"),
                    onClick = {
                        soundManager.playClick()
                        onReviveWithAd()
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            NeonButton(
                text = stringResource(R.string.replay_button),
                neonColor = Color(0xFFFFD700),
                fontSize = 20,
                modifier = Modifier
                    .widthIn(min = 240.dp)
                    .testTag("replay_button"),
                onClick = {
                    soundManager.playClick()
                    onReplay()
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            NeonButton(
                text = stringResource(R.string.home_button),
                neonColor = Color.White,
                fontSize = 16,
                modifier = Modifier
                    .widthIn(min = 240.dp)
                    .testTag("home_button"),
                onClick = {
                    soundManager.playClick()
                    onHome()
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            NeonButton(
                text = stringResource(R.string.share_button),
                neonColor = Color(0xFF00D4FF),
                fontSize = 16,
                modifier = Modifier
                    .widthIn(min = 240.dp)
                    .testTag("share_button"),
                onClick = {
                    soundManager.playClick()
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "J'ai fait $score dans DASH OR DIE — Le jeu le plus difficile du monde ! Peux-tu me battre ? \uD83D\uDD25"
                        )
                        type = "text/plain"
                    }
                    try {
                        context.startActivity(Intent.createChooser(sendIntent, null))
                    } catch (_: ActivityNotFoundException) {
                    }
                }
            )
        }
    }
}
