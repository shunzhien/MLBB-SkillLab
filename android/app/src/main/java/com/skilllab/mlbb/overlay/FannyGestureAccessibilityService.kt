package com.skilllab.mlbb.overlay

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.PointF
import android.os.Handler
import android.view.accessibility.AccessibilityEvent

/**
 * Replays only the touch path explicitly drawn by the user on the F2 overlay.
 * It does not inspect MLBB's screen, select targets, or generate autonomous actions.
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

    fun dispatch(
        points: List<PointF>,
        durationMs: Long,
        onResult: (Boolean) -> Unit
    ) {
        val service = activeService
        if (service == null) {
            onResult(false)
            return
        }
        service.dispatchRecordedGesture(points, durationMs, onResult)
    }
}

class FannyGestureAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        FannyGestureBridge.attach(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No screen content or game state is read.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        FannyGestureBridge.detach(this)
        super.onDestroy()
    }

    internal fun dispatchRecordedGesture(
        points: List<PointF>,
        durationMs: Long,
        onResult: (Boolean) -> Unit
    ) {
        if (points.isEmpty()) {
            onResult(false)
            return
        }

        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            if (points.size == 1) {
                // A tiny sub-pixel path keeps a tap represented as a valid stroke.
                lineTo(points.first().x + 0.01f, points.first().y + 0.01f)
            } else {
                points.drop(1).forEach { point -> lineTo(point.x, point.y) }
            }
        }

        val stroke = GestureDescription.StrokeDescription(
            path,
            0L,
            durationMs.coerceIn(60L, 2500L)
        )
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        val accepted = dispatchGesture(
            gesture,
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    onResult(true)
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    onResult(false)
                }
            },
            Handler(mainLooper)
        )
        if (!accepted) onResult(false)
    }
}
