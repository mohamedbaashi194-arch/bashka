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
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Neon Edition overlay: vertical toolbar on the right edge
 * (play / add / shape / remove / settings / move) with glowing,
 * sparkling tap points.
 */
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
    private var squareShape = false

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

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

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
            x = dp(4)
            y = 0
        }

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(6), dp(10), dp(6), dp(10))
            elevation = dp(16).toFloat()
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E6050810"))
                cornerRadius = dp(22).toFloat()
                setStroke(dp(2), Color.parseColor("#00F0FF"))
            }
        }

        val btnPlay = makeNeonButton("▶", "#2979FF", "#00F0FF")
        val btnAdd = makeNeonButton("+", "#00E676", "#00FF88")
        val btnShape = makeNeonButton("↷", "#FF9100", "#FFB300")
        val btnRemove = makeNeonButton("−", "#FF1744", "#FF5252")
        val btnSettings = makeNeonButton("⚙", "#90A4AE", "#00F0FF")
        val btnMove = makeNeonButton("✥", "#ECEFF1", "#00F0FF")

        btnPlay.setOnClickListener {
            if (isPlaying) {
                isPlaying = false
                btnPlay.text = "▶"
                handler.removeCallbacksAndMessages(null)
            } else if (tapPoints.isNotEmpty()) {
                isPlaying = true
                btnPlay.text = "⏸"
                runSequence()
            } else {
                Toast.makeText(this, "Add a tap point first (+)", Toast.LENGTH_SHORT).show()
            }
        }

        btnAdd.setOnClickListener {
            val number = tapPoints.size + 1
            val metrics = resources.displayMetrics
            val pt = NeonTapPointView(
                this, number,
                metrics.widthPixels / 2 - dp(32) + (number * dp(18)),
                metrics.heightPixels / 2 - dp(32) + (number * dp(18)),
                squareShape
            )
            tapPoints.add(pt)
            windowManager.addView(pt, pt.params)
            pt.startSparkle()
        }

        // Orange curved arrow: switch tap points circle <-> square.
        btnShape.setOnClickListener {
            squareShape = !squareShape
            tapPoints.forEach { it.setShape(squareShape) }
            Toast.makeText(
                this,
                if (squareShape) "Tap point: SQUARE" else "Tap point: CIRCLE",
                Toast.LENGTH_SHORT
            ).show()
        }

        btnRemove.setOnClickListener {
            if (tapPoints.isNotEmpty()) {
                val last = tapPoints.removeAt(tapPoints.size - 1)
                last.stopSparkle()
                windowManager.removeView(last)
                // Renumber remaining points.
                tapPoints.forEachIndexed { i, pt -> pt.setNumber(i + 1) }
            }
        }

        // Gear: cycle the tap interval.
        btnSettings.setOnClickListener {
            intervalMs = when (intervalMs) {
                1000L -> 500L
                500L -> 250L
                250L -> 2000L
                else -> 1000L
            }
            Toast.makeText(this, "Interval: $intervalMs ms", Toast.LENGTH_SHORT).show()
        }

        // Move handle: drag the whole toolbar.
        btnMove.setOnTouchListener(object : View.OnTouchListener {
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

        listOf(btnPlay, btnAdd, btnShape, btnRemove, btnSettings, btnMove)
            .forEach { bar.addView(it) }
        toolbarView = bar
        windowManager.addView(bar, params)
    }

    private fun makeNeonButton(label: String, colorHex: String, glowHex: String): TextView =
        TextView(this).apply {
            text = label
            textSize = 26f
            setTextColor(Color.parseColor(colorHex))
            gravity = Gravity.CENTER
            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            setShadowLayer(18f, 0f, 0f, Color.parseColor(glowHex))
            layoutParams = LinearLayout.LayoutParams(dp(52), dp(52)).apply {
                setMargins(0, dp(4), 0, dp(4))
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
        tapPoints.forEach {
            it.stopSparkle()
            runCatching { windowManager.removeView(it) }
        }
        tapPoints.clear()
        super.onDestroy()
    }
}

/**
 * Neon glowing tap point: bright cyan ring with a soft glow, gold inner
 * ring, orange number, and a continuous sparkling pulse animation.
 */
private class NeonTapPointView(
    context: Context,
    number: Int,
    startX: Int,
    startY: Int,
    private var square: Boolean
) : FrameLayout(context) {

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    val params = WindowManager.LayoutParams(
        dp(72),
        dp(72),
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

    private val glowRing = View(context)
    private val ring = View(context)
    private val center = TextView(context)
    private var sparkling = false

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)

        glowRing.apply {
            setLayerType(LAYER_TYPE_SOFTWARE, null)
            background = ringDrawable("#3300F0FF", "#00F0FF", dp(3))
            elevation = dp(18).toFloat()
        }
        ring.apply {
            setLayerType(LAYER_TYPE_SOFTWARE, null)
            background = ringDrawable("#2600F0FF", "#00F0FF", dp(4))
        }
        center.apply {
            text = number.toString()
            textSize = 22f
            setTextColor(Color.parseColor("#FF9100"))
            gravity = Gravity.CENTER
            setLayerType(LAYER_TYPE_SOFTWARE, null)
            setShadowLayer(16f, 0f, 0f, Color.parseColor("#FFB300"))
            background = ringDrawable("#E60B0E14", "#FFD700", dp(3))
        }

        addView(glowRing, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(ring, LayoutParams(dp(60), dp(60), Gravity.CENTER))
        addView(center, LayoutParams(dp(44), dp(44), Gravity.CENTER))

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

    private fun ringDrawable(fill: String, stroke: String, strokeWidth: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = if (square) GradientDrawable.RECTANGLE else GradientDrawable.OVAL
            if (square) cornerRadius = dp(14).toFloat()
            setColor(Color.parseColor(fill))
            setStroke(strokeWidth, Color.parseColor(stroke))
        }

    fun setShape(squareShape: Boolean) {
        square = squareShape
        glowRing.background = ringDrawable("#3300F0FF", "#00F0FF", dp(3))
        ring.background = ringDrawable("#2600F0FF", "#00F0FF", dp(4))
        center.background = ringDrawable("#E60B0E14", "#FFD700", dp(3))
    }

    fun setNumber(number: Int) {
        center.text = number.toString()
    }

    /** Continuous sparkling glow: ring breathes in/out, center glitters. */
    fun startSparkle() {
        if (sparkling) return
        sparkling = true
        sparkleLoop()
    }

    fun stopSparkle() {
        sparkling = false
        glowRing.animate().cancel()
        ring.animate().cancel()
        center.animate().cancel()
    }

    private fun sparkleLoop() {
        if (!sparkling) return
        glowRing.animate()
            .scaleX(1.28f).scaleY(1.28f).alpha(0.25f)
            .setDuration(650)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .withEndAction {
                if (!sparkling) return@withEndAction
                glowRing.scaleX = 0.92f; glowRing.scaleY = 0.92f; glowRing.alpha = 1f
                sparkleLoop()
            }.start()
        center.animate()
            .scaleX(1.12f).scaleY(1.12f)
            .setDuration(650)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .withEndAction {
                if (!sparkling) return@withEndAction
                center.animate().scaleX(1f).scaleY(1f).setDuration(650).start()
            }.start()
    }

    /** Strong flash when this point actually taps. */
    fun pulse() {
        ring.animate()
            .scaleX(1.5f).scaleY(1.5f).alpha(0f)
            .setDuration(260)
            .withEndAction {
                ring.scaleX = 1f; ring.scaleY = 1f; ring.alpha = 1f
            }.start()
    }
}
