package com.ludostar.assistant

import android.annotation.SuppressLint
import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.*
import android.widget.*

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var stats: Stats
    private var view: View? = null
    private var locked = false
    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.START; x = 40; y = 250 }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WindowManager::class.java)
        stats = Stats(this)
        startInForeground()
        if (Settings.canDrawOverlays(this)) showBubble() else stopSelf()
    }

    private fun startInForeground() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("overlay", "Floating button", NotificationManager.IMPORTANCE_LOW))
        val note = Notification.Builder(this, "overlay")
            .setSmallIcon(R.drawable.ic_dice)
            .setContentTitle("Ludo Star Assistant is running")
            .build()
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, note)
    }

    private fun swap(next: View) {
        view?.let { wm.removeView(it) }
        view = next
        wm.addView(next, params)
    }

    private fun showBubble() {
        val bubble = label("🎲", 26f).apply {
            background = box(BLACK, 32)
            minWidth = dp(58)
            minHeight = dp(58)
            setOnClickListener { showPanel() }
        }
        drag(bubble)
        swap(bubble)
    }

    private fun showPanel() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = box(BLACK, 18)
            setPadding(dp(10), dp(8), dp(10), dp(10))
        }
        val header = LinearLayout(this)
        val title = label("★ DICE ASSISTANT", 13f)
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(button("—") { showBubble() })
        header.addView(button("✕") { stopSelf() })
        panel.addView(header)
        drag(title)

        val dice = DiceView(this)
        panel.addView(dice, LinearLayout.LayoutParams(-1, dp(110)))
        val text = label(stats.summary(), 12f).apply {
            typeface = android.graphics.Typeface.MONOSPACE
        }

        val grid = GridLayout(this).apply { columnCount = 3 }
        for (n in 1..6) grid.addView(button("$n") {
            if (!locked) {
                stats.add(n)
                dice.show(n)
                text.text = stats.summary()
            }
        }, GridLayout.LayoutParams().apply {
            width = dp(68)
            setMargins(dp(3), dp(3), dp(3), dp(3))
        })
        panel.addView(grid)

        val actions = LinearLayout(this)
        val lock = button(if (locked) "UNLOCK" else "LOCK") {}
        lock.setOnClickListener {
            locked = !locked
            lock.text = if (locked) "UNLOCK" else "LOCK"
        }
        actions.addView(lock, LinearLayout.LayoutParams(0, -2, 1f))
        actions.addView(button("UNDO") {
            if (!locked) { stats.undo(); text.text = stats.summary() }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        actions.addView(button("RESET") {
            if (!locked) { stats.reset(); text.text = stats.summary() }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        panel.addView(actions)
        panel.addView(text)

        stats.rolls.lastOrNull()?.let { dice.show(it - '0') }
        // Scrollable so it still fits in landscape
        swap(ScrollView(this).apply { addView(panel, dp(244), -2) })
    }

    /** Moves the window when [handle] is dragged; a short tap still clicks. */
    @SuppressLint("ClickableViewAccessibility")
    private fun drag(handle: View) {
        var startX = 0; var startY = 0
        var downX = 0f; var downY = 0f
        var moved = false
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        handle.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x; startY = params.y
                    downX = e.rawX; downY = e.rawY
                    moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - downX).toInt()
                    val dy = (e.rawY - downY).toInt()
                    if (moved || kotlin.math.abs(dx) > slop || kotlin.math.abs(dy) > slop) {
                        moved = true
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                        params.x = startX + dx
                        params.y = startY + dy
                        view?.let { wm.updateViewLayout(it, params) }
                    }
                }
                MotionEvent.ACTION_UP -> if (!moved) v.performClick()
            }
            true
        }
    }

    override fun onDestroy() {
        view?.let { wm.removeView(it) }
        view = null
        super.onDestroy()
    }
}
