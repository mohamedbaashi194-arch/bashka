package com.example.ludodice

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.Button

fun Context.dp(v: Int) = (v * resources.displayMetrics.density).toInt()

fun Context.rounded(color: Int, radius: Int) = GradientDrawable().apply {
    setColor(color)
    cornerRadius = dp(radius).toFloat()
}

fun Context.button(label: String, onClick: () -> Unit) = Button(this).apply {
    text = label
    isAllCaps = false
    setTextColor(Color.WHITE)
    background = rounded(Color.parseColor("#6C4DF6"), 12)
    minWidth = 0
    minimumWidth = 0
    setOnClickListener { onClick() }
}

class DieView(context: Context, start: Int) : View(context) {
    var value = start
        set(v) { field = v; invalidate() }
    var chosen = false
        set(v) { field = v; invalidate() }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Pip positions on a 3x3 grid, cells 0..8
    private val pips = arrayOf(
        intArrayOf(4), intArrayOf(0, 8), intArrayOf(0, 4, 8),
        intArrayOf(0, 2, 6, 8), intArrayOf(0, 2, 4, 6, 8), intArrayOf(0, 2, 3, 5, 6, 8)
    )

    init { contentDescription = "Die $start" }

    override fun onDraw(canvas: Canvas) {
        val s = minOf(width, height).toFloat()
        paint.color = Color.parseColor(if (chosen) "#FFD54A" else "#FFFFFF")
        canvas.drawRoundRect(s * .04f, s * .04f, s * .96f, s * .96f, s * .2f, s * .2f, paint)
        paint.color = Color.parseColor("#1D1B31")
        for (p in pips[value - 1]) {
            canvas.drawCircle(s * (.26f + .24f * (p % 3)), s * (.26f + .24f * (p / 3)), s * .085f, paint)
        }
    }
}
