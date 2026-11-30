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
        val channel = "island_lock_channel_v2"
        val manager =
            getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        manager.createNotificationChannel(
            NotificationChannel(
                channel,
                "Dynamic Island Lock Screen",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "نمایش وضعیت داینامیک آیلند روی صفحه قفل"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )

        startForeground(10, buildLockNotification(channel))
    }

    private fun buildLockNotification(channel: String): Notification {
        val title = when {
            eventCall -> "☎ تماس ورودی"
            eventMedia -> eventTitle.ifBlank { "در حال پخش موسیقی" }
            eventTitle.isNotBlank() -> "اعلان جدید"
            else -> "Dynamic Island فعال است"
        }

        val message = when {
            eventMedia -> eventText
            eventCall -> eventTitle
            eventTitle.isNotBlank() -> eventTitle
            else -> "آیلند آماده نمایش رویدادهاست"
        }

        return Notification.Builder(this, channel)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(Notification.BigTextStyle().bigText(message))
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(
                if (eventMedia) Notification.CATEGORY_TRANSPORT
                else Notification.CATEGORY_SERVICE
            )
            .setOngoing(true)
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setPriority(Notification.PRIORITY_DEFAULT)
            .build()
    }

    private fun updateLockScreenNotification() {
        val manager =
            getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        manager.notify(
            10,
            buildLockNotification("island_lock_channel_v2")
        )
    }

    private fun createIsland() {
        val bg = GradientDrawable().apply {
            setColor(Color.BLACK)
            cornerRadius = dp(30).toFloat()
            setStroke(dp(1), Color.rgb(85, 72, 48))
        }

        island = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = bg
            setPadding(dp(9), dp(3), dp(9), dp(3))
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        label = TextView(this).apply {
            text = ""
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

        row.addView(
            label,
            LinearLayout.LayoutParams(0, dp(22), 1f)
        )

        row.addView(
            wave,
            LinearLayout.LayoutParams(dp(30), dp(22))
        )

        detail = TextView(this).apply {
            textSize = 11f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            visibility = View.GONE
            maxLines = 2
            setPadding(0, dp(5), 0, dp(2))
        }

        island.addView(row)
        island.addView(detail)

        island.setOnClickListener {
            toggleIsland()
        }

        params = WindowManager.LayoutParams(
            dp(145),
            dp(34),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 0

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
        detail.visibility = View.GONE

        wave.visibility = if (eventMedia) View.VISIBLE else View.GONE

        label.text = when {
            eventMedia -> eventTitle.ifBlank { "در حال پخش" }
            eventCall -> "☎ تماس ورودی"
            else -> "● اعلان جدید"
        }

        animateSize(dp(145), dp(34))
        updateLockScreenNotification()

        if (!eventMedia) {
            handler.postDelayed({
                if (!eventMedia) resetEvent()
            }, if (eventCall) 5000 else 2500)
        }
    }

    private fun resetEvent() {
        handler.removeCallbacksAndMessages(null)

        eventTitle = ""
        eventText = ""
        eventMedia = false
        eventCall = false
        expanded = false

        label.text = ""
        detail.visibility = View.GONE
        wave.visibility = View.GONE
        updateLockScreenNotification()

        animateSize(dp(145), dp(34))
    }

    private fun toggleIsland() {
        if (eventTitle.isBlank() && eventText.isBlank()) return

        expanded = !expanded

        if (expanded) {
            detail.text = "$eventTitle\n$eventText"
            detail.visibility = View.VISIBLE
            animateSize(dp(230), dp(75))
        } else {
            detail.visibility = View.GONE
            animateSize(dp(145), dp(34))
        }
    }

    private fun animateSize(width: Int, height: Int) {
        val oldW = params.width
        val oldH = params.height

        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 220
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

        try { unregisterReceiver(eventReceiver) } catch (_: Exception) {}
        try { wm.removeView(island) } catch (_: Exception) {}

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

class WaveformView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(225, 194, 125)
        strokeWidth = 2.5f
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
                (0.5f + 0.5f *
                kotlin.math.sin(phase + i * 0.9f)).toFloat()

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
