package com.example.screens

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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.OrbitronFontFamily
import com.example.utils.SoundManager

@Composable
fun GameOverActivity(
    score: Int,
    bestScore: Int,
    soundManager: SoundManager,
    onReviveWithAd: () -> Unit,
    onReplay: () -> Unit,
    onHome: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEE04040C))
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.game_over_title),
                color = Color(0xFFFF3355),
                fontFamily = OrbitronFontFamily,
                fontSize = 40.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Compact Score & Best Score summary row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0E0E1C))
                    .border(1.dp, Color(0xFF282848), RoundedCornerShape(14.dp))
                    .padding(vertical = 14.dp, horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.score_label, score),
                    color = Color.White,
                    fontFamily = OrbitronFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.best_label, bestScore),
                    color = Color(0xFF00D4FF),
                    fontFamily = OrbitronFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Choice 1: Continue by watching full Rewarded Video
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF0C261D), Color(0xFF071310))
                        )
                    )
                    .border(1.5.dp, Color(0xFF00FF88).copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.revive_ad_subtitle),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                NeonButton(
                    text = stringResource(R.string.revive_ad_button),
                    neonColor = Color(0xFF00FF88),
                    fontSize = 17,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("revive_ad_button"),
                    onClick = {
                        soundManager.playClick()
                        onReviveWithAd()
                    }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Choice 2: Play Again directly
            NeonButton(
                text = stringResource(R.string.replay_button),
                neonColor = Color(0xFFFFD700),
                fontSize = 19,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("replay_button"),
                onClick = {
                    soundManager.playClick()
                    onReplay()
                }
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Discreet return to main menu link (keeps screen uncluttered)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(role = Role.Button) {
                        soundManager.playClick()
                        onHome()
                    }
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .testTag("home_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.home_button),
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.65f),
                        fontFamily = OrbitronFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.5.sp
                    )
                )
            }
        }
    }
}
