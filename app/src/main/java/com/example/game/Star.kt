package com.example.game

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.random.Random

class Star(screenWidth: Int, screenHeight: Int) {
    var x: Float = Random.nextFloat() * screenWidth
    var y: Float = Random.nextFloat() * screenHeight
    var speed: Float = Random.nextFloat() * 2f + 0.5f // Parallax effect
    var size: Float = Random.nextFloat() * 4f + 2f
    var alpha: Int = Random.nextInt(100, 255)

    fun update(screenWidth: Int) {
        x -= speed
        if (x < 0) {
            // Loop back to right side
            x = screenWidth.toFloat()
            y = Random.nextFloat() * 2000f // fallback height, updated if screen size diff
        }
    }
    
    fun updateWithHeight(screenWidth: Int, screenHeight: Int) {
        x -= speed
        if (x < 0) {
            x = screenWidth.toFloat()
            y = Random.nextFloat() * screenHeight
        }
    }

    fun draw(canvas: Canvas, paint: Paint) {
        paint.color = 0xFFFFFFFF.toInt()
        paint.alpha = alpha
        canvas.drawCircle(x, y, size, paint)
        paint.alpha = 255
    }
}
