package com.example.ludodice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.random.Random

class FloatingService : Service() {
    private val wm by lazy { getSystemService(WINDOW_SERVICE) as WindowManager }
    private val handler = Handler(Looper.getMainLooper())
    private val root by lazy { FrameLayout(this) }
    private var attached = false

    private val params by lazy {
        WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = dp(16); y = dp(120) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        goForeground()
        if (intent?.action == "close" || !Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!attached) {
            if (root.childCount == 0) showBubble()
            wm.addView(root, params)
            attached = true
        }
        return START_NOT_STICKY
    }

    private fun goForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("dice", "Floating dice", NotificationManager.IMPORTANCE_LOW))
        fun action(name: String, code: Int) = PendingIntent.getService(
            this, code, Intent(this, FloatingService::class.java).setAction(name), PendingIntent.FLAG_IMMUTABLE
        )
        val n = Notification.Builder(this, "dice")
            .setSmallIcon(R.drawable.ic_dice)
            .setContentTitle("Ludo Dice Helper is running")
            .setContentText("Tap to show the floating button")
            .setContentIntent(action("show", 1))
            .addAction(Notification.Action.Builder(null, "Close", action("close", 2)).build())
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else startForeground(1, n)
    }

    private fun swap(view: View) {
        root.removeAllViews()
        root.addView(view)
        root.post { move(params.x, params.y) }
    }

    private fun showBubble() {
        val bubble = DieView(this, 6).apply {
            layoutParams = FrameLayout.LayoutParams(dp(60), dp(60))
            contentDescription = "Open dice panel"
            elevation = dp(8).toFloat()
        }
        draggable(bubble) { showPanel() }
        swap(bubble)
    }

    private fun showPanel() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(12), dp(8), dp(12), dp(12))
            background = rounded(Color.parseColor("#F21D1B31"), 20)
            layoutParams = FrameLayout.LayoutParams(dp(260), FrameLayout.LayoutParams.WRAP_CONTENT)
        }
        val title = TextView(this).apply {
            text = "🎲 Dice Helper  ⠿"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(0, dp(8), 0, dp(8))
        }
        draggable(title) {}
        panel.addView(title, LinearLayout.LayoutParams(-1, -2))

        val big = DieView(this, 1)
        panel.addView(big, LinearLayout.LayoutParams(dp(96), dp(96)))

        val dice = mutableListOf<DieView>()
        fun select(n: Int) {
            big.value = n
            dice.forEach { it.chosen = it.value == n }
        }
        var rolling = false
        for (row in 0..1) {
            val line = LinearLayout(this).apply { gravity = Gravity.CENTER }
            for (col in 1..3) {
                val die = DieView(this, row * 3 + col)
                die.setOnClickListener { if (!rolling) select(die.value) }
                dice.add(die)
                line.addView(die, LinearLayout.LayoutParams(dp(56), dp(56)).apply { setMargins(dp(6), dp(6), dp(6), dp(6)) })
            }
            panel.addView(line)
        }

        panel.addView(button("Roll") {
            if (rolling) return@button
            rolling = true
            dice.forEach { it.chosen = false }
            big.animate().rotationBy(720f).setDuration(700).start()
            var frames = 10
            handler.post(object : Runnable {
                override fun run() {
                    big.value = Random.nextInt(1, 7)
                    if (--frames > 0) handler.postDelayed(this, 70)
                    else { rolling = false; select(big.value) }
                }
            })
        }, LinearLayout.LayoutParams(-1, -2))

        val controls = LinearLayout(this)
        fun control(label: String, action: () -> Unit) = controls.addView(
            button(label) { handler.removeCallbacksAndMessages(null); action() },
            LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(2), dp(8), dp(2), 0) }
        )
        control("Min") { showBubble() }
        control("Hide") { hide() }
        control("Close") { stopSelf() }
        panel.addView(controls, LinearLayout.LayoutParams(-1, -2))
        swap(panel)
    }

    // Hidden until the notification (or Start in the app) is tapped
    private fun hide() {
        showBubble()
        if (attached) { wm.removeView(root); attached = false }
    }

    private fun draggable(view: View, onTap: () -> Unit) {
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var startX = 0; var startY = 0; var downX = 0f; var downY = 0f; var moved = false
        view.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x; startY = params.y; downX = e.rawX; downY = e.rawY; moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (abs(dx) > slop || abs(dy) > slop) moved = true
                    if (moved) move(startX + dx.toInt(), startY + dy.toInt())
                }
                MotionEvent.ACTION_UP -> if (!moved) onTap()
            }
            true
        }
    }

    private fun move(x: Int, y: Int) {
        if (!attached) return
        val screen = resources.displayMetrics
        params.x = x.coerceIn(0, maxOf(0, screen.widthPixels - root.width))
        params.y = y.coerceIn(0, maxOf(0, screen.heightPixels - root.height))
        wm.updateViewLayout(root, params)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        root.post { move(params.x, params.y) }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (attached) wm.removeView(root)
        attached = false
        super.onDestroy()
    }
}
