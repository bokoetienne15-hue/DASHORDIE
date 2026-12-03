package com.example.utils

object Constants {
    const val APP_ID_TEST = "ca-app-pub-3940256099942544~3347511713"
    const val BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
    const val INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    const val REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

    const val GRAVITY = 0.45f
    const val JUMP_FORCE = -10f
    const val OBSTACLE_INITIAL_SPEED = 3.5f
    
    // DP sizes to be converted to pixels based on screen density
    const val INITIAL_GAP_HEIGHT_DP = 180f
    const val MIN_GAP_HEIGHT_DP = 90f
    const val BALL_RADIUS_DP = 18f
    const val OBSTACLE_WIDTH_DP = 60f
    const val OBSTACLE_SPACING_DP = 280f
    
    // Colors
    const val COLOR_BACKGROUND = 0xFF000000.toInt()
    const val COLOR_BALL_NEON_PURPLE = 0xFF7B2FBE.toInt()
    const val COLOR_OBSTACLE_NEON_BLUE = 0xFF00D4FF.toInt()
    
    // Difficulty Settings
    const val DIFF_STEP_1_SCORE = 5
    const val DIFF_STEP_2_SCORE = 10
    const val DIFF_STEP_3_SCORE = 15
    const val DIFF_STEP_4_SCORE = 20
}
