package com.skilllab.mlbb.overlay

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.TouchInteractionController
import android.os.Build
import android.view.Display
import android.view.MotionEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Receives the system's original touch interaction and immediately asks Android
 * to delegate that same physical gesture to the topmost eligible app window.
 * No synthetic gesture is created and no finger path is recorded or replayed.
 */
object FannyGestureBridge {
    @Volatile
    private var activeService: FannyGestureAccessibilityService? = null

    fun isConnected(): Boolean = activeService != null

    internal fun attach(service: FannyGestureAccessibilityService) {
        activeService = service
    }

    internal fun detach(service: FannyGestureAccessibilityService) {
        if (activeService === service) activeService = null
    }
}

/** Lightweight visual feedback for the F2 marker while Android delegates a touch. */
object F2OverlayFeedback {
    @Volatile
    private var listener: ((Boolean) -> Unit)? = null

    fun attach(onPressedChanged: (Boolean) -> Unit) {
        listener = onPressedChanged
    }

    fun setPressed(pressed: Boolean) {
        listener?.invoke(pressed)
    }

    fun detach() {
        listener = null
    }
}

class FannyGestureAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        FannyGestureBridge.attach(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerTouchDelegation()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No screen content, game state, or accessibility node tree is read.
    }

    override fun onInterrupt() {
        F2OverlayFeedback.setPressed(false)
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            unregisterTouchDelegation()
        }
        F2OverlayFeedback.setPressed(false)
        FannyGestureBridge.detach(this)
        super.onDestroy()
    }

    private fun isInsideF2Marker(x: Float, y: Float): Boolean {
        val prefs = getSharedPreferences("fanny_smart_trigger", MODE_PRIVATE)
        if (!prefs.getBoolean("visible", true) || prefs.getBoolean("move_mode", false)) return false
        val density = resources.displayMetrics.density
        val left = prefs.getInt("x", (260 * density).toInt()).toFloat()
        val top = prefs.getInt("y", (480 * density).toInt()).toFloat()
        val size = (prefs.getInt("size_dp", 58).coerceIn(44, 84) * density).toFloat()
        return x >= left && x <= left + size && y >= top && y <= top + size
    }

    @android.annotation.TargetApi(33)
    private fun registerTouchDelegation() {
        val controller = getTouchInteractionController(Display.DEFAULT_DISPLAY)
        controller.registerCallback(mainExecutor, object : TouchInteractionController.Callback {
            override fun onMotionEvent(event: MotionEvent) {
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    if (isInsideF2Marker(event.rawX, event.rawY)) {
                        F2OverlayFeedback.setPressed(true)
                    }
                    // Delegate the current original finger gesture. Because F2 is
                    // FLAG_NOT_TOUCHABLE in play mode, MLBB receives it underneath.
                    try {
                        controller.requestDelegating()
                    } catch (_: IllegalStateException) {
                        F2OverlayFeedback.setPressed(false)
                    }
                }
            }

            override fun onStateChanged(state: Int) {
                if (state == TouchInteractionController.STATE_CLEAR) {
                    F2OverlayFeedback.setPressed(false)
                }
            }
        })
    }

    @android.annotation.TargetApi(33)
    private fun unregisterTouchDelegation() {
        try {
            getTouchInteractionController(Display.DEFAULT_DISPLAY).unregisterAllCallbacks()
        } catch (_: Exception) {
        }
    }
}
