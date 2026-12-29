package com.ludostar.assistant

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.view.View

class DiceView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var face = 1
    private var animator: ValueAnimator? = null

    fun show(n: Int) {
        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 500
            addUpdateListener {
                val t = it.animatedValue as Float
                face = if (t < 0.85f) (t * 18).toInt() % 6 + 1 else n
                rotation = 360f * t
                scaleX = 1f - 0.25f * kotlin.math.sin(Math.PI * t).toFloat()
                scaleY = scaleX
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        val s = minOf(width, height) * 0.72f
        val left = (width - s) / 2
        val top = (height - s) / 2
        paint.shader = LinearGradient(left, top, left + s, top + s,
            Color.parseColor("#FFF0B0"), Color.parseColor("#A67C00"), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(left, top, left + s, top + s, s / 6, s / 6, paint)
        paint.shader = null
        paint.color = Color.BLACK
        // Grid positions 0..8, row by row
        val pips = when (face) {
            1 -> listOf(4)
            2 -> listOf(2, 6)
            3 -> listOf(2, 4, 6)
            4 -> listOf(0, 2, 6, 8)
            5 -> listOf(0, 2, 4, 6, 8)
            else -> listOf(0, 2, 3, 5, 6, 8)
        }
        for (p in pips) canvas.drawCircle(
            left + s * (0.22f + 0.28f * (p % 3)), top + s * (0.22f + 0.28f * (p / 3)), s * 0.09f, paint)
    }
}
