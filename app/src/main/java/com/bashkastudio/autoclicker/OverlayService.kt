package com.bashkastudio.autoclicker

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
    }

    private lateinit var windowManager: WindowManager
    private var toolbarView: View? = null
    private val tapPoints = mutableListOf<NeonTapPointView>()
    private val handler = Handler(Looper.getMainLooper())
    private var isPlaying = false
    private var intervalMs = 1000L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> showToolbar()
            ACTION_STOP -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

    private fun showToolbar() {
        if (toolbarView != null) return

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = 16
            y = 0
        }

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 14, 10, 14)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E60B0E14"))
                cornerRadius = 28f
                setStroke(3, Color.parseColor("#00F0FF"))
            }
        }

        val btnDrag = makeIconButton("✥", "#00F0FF")
        val btnPlay = makeIconButton("▶", "#00FF88")
        val btnAdd = makeIconButton("+", "#00F0FF")
        val btnRemove = makeIconButton("−", "#FF453A")
        val btnClose = makeIconButton("×", "#FFD700")

        btnPlay.setOnClickListener {
            if (isPlaying) {
                isPlaying = false
                btnPlay.text = "▶"
                handler.removeCallbacksAndMessages(null)
            } else if (tapPoints.isNotEmpty()) {
                isPlaying = true
                btnPlay.text = "⏸"
                runSequence()
            }
        }

        btnAdd.setOnClickListener {
            val number = tapPoints.size + 1
            val pt = NeonTapPointView(this, number, 360 + (number * 24), 700 + (number * 24))
            tapPoints.add(pt)
            windowManager.addView(pt, pt.params)
        }

        btnRemove.setOnClickListener {
            if (tapPoints.isNotEmpty()) {
                val last = tapPoints.removeAt(tapPoints.size - 1)
                windowManager.removeView(last)
            }
        }

        btnClose.setOnClickListener { stopSelf() }

        btnDrag.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var touchX = 0f
            private var touchY = 0f
            override fun onTouch(v: View, e: MotionEvent): Boolean = when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x; startY = params.y
                    touchX = e.rawX; touchY = e.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX - (e.rawX - touchX).toInt()
                    params.y = startY + (e.rawY - touchY).toInt()
                    windowManager.updateViewLayout(bar, params)
                    true
                }
                else -> false
            }
        })

        listOf(btnDrag, btnPlay, btnAdd, btnRemove, btnClose).forEach { bar.addView(it) }
        toolbarView = bar
        windowManager.addView(bar, params)
    }

    private fun makeIconButton(label: String, colorHex: String): TextView =
        TextView(this).apply {
            text = label
            textSize = 20f
            setTextColor(Color.parseColor(colorHex))
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#161B22"))
                cornerRadius = 20f
                setStroke(2, Color.parseColor(colorHex))
            }
            layoutParams = LinearLayout.LayoutParams(96, 96).apply {
                setMargins(0, 6, 0, 6)
            }
        }

    private fun runSequence() {
        var idx = 0
        val task = object : Runnable {
            override fun run() {
                if (!isPlaying || tapPoints.isEmpty()) return
                val point = tapPoints[idx % tapPoints.size]
                point.pulse()
                ClickAccessibilityService.instance?.dispatchTapAt(
                    (point.params.x + point.width / 2f),
                    (point.params.y + point.height / 2f)
                )
                idx++
                handler.postDelayed(this, intervalMs)
            }
        }
        handler.post(task)
    }

    override fun onDestroy() {
        isPlaying = false
        handler.removeCallbacksAndMessages(null)
        toolbarView?.let { runCatching { windowManager.removeView(it) } }
        tapPoints.forEach { runCatching { windowManager.removeView(it) } }
        tapPoints.clear()
        super.onDestroy()
    }
}

private class NeonTapPointView(
    context: Context,
    number: Int,
    startX: Int,
    startY: Int
) : FrameLayout(context) {

    val params = WindowManager.LayoutParams(
        148,
        148,
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = startX
        y = startY
    }

    private val ring = View(context).apply {
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#2200F0FF"))
            setStroke(8, Color.parseColor("#00F0FF"))
        }
    }

    private val center = TextView(context).apply {
        text = number.toString()
        textSize = 20f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#CC0F1219"))
            setStroke(4, Color.parseColor("#FFD700"))
        }
    }

    init {
        addView(ring, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(center, LayoutParams(96, 96, Gravity.CENTER))

        setOnTouchListener(object : OnTouchListener {
            private var ix = 0; private var iy = 0; private var tx = 0f; private var ty = 0f
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                return when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        ix = params.x; iy = params.y; tx = e.rawX; ty = e.rawY; true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = ix + (e.rawX - tx).toInt()
                        params.y = iy + (e.rawY - ty).toInt()
                        wm.updateViewLayout(this@NeonTapPointView, params)
                        true
                    }
                    else -> false
                }
            }
        })
    }

    fun pulse() {
        ring.animate()
            .scaleX(1.45f).scaleY(1.45f).alpha(0f)
            .setDuration(240)
            .withEndAction {
                ring.scaleX = 1f; ring.scaleY = 1f; ring.alpha = 1f
            }.start()
    }
}
