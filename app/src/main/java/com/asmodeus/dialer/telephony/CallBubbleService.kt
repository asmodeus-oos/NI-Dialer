package com.asmodeus.dialer.telephony

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.telecom.Call
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.asmodeus.dialer.CallActivity
import kotlin.math.abs

/**
 * Draggable Click-styled Floating Call Bubble shown when CallActivity is minimized
 * during an active call (requires SYSTEM_ALERT_WINDOW / Display Over Other Apps).
 * Tap to immediately return to the full In-Call UI.
 */
class CallBubbleService : Service() {

    private var wm: WindowManager? = null
    private var bubbleView: View? = null
    private var timerView: TextView? = null
    private var initialsView: TextView? = null
    private val handler = Handler(Looper.getMainLooper())

    private val tickRunnable = object : Runnable {
        override fun run() {
            val st = CallStateHolder.state.value
            if (!st.hasCall) {
                stopSelf()
                return
            }
            val title = st.callerName.ifBlank { st.number.ifBlank { "Call" } }
            initialsView?.text = title.take(2).uppercase()
            val startMs = when {
                st.connectTimeMillis > 0L -> st.connectTimeMillis
                st.startedAtFallbackMillis > 0L -> st.startedAtFallbackMillis
                else -> System.currentTimeMillis()
            }
            val sec = ((System.currentTimeMillis() - startMs) / 1000L).coerceAtLeast(0L)
            timerView?.text = "%02d:%02d".format(sec / 60, sec % 60)
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this) || !CallStateHolder.state.value.hasCall) {
            stopSelf()
            return
        }

        val prefs = getSharedPreferences("asmodeus_prefs", Context.MODE_PRIVATE)
        val accentHex = prefs.getString("accent_hex", "#FF5500") ?: "#FF5500"
        val accentColor = runCatching { Color.parseColor(accentHex) }.getOrDefault(0xFFFF5500.toInt())
        val dm = resources.displayMetrics
        val dp = dm.density

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((10 * dp).toInt(), (8 * dp).toInt(), (14 * dp).toInt(), (8 * dp).toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 999f * dp
                setColor(0xB814181E.toInt())
                setStroke((1.2f * dp).toInt(), 0x55FFFFFF)
            }
            elevation = 8f * dp
        }

        val badge = TextView(this).apply {
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(accentColor)
            }
        }
        initialsView = badge
        container.addView(badge, LinearLayout.LayoutParams((32 * dp).toInt(), (32 * dp).toInt()))

        val timer = TextView(this).apply {
            textSize = 13f
            typeface = Typeface.MONOSPACE
            setTextColor(Color.WHITE)
            setPadding((8 * dp).toInt(), 0, 0, 0)
        }
        timerView = timer
        container.addView(timer)

        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            } else 0
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (16 * dp).toInt()
            y = (160 * dp).toInt()
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                blurBehindRadius = (18 * dp).toInt()
            }
        }

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        container.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = ev.rawX
                    touchY = ev.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (ev.rawX - touchX).toInt()
                    val dy = (ev.rawY - touchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    params.x = startX + dx
                    params.y = startY + dy
                    runCatching { wm?.updateViewLayout(container, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        val intent = Intent(this@CallBubbleService, CallActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        runCatching { startActivity(intent) }
                        stopSelf()
                    } else {
                        // Snap to nearest horizontal screen edge
                        params.x = if (params.x + container.width / 2 > dm.widthPixels / 2) {
                            dm.widthPixels - container.width - (12 * dp).toInt()
                        } else {
                            (12 * dp).toInt()
                        }
                        runCatching { wm?.updateViewLayout(container, params) }
                    }
                    true
                }
                else -> false
            }
        }

        wm = getSystemService(WindowManager::class.java)
        bubbleView = container
        runCatching { wm?.addView(container, params) }.onFailure { stopSelf(); return }
        handler.post(tickRunnable)
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        bubbleView?.let { runCatching { wm?.removeView(it) } }
        bubbleView = null
        super.onDestroy()
    }

    companion object {
        fun show(context: Context) {
            if (!Settings.canDrawOverlays(context) || !CallStateHolder.state.value.hasCall) return
            runCatching { context.startService(Intent(context, CallBubbleService::class.java)) }
        }

        fun hide(context: Context) {
            runCatching { context.stopService(Intent(context, CallBubbleService::class.java)) }
        }
    }
}
