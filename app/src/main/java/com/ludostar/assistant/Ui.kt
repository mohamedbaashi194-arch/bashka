package com.ludostar.assistant

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.TextView

val GOLD = Color.parseColor("#D4AF37")
val BLACK = Color.parseColor("#F20B0B0D")

fun Context.dp(v: Int) = (v * resources.displayMetrics.density).toInt()

fun Context.box(fill: Int, radius: Int = 14) = GradientDrawable().apply {
    setColor(fill)
    cornerRadius = dp(radius).toFloat()
    setStroke(dp(1), GOLD)
}

fun Context.label(s: String, size: Float = 14f, color: Int = GOLD) = TextView(this).apply {
    text = s
    textSize = size
    setTextColor(color)
    typeface = Typeface.DEFAULT_BOLD
    gravity = Gravity.CENTER
    setPadding(dp(8), dp(6), dp(8), dp(6))
}

fun Context.button(s: String, onTap: () -> Unit) = label(s, 16f).apply {
    background = box(Color.parseColor("#1A1A1D"))
    minHeight = dp(44)
    setOnClickListener { onTap() }
}
