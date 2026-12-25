package com.bashkastudio.autoclicker.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.bashkastudio.autoclicker.MainActivity
import com.bashkastudio.autoclicker.model.ExecutionState
import com.bashkastudio.autoclicker.model.OverlayController
import com.bashkastudio.autoclicker.model.TapPoint
import com.bashkastudio.autoclicker.model.TapShape
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Floating black-and-gold control panel plus draggable numbered tap
 * markers, drawn above other apps with WindowManager overlays.
 */
class FloatingOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var panelView: LinearLayout? = null
    private var startPauseButton: Button? = null
    private val markerViews = mutableMapOf<String, TextView>()

    private val serviceJob = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Main + serviceJob)
    private var executionJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopEverything()
            return START_NOT_STICKY
        }

        startForegroundWithNotification()

        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(
                this,
                "Overlay permission is required first.",
                Toast.LENGTH_LONG
            ).show()
            stopEverything()
            return START_NOT_STICKY
        }

        if (panelView == null) {
            showPanel()
            OverlayController.points.value.forEach { addMarker(it) }
            OverlayController.setOverlayActive(true)
            startExecutionLoop()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        executionJob?.cancel()
        serviceJob.cancel()
        removeAllViews()
        OverlayController.setOverlayActive(false)
        OverlayController.setExecutionState(ExecutionState.IDLE)
        super.onDestroy()
    }

    // ---------------------------------------------------------------- panel

    private fun showPanel() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#17171F"))
                setStroke(dp(1), Color.parseColor("#C9A227"))
                cornerRadius = dp(12).toFloat()
            }
            setPadding(dp(6), dp(6), dp(6), dp(6))
        }

        panel.addView(panelButton("+ Point") {
            val metrics = resources.displayMetrics
            OverlayController.addPoint(
                xPx = metrics.widthPixels / 2f,
                yPx = metrics.heightPixels / 2f
            )
            OverlayController.points.value.lastOrNull()?.let { addMarker(it) }
        })

        panel.addView(panelButton("Shape") {
            OverlayController.toggleAllShapes()
            rebuildMarkers()
        })

        startPauseButton = panelButton("Start") {
            when (OverlayController.executionState.value) {
                ExecutionState.RUNNING -> {
                    OverlayController.setExecutionState(ExecutionState.PAUSED)
                    startPauseButton?.text = "Resume"
                }
                else -> {
                    if (BashkaAccessibilityService.instance == null) {
                        Toast.makeText(
                            this,
                            "Enable the Bashka Accessibility Service first.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else if (OverlayController.points.value.isEmpty()) {
                        Toast.makeText(
                            this,
                            "Add at least one tap point first.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        OverlayController.setExecutionState(ExecutionState.RUNNING)
                        startPauseButton?.text = "Pause"
                    }
                }
            }
        }
        panel.addView(startPauseButton)

        panel.addView(panelButton("✕") { stopEverything() })

        val params = overlayParams(
            width = WindowManager.LayoutParams.WRAP_CONTENT,
            height = WindowManager.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(48)
        }
        windowManager.addView(panel, params)
        panelView = panel
    }

    private fun panelButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            setTextColor(Color.parseColor("#FFD54F"))
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { onClick() }
        }
    }

    // -------------------------------------------------------------- markers

    private fun addMarker(point: TapPoint) {
        if (markerViews.containsKey(point.id)) return
        val sizePx = dp(point.sizeDp.toInt())
        val marker = TextView(this).apply {
            text = point.index.toString()
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            textSize = 16f
            background = markerBackground(point.shape)
        }
        val params = overlayParams(width = sizePx, height = sizePx).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (point.xPx - sizePx / 2f).toInt()
            y = (point.yPx - sizePx / 2f).toInt()
        }
        marker.setOnTouchListener(DragListener(point.id, params))
        windowManager.addView(marker, params)
        markerViews[point.id] = marker
    }

    private fun rebuildMarkers() {
        markerViews.values.forEach { view ->
            runCatching { windowManager.removeView(view) }
        }
        markerViews.clear()
        OverlayController.points.value.forEach { addMarker(it) }
    }

    private fun markerBackground(shape: TapShape): GradientDrawable {
        return GradientDrawable().apply {
            this.shape = if (shape == TapShape.CIRCLE) {
                GradientDrawable.OVAL
            } else {
                GradientDrawable.RECTANGLE
            }
            setColor(Color.argb(140, 211, 47, 47))
            setStroke(dp(2), Color.parseColor("#FFD54F"))
            if (shape == TapShape.SQUARE) cornerRadius = dp(8).toFloat()
        }
    }

    private inner class DragListener(
        private val pointId: String,
        private val params: WindowManager.LayoutParams
    ) : View.OnTouchListener {
        private var startX = 0
        private var startY = 0
        private var touchX = 0f
        private var touchY = 0f

        override fun onTouch(view: View, event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - touchX).toInt()
                    params.y = startY + (event.rawY - touchY).toInt()
                    windowManager.updateViewLayout(view, params)
                    OverlayController.updatePointPosition(
                        id = pointId,
                        xPx = params.x + view.width / 2f,
                        yPx = params.y + view.height / 2f
                    )
                    return true
                }
            }
            return false
        }
    }

    // ------------------------------------------------------------ execution

    private fun startExecutionLoop() {
        if (executionJob?.isActive == true) return
        executionJob = scope.launch {
            var cyclesDone = 0
            var sessionStartMs = 0L
            while (isActive) {
                val state = OverlayController.executionState.value
                val service = BashkaAccessibilityService.instance
                val points = OverlayController.points.value
                val config = OverlayController.config.value

                if (state != ExecutionState.RUNNING || service == null || points.isEmpty()) {
                    if (state != ExecutionState.RUNNING) {
                        cyclesDone = 0
                        sessionStartMs = 0L
                    }
                    delay(200L)
                    continue
                }

                if (sessionStartMs == 0L) sessionStartMs = System.currentTimeMillis()

                val durationLimitMs = config.sessionDurationSec * 1000L
                if (durationLimitMs > 0 &&
                    System.currentTimeMillis() - sessionStartMs >= durationLimitMs
                ) {
                    finishSession()
                    continue
                }

                for (point in points) {
                    if (OverlayController.executionState.value != ExecutionState.RUNNING) break
                    val dispatched = service.dispatchTap(
                        xPx = point.xPx,
                        yPx = point.yPx,
                        durationMs = point.tapDurationMs
                    )
                    if (dispatched) OverlayController.incrementCompletedTaps()
                    delay(point.customIntervalMs ?: config.globalIntervalMs)
                }

                cyclesDone++
                if (config.repeatCount > 0 && cyclesDone >= config.repeatCount) {
                    finishSession()
                }
            }
        }
    }

    private fun finishSession() {
        OverlayController.setExecutionState(ExecutionState.IDLE)
        startPauseButton?.text = "Start"
    }

    // -------------------------------------------------------------- helpers

    private fun stopEverything() {
        OverlayController.setExecutionState(ExecutionState.IDLE)
        removeAllViews()
        OverlayController.setOverlayActive(false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun removeAllViews() {
        markerViews.values.forEach { view ->
            runCatching { windowManager.removeView(view) }
        }
        markerViews.clear()
        panelView?.let { view -> runCatching { windowManager.removeView(view) } }
        panelView = null
        startPauseButton = null
    }

    private fun overlayParams(
        width: Int,
        height: Int
    ): WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        return WindowManager.LayoutParams(
            width,
            height,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
    }

    private fun startForegroundWithNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Bashka Studio Auto Clicker",
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Bashka Studio Auto Clicker")
            .setContentText("Floating panel is active. Tap to open the dashboard.")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        const val ACTION_STOP = "com.bashkastudio.autoclicker.action.STOP_OVERLAY"
        private const val CHANNEL_ID = "bashka_overlay"
        private const val NOTIFICATION_ID = 1001
    }
}
