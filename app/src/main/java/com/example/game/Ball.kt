package com.example.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.example.utils.Constants

class Ball(context: Context) {
    var x: Float = 0f
    var y: Float = 0f
    var velocityY: Float = 0f
    var radius: Float = 0f

    var skinColor: Int = 0xFF7B2FBE.toInt()
    var isRainbow: Boolean = false
    private var rainbowHue: Float = 0f

    data class TrailPoint(var x: Float, var y: Float)

    val trail = mutableListOf<TrailPoint>()

    init {
        setRadiusDp(Constants.BALL_RADIUS_DP, context)
    }

    fun setRadiusDp(dp: Float, context: Context) {
        radius = dp * context.resources.displayMetrics.density
    }

    fun resetTrail() {
        trail.clear()
    }

    fun update(gravity: Float, scrollSpeed: Float) {
        velocityY += gravity
        y += velocityY

        if (isRainbow) {
            rainbowHue = (rainbowHue + 4f) % 360f
        }

        // Shift existing trail points backward so it streams behind the ball
        for (point in trail) {
            point.x -= scrollSpeed
        }
        trail.add(TrailPoint(x, y))
        if (trail.size > 15) {
            trail.removeAt(0)
        }
    }

    fun onTap(jumpForce: Float) {
        velocityY = jumpForce
    }

    fun currentRenderColor(): Int {
        return if (isRainbow) {
            Color.HSVToColor(floatArrayOf(rainbowHue, 0.95f, 1.0f))
        } else {
            skinColor
        }
    }

    fun draw(canvas: Canvas, paint: Paint) {
        val activeColor = currentRenderColor()
        drawTrail(canvas, paint, activeColor)
        drawGlow(canvas, paint, activeColor)

        paint.color = activeColor
        paint.style = Paint.Style.FILL
        paint.setShadowLayer(0f, 0f, 0f, 0)
        canvas.drawCircle(x, y, radius, paint)
    }

    private fun drawTrail(canvas: Canvas, paint: Paint, activeColor: Int) {
        if (trail.isEmpty()) return

        paint.style = Paint.Style.FILL
        paint.setShadowLayer(0f, 0f, 0f, 0)
        val r = Color.red(activeColor)
        val g = Color.green(activeColor)
        val b = Color.blue(activeColor)
        val size = trail.size.toFloat()

        for (i in trail.indices) {
            val position = trail[i]
            val ratio = (i + 1) / size
            val alpha = (180 * ratio).toInt().coerceIn(0, 255)
            val trailRadius = radius * ratio * 0.85f
            paint.color = Color.argb(alpha, r, g, b)
            canvas.drawCircle(position.x, position.y, trailRadius, paint)
        }
    }

    private fun drawGlow(canvas: Canvas, paint: Paint, activeColor: Int) {
        paint.color = activeColor
        paint.setShadowLayer(28f, 0f, 0f, activeColor)
        canvas.drawCircle(x, y, radius + 3f, paint)
        paint.setShadowLayer(0f, 0f, 0f, 0)
    }

    fun getBounds(): RectF {
        val hitboxRadius = radius * 0.8f
        return RectF(x - hitboxRadius, y - hitboxRadius, x + hitboxRadius, y + hitboxRadius)
    }
}
