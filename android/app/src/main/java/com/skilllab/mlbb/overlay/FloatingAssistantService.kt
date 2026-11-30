package com.skilllab.mlbb.overlay

import android.app.Service
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.PointF
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.skilllab.mlbb.MainActivity
import kotlin.math.abs

class FloatingAssistantService : Service() {
    private var windowManager: WindowManager? = null
    private var root: LinearLayout? = null
    private var bubble: TextView? = null
    private var panel: LinearLayout? = null
    private var trigger: TextView? = null
    private var triggerRoot: LinearLayout? = null
    private var triggerParams: WindowManager.LayoutParams? = null
    private var triggerVisible = true
    private var triggerSizeDp = 58
    private var moveMode = false
    private var gestureReplayInProgress = false
    private var expanded = false
    private lateinit var params: WindowManager.LayoutParams
    private val mainHandler = Handler(Looper.getMainLooper())
    private val triggerPrefs by lazy { getSharedPreferences("fanny_smart_trigger", MODE_PRIVATE) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    private fun startAsForeground() {
        val channelId = "skilllab_floating_assistant"
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(channelId, "SkillLab Floating Assistant", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Keeps the user-enabled floating assistant available over other apps."
                }
            )
        }
        val openIntent = PendingIntent.getActivity(
            this, 20, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle("SkillLab assistant is active")
            .setContentText("Floating Fanny AssistiveTouch is available. Tap to open settings.")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(2408, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(2408, notification)
        }
    }

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        triggerSizeDp = triggerPrefs.getInt("size_dp", 58).coerceIn(44, 84)
        triggerVisible = triggerPrefs.getBoolean("visible", true)
        showAssistant()
        showFannyTrigger()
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
        actionPanel.addView(makeText("F2 replays only the drag path you manually perform. No autonomous gameplay actions.", 10f, 0xFFB7C3DC.toInt()))
        actionPanel.addView(makeText("FANNY ASSISTIVE CONTROL", 11f, 0xFF38BDF8.toInt(), true))
        actionPanel.addView(makeText("F2 records your manual drag and replays that same path into MLBB after release. A short delay is expected; this is not live touch forwarding.", 10f, 0xFFB7C3DC.toInt()))
        actionPanel.addView(makeText("GESTURE BRIDGE • ${if (FannyGestureBridge.isConnected()) "READY" else "NEEDS ACCESSIBILITY"}", 10f, 0xFF38BDF8.toInt(), true))
        actionPanel.addView(makeAction("OPEN ACCESSIBILITY SETTINGS", ::openAccessibilitySettings))
        actionPanel.addView(makeAction("MOVE F2 POSITION", ::toggleTriggerMoveMode))
        actionPanel.addView(makeAction(if (triggerVisible) "HIDE F2" else "SHOW F2", ::toggleFannyTrigger))
        actionPanel.addView(makeAction("F2 SIZE  −", { resizeFannyTrigger(-4) }))
        actionPanel.addView(makeAction("F2 SIZE  +", { resizeFannyTrigger(4) }))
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

    private fun showFannyTrigger() {
        if (!triggerVisible || triggerRoot != null) return
        val size = dp(triggerSizeDp)
        val button = TextView(this).apply {
            text = "F2"
            textSize = (triggerSizeDp / 3.6f).coerceIn(12f, 23f)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF38BDF8.toInt(), 0xFF7657E8.toInt())
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(2), 0xFFDBEAFE.toInt())
            }
            elevation = dp(8).toFloat()
            contentDescription = "F2 drag control. Drag to record a Skill 2 gesture; SkillLab replays it after release."
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(button, LinearLayout.LayoutParams(size, size))
        }
        val baseFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        val p = WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            baseFlags,
            PixelFormat.TRANSLUCENT
        ).apply {
            // Keep below Android 12's default maximum obscuring opacity for safe pass-through during replay.
            alpha = 0.72f
            gravity = Gravity.TOP or Gravity.START
            x = triggerPrefs.getInt("x", dp(260)).coerceAtLeast(0)
            y = triggerPrefs.getInt("y", dp(480)).coerceAtLeast(0)
        }

        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var gestureStartTime = 0L
        var moved = false
        val gesturePoints = mutableListOf<PointF>()

        button.setOnTouchListener { _, event ->
            if (gestureReplayInProgress) return@setOnTouchListener true

            if (moveMode) {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX
                        downY = event.rawY
                        startX = p.x
                        startY = p.y
                        moved = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - downX
                        val dy = event.rawY - downY
                        if (abs(dx) > touchSlop || abs(dy) > touchSlop) moved = true
                        if (moved) {
                            val metrics = resources.displayMetrics
                            val maxX = (metrics.widthPixels - p.width).coerceAtLeast(0)
                            val maxY = (metrics.heightPixels - p.height).coerceAtLeast(0)
                            p.x = (startX + dx.toInt()).coerceIn(0, maxX)
                            p.y = (startY + dy.toInt()).coerceIn(0, maxY)
                            try { windowManager?.updateViewLayout(container, p) } catch (_: Exception) { }
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        triggerPrefs.edit().putInt("x", p.x).putInt("y", p.y).apply()
                        setTriggerMoveMode(false)
                        true
                    }
                    else -> true
                }
            } else {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        gesturePoints.clear()
                        downX = event.rawX
                        downY = event.rawY
                        gestureStartTime = event.eventTime
                        moved = false
                        gesturePoints.add(PointF(event.rawX, event.rawY))
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - downX
                        val dy = event.rawY - downY
                        if (abs(dx) > touchSlop || abs(dy) > touchSlop) moved = true
                        val last = gesturePoints.lastOrNull()
                        if (last == null || abs(event.rawX - last.x) > 1.5f || abs(event.rawY - last.y) > 1.5f) {
                            if (gesturePoints.size < 240) {
                                gesturePoints.add(PointF(event.rawX, event.rawY))
                            } else {
                                gesturePoints[gesturePoints.lastIndex] = PointF(event.rawX, event.rawY)
                            }
                        }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        val last = gesturePoints.lastOrNull()
                        if (last == null || abs(event.rawX - last.x) > 0.5f || abs(event.rawY - last.y) > 0.5f) {
                            gesturePoints.add(PointF(event.rawX, event.rawY))
                        }
                        val duration = (event.eventTime - gestureStartTime).coerceAtLeast(60L)
                        replayTriggerGesture(gesturePoints.toList(), duration)
                        gesturePoints.clear()
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        gesturePoints.clear()
                        true
                    }
                    else -> true
                }
            }
        }

        trigger = button
        triggerRoot = container
        triggerParams = p
        try {
            windowManager?.addView(container, p)
        } catch (_: Exception) {
            trigger = null
            triggerRoot = null
            triggerParams = null
        }
    }

    private fun replayTriggerGesture(points: List<PointF>, durationMs: Long) {
        if (points.isEmpty()) return
        if (!FannyGestureBridge.isConnected()) {
            trigger?.performHapticFeedback(HapticFeedbackConstants.REJECT)
            Toast.makeText(
                this,
                "Aktifkan SkillLab F2 Gesture Bridge melalui menu SL > Accessibility Settings.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val p = triggerParams ?: return
        gestureReplayInProgress = true
        p.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        try { triggerRoot?.let { windowManager?.updateViewLayout(it, p) } } catch (_: Exception) { }

        trigger?.text = "…"
        mainHandler.postDelayed({
            FannyGestureBridge.dispatch(points, durationMs) { success ->
                gestureReplayInProgress = false
                val current = triggerParams
                if (current != null) {
                    current.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                    try { triggerRoot?.let { windowManager?.updateViewLayout(it, current) } } catch (_: Exception) { }
                }
                trigger?.text = if (moveMode) "↕" else "F2"
                if (!success) {
                    Toast.makeText(this, "Drag F2 tidak berhasil diteruskan. Coba lagi.", Toast.LENGTH_SHORT).show()
                }
            }
        }, 60L)
    }

    private fun setTriggerMoveMode(enabled: Boolean) {
        moveMode = enabled
        val view = trigger ?: return
        val p = triggerParams ?: return
        p.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        view.text = if (enabled) "↕" else "F2"
        view.contentDescription = if (enabled) {
            "Move F2 marker. Drag once to reposition; it returns to Skill 2 gesture mode on release."
        } else {
            "F2 drag control. Drag to record a Skill 2 gesture; SkillLab replays it after release."
        }
        try { triggerRoot?.let { windowManager?.updateViewLayout(it, p) } } catch (_: Exception) { }
        refreshPanel()
    }

    private fun toggleTriggerMoveMode() {
        if (trigger == null) return
        setTriggerMoveMode(!moveMode)
        if (moveMode) collapse()
    }

    private fun removeFannyTrigger() {
        triggerRoot?.let { view ->
            try { windowManager?.removeView(view) } catch (_: Exception) { }
        }
        trigger = null
        triggerRoot = null
        triggerParams = null
        moveMode = false
    }

    private fun toggleFannyTrigger() {
        triggerVisible = !triggerVisible
        triggerPrefs.edit().putBoolean("visible", triggerVisible).apply()
        if (triggerVisible) showFannyTrigger() else removeFannyTrigger()
        refreshPanel()
    }

    private fun resizeFannyTrigger(delta: Int) {
        triggerSizeDp = (triggerSizeDp + delta).coerceIn(44, 84)
        triggerPrefs.edit().putInt("size_dp", triggerSizeDp).apply()
        val view = trigger ?: return
        val p = triggerParams ?: return
        val size = dp(triggerSizeDp)
        p.width = size
        p.height = size
        view.layoutParams = LinearLayout.LayoutParams(size, size)
        view.textSize = (triggerSizeDp / 3.6f).coerceIn(12f, 23f)
        try { triggerRoot?.let { windowManager?.updateViewLayout(it, p) } } catch (_: Exception) { }
        refreshPanel()
    }

    private fun refreshPanel() {
        val current = panel ?: return
        if (!expanded) return
        current.removeAllViews()
        current.addView(makeText("SKILLLAB • LIVE COMPANION", 10f, 0xFF9B7BFF.toInt(), true))
        current.addView(makeText("FANNY ASSISTIVE CONTROL", 11f, 0xFF38BDF8.toInt(), true))
        current.addView(makeText(
            "F2 captures your manual drag and replays the same path into MLBB after release. Android accessibility permission is required; a short replay delay is expected.",
            10f, 0xFFB7C3DC.toInt()
        ))
        val bridgeStatus = if (FannyGestureBridge.isConnected()) "READY" else "NEEDS ACCESSIBILITY"
        val bridgeColor = if (FannyGestureBridge.isConnected()) 0xFF55E6A5.toInt() else 0xFFFFC266.toInt()
        val visibilityStatus = if (triggerVisible) "VISIBLE" else "HIDDEN"
        val modeStatus = if (moveMode) "MOVE POSITION" else "SKILL 2 DRAG"
        current.addView(makeText("GESTURE BRIDGE • $bridgeStatus", 10f, bridgeColor, true))
        current.addView(makeAction("OPEN ACCESSIBILITY SETTINGS", ::openAccessibilitySettings))
        current.addView(makeText("F2 • $visibilityStatus • ${triggerSizeDp}dp • $modeStatus", 10f, 0xFF38BDF8.toInt(), true))
        current.addView(makeAction(if (moveMode) "FINISH F2 POSITION" else "MOVE F2 POSITION", ::toggleTriggerMoveMode))
        current.addView(makeAction(if (triggerVisible) "HIDE F2" else "SHOW F2", ::toggleFannyTrigger))
        current.addView(makeAction("F2 SIZE  −", { resizeFannyTrigger(-4) }))
        current.addView(makeAction("F2 SIZE  +", { resizeFannyTrigger(4) }))
        current.addView(makeAction("OPEN SKILLLAB", ::openApp))
        current.addView(makeAction("COLLAPSE", ::collapse))
        current.addView(makeAction("STOP FLOATING ASSISTANT", ::stopSelf))
        root?.let { try { windowManager?.updateViewLayout(it, params) } catch (_: Exception) { } }
    }

    private fun togglePanel() {
        expanded = !expanded
        panel?.visibility = if (expanded) View.VISIBLE else View.GONE
        bubble?.text = if (expanded) "SKILLLAB  ▴" else "SL"
        if (expanded) refreshPanel()
        root?.let {
            try { windowManager?.updateViewLayout(it, params) } catch (_: Exception) { }
        }
    }

    private fun collapse() {
        if (expanded) togglePanel()
    }

    private fun openAccessibilitySettings() {
        try {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak dapat membuka Accessibility Settings.", Toast.LENGTH_SHORT).show()
        }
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
        removeFannyTrigger()
        mainHandler.removeCallbacksAndMessages(null)
        root = null
        bubble = null
        panel = null
        windowManager = null
        super.onDestroy()
    }
}
