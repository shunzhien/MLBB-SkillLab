package com.skilllab.mlbb.overlay

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.skilllab.mlbb.MainActivity
import kotlin.math.abs

class FloatingAssistantService : Service() {
    private var windowManager: WindowManager? = null
    private var root: LinearLayout? = null
    private var bubble: TextView? = null
    private var panel: LinearLayout? = null
    private var expanded = false
    private lateinit var params: WindowManager.LayoutParams

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        showAssistant()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun roundedBackground(color: Int, radiusDp: Int, strokeColor: Int? = null) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
            strokeColor?.let { setStroke(dp(1), it) }
        }

    private fun makeText(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER_VERTICAL
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        setPadding(dp(12), dp(10), dp(12), dp(10))
    }

    private fun makeAction(label: String, onClick: () -> Unit): TextView =
        makeText(label, 12f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = roundedBackground(0xFF222D49.toInt(), 12)
            isClickable = true
            setOnClickListener { onClick() }
            val margin = dp(4)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = margin
            }
        }

    private fun showAssistant() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(2), dp(2), dp(2))
            background = roundedBackground(0xEE10182D.toInt(), 18, 0xFF53658F.toInt())
        }

        val handle = TextView(this).apply {
            text = "SL"
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF38BDF8.toInt(), 0xFF9B7BFF.toInt())
            ).apply {
                cornerRadius = dp(50).toFloat()
                setStroke(dp(1), Color.WHITE)
            }
            setPadding(dp(17), dp(12), dp(17), dp(12))
        }

        val actionPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setPadding(dp(8), dp(4), dp(8), dp(8))
        }
        actionPanel.addView(makeText("SKILLLAB • LIVE COMPANION", 10f, 0xFF9B7BFF.toInt(), true))
        actionPanel.addView(makeText("Practice tools are ready. Game controls are never automated.", 10f, 0xFFB7C3DC.toInt()))
        actionPanel.addView(makeAction("OPEN SKILLLAB", ::openApp))
        actionPanel.addView(makeAction("COLLAPSE", ::collapse))
        actionPanel.addView(makeAction("STOP FLOATING ASSISTANT", ::stopSelf))

        container.addView(handle)
        container.addView(actionPanel)

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(16)
            y = dp(220)
        }

        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var moved = false

        handle.setOnTouchListener { touched, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = params.x
                    startY = params.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) moved = true
                    if (moved) {
                        val metrics = android.util.DisplayMetrics()
                        @Suppress("DEPRECATION")
                        windowManager?.defaultDisplay?.getRealMetrics(metrics)
                        val maxX = (metrics.widthPixels - container.width).coerceAtLeast(0)
                        val maxY = (metrics.heightPixels - container.height).coerceAtLeast(0)
                        params.x = (startX - dx.toInt()).coerceIn(0, maxX)
                        params.y = (startY + dy.toInt()).coerceIn(0, maxY)
                        try {
                            windowManager?.updateViewLayout(container, params)
                        } catch (_: IllegalArgumentException) {
                            stopSelf()
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) togglePanel()
                    true
                }
                MotionEvent.ACTION_CANCEL -> true
                else -> true
            }
        }

        root = container
        bubble = handle
        panel = actionPanel
        windowManager?.addView(container, params)
    }

    private fun togglePanel() {
        expanded = !expanded
        panel?.visibility = if (expanded) View.VISIBLE else View.GONE
        bubble?.text = if (expanded) "SKILLLAB  ▴" else "SL"
        root?.let {
            try { windowManager?.updateViewLayout(it, params) } catch (_: Exception) { }
        }
    }

    private fun collapse() {
        if (expanded) togglePanel()
    }

    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(intent)
    }

    override fun onDestroy() {
        root?.let { view ->
            try { windowManager?.removeView(view) } catch (_: Exception) { }
        }
        root = null
        bubble = null
        panel = null
        windowManager = null
        super.onDestroy()
    }
}
