package com.ludostar.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(28), dp(28), dp(28))
        }
        fun add(v: android.view.View) = root.addView(v,
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })

        add(label("★ LUDO STAR ★", 30f))
        add(label("DICE CONTROL ASSISTANT", 16f))
        add(label("Records the rolls you enter. It cannot see or change the game's dice.", 13f))
        add(button("1. ALLOW OVERLAY") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")))
        })
        add(button("2. START FLOATING BUTTON") {
            if (Settings.canDrawOverlays(this))
                startForegroundService(Intent(this, OverlayService::class.java))
            else Toast.makeText(this, "Allow overlay permission first", Toast.LENGTH_LONG).show()
        })
        add(button("STOP") { stopService(Intent(this, OverlayService::class.java)) })
        setContentView(root)

        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }
}
