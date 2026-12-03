package com.example.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import com.example.utils.Constants
import com.example.utils.SoundManager
import kotlin.random.Random

enum class GameState {
    IDLE, PLAYING, DEAD, PAUSED
}

class GameManager(
    val context: Context,
    private val soundManager: SoundManager? = null
) {
    private val lock = Any()
    private val density = context.resources.displayMetrics.density

    @Volatile var score: Int = 0
    @Volatile var bestScore: Int = 0
    @Volatile var gameState: GameState = GameState.IDLE
    @Volatile var isRevived: Boolean = false
    @Volatile var hasRevivedThisRun: Boolean = false
    @Volatile var deathCount: Int = 0

    lateinit var ball: Ball
    val obstacles = mutableListOf<Obstacle>()
    val particles = mutableListOf<Particle>()
    val stars = mutableListOf<Star>()

    var currentSpeed: Float = 0f
    var frameCount: Long = 0
    private var runStartTimeMs: Long = 0L
    var lastRunDurationSeconds: Int = 0
        private set

    var screenWidth: Int = 0
    var screenHeight: Int = 0

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun init(width: Int, height: Int, initialSkinColor: Int, isRainbow: Boolean = false) {
        if (width <= 0 || height <= 0) return
        synchronized(lock) {
            screenWidth = width
            screenHeight = height

            ball = Ball(context)
            ball.skinColor = initialSkinColor
            ball.isRainbow = isRainbow
            ball.x = screenWidth * 0.25f
            ball.y = screenHeight * 0.5f

            currentSpeed = Constants.OBSTACLE_INITIAL_SPEED * density

            obstacles.clear()
            particles.clear()
            stars.clear()
            for (i in 0 until 80) {
                stars.add(Star(screenWidth, screenHeight))
            }
        }
    }

    fun onSurfaceResized(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        synchronized(lock) {
            screenWidth = width
            screenHeight = height
            if (this::ball.isInitialized) {
                ball.x = screenWidth * 0.25f
                if (gameState == GameState.IDLE) {
                    ball.y = screenHeight * 0.5f
                }
            }
        }
    }

    fun setSkin(color: Int, isRainbow: Boolean = false) {
        synchronized(lock) {
            if (this::ball.isInitialized) {
                ball.skinColor = color
                ball.isRainbow = isRainbow
            }
        }
    }

    fun start() {
        synchronized(lock) {
            if (!this::ball.isInitialized) return
            gameState = GameState.PLAYING
            score = 0
            frameCount = 0
            isRevived = false
            hasRevivedThisRun = false
            runStartTimeMs = System.currentTimeMillis()
            lastRunDurationSeconds = 0
            ball.x = screenWidth * 0.25f
            ball.y = screenHeight * 0.5f
            ball.velocityY = 0f
            ball.resetTrail()
            obstacles.clear()
            particles.clear()
            currentSpeed = Constants.OBSTACLE_INITIAL_SPEED * density
        }
    }

    fun resetForReplay() {
        synchronized(lock) {
            if (!this::ball.isInitialized) return
            gameState = GameState.IDLE
            score = 0
            frameCount = 0
            isRevived = false
            hasRevivedThisRun = false
            lastRunDurationSeconds = 0
            ball.x = screenWidth * 0.25f
            ball.y = screenHeight * 0.5f
            ball.velocityY = 0f
            ball.resetTrail()
            obstacles.clear()
            particles.clear()
            currentSpeed = Constants.OBSTACLE_INITIAL_SPEED * density
        }
    }

    fun revive() {
        synchronized(lock) {
            if (!this::ball.isInitialized) return
            gameState = GameState.IDLE
            isRevived = true
            hasRevivedThisRun = true
            obstacles.clear()
            particles.clear()
            ball.x = screenWidth * 0.25f
            ball.y = screenHeight * 0.5f
            ball.velocityY = 0f
            ball.resetTrail()
            soundManager?.playRevive()
        }
    }

    fun update() {
        synchronized(lock) {
            if (screenWidth <= 0 || screenHeight <= 0 || !this::ball.isInitialized) return

            // Update Stars continuously
            for (star in stars) {
                star.updateWithHeight(screenWidth, screenHeight)
            }

            if (gameState == GameState.IDLE || gameState == GameState.PAUSED) return

            if (gameState == GameState.PLAYING) {
                frameCount++
                ball.update(Constants.GRAVITY * density, currentSpeed)

                // Spawn obstacles
                val obstacleSpacingPx = Constants.OBSTACLE_SPACING_DP * density
                if (obstacles.isEmpty() || obstacles.last().x < screenWidth - obstacleSpacingPx) {
                    spawnObstacle()
                }

                // Update obstacles
                val iterator = obstacles.iterator()
                while (iterator.hasNext()) {
                    val obs = iterator.next()
                    obs.update(screenHeight)

                    if (!obs.isScored && obs.x + obs.width < ball.x) {
                        obs.isScored = true
                        score++
                        calculateDifficulty()
                        soundManager?.playScore()
                    }

                    if (obs.isOffScreen()) {
                        iterator.remove()
                    } else if (obs.collidesWith(ball)) {
                        triggerDeath()
                        break
                    }
                }

                // Floor / Ceiling collision
                if (gameState == GameState.PLAYING &&
                    (ball.y - ball.radius < 0f || ball.y + ball.radius > screenHeight)
                ) {
                    triggerDeath()
                }
            }

            // Update particles
            val particleIterator = particles.iterator()
            while (particleIterator.hasNext()) {
                val p = particleIterator.next()
                p.update()
                if (p.isDead()) particleIterator.remove()
            }
        }
    }

    fun draw(canvas: Canvas) {
        synchronized(lock) {
            canvas.drawColor(Constants.COLOR_BACKGROUND)

            for (star in stars) {
                star.draw(canvas, paint)
            }

            for (p in particles) {
                p.draw(canvas, paint)
            }

            for (obs in obstacles) {
                obs.draw(canvas, paint)
            }

            if (this::ball.isInitialized && gameState != GameState.DEAD) {
                ball.draw(canvas, paint)
            }

            if (gameState == GameState.IDLE) {
                paint.color = 0xFFFFFFFF.toInt()
                paint.textSize = 20f * density
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.textAlign = Paint.Align.CENTER
                paint.setShadowLayer(12f, 0f, 0f, 0xFF00D4FF.toInt())

                val line1 = context.getString(com.example.R.string.tap_screen)
                val line2 = context.getString(
                    if (isRevived) com.example.R.string.to_continue else com.example.R.string.to_start
                )
                val centerY = screenHeight / 2f - 80f * density
                canvas.drawText(line1, screenWidth / 2f, centerY, paint)
                canvas.drawText(line2, screenWidth / 2f, centerY + 28f * density, paint)
                paint.setShadowLayer(0f, 0f, 0f, 0)
            }
        }
    }

    fun onTap() {
        synchronized(lock) {
            if (!this::ball.isInitialized) return
            if (gameState == GameState.PLAYING) {
                ball.onTap(Constants.JUMP_FORCE * density)
                soundManager?.playJump()
            } else if (gameState == GameState.IDLE) {
                if (isRevived) {
                    gameState = GameState.PLAYING
                    soundManager?.startGameMusic()
                    isRevived = false
                    if (runStartTimeMs == 0L) runStartTimeMs = System.currentTimeMillis()
                } else {
                    gameState = GameState.PLAYING
                    soundManager?.startGameMusic()
                    score = 0
                    frameCount = 0
                    hasRevivedThisRun = false
                    runStartTimeMs = System.currentTimeMillis()
                    lastRunDurationSeconds = 0
                    ball.x = screenWidth * 0.25f
                    ball.y = screenHeight * 0.5f
                    ball.velocityY = 0f
                    ball.resetTrail()
                    obstacles.clear()
                    particles.clear()
                    currentSpeed = Constants.OBSTACLE_INITIAL_SPEED * density
                }
                ball.onTap(Constants.JUMP_FORCE * density)
                soundManager?.playJump()
            }
        }
    }

    private fun spawnObstacle() {
        val difficultyLevel = when {
            score >= Constants.DIFF_STEP_4_SCORE -> 4
            score >= Constants.DIFF_STEP_3_SCORE -> 3
            score >= Constants.DIFF_STEP_2_SCORE -> 2
            score >= Constants.DIFF_STEP_1_SCORE -> 1
            else -> 0
        }

        var gapHeightDp = Constants.INITIAL_GAP_HEIGHT_DP - difficultyLevel * 20f
        if (gapHeightDp < Constants.MIN_GAP_HEIGHT_DP) gapHeightDp = Constants.MIN_GAP_HEIGHT_DP

        val gapHeightPx = gapHeightDp * density

        val verticalPadding = 56f * density
        val minGapY = gapHeightPx / 2f + verticalPadding
        val maxGapY = (screenHeight - gapHeightPx / 2f - verticalPadding).coerceAtLeast(minGapY + 1f)
        val gapY = Random.nextFloat() * (maxGapY - minGapY) + minGapY

        val isMoving = difficultyLevel >= 2 && Random.nextInt(3) == 0
        val isRotating = difficultyLevel >= 3 && Random.nextInt(3) == 0

        obstacles.add(
            Obstacle(
                context = context,
                x = screenWidth.toFloat(),
                gapY = gapY,
                gapHeight = gapHeightPx,
                speed = currentSpeed,
                isMoving = isMoving,
                isRotating = isRotating
            )
        )
    }

    private fun calculateDifficulty() {
        val speedMultiplier = when {
            score >= Constants.DIFF_STEP_4_SCORE -> 1.8f
            score >= Constants.DIFF_STEP_3_SCORE -> 1.6f
            score >= Constants.DIFF_STEP_2_SCORE -> 1.4f
            score >= Constants.DIFF_STEP_1_SCORE -> 1.2f
            else -> 1.0f
        }
        currentSpeed = Constants.OBSTACLE_INITIAL_SPEED * density * speedMultiplier
    }

    fun pauseAudio() {
        soundManager?.pauseGameMusic()
    }

    fun resumeAudio() {
        if (gameState == GameState.PLAYING) soundManager?.startGameMusic()
    }

    private fun triggerDeath() {
        gameState = GameState.DEAD
        soundManager?.pauseGameMusic()
        deathCount++
        if (runStartTimeMs > 0L) {
            lastRunDurationSeconds = ((System.currentTimeMillis() - runStartTimeMs) / 1000L).toInt().coerceAtLeast(1)
        }
        soundManager?.playDeath()

        val particleColorBase = ball.currentRenderColor()
        for (i in 0 until 50) {
            val vx = (Random.nextFloat() * 16f - 8f) * density * 0.5f
            val vy = (Random.nextFloat() * 16f - 8f) * density * 0.5f
            val isGold = Random.nextBoolean()
            val color = if (isGold) 0xFFFFD700.toInt() else particleColorBase

            particles.add(
                Particle(
                    x = ball.x,
                    y = ball.y,
                    vx = vx,
                    vy = vy,
                    color = color,
                    size = (Random.nextFloat() * 6f + 3f) * density * 0.5f
                )
            )
        }
    }
}
