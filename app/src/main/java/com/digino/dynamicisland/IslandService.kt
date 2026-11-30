package com.digino.dynamicisland

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.*
import android.view.animation.DecelerateInterpolator
import android.animation.ValueAnimator
import android.widget.*
import android.text.TextUtils

class IslandService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var params: WindowManager.LayoutParams
    private lateinit var island: LinearLayout
    private lateinit var label: TextView
    private lateinit var detail: TextView
    private lateinit var wave: WaveformView

    private var expanded = false
    private var eventTitle = ""
    private var eventText = ""
    private var eventMedia = false
    private var eventCall = false

    private val handler = Handler(Looper.getMainLooper())

    private val eventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                "com.digino.dynamicisland.EVENT" -> {
                    eventTitle = intent.getStringExtra("title") ?: ""
                    eventText = intent.getStringExtra("text") ?: ""
                    eventMedia = intent.getBooleanExtra("media", false)
                    eventCall = intent.getBooleanExtra("call", false)
                    showEvent()
                }

                "com.digino.dynamicisland.CLEAR" -> {
                    if (eventMedia) resetEvent()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()

        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        createNotification()
        createIsland()

        val filter = IntentFilter().apply {
            addAction("com.digino.dynamicisland.EVENT")
            addAction("com.digino.dynamicisland.CLEAR")
        }

        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(eventReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(eventReceiver, filter)
        }
    }

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()

    private fun createNotification() {
        val channel = "island_channel"
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        manager.createNotificationChannel(
            NotificationChannel(
                channel,
                "Dynamic Island X",
                NotificationManager.IMPORTANCE_LOW
            )
        )

        val notification = Notification.Builder(this, channel)
            .setContentTitle("Dynamic Island X")
            .setContentText("Island is active")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()

        startForeground(10, notification)
    }

    private fun createIsland() {
        val bg = GradientDrawable().apply {
            setColor(Color.rgb(0, 0, 0))
            cornerRadius = dp(40).toFloat()
            setStroke(dp(1), Color.rgb(95, 78, 48))
        }

        island = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = bg
            setPadding(dp(12), dp(5), dp(12), dp(5))
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        label = TextView(this).apply {
            text = "DYNAMIC ISLAND"
            textSize = 10f
            setTextColor(Color.rgb(225, 194, 125))
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        wave = WaveformView(this).apply {
            visibility = View.GONE
        }

        topRow.addView(
            label,
            LinearLayout.LayoutParams(0, dp(22), 1f)
        )

        topRow.addView(
            wave,
            LinearLayout.LayoutParams(dp(35), dp(22))
        )

        detail = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            visibility = View.GONE
            maxLines = 2
            setPadding(0, dp(7), 0, dp(3))
        }

        island.addView(topRow)
        island.addView(detail)

        island.setOnClickListener {
            toggleIsland()
        }

        params = WindowManager.LayoutParams(
            dp(180),
            dp(38),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(-2)

            if (Build.VERSION.SDK_INT >= 28) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        wm.addView(island, params)
    }

    private fun showEvent() {
        if (eventTitle.isBlank() && eventText.isBlank()) return

        handler.removeCallbacksAndMessages(null)

        expanded = false

        wave.visibility = if (eventMedia) View.VISIBLE else View.GONE

        label.text = when {
            eventMedia -> eventTitle.ifBlank { "در حال پخش" }
            eventCall -> "☎ تماس ورودی"
            else -> "● اعلان جدید"
        }

        detail.text = listOf(eventTitle, eventText)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString("\n")

        detail.visibility = View.VISIBLE

        animateSize(
            dp(270),
            dp(90)
        )

        expanded = true

        if (!eventMedia) {
            handler.postDelayed({
                resetEvent()
            }, if (eventCall) 12000 else 5000)
        } else {
            handler.postDelayed({
                if (eventMedia) {
                    expanded = false
                    detail.visibility = View.GONE
                    animateSize(dp(180), dp(38))
                }
            }, 4000)
        }
    }

    private fun resetEvent() {
        handler.removeCallbacksAndMessages(null)

        eventTitle = ""
        eventText = ""
        eventMedia = false
        eventCall = false
        expanded = false

        label.text = "DYNAMIC ISLAND"
        detail.visibility = View.GONE
        wave.visibility = View.GONE

        animateSize(dp(180), dp(38))
    }

    private fun toggleIsland() {
        expanded = !expanded

        if (expanded) {
            detail.text = when {
                eventMedia -> "$eventTitle\n$eventText"
                eventCall -> "$eventTitle\n$eventText"
                eventTitle.isNotEmpty() -> "$eventTitle\n$eventText"
                else -> "Dynamic Island X"
            }

            detail.visibility = View.VISIBLE
        } else {
            detail.visibility = View.GONE
        }

        animateSize(
            dp(if (expanded) 270 else 180),
            dp(if (expanded) 90 else 38)
        )
    }

    private fun animateSize(width: Int, height: Int) {
        val oldW = params.width
        val oldH = params.height

        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 280
            interpolator = DecelerateInterpolator()

            addUpdateListener {
                val f = it.animatedValue as Float

                params.width =
                    (oldW + (width - oldW) * f).toInt()

                params.height =
                    (oldH + (height - oldH) * f).toInt()

                try {
                    wm.updateViewLayout(island, params)
                } catch (_: Exception) {}
            }

            start()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)

        try {
            unregisterReceiver(eventReceiver)
        } catch (_: Exception) {}

        try {
            wm.removeView(island)
        } catch (_: Exception) {}

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

class WaveformView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(225, 194, 125)
        strokeWidth = 3f
        strokeCap = Paint.Cap.ROUND
    }

    private var phase = 0f

    private val animator = ValueAnimator.ofFloat(0f, 6.28f).apply {
        duration = 750
        repeatCount = ValueAnimator.INFINITE
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    init {
        animator.start()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val count = 5
        val spacing = width.toFloat() / (count + 1)

        for (i in 0 until count) {
            val x = spacing * (i + 1)
            val h = 4f + 12f *
                (0.5f + 0.5f * kotlin.math.sin(phase + i * 0.9f)).toFloat()

            canvas.drawLine(
                x,
                height / 2f - h / 2f,
                x,
                height / 2f + h / 2f,
                paint
            )
        }
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }
}
