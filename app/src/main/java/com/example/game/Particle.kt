package com.example.game

import android.graphics.Canvas
import android.graphics.Paint

class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var color: Int,
    var size: Float
) {
    var alpha: Int = 255

    fun update() {
        x += vx
        y += vy
        alpha -= 5 // Fade out over time
        if (alpha < 0) alpha = 0
    }

    fun draw(canvas: Canvas, paint: Paint) {
        if (alpha <= 0) return
        paint.color = color
        paint.alpha = alpha
        paint.setShadowLayer(10f, 0f, 0f, color)
        canvas.drawCircle(x, y, size, paint)
        paint.setShadowLayer(0f, 0f, 0f, 0)
        paint.alpha = 255 // Reset
    }

    fun isDead(): Boolean {
        return alpha <= 0
    }
}
