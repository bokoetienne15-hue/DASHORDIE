package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.ScoreDatabase
import com.example.data.ScoreEntity
import com.example.screens.GameActivity
import com.example.screens.HomeActivity
import com.example.screens.ScoresActivity
import com.example.screens.SkinsActivity
import com.example.screens.SplashActivity
import com.example.ui.theme.MyApplicationTheme
import com.example.utils.AdManager
import com.example.utils.PrefsManager
import com.example.utils.SoundManager
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var prefsManager: PrefsManager
    private lateinit var scoreDatabase: ScoreDatabase
    private lateinit var adManager: AdManager
    private lateinit var soundManager: SoundManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        try {
            MobileAds.initialize(this) {}
        } catch (_: Exception) {
            // Keep app running safely even if Play Services is unavailable
        }

        prefsManager = PrefsManager(this)
        scoreDatabase = ScoreDatabase.getDatabase(this)
        adManager = AdManager(this).apply { preloadAll() }
        soundManager = SoundManager(this)

        setContent {
            val soundEnabled by prefsManager.soundEnabledFlow.collectAsState(initial = true)
            LaunchedEffect(soundEnabled) {
                soundManager.isSoundEnabled = soundEnabled
            }

            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black
                ) {
                    val navController = rememberNavController()

                    NavHost(navController = navController, startDestination = "splash") {
                        composable("splash") {
                            SplashActivity(
                                soundManager = soundManager,
                                onNavigateToHome = {
                                    navController.navigate("home") {
                                        popUpTo("splash") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("home") {
                            HomeActivity(
                                prefsManager = prefsManager,
                                soundManager = soundManager,
                                onPlay = { navController.navigate("game") },
                                onScores = { navController.navigate("scores") },
                                onSkins = { navController.navigate("skins") }
                            )
                        }

                        composable("game") {
                            GameActivity(
                                prefsManager = prefsManager,
                                adManager = adManager,
                                soundManager = soundManager,
                                onSaveScore = { finalScore, durationSeconds ->
                                    lifecycleScope.launch(Dispatchers.IO) {
                                        prefsManager.saveBestScore(finalScore)
                                        scoreDatabase.scoreDao().insertScore(
                                            ScoreEntity(
                                                score = finalScore,
                                                dateMillis = System.currentTimeMillis(),
                                                durationSeconds = durationSeconds
                                            )
                                        )
                                    }
                                },
                                onNavigateHome = {
                                    navController.navigate("home") {
                                        popUpTo("home") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("scores") {
                            ScoresActivity(
                                scoreDao = scoreDatabase.scoreDao(),
                                prefsManager = prefsManager,
                                soundManager = soundManager,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable("skins") {
                            SkinsActivity(
                                prefsManager = prefsManager,
                                soundManager = soundManager,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        if (this::soundManager.isInitialized) {
            soundManager.release()
        }
        super.onDestroy()
    }
}
