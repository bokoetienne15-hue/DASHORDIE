package com.example.game

import android.content.Context
import android.graphics.Canvas
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.example.utils.SoundManager

class GameView(
    context: Context,
    soundManager: SoundManager,
    val onGameOver: (score: Int, durationSeconds: Int) -> Unit
) : SurfaceView(context), Runnable {

    private var gameThread: Thread? = null
    @Volatile
    private var isPlaying = false
    @Volatile
    private var isSurfaceReady = false
    private val surfaceLock = Any()

    private val holderRef: SurfaceHolder = holder
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingGameOverRunnable: Runnable? = null

    val gameManager = GameManager(context, soundManager)
    @Volatile
    private var isInitialized = false
    private var initialSkinId = 0

    init {
        holderRef.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                synchronized(surfaceLock) {
                    isSurfaceReady = true
                }
                if (!isInitialized && width > 0 && height > 0) {
                    gameManager.init(
                        width = width,
                        height = height,
                        initialSkinColor = getSkinColor(initialSkinId),
                        isRainbow = initialSkinId == 4
                    )
                    isInitialized = true
                }
                resume()
            }

            override fun surfaceChanged(
                holder: SurfaceHolder,
                format: Int,
                width: Int,
                height: Int
            ) {
                if (width <= 0 || height <= 0) return
                synchronized(surfaceLock) {
                    isSurfaceReady = true
                }
                if (!isInitialized) {
                    gameManager.init(
                        width = width,
                        height = height,
                        initialSkinColor = getSkinColor(initialSkinId),
                        isRainbow = initialSkinId == 4
                    )
                    isInitialized = true
                } else {
                    gameManager.onSurfaceResized(width, height)
                }
                resume()
            }

            override fun surfaceDestroyed(holder: SurfaceHolder) {
                synchronized(surfaceLock) {
                    isSurfaceReady = false
                }
                pause()
            }
        })
    }

    fun setSkinVariant(skinId: Int) {
        initialSkinId = skinId
        if (isInitialized) {
            gameManager.setSkin(getSkinColor(skinId), isRainbow = skinId == 4)
        }
    }

    private fun getSkinColor(skinId: Int): Int {
        return when (skinId) {
            0 -> 0xFF7B2FBE.toInt() // Purple
            1 -> 0xFF00D4FF.toInt() // Blue
            2 -> 0xFFFF3333.toInt() // Red
            3 -> 0xFF00FF00.toInt() // Green
            4 -> 0xFFFF00FF.toInt() // Rainbow base
            5 -> 0xFFFFD700.toInt() // Gold
            6 -> 0xFFFFFFFF.toInt() // White
            7 -> 0xFF222222.toInt() // Black
            else -> 0xFF7B2FBE.toInt()
        }
    }

    override fun run() {
        while (isPlaying) {
            val startTime = System.currentTimeMillis()

            update()
            drawFrame()

            val frameTime = System.currentTimeMillis() - startTime
            if (isPlaying && frameTime < 16) {
                try {
                    Thread.sleep(16 - frameTime)
                } catch (_: InterruptedException) {
                    if (!isPlaying) break
                }
            }
        }
    }

    private fun update() {
        if (!isInitialized) return

        val wasPlaying = gameManager.gameState == GameState.PLAYING
        gameManager.update()

        if (wasPlaying && gameManager.gameState == GameState.DEAD) {
            vibrate()
            val finalScore = gameManager.score
            val duration = gameManager.lastRunDurationSeconds
            cancelPendingGameOver()
            val runnable = Runnable {
                if (isAttachedToWindow) {
                    onGameOver(finalScore, duration)
                }
            }
            pendingGameOverRunnable = runnable
            mainHandler.postDelayed(runnable, 1100L)
        }
    }

    private fun cancelPendingGameOver() {
        pendingGameOverRunnable?.let {
            mainHandler.removeCallbacks(it)
            pendingGameOverRunnable = null
        }
    }

    private fun vibrate() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager =
                    context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(250)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun drawFrame() {
        synchronized(surfaceLock) {
            if (!isPlaying || !isSurfaceReady || !holderRef.surface.isValid) return

            val canvas: Canvas = try {
                holderRef.lockCanvas()
            } catch (_: Exception) {
                null
            } ?: return

            try {
                if (isInitialized) {
                    gameManager.draw(canvas)
                }
            } finally {
                try {
                    holderRef.unlockCanvasAndPost(canvas)
                } catch (_: Exception) {
                }
            }
        }
    }

    fun pause() {
        gameManager.pauseAudio()
        cancelPendingGameOver()
        if (!isPlaying && gameThread == null) return
        isPlaying = false
        val thread = gameThread
        gameThread = null
        if (thread != null && thread !== Thread.currentThread()) {
            thread.interrupt()
            try {
                thread.join()
            } catch (_: InterruptedException) {
            }
        }
    }

    fun resume() {
        if (isPlaying || !isSurfaceReady || !holderRef.surface.isValid) return
        gameManager.resumeAudio()
        isPlaying = true
        gameThread = Thread(this, "DashOrDieGameLoop").apply { start() }
    }

    override fun onDetachedFromWindow() {
        synchronized(surfaceLock) {
            isSurfaceReady = false
        }
        pause()
        super.onDetachedFromWindow()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            gameManager.onTap()
            performClick()
            return true
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        return super.performClick()
    }
}
