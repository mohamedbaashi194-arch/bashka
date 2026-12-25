package com.bashkastudio.autoclicker.model

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

enum class TapShape {
    CIRCLE,
    SQUARE
}

enum class ExecutionState {
    IDLE,
    RUNNING,
    PAUSED
}

data class TapPoint(
    val id: String = UUID.randomUUID().toString(),
    val index: Int,
    val xPx: Float,
    val yPx: Float,
    val shape: TapShape = TapShape.CIRCLE,
    val sizeDp: Float = 52f,
    val customIntervalMs: Long? = null,
    val tapDurationMs: Long = 45L
)

data class AutoClickerConfig(
    val globalIntervalMs: Long = 500L,
    val repeatCount: Int = 0,
    val sessionDurationSec: Long = 0L
)

object OverlayController {
    private val _points = MutableStateFlow<List<TapPoint>>(emptyList())
    val points: StateFlow<List<TapPoint>> = _points.asStateFlow()

    private val _config = MutableStateFlow(AutoClickerConfig())
    val config: StateFlow<AutoClickerConfig> = _config.asStateFlow()

    private val _executionState = MutableStateFlow(ExecutionState.IDLE)
    val executionState: StateFlow<ExecutionState> = _executionState.asStateFlow()

    private val _completedTaps = MutableStateFlow(0)
    val completedTaps: StateFlow<Int> = _completedTaps.asStateFlow()

    private val _overlayActive = MutableStateFlow(false)
    val overlayActive: StateFlow<Boolean> = _overlayActive.asStateFlow()

    private val _accessibilityConnected = MutableStateFlow(false)
    val accessibilityConnected: StateFlow<Boolean> = _accessibilityConnected.asStateFlow()

    fun setOverlayActive(active: Boolean) {
        _overlayActive.value = active
        if (!active) _executionState.value = ExecutionState.IDLE
    }

    fun setAccessibilityConnected(connected: Boolean) {
        _accessibilityConnected.value = connected
    }

    fun addPoint(xPx: Float, yPx: Float, shape: TapShape = TapShape.CIRCLE) {
        _points.update { current ->
            val nextIndex = current.size + 1
            current + TapPoint(index = nextIndex, xPx = xPx, yPx = yPx, shape = shape)
        }
    }

    fun updatePointPosition(id: String, xPx: Float, yPx: Float) {
        _points.update { list ->
            list.map { if (it.id == id) it.copy(xPx = xPx, yPx = yPx) else it }
        }
    }

    fun updatePoint(updated: TapPoint) {
        _points.update { list ->
            list.map { if (it.id == updated.id) updated else it }
        }
    }

    fun removePoint(id: String) {
        _points.update { list ->
            list.filterNot { it.id == id }
                .mapIndexed { i, p -> p.copy(index = i + 1) }
        }
    }

    fun toggleAllShapes() {
        _points.update { list ->
            list.map { p ->
                p.copy(shape = if (p.shape == TapShape.CIRCLE) TapShape.SQUARE else TapShape.CIRCLE)
            }
        }
    }

    fun updateConfig(transform: (AutoClickerConfig) -> AutoClickerConfig) {
        _config.update(transform)
    }

    fun setExecutionState(state: ExecutionState) {
        _executionState.value = state
    }

    fun incrementCompletedTaps() {
        _completedTaps.update { it + 1 }
    }

    fun resetTapCounter() {
        _completedTaps.value = 0
    }
}
