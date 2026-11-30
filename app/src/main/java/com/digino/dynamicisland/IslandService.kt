package com.digino.dynamicisland

import android.app.*
import android.content.*
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.animation.ValueAnimator
import android.view.*
import android.view.animation.DecelerateInterpolator
import android.widget.*

class IslandService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var params: WindowManager.LayoutParams

    private lateinit var island: LinearLayout
    private lateinit var label: TextView
    private lateinit var detail: TextView
    private lateinit var icon: TextView

    private var expanded = false
    private var battery = 0
    private var charging = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != Intent.ACTION_BATTERY_CHANGED) return

            val level = intent.getIntExtra("level", 0)
            val scale = intent.getIntExtra("scale", 100)

            battery = if (scale > 0) level * 100 / scale else level

            val status = intent.getIntExtra("status", -1)
            charging = status == android.os.BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == android.os.BatteryManager.BATTERY_STATUS_FULL

            updateBattery()
        }
    }

    override fun onCreate() {
        super.onCreate()

        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        createNotification()
        createIsland()

        registerReceiver(
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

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
            .setContentText("داینامیک آیلند فعال است")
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
            clipToOutline = true
        }

        val row = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.HORIZONTAL
        }

        icon = TextView(this).apply {
            text = "ϟ"
            textSize = 17f
            setTextColor(Color.rgb(225, 194, 125))
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }

        label = TextView(this).apply {
            text = "0%"
            textSize = 13f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }

        row.addView(icon)
        row.addView(label)

        detail = TextView(this).apply {
            text = ""
            textSize = 12f
            setTextColor(Color.rgb(225, 194, 125))
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(0, dp(8), 0, dp(3))
        }

        island.addView(row)
        island.addView(detail)

        island.setOnClickListener {
            toggleIsland()
        }

        params = WindowManager.LayoutParams(
            dp(108),
            dp(36),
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
        if (!::label.isInitialized) return

        label.text = "$battery%"

        icon.text = if (charging) "⚡" else "●"

        detail.text = if (charging) {
            "در حال شارژ  •  $battery%"
        } else {
            "باتری دستگاه  •  $battery%"
        }
    }

    private fun toggleIsland() {
        expanded = !expanded

        val startWidth = params.width
        val startHeight = params.height

        val endWidth = dp(if (expanded) 260 else 108)
        val endHeight = dp(if (expanded) 88 else 36)

        detail.visibility = if (expanded) View.VISIBLE else View.GONE

        if (expanded) {
            label.text = "DYNAMIC ISLAND X"
            label.textSize = 11f
        } else {
            label.text = "$battery%"
            label.textSize = 13f
        }

        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 300
            interpolator = DecelerateInterpolator()

            addUpdateListener {
                val fraction = it.animatedValue as Float

                params.width =
                    (startWidth + (endWidth - startWidth) * fraction).toInt()

                params.height =
                    (startHeight + (endHeight - startHeight) * fraction).toInt()

                try {
                    wm.updateViewLayout(island, params)
                } catch (_: Exception) {}
            }

            start()
        }

        island.animate()
            .scaleX(1.03f)
            .scaleY(1.03f)
            .setDuration(130)
            .withEndAction {
                island.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(130)
                    .start()
            }
            .start()
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(receiver)
        } catch (_: Exception) {}

        if (::island.isInitialized) {
            try {
                wm.removeView(island)
            } catch (_: Exception) {}
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
