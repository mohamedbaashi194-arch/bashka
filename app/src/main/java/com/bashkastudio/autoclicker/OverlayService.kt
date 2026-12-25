package com.bashkastudio.autoclicker

import android.app.AlertDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import kotlin.math.abs
import kotlin.random.Random

/**
 * Neon Edition overlay.
 * Toolbar (right edge): play / add tap / add swipe / remove / settings / move.
 * Tap points are neon glowing + sparkling, and become touch-through while
 * playing so the tap reaches the app underneath.
 */
class OverlayService : Service() {

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val PREFS = "bashka_autoclicker"
    }

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: SharedPreferences
    private var toolbarView: LinearLayout? = null
    private var btnPlay: TextView? = null
    private val toolbarButtons = mutableListOf<TextView>()

    private class ActionItem(val point: NeonTapPointView, val endPoint: NeonTapPointView? = null)
    private val actions = mutableListOf<ActionItem>()

    private val handler = Handler(Looper.getMainLooper())
    private var isPlaying = false

    // Settings (persisted)
    private var intervalMs = 1000L
    private var stopMode = 0 // 0 indefinite, 1 time, 2 cycles
    private var stopTimeSec = 300L
    private var stopCycles = 1
    private var antiDetection = true
    private var targetSizeDp = 72
    private var barScale = 1.0f
    private var swipeDurationMs = 500L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        loadSettings()
    }

    private fun loadSettings() {
        intervalMs = prefs.getLong("intervalMs", 1000L)
        stopMode = prefs.getInt("stopMode", 0)
        stopTimeSec = prefs.getLong("stopTimeSec", 300L)
        stopCycles = prefs.getInt("stopCycles", 1)
        antiDetection = prefs.getBoolean("antiDetection", true)
        targetSizeDp = prefs.getInt("targetSizeDp", 72)
        barScale = prefs.getFloat("barScale", 1.0f)
        swipeDurationMs = prefs.getLong("swipeDurationMs", 500L)
    }

    private fun saveSettings() {
        prefs.edit()
            .putLong("intervalMs", intervalMs)
            .putInt("stopMode", stopMode)
            .putLong("stopTimeSec", stopTimeSec)
            .putInt("stopCycles", stopCycles)
            .putBoolean("antiDetection", antiDetection)
            .putInt("targetSizeDp", targetSizeDp)
            .putFloat("barScale", barScale)
            .putLong("swipeDurationMs", swipeDurationMs)
            .apply()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                startForegroundWithNotification()
                loadSettings()
                showToolbar()
            }
            ACTION_STOP -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startForegroundWithNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel("bashka_overlay", "Bashka Auto Clicker", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification = NotificationCompat.Builder(this, "bashka_overlay")
            .setContentTitle("Bashka Studio Auto Clicker")
            .setContentText("Floating neon panel is active")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1001, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1001, notification)
        }
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    // ------------------------------------------------------------- toolbar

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
            x = dp(4); y = 0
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
        val play = makeNeonButton("▶", "#2979FF", "#00F0FF")
        btnPlay = play
        val btnAdd = makeNeonButton("+", "#00E676", "#00FF88")
        val btnSwipe = makeNeonButton("↷", "#FF9100", "#FFB300")
        val btnRemove = makeNeonButton("−", "#FF1744", "#FF5252")
        val btnSettings = makeNeonButton("⚙", "#90A4AE", "#00F0FF")
        val btnMove = makeNeonButton("✥", "#ECEFF1", "#00F0FF")
        toolbarButtons.clear()
        toolbarButtons.addAll(listOf(play, btnAdd, btnSwipe, btnRemove, btnSettings, btnMove))

        play.setOnClickListener { if (isPlaying) stopPlaying() else startPlaying() }
        btnAdd.setOnClickListener { addTapPoint() }
        btnSwipe.setOnClickListener { addSwipePoint() }
        btnRemove.setOnClickListener { removeLast() }
        btnSettings.setOnClickListener { showSettingsDialog() }
        btnMove.setOnTouchListener(dragListener(params, bar, invertX = true))

        toolbarButtons.forEach { bar.addView(it) }
        toolbarView = bar
        windowManager.addView(bar, params)
    }

    private fun makeNeonButton(label: String, colorHex: String, glowHex: String): TextView =
        TextView(this).apply {
            text = label
            textSize = 26f * barScale
            setTextColor(Color.parseColor(colorHex))
            gravity = Gravity.CENTER
            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            setShadowLayer(18f, 0f, 0f, Color.parseColor(glowHex))
            layoutParams = LinearLayout.LayoutParams(dp((52 * barScale).toInt()), dp((52 * barScale).toInt())).apply {
                setMargins(0, dp(4), 0, dp(4))
            }
        }

    private fun applyBarScale() {
        toolbarButtons.forEach {
            it.textSize = 26f * barScale
            it.layoutParams = LinearLayout.LayoutParams(dp((52 * barScale).toInt()), dp((52 * barScale).toInt())).apply {
                setMargins(0, dp(4), 0, dp(4))
            }
        }
        toolbarView?.requestLayout()
    }

    private fun dragListener(
        params: WindowManager.LayoutParams,
        view: View,
        invertX: Boolean
    ): View.OnTouchListener = object : View.OnTouchListener {
        private var startX = 0; private var startY = 0
        private var touchX = 0f; private var touchY = 0f
        override fun onTouch(v: View, e: MotionEvent): Boolean = when (e.action) {
            MotionEvent.ACTION_DOWN -> {
                startX = params.x; startY = params.y; touchX = e.rawX; touchY = e.rawY; true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = (e.rawX - touchX).toInt()
                params.x = if (invertX) startX - dx else startX + dx
                params.y = startY + (e.rawY - touchY).toInt()
                windowManager.updateViewLayout(view, params)
                true
            }
            else -> false
        }
    }

    // -------------------------------------------------------------- points

    private fun newPoint(number: Int, x: Int, y: Int, label: String): NeonTapPointView {
        val pt = NeonTapPointView(this, label, x, y, targetSizeDp)
        pt.onTap = { showTargetDelayDialog(pt) }
        windowManager.addView(pt, pt.params)
        pt.startSparkle()
        return pt
    }

    private fun addTapPoint() {
        val m = resources.displayMetrics
        val n = actions.size + 1
        val pt = newPoint(n, m.widthPixels / 2 - dp(targetSizeDp / 2) + n * dp(16),
            m.heightPixels / 2 - dp(targetSizeDp / 2) + n * dp(16), n.toString())
        actions.add(ActionItem(pt))
    }

    private fun addSwipePoint() {
        val m = resources.displayMetrics
        val n = actions.size + 1
        val start = newPoint(n, m.widthPixels / 3, m.heightPixels / 2, n.toString())
        val end = newPoint(n, m.widthPixels * 2 / 3, m.heightPixels / 2, "➤")
        actions.add(ActionItem(start, end))
        Toast.makeText(this, "Swipe $n: drag start and end points", Toast.LENGTH_SHORT).show()
    }

    private fun removeLast() {
        if (actions.isEmpty()) return
        val last = actions.removeAt(actions.size - 1)
        listOfNotNull(last.point, last.endPoint).forEach {
            it.stopSparkle()
            runCatching { windowManager.removeView(it) }
        }
        renumber()
    }

    private fun renumber() {
        actions.forEachIndexed { i, a -> a.point.setNumber((i + 1).toString()) }
    }

    private fun setPointsTouchThrough(through: Boolean) {
        actions.forEach { a ->
            listOfNotNull(a.point, a.endPoint).forEach { pt ->
                pt.params.flags = if (through) {
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                } else {
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                }
                runCatching { windowManager.updateViewLayout(pt, pt.params) }
            }
        }
    }

    // ------------------------------------------------------------- playing

    private fun startPlaying() {
        if (actions.isEmpty()) {
            Toast.makeText(this, "Add a tap point first (+)", Toast.LENGTH_SHORT).show()
            return
        }
        if (ClickAccessibilityService.instance == null) {
            Toast.makeText(
                this,
                "Accessibility is OFF. Enable Bashka Studio Auto Clicker in Settings > Accessibility",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        isPlaying = true
        btnPlay?.text = "⏸"
        setPointsTouchThrough(true)
        runSequence()
    }

    private fun stopPlaying() {
        isPlaying = false
        btnPlay?.text = "▶"
        handler.removeCallbacksAndMessages(null)
        setPointsTouchThrough(false)
    }

    private fun runSequence() {
        var idx = 0
        var cycles = 0
        val startTime = System.currentTimeMillis()
        val task = object : Runnable {
            override fun run() {
                if (!isPlaying || actions.isEmpty()) return
                if (stopMode == 1 && System.currentTimeMillis() - startTime >= stopTimeSec * 1000) {
                    stopPlaying(); return
                }
                if (stopMode == 2 && cycles >= stopCycles) {
                    stopPlaying(); return
                }
                val action = actions[idx % actions.size]
                val svc = ClickAccessibilityService.instance
                if (svc == null) {
                    Toast.makeText(this@OverlayService, "Accessibility service disconnected", Toast.LENGTH_LONG).show()
                    stopPlaying(); return
                }
                val jitter = if (antiDetection) Random.nextInt(-6, 7).toFloat() else 0f
                val sx = action.point.params.x + action.point.width / 2f + jitter
                val sy = action.point.params.y + action.point.height / 2f + jitter
                action.point.pulse()
                if (action.endPoint != null) {
                    val ex = action.endPoint.params.x + action.endPoint.width / 2f + jitter
                    val ey = action.endPoint.params.y + action.endPoint.height / 2f + jitter
                    svc.dispatchSwipeAt(sx, sy, ex, ey, swipeDurationMs)
                } else {
                    svc.dispatchTapAt(sx, sy)
                }
                idx++
                if (idx % actions.size == 0) cycles++
                var delay = action.point.delayMs ?: intervalMs
                if (antiDetection) delay = (delay * Random.nextDouble(0.85, 1.15)).toLong()
                handler.postDelayed(this, delay.coerceAtLeast(40L))
            }
        }
        handler.post(task)
    }

    // -------------------------------------------------------------- dialogs

    private fun showDialog(dialog: AlertDialog) {
        dialog.window?.setType(overlayType())
        dialog.show()
    }

    private fun label(text: String, size: Float = 15f, color: String = "#FFFFFF"): TextView =
        TextView(this).apply {
            this.text = text; textSize = size; setTextColor(Color.parseColor(color))
            setPadding(0, dp(10), 0, dp(4))
        }

    private fun numberInput(value: String): EditText = EditText(this).apply {
        setText(value)
        inputType = InputType.TYPE_CLASS_NUMBER
        setTextColor(Color.WHITE)
    }

    private fun showTargetDelayDialog(point: NeonTapPointView) {
        if (isPlaying) return
        val input = numberInput((point.delayMs ?: 100L).toString())
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
            addView(label("The delay time before performing the next action (milliseconds)"))
            addView(input)
        }
        val dialog = AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Target ${point.numberLabel}")
            .setView(layout)
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("OK") { _, _ ->
                val v = input.text.toString().toLongOrNull()
                point.delayMs = v?.coerceAtLeast(40L)
                Toast.makeText(this, "Delay: ${point.delayMs} ms", Toast.LENGTH_SHORT).show()
            }
            .create()
        showDialog(dialog)
    }

    private fun showSettingsDialog() {
        loadSettings()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }
        root.addView(label("Click interval", 18f, "#00F0FF"))
        root.addView(label("The interval time between each click (milliseconds). Below 40 ms can freeze your device.", 13f, "#FFB300"))
        val intervalInput = numberInput(intervalMs.toString())
        root.addView(intervalInput)

        root.addView(label("Swipe duration (milliseconds)", 15f, "#00F0FF"))
        val swipeInput = numberInput(swipeDurationMs.toString())
        root.addView(swipeInput)

        root.addView(label("Stop after", 18f, "#00F0FF"))
        val radioGroup = RadioGroup(this)
        val rbIndefinite = RadioButton(this).apply { text = "Run indefinitely"; setTextColor(Color.WHITE) }
        val rbTime = RadioButton(this).apply { text = "Amount of time (seconds)"; setTextColor(Color.WHITE) }
        val rbCycles = RadioButton(this).apply { text = "Number of cycles"; setTextColor(Color.WHITE) }
        radioGroup.addView(rbIndefinite); radioGroup.addView(rbTime); radioGroup.addView(rbCycles)
        when (stopMode) { 1 -> rbTime.isChecked = true; 2 -> rbCycles.isChecked = true; else -> rbIndefinite.isChecked = true }
        root.addView(radioGroup)
        val stopTimeInput = numberInput(stopTimeSec.toString())
        val stopCyclesInput = numberInput(stopCycles.toString())
        root.addView(label("Time (seconds)", 13f, "#8B949E")); root.addView(stopTimeInput)
        root.addView(label("Cycles", 13f, "#8B949E")); root.addView(stopCyclesInput)

        val antiCheck = CheckBox(this).apply {
            text = "Anti-detection (random timing & position)"
            setTextColor(Color.WHITE); isChecked = antiDetection
        }
        root.addView(antiCheck)

        root.addView(label("Target size", 15f, "#00F0FF"))
        val targetSeek = SeekBar(this).apply { max = 80; progress = (targetSizeDp - 40).coerceIn(0, 80) }
        root.addView(targetSeek)
        root.addView(label("Control bar size", 15f, "#00F0FF"))
        val barSeek = SeekBar(this).apply { max = 100; progress = ((barScale - 0.6f) * 100).toInt().coerceIn(0, 100) }
        root.addView(barSeek)

        root.addView(label("Manage configurations", 18f, "#00F0FF"))
        val configName = EditText(this).apply {
            hint = "Configuration name"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
        }
        root.addView(configName)
        val configList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(configList)
        fun refreshConfigs() {
            configList.removeAllViews()
            val names = prefs.getStringSet("configNames", emptySet()) ?: emptySet()
            names.sorted().forEach { name ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                row.addView(TextView(this).apply {
                    text = name; setTextColor(Color.WHITE); textSize = 15f
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
                row.addView(Button(this).apply {
                    text = "▶ Load"
                    setOnClickListener { loadConfiguration(name) }
                })
                row.addView(Button(this).apply {
                    text = "🗑"
                    setOnClickListener {
                        val set = (prefs.getStringSet("configNames", emptySet()) ?: emptySet()).toMutableSet()
                        set.remove(name)
                        prefs.edit().putStringSet("configNames", set).remove("config_$name").apply()
                        refreshConfigs()
                    }
                })
                configList.addView(row)
            }
        }
        refreshConfigs()
        root.addView(Button(this).apply {
            text = "Save current configuration"
            setOnClickListener {
                val name = configName.text.toString().trim()
                if (name.isEmpty()) {
                    Toast.makeText(this@OverlayService, "Enter a name first", Toast.LENGTH_SHORT).show()
                } else {
                    saveConfiguration(name)
                    refreshConfigs()
                    Toast.makeText(this@OverlayService, "Saved: $name", Toast.LENGTH_SHORT).show()
                }
            }
        })

        val scroll = ScrollView(this).apply { addView(root) }
        val dialog = AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Bashka Studio Settings")
            .setView(scroll)
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("SAVE") { _, _ ->
                intervalMs = (intervalInput.text.toString().toLongOrNull() ?: 1000L).coerceAtLeast(40L)
                swipeDurationMs = (swipeInput.text.toString().toLongOrNull() ?: 500L).coerceAtLeast(40L)
                stopMode = when {
                    rbTime.isChecked -> 1
                    rbCycles.isChecked -> 2
                    else -> 0
                }
                stopTimeSec = stopTimeInput.text.toString().toLongOrNull() ?: 300L
                stopCycles = stopCyclesInput.text.toString().toIntOrNull() ?: 1
                antiDetection = antiCheck.isChecked
                targetSizeDp = 40 + targetSeek.progress
                barScale = 0.6f + barSeek.progress / 100f
                saveSettings()
                applyBarScale()
                actions.forEach { a ->
                    listOfNotNull(a.point, a.endPoint).forEach { it.setSizeDp(targetSizeDp) }
                }
                Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show()
            }
            .create()
        showDialog(dialog)
    }

    // --------------------------------------------------------- configurations

    private fun saveConfiguration(name: String) {
        val sb = StringBuilder()
        sb.append("$intervalMs;$stopMode;$stopTimeSec;$stopCycles;$antiDetection;$swipeDurationMs\n")
        actions.forEach { a ->
            sb.append("${a.point.params.x},${a.point.params.y},${a.point.delayMs ?: -1}")
            if (a.endPoint != null) sb.append(",${a.endPoint.params.x},${a.endPoint.params.y}")
            sb.append("\n")
        }
        val set = (prefs.getStringSet("configNames", emptySet()) ?: emptySet()).toMutableSet()
        set.add(name)
        prefs.edit().putStringSet("configNames", set).putString("config_$name", sb.toString()).apply()
    }

    private fun loadConfiguration(name: String) {
        val data = prefs.getString("config_$name", null) ?: return
        stopPlaying()
        actions.forEach { a ->
            listOfNotNull(a.point, a.endPoint).forEach {
                it.stopSparkle(); runCatching { windowManager.removeView(it) }
            }
        }
        actions.clear()
        val lines = data.lines().filter { it.isNotBlank() }
        if (lines.isNotEmpty()) {
            val head = lines[0].split(";")
            if (head.size >= 6) {
                intervalMs = head[0].toLongOrNull() ?: intervalMs
                stopMode = head[1].toIntOrNull() ?: 0
                stopTimeSec = head[2].toLongOrNull() ?: stopTimeSec
                stopCycles = head[3].toIntOrNull() ?: 1
                antiDetection = head[4].toBoolean()
                swipeDurationMs = head[5].toLongOrNull() ?: swipeDurationMs
                saveSettings()
            }
            lines.drop(1).forEachIndexed { i, line ->
                val p = line.split(",").mapNotNull { it.toIntOrNull() }
                if (p.size >= 3) {
                    val pt = newPoint(i + 1, p[0], p[1], (i + 1).toString())
                    if (p[2] >= 0) pt.delayMs = p[2].toLong()
                    val end = if (p.size >= 5) newPoint(i + 1, p[3], p[4], "➤") else null
                    actions.add(ActionItem(pt, end))
                }
            }
        }
        Toast.makeText(this, "Loaded: $name", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        isPlaying = false
        handler.removeCallbacksAndMessages(null)
        toolbarView?.let { runCatching { windowManager.removeView(it) } }
        actions.forEach { a ->
            listOfNotNull(a.point, a.endPoint).forEach {
                it.stopSparkle(); runCatching { windowManager.removeView(it) }
            }
        }
        actions.clear()
        super.onDestroy()
    }
}

/** Neon glowing, sparkling tap point. Tap it (without dragging) to set its delay. */
private class NeonTapPointView(
    context: Context,
    label: String,
    startX: Int,
    startY: Int,
    private var sizeDp: Int
) : FrameLayout(context) {

    var delayMs: Long? = null
    var numberLabel: String = label
    var onTap: (() -> Unit)? = null

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    val params = WindowManager.LayoutParams(
        dp(sizeDp), dp(sizeDp),
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = startX; y = startY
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
            text = label
            textSize = 22f
            setTextColor(Color.parseColor("#FF9100"))
            gravity = Gravity.CENTER
            setLayerType(LAYER_TYPE_SOFTWARE, null)
            setShadowLayer(16f, 0f, 0f, Color.parseColor("#FFB300"))
            background = ringDrawable("#E60B0E14", "#FFD700", dp(3))
        }
        addView(glowRing, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(ring, LayoutParams(dp(sizeDp - 12), dp(sizeDp - 12), Gravity.CENTER))
        addView(center, LayoutParams(dp(sizeDp - 28), dp(sizeDp - 28), Gravity.CENTER))

        setOnTouchListener(object : OnTouchListener {
            private var ix = 0; private var iy = 0
            private var tx = 0f; private var ty = 0f
            private var downTime = 0L
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                return when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        ix = params.x; iy = params.y; tx = e.rawX; ty = e.rawY
                        downTime = System.currentTimeMillis(); true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = ix + (e.rawX - tx).toInt()
                        params.y = iy + (e.rawY - ty).toInt()
                        wm.updateViewLayout(this@NeonTapPointView, params)
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        val moved = abs(e.rawX - tx) + abs(e.rawY - ty)
                        if (moved < dp(12) && System.currentTimeMillis() - downTime < 350) {
                            onTap?.invoke()
                        }
                        true
                    }
                    else -> false
                }
            }
        })
    }

    private fun ringDrawable(fill: String, stroke: String, strokeWidth: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor(fill))
            setStroke(strokeWidth, Color.parseColor(stroke))
        }

    fun setNumber(label: String) {
        numberLabel = label
        center.text = label
    }

    fun setSizeDp(newSizeDp: Int) {
        sizeDp = newSizeDp
        params.width = dp(sizeDp); params.height = dp(sizeDp)
        ring.layoutParams = LayoutParams(dp(sizeDp - 12), dp(sizeDp - 12), Gravity.CENTER)
        center.layoutParams = LayoutParams(dp(sizeDp - 28), dp(sizeDp - 28), Gravity.CENTER)
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        runCatching { wm.updateViewLayout(this, params) }
        requestLayout()
    }

    fun startSparkle() {
        if (sparkling) return
        sparkling = true
        sparkleLoop()
    }

    fun stopSparkle() {
        sparkling = false
        glowRing.animate().cancel(); ring.animate().cancel(); center.animate().cancel()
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
            .scaleX(1.12f).scaleY(1.12f).setDuration(650)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .withEndAction {
                if (!sparkling) return@withEndAction
                center.animate().scaleX(1f).scaleY(1f).setDuration(650).start()
            }.start()
    }

    fun pulse() {
        ring.animate()
            .scaleX(1.5f).scaleY(1.5f).alpha(0f).setDuration(260)
            .withEndAction { ring.scaleX = 1f; ring.scaleY = 1f; ring.alpha = 1f }
            .start()
    }
}
