package com.digino.dynamicisland

import android.app.*
import android.content.*
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.*
import android.view.animation.DecelerateInterpolator
import android.animation.ValueAnimator
import android.widget.*

class IslandService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var params: WindowManager.LayoutParams
    private lateinit var island: LinearLayout
    private lateinit var label: TextView
    private lateinit var detail: TextView

    private var expanded = false
    private var battery = 0
    private var charging = false
    private var eventTitle = ""
    private var eventText = ""
    private var eventMedia = false

    private val handler = Handler(Looper.getMainLooper())

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val level = intent?.getIntExtra("level", 0) ?: 0
            val scale = intent?.getIntExtra("scale", 100) ?: 100
            battery = if (scale > 0) level * 100 / scale else level

            val status = intent?.getIntExtra("status", -1) ?: -1
            charging = status == 2 || status == 5

            if (eventTitle.isEmpty()) updateBattery()
        }
    }

    private val eventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            eventTitle = intent?.getStringExtra("title") ?: ""
            eventText = intent?.getStringExtra("text") ?: ""
            eventMedia = intent?.getBooleanExtra("media", false) ?: false

            showEvent()
        }
    }

    override fun onCreate() {
        super.onCreate()

        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        createNotification()
        createIsland()

        registerReceiver(
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        registerReceiver(
            eventReceiver,
            IntentFilter("com.digino.dynamicisland.EVENT"),
            RECEIVER_NOT_EXPORTED
        )
    }

    private fun dp(v: Int) =
        (v * resources.displayMetrics.density).toInt()

    private fun createNotification() {
        val channel = "island_channel"
        val manager =
            getSystemService(NOTIFICATION_SERVICE) as NotificationManager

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
            setColor(Color.rgb(4, 4, 6))
            cornerRadius = dp(40).toFloat()
            setStroke(dp(1), Color.rgb(75, 65, 45))
        }

        island = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = bg
            setPadding(dp(13), dp(7), dp(13), dp(7))
        }

        label = TextView(this).apply {
            text = "DYNAMIC ISLAND"
            textSize = 11f
            setTextColor(Color.rgb(225, 194, 125))
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }

        detail = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            visibility = View.GONE
            maxLines = 2
            setPadding(0, dp(7), 0, dp(3))
        }

        island.addView(label)
        island.addView(detail)

        island.setOnClickListener {
            if (eventTitle.isNotEmpty()) {
                toggleIsland()
            } else {
                toggleIsland()
            }
        }

        params = WindowManager.LayoutParams(
            dp(150),
            dp(38),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(5)
        }

        wm.addView(island, params)
        updateBattery()
    }

    private fun updateBattery() {
        label.text = if (charging) {
            "⚡ $battery%"
        } else {
            "● $battery%"
        }
    }

    private fun showEvent() {
        if (eventTitle.isBlank() && eventText.isBlank()) return

        expanded = true

        label.text = if (eventMedia) {
            "♫  در حال پخش"
        } else {
            "●  اعلان جدید"
        }

        detail.text = listOf(eventTitle, eventText)
            .filter { it.isNotBlank() }
            .joinToString("\n")

        detail.visibility = View.VISIBLE
        animateSize(dp(280), dp(95))

        handler.removeCallbacksAndMessages(null)

        handler.postDelayed({
            expanded = false
            detail.visibility = View.GONE
            updateBattery()
            animateSize(dp(150), dp(38))
        }, 5000)
    }

    private fun toggleIsland() {
        expanded = !expanded

        detail.visibility =
            if (expanded) View.VISIBLE else View.GONE

        if (expanded) {
            if (eventTitle.isNotEmpty()) {
                detail.text = "$eventTitle\n$eventText"
            } else {
                detail.text = if (charging) {
                    "در حال شارژ\nباتری: $battery%"
                } else {
                    "وضعیت باتری: $battery%"
                }
            }
        }

        if (!expanded) updateBattery()

        animateSize(
            dp(if (expanded) 260 else 150),
            dp(if (expanded) 85 else 38)
        )
    }

    private fun animateSize(width: Int, height: Int) {
        val oldW = params.width
        val oldH = params.height

        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 300
            interpolator = DecelerateInterpolator()

            addUpdateListener {
                val f = it.animatedValue as Float
                params.width = (oldW + (width - oldW) * f).toInt()
                params.height = (oldH + (height - oldH) * f).toInt()

                try {
                    wm.updateViewLayout(island, params)
                } catch (_: Exception) {}
            }

            start()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)

        try { unregisterReceiver(batteryReceiver) } catch (_: Exception) {}
        try { unregisterReceiver(eventReceiver) } catch (_: Exception) {}

        try {
            wm.removeView(island)
        } catch (_: Exception) {}

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
