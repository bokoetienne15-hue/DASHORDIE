package com.example.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.OrbitronFontFamily
import com.example.utils.PrefsManager
import com.example.utils.SoundManager
import kotlinx.coroutines.launch

data class Skin(
    val id: Int,
    @StringRes val nameRes: Int,
    val color: Color,
    val unlockScore: Int,
    val isPremium: Boolean = false
)

val availableSkins = listOf(
    Skin(0, R.string.skin_purple, Color(0xFF7B2FBE), 0),
    Skin(1, R.string.skin_blue, Color(0xFF00D4FF), 5),
    Skin(2, R.string.skin_red, Color(0xFFFF3333), 10),
    Skin(3, R.string.skin_green, Color(0xFF00FF00), 15),
    Skin(4, R.string.skin_rainbow, Color(0xFFFF00FF), 20),
    Skin(5, R.string.skin_gold, Color(0xFFFFD700), 25, false),
    Skin(6, R.string.skin_white, Color.White, 30, false),
    Skin(7, R.string.skin_black, Color(0xFF222222), 35, false)
)

@Composable
fun SkinsActivity(
    prefsManager: PrefsManager,
    soundManager: SoundManager,
    onBack: () -> Unit
) {
    val bestScore by prefsManager.bestScoreFlow.collectAsState(initial = 0)
    val selectedSkin by prefsManager.selectedSkinFlow.collectAsState(initial = 0)
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .safeDrawingPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.skins_title),
            color = Color(0xFF7B2FBE),
            fontFamily = OrbitronFontFamily,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.your_best_label, bestScore),
            color = Color(0xFFFFD700),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(20.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(availableSkins.size) { index ->
                val skin = availableSkins[index]
                val isUnlocked = bestScore >= skin.unlockScore && !skin.isPremium
                val isSelected = selectedSkin == skin.id

                SkinItem(skin, isUnlocked, isSelected) {
                    if (isUnlocked) {
                        soundManager.playClick()
                        coroutineScope.launch {
                            prefsManager.saveSelectedSkin(skin.id)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        NeonButton(
            text = stringResource(R.string.back_button),
            neonColor = Color.White,
            fontSize = 16,
            modifier = Modifier.testTag("skins_back_button"),
            onClick = {
                soundManager.playClick()
                onBack()
            }
        )
    }
}

@Composable
fun SkinItem(skin: Skin, isUnlocked: Boolean, isSelected: Boolean, onClick: () -> Unit) {
    val borderColor = if (isSelected) Color(0xFFFFD700) else Color.DarkGray
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF111111))
            .border(2.dp, borderColor, RoundedCornerShape(10.dp))
            .testTag("skin_item_${skin.id}")
            .clickable(enabled = isUnlocked, role = Role.Button) { onClick() }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isUnlocked) skin.color else Color.DarkGray)
                    .border(
                        width = 2.dp,
                        color = if (isSelected) Color(0xFFFFD700) else Color.Transparent,
                        shape = CircleShape
                    )
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(skin.nameRes),
                color = if (isUnlocked) Color.White else Color.Gray,
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center
            )
            if (isSelected) {
                Text(
                    text = stringResource(R.string.equipped_label),
                    color = Color(0xFFFFD700),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            } else if (!isUnlocked) {
                if (skin.isPremium) {
                    Text("$0.99", color = Color(0xFFFFD700), fontSize = 12.sp)
                } else {
                    Text(
                        text = stringResource(R.string.score_required_label, skin.unlockScore),
                        color = Color(0xFFFF5555),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
