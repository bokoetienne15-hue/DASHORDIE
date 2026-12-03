package com.example.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import com.example.utils.Constants
import kotlin.math.cos
import kotlin.math.sin

class Obstacle(
    context: Context,
    var x: Float,
    var gapY: Float,
    var gapHeight: Float,
    var speed: Float,
    val isMoving: Boolean = false,
    val isRotating: Boolean = false
) {
    private val density = context.resources.displayMetrics.density
    val width: Float = Constants.OBSTACLE_WIDTH_DP * density

    var isScored: Boolean = false
    var moveDirection: Float = 1f
    var moveSpeed: Float = speed * 0.35f
    var rotation: Float = 0f
    private var rotationDirection: Float = 1f
    private val maxTiltDegrees: Float = 18f
    private val rotationSpeed: Float = 0.7f

    fun update(screenHeight: Int) {
        x -= speed

        if (isMoving && screenHeight > 0) {
            gapY += moveDirection * moveSpeed
            val halfGap = gapHeight / 2f
            val margin = 56f * density
            if (gapY - halfGap < margin) {
                gapY = halfGap + margin
                moveDirection = 1f
            } else if (gapY + halfGap > screenHeight - margin) {
                gapY = screenHeight - halfGap - margin
                moveDirection = -1f
            }
        }

        if (isRotating) {
            rotation += rotationDirection * rotationSpeed
            if (rotation >= maxTiltDegrees) {
                rotation = maxTiltDegrees
                rotationDirection = -1f
            } else if (rotation <= -maxTiltDegrees) {
                rotation = -maxTiltDegrees
                rotationDirection = 1f
            }
        }
    }

    fun draw(canvas: Canvas, paint: Paint) {
        paint.color = Constants.COLOR_OBSTACLE_NEON_BLUE
        paint.style = Paint.Style.FILL
        paint.setShadowLayer(20f, 0f, 0f, Constants.COLOR_OBSTACLE_NEON_BLUE)

        val halfGap = gapHeight / 2f
        val extraReach = canvas.height.toFloat().coerceAtLeast(2000f)

        canvas.save()
        if (isRotating) {
            canvas.rotate(rotation, x + width / 2f, gapY)
        }

        // Top pipe (extended upward so tilted edges never expose a gap)
        canvas.drawRect(x, -extraReach, x + width, gapY - halfGap, paint)

        // Bottom pipe (extended downward)
        canvas.drawRect(x, gapY + halfGap, x + width, canvas.height + extraReach, paint)

        canvas.restore()
        paint.setShadowLayer(0f, 0f, 0f, 0)
    }

    fun collidesWith(ball: Ball): Boolean {
        val hitboxRadius = ball.radius * 0.8f
        val halfGap = gapHeight / 2f
        val pivotX = x + width / 2f
        val pivotY = gapY

        // Transform ball center into the obstacle's local (unrotated) coordinate space
        val localBallX: Float
        val localBallY: Float
        if (isRotating && rotation != 0f) {
            val rad = Math.toRadians(-rotation.toDouble())
            val cosR = cos(rad).toFloat()
            val sinR = sin(rad).toFloat()
            val dx = ball.x - pivotX
            val dy = ball.y - pivotY
            localBallX = pivotX + dx * cosR - dy * sinR
            localBallY = pivotY + dx * sinR + dy * cosR
        } else {
            localBallX = ball.x
            localBallY = ball.y
        }

        val pipeLeft = x
        val pipeRight = x + width

        // Circle vs Top Pipe (pipeLeft..pipeRight, -infinity..gapY - halfGap)
        if (circleIntersectsRect(localBallX, localBallY, hitboxRadius, pipeLeft, -10000f, pipeRight, gapY - halfGap)) {
            return true
        }
        // Circle vs Bottom Pipe (pipeLeft..pipeRight, gapY + halfGap..+infinity)
        if (circleIntersectsRect(localBallX, localBallY, hitboxRadius, pipeLeft, gapY + halfGap, pipeRight, 10000f)) {
            return true
        }
        return false
    }

    private fun circleIntersectsRect(
        cx: Float,
        cy: Float,
        radius: Float,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float
    ): Boolean {
        val closestX = cx.coerceIn(left, right)
        val closestY = cy.coerceIn(top, bottom)
        val dx = cx - closestX
        val dy = cy - closestY
        return (dx * dx + dy * dy) < (radius * radius)
    }

    fun isOffScreen(): Boolean {
        return x + width < -50f * density
    }
}
