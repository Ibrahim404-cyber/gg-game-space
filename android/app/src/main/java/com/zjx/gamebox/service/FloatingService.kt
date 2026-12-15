package com.zjx.gamebox.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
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
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.zjx.gamebox.MainActivity
import com.zjx.gamebox.R
import com.zjx.gamebox.core.Injector

/**
 * Floating gamepad overlay (full functional, no-root needed for the overlay itself).
 * The FAB drags; tapping it expands a gamepad panel whose buttons inject `input tap`
 * at configured screen positions (via root/Shizuku). Also hosts a draggable crosshair.
 */
class FloatingService : Service() {

    companion object {
        private const val CHANNEL_ID = "gg_overlay"
        private const val NOTIF_ID = 1
        fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)
        fun start(context: Context) {
            val i = Intent(context, FloatingService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(i)
            else context.startService(i)
        }
        fun stop(context: Context) = context.stopService(Intent(context, FloatingService::class.java))
    }

    private lateinit var wm: WindowManager
    private var fab: View? = null
    private var fabParams: WindowManager.LayoutParams? = null
    private var panel: ViewGroup? = null
    private var panelParams: WindowManager.LayoutParams? = null
    private var crosshair: View? = null
    private var crosshairParams: WindowManager.LayoutParams? = null
    private var crosshairOn = false

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        startForegroundCompat()
        Injector.refresh()
        addFab()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        removeAll()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ------------------------------------------------------------------ overlay helpers
    private fun overlayParams(w: Int, h: Int, gravity: Int): WindowManager.LayoutParams =
        WindowManager.LayoutParams(
            w, h,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply { this.gravity = gravity }

    private fun startForegroundCompat() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Gamepad overlay", NotificationManager.IMPORTANCE_LOW))
        }
        val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("GG Game Space")
            .setContentText("Gamepad overlay active")
            .setSmallIcon(R.drawable.ic_notify)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
        startForeground(NOTIF_ID, n)
    }

    // ------------------------------------------------------------------ FAB
    private fun addFab() {
        val dm = resources.displayMetrics
        val f = TextView(this).apply {
            text = "🎮"
            textSize = 26f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = circleGrad()
        }
        val params = overlayParams(dp(56), dp(56), Gravity.TOP or Gravity.START).apply {
            x = dm.widthPixels - dp(64)
            y = dm.heightPixels / 3
        }
        f.setOnTouchListener { v, e -> handleFabTouch(v, e, params) }
        wm.addView(f, params)
        fab = f; fabParams = params
    }

    private fun handleFabTouch(v: View, e: MotionEvent, lp: WindowManager.LayoutParams): Boolean {
        when (e.action) {
            MotionEvent.ACTION_DOWN -> {
                v.tag = floatArrayOf(e.rawX, e.rawY, e.rawX, e.rawY)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val a = v.tag as? FloatArray ?: return true
                lp.x += (e.rawX - a[0]).toInt(); lp.y += (e.rawY - a[1]).toInt()
                a[0] = e.rawX; a[1] = e.rawY
                runCatching { wm.updateViewLayout(v, lp) }
                return true
            }
            MotionEvent.ACTION_UP -> {
                val a = v.tag as? FloatArray
                val dragged = a != null && (Math.abs(e.rawX - a[2]) > 8f || Math.abs(e.rawY - a[3]) > 8f)
                if (!dragged) togglePanel(resources.displayMetrics)
                return true
            }
        }
        return true
    }

    private fun togglePanel(dm: android.util.DisplayMetrics) {
        if (panel != null) { removePanel(); return }
        val p = buildPanel()
        val lp = overlayParams(dp(360), dp(260), Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
            x = 0; y = dm.heightPixels / 5
        }
        wm.addView(p, lp)
        panel = p; panelParams = lp
    }

    private fun buildPanel(): FrameLayout {
        val root = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE; cornerRadius = dp(22).toFloat()
                setColor(Color.argb(235, 27, 19, 13))
                setStroke(dp(1), Color.argb(90, 255, 167, 102))
            }
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        val title = TextView(this).apply {
            text = "GG Gamepad"; textSize = 14f; setTextColor(Color.WHITE)
        }
        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        listOf("A", "B", "C", "D").forEach { k ->
            val b = roundButton(this, k)
            b.setOnClickListener { injectKey(k) }
            buttons.addView(b, LinearLayout.LayoutParams(dp(58), dp(58)).apply { marginEnd = dp(10) })
        }
        val joy = JoystickView(this)
        joy.layoutParams = FrameLayout.LayoutParams(dp(120), dp(120)).apply {
            gravity = Gravity.END or Gravity.BOTTOM
            bottomMargin = dp(8); rightMargin = dp(8)
        }
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val cross = TextView(this).apply {
            text = "✛ Crosshair"; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = pill()
            setOnClickListener { toggleCrosshair() }
        }
        val exit = TextView(this).apply {
            text = "✕ Quit"; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = pillRed()
            setOnClickListener {
                val i = Intent(this@FloatingService, FloatingService::class.java)
                stopService(i)
            }
        }
        controls.addView(cross, LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(8) })
        controls.addView(exit, LinearLayout.LayoutParams(0, dp(42), 1f))
        row.addView(title)
        row.addView(buttons, LinearLayout.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })
        row.addView(controls, LinearLayout.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(14) })
        row.addView(joy)
        root.addView(row, FrameLayout.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT))
        return root
    }

    private fun prefs() = getSharedPreferences("gg_overlay", Context.MODE_PRIVATE)

    private fun injectKey(k: String) {
        val df = resources.displayMetrics
        val xf = prefs().getFloat("key_${k}_x", defaultFx(k))
        val yf = prefs().getFloat("key_${k}_y", 0.72f)
        val x = (xf * df.widthPixels).toInt()
        val y = (yf * df.heightPixels).toInt()
        Injector.tap(x, y)
    }

    private fun defaultFx(k: String): Float = when (k) {
        "A" -> 0.82f; "B" -> 0.70f; "C" -> 0.58f; "D" -> 0.46f
        else -> 0.7f
    }

    // ------------------------------------------------------------------ crosshair
    private fun toggleCrosshair() {
        if (crosshairOn) { crosshair?.let { runCatching { wm.removeView(it) } }; crosshair = null; crosshairOn = false; return }
        val cv = CrosshairView(this)
        val lp = overlayParams(dp(60), dp(60), Gravity.CENTER).apply {
            x = 0; y = -dp(20)
        }
        wm.addView(cv, lp)
        crosshair = cv; crosshairParams = lp; crosshairOn = true
    }

    private fun removePanel() { panel?.let { wm.removeView(it) }; panel = null }
    private fun removeAll() {
        fab?.let { runCatching { wm.removeView(it) } }; fab = null
        removePanel()
        crosshair?.let { runCatching { wm.removeView(it) } }; crosshair = null
    }

    // ------------------------------------------------------------------ drawables
    private fun circleGrad(): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(Color.argb(230, 243, 112, 22))
        setStroke(dp(1), Color.WHITE)
    }
    private fun pill(): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE; cornerRadius = dp(20).toFloat()
        setColor(Color.argb(230, 186, 79, 15))
    }
    private fun pillRed(): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE; cornerRadius = dp(20).toFloat()
        setColor(Color.argb(230, 189, 60, 54))
    }
    private fun roundButton(ctx: Context, label: String): TextView = TextView(ctx).apply {
        text = label; textSize = 18f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.argb(230, 243, 112, 22))
            setStroke(dp(1), Color.WHITE)
        }
    }
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}

/** Crosshair overlay drawn with canvas. */
class CrosshairView(context: Context) : View(context) {
    private val paint = android.graphics.Paint().apply {
        color = Color.argb(220, 72, 199, 142); strokeWidth = 3f; style = android.graphics.Paint.Style.STROKE
    }
    override fun onDraw(c: android.graphics.Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        c.drawCircle(w / 2, h / 2, w / 3.4f, paint)
        c.drawLine(w / 2, h * 0.12f, w / 2, h * 0.88f, paint)
        c.drawLine(w * 0.12f, h / 2, w * 0.88f, h / 2, paint)
    }
}

/** Joystick that injects `input swipe` relative to the drag direction (screen-space movement). */
class JoystickView(context: Context) : View(context) {
    private val paint = android.graphics.Paint().apply { color = Color.argb(200, 255, 163, 109) }
    private var cx = 0f; private var cy = 0f; private var active = false
    override fun onDraw(c: android.graphics.Canvas) {
        val r = width / 2f
        if (cx == 0f) { cx = width / 2f; cy = height / 2f }
        c.drawCircle(r, r, r * 0.86f, paint)
        c.drawCircle(cx, cy, r * 0.34f, android.graphics.Paint().apply { color = Color.WHITE })
    }
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val r = width / 2f
        when (e.action) {
            MotionEvent.ACTION_DOWN -> { cx = e.x; cy = e.y; active = true; invalidate() }
            MotionEvent.ACTION_MOVE -> {
                val dx = e.x - r; val dy = e.y - r
                val len = Math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                val capped = dx.coerceIn(-r * 0.7f, r * 0.7f)
                val cappedY = dy.coerceIn(-r * 0.7f, r * 0.7f)
                cx = r + capped; cy = r + cappedY
                invalidate()
                if (len > 6) {
                    val s = resources.displayMetrics
                    val sx = (capped / r * 0.35f * s.widthPixels).toInt()
                    val sy = (cappedY / r * 0.35f * s.heightPixels).toInt()
                    val baseX = (0.5f * s.widthPixels).toInt(); val baseY = (0.5f * s.heightPixels).toInt()
                    Injector.swipe(baseX, baseY, baseX + sx, baseY + sy, 60)
                }
            }
            MotionEvent.ACTION_UP -> { cx = r; cy = r; active = false; invalidate() }
        }
        return true
    }
}
