package com.bashkastudio.autoclicker.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import com.bashkastudio.autoclicker.model.OverlayController

/**
 * Dispatches the user-configured tap gestures. The user enables this
 * service manually in Android Settings; it only taps the points the
 * user placed with the floating panel, while the session is RUNNING.
 */
class BashkaAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        OverlayController.setAccessibilityConnected(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No event handling needed: gestures are dispatched on demand.
    }

    override fun onInterrupt() {
        // Nothing to interrupt.
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        clearInstance()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        clearInstance()
        super.onDestroy()
    }

    private fun clearInstance() {
        if (instance === this) {
            instance = null
            OverlayController.setAccessibilityConnected(false)
        }
    }

    /** Dispatch a single tap at ([xPx], [yPx]) in screen coordinates. */
    fun dispatchTap(xPx: Float, yPx: Float, durationMs: Long): Boolean {
        val path = Path().apply { moveTo(xPx, yPx) }
        val stroke = GestureDescription.StrokeDescription(
            path,
            0L,
            durationMs.coerceAtLeast(1L)
        )
        val gesture = GestureDescription.Builder()
            .addStroke(stroke)
            .build()
        return dispatchGesture(gesture, null, null)
    }

    companion object {
        @Volatile
        var instance: BashkaAccessibilityService? = null
            private set
    }
}
