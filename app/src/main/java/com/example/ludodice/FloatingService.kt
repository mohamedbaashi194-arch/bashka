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
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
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

    // Local helper state only; saved across minimize, hide, close and restart
    private val prefs by lazy { getSharedPreferences("dice", MODE_PRIVATE) }
    private var selected: Int
        get() = prefs.getInt("selected", 1)
        set(v) = prefs.edit().putInt("selected", v).apply()
    private var locked: Boolean
        get() = prefs.getBoolean("locked", false)
        set(v) = prefs.edit().putBoolean("locked", v).apply()
    private var panelWidth: Int // in dp
        get() = prefs.getInt("width", 150)
        set(v) = prefs.edit().putInt("width", v).apply()

    private fun showBubble() {
        val bubble = DieView(this, selected).apply {
            chosen = locked
            layoutParams = FrameLayout.LayoutParams(dp(48), dp(48))
            contentDescription = "Open dice panel, number $selected"
        }
        draggable(bubble) { showPanel() }
        swap(bubble)
    }

    private fun small(label: String, action: () -> Unit) = button(label, action).apply {
        textSize = 11f
        minHeight = 0
        minimumHeight = 0
        setPadding(0, 0, 0, 0)
    }

    private fun showPanel() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(6), dp(4), dp(6), dp(4))
            background = rounded(Color.parseColor("#F21D1B31"), 14)
        }
        fun label(t: String, size: Float) = TextView(this).apply {
            text = t
            textSize = size
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }
        val title = label("⠿ Dice", 13f).apply { setPadding(0, dp(4), 0, dp(4)) }
        draggable(title) {}
        panel.addView(title, LinearLayout.LayoutParams(-1, -2))

        val big = DieView(this, selected)
        val status = label("", 12f)
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        top.addView(big, LinearLayout.LayoutParams(dp(36), dp(36)))
        top.addView(status, LinearLayout.LayoutParams(0, -2, 1f))
        panel.addView(top, LinearLayout.LayoutParams(-1, -2))

        val dice = mutableListOf<DieView>()
        var rolling = false
        lateinit var lock: Button
        fun refresh() {
            big.value = selected
            big.chosen = locked
            dice.forEach { it.chosen = it.value == selected }
            status.text = if (locked) "🔒 Locked: $selected" else "Selected: $selected"
            lock.text = if (locked) "Unlock" else "Lock"
        }

        for (row in 0..1) {
            val line = LinearLayout(this).apply { gravity = Gravity.CENTER }
            for (col in 1..3) {
                val die = DieView(this, row * 3 + col)
                // A tap is a manual change, so it also works while locked
                die.setOnClickListener { if (!rolling) { selected = die.value; refresh() } }
                dice.add(die)
                line.addView(die)
            }
            panel.addView(line)
        }

        val actions = LinearLayout(this)
        lock = small("Lock") { if (!rolling) { locked = !locked; refresh() } }
        val roll = small("Roll") {
            if (locked) {
                Toast.makeText(this, "Unlock to roll", Toast.LENGTH_SHORT).show()
            } else if (!rolling) {
                rolling = true
                big.animate().rotationBy(720f).setDuration(700).start()
                var frames = 10
                handler.post(object : Runnable {
                    override fun run() {
                        big.value = Random.nextInt(1, 7)
                        if (--frames > 0) handler.postDelayed(this, 70)
                        else { rolling = false; selected = big.value; refresh() }
                    }
                })
            }
        }
        fun cell() = LinearLayout.LayoutParams(0, dp(32), 1f).apply { setMargins(dp(1), dp(2), dp(1), 0) }
        actions.addView(lock, cell())
        actions.addView(roll, cell())
        panel.addView(actions, LinearLayout.LayoutParams(-1, -2))

        val controls = LinearLayout(this)
        fun control(t: String, action: () -> Unit) = controls.addView(
            small(t) { handler.removeCallbacksAndMessages(null); action() }, cell()
        )
        control("Min") { showBubble() }
        control("Hide") { hide() }
        control("✕") { stopSelf() }
        panel.addView(controls, LinearLayout.LayoutParams(-1, -2))

        // Scales the panel and dice without rebuilding, so the drag is not interrupted
        fun resize(w: Int) {
            panel.layoutParams = FrameLayout.LayoutParams(dp(w), -2)
            val size = dp((w - 12) / 3 - 4)
            dice.forEach {
                it.layoutParams = LinearLayout.LayoutParams(size, size).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) }
            }
        }

        val handle = label("◢", 18f).apply {
            contentDescription = "Drag to resize"
            setPadding(dp(16), dp(2), dp(2), 0)
        }
        var downX = 0f
        var startWidth = 0
        handle.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = e.rawX; startWidth = panelWidth }
                MotionEvent.ACTION_MOVE -> {
                    val delta = ((e.rawX - downX) / resources.displayMetrics.density).toInt()
                    panelWidth = (startWidth + delta).coerceIn(140, 260)
                    resize(panelWidth)
                }
                MotionEvent.ACTION_UP -> root.post { move(params.x, params.y) }
            }
            true
        }
        panel.addView(handle, LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.END })

        resize(panelWidth)
        refresh()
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
