package com.skilllab.mlbb.overlay

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.PointF
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Forwards only the touch stream the user manually performs on the F2 overlay.
 * Each short segment continues the same accessibility stroke while the finger is held.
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

    fun forwardTouch(action: Int, x: Float, y: Float): Boolean {
        val service = activeService ?: return false
        service.forwardTouch(action, x, y)
        return true
    }
}

class FannyGestureAccessibilityService : AccessibilityService() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingPoints = ArrayList<PointF>()
    private var activeStroke: GestureDescription.StrokeDescription? = null
    private var lastForwardedPoint: PointF? = null
    private var dispatchInFlight = false
    private var fingerDown = false
    private var releaseQueued = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        FannyGestureBridge.attach(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No screen content, game state, or accessibility node tree is read.
    }

    override fun onInterrupt() {
        resetTouchStream()
    }

    override fun onDestroy() {
        resetTouchStream()
        FannyGestureBridge.detach(this)
        super.onDestroy()
    }

    internal fun forwardTouch(action: Int, x: Float, y: Float) {
        val task = Runnable { handleTouch(action, x, y) }
        if (Looper.myLooper() == mainLooper) {
            task.run()
        } else {
            mainHandler.post(task)
        }
    }

    private fun handleTouch(action: Int, x: Float, y: Float) {
        when (action) {
            MotionEvent.ACTION_DOWN -> {
                resetTouchStream()
                fingerDown = true
                pendingPoints.add(PointF(x, y))
                dispatchNextSegment()
            }
            MotionEvent.ACTION_MOVE -> {
                if (!fingerDown || releaseQueued) return
                enqueuePoint(x, y)
                dispatchNextSegment()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (!fingerDown) return
                enqueuePoint(x, y)
                fingerDown = false
                releaseQueued = true
                dispatchNextSegment()
            }
        }
    }

    private fun enqueuePoint(x: Float, y: Float) {
        val last = pendingPoints.lastOrNull() ?: lastForwardedPoint
        if (last == null || kotlin.math.abs(last.x - x) > 0.35f || kotlin.math.abs(last.y - y) > 0.35f) {
            if (pendingPoints.size < 180) {
                pendingPoints.add(PointF(x, y))
            } else {
                pendingPoints[pendingPoints.lastIndex] = PointF(x, y)
            }
        }
    }

    /**
     * Send one very short segment. A willContinue stroke keeps the synthetic pointer
     * down; the next segment continues it from the exact previous endpoint.
     */
    private fun dispatchNextSegment() {
        if (dispatchInFlight) return
        if (activeStroke == null && pendingPoints.isEmpty()) return
        if (activeStroke != null && pendingPoints.isEmpty() && !releaseQueued) return

        val points = pendingPoints.toList()
        pendingPoints.clear()
        val start = lastForwardedPoint ?: points.firstOrNull() ?: return
        val path = Path().apply {
            moveTo(start.x, start.y)
            val firstNewPoint = if (lastForwardedPoint == null) 1 else 0
            for (index in firstNewPoint until points.size) {
                lineTo(points[index].x, points[index].y)
            }
        }
        val end = points.lastOrNull() ?: start
        val willContinue = !releaseQueued
        val stroke = try {
            val previous = activeStroke
            if (previous == null) {
                GestureDescription.StrokeDescription(path, 0L, 1L, willContinue)
            } else {
                previous.continueStroke(path, 0L, 1L, willContinue)
            }
        } catch (_: IllegalStateException) {
            resetTouchStream()
            return
        }

        dispatchInFlight = true
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        val accepted = dispatchGesture(
            gesture,
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    dispatchInFlight = false
                    if (stroke.willContinue()) {
                        activeStroke = stroke
                        lastForwardedPoint = end
                        if (pendingPoints.isNotEmpty() || releaseQueued) {
                            dispatchNextSegment()
                        }
                    } else {
                        resetTouchStream()
                    }
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    resetTouchStream()
                }
            },
            mainHandler
        )
        if (!accepted) resetTouchStream()
    }

    private fun resetTouchStream() {
        pendingPoints.clear()
        activeStroke = null
        lastForwardedPoint = null
        dispatchInFlight = false
        fingerDown = false
        releaseQueued = false
    }
}
