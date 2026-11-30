package com.digino.dynamicisland

import android.app.*
import android.content.*
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.*
import android.widget.*
import android.graphics.drawable.ColorDrawable

class IslandService : Service() {

    private lateinit var windowManager: WindowManager
    private var island: LinearLayout? = null
    private var expanded = false
    private lateinit var label: TextView
    private lateinit var detail: TextView
    private val handler = Handler(Looper.getMainLooper())

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val level = intent?.getIntExtra("level", -1) ?: -1
            if (level >= 0) {
                label.text = "ϟ  $level%"
                if (expanded) detail.text = "وضعیت باتری: $level درصد"
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotification()
        createIsland()

        registerReceiver(
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
    }

    private fun createNotification() {
        val channel = "island_channel"
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager

        manager.createNotificationChannel(
            NotificationChannel(
                channel,
                "Dynamic Island",
                NotificationManager.IMPORTANCE_LOW
            )
        )

        val notification = Notification.Builder(this, channel)
            .setContentTitle("Dynamic Island X")
            .setContentText("سرویس داینامیک آیلند فعال است")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()

        startForeground(10, notification)
    }

    private fun createIsland() {
        val background = GradientDrawable().apply {
            setColor(Color.BLACK)
            cornerRadius = 100f
            setStroke(1, Color.rgb(45, 45, 45))
        }

        island = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = background
            setPadding(20, 10, 20, 10)
        }

        label = TextView(this).apply {
            text = "DYNAMIC ISLAND"
            textSize = 12f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        detail = TextView(this).apply {
            text = "خوش آمدید"
            textSize = 12f
            setTextColor(Color.rgb(225, 194, 125))
            gravity = Gravity.CENTER
            visibility = View.GONE
        }

        island!!.addView(label)
        island!!.addView(detail)

        island!!.setOnClickListener {
            expanded = !expanded
            detail.visibility = if (expanded) View.VISIBLE else View.GONE
            label.text = if (expanded) "DYNAMIC ISLAND X" else "DYNAMIC ISLAND"
            detail.text = if (expanded) "روی کپسول بزنید تا بسته شود" else ""
            updateSize()
        }

        val params = WindowManager.LayoutParams(
            190,
            42,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 8
        }

        windowManager.addView(island, params)
    }

    private fun updateSize() {
        val params = island?.layoutParams as? WindowManager.LayoutParams ?: return
        params.width = if (expanded) 260 else 190
        params.height = if (expanded) 105 else 42
        windowManager.updateViewLayout(island, params)
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(batteryReceiver)
        } catch (_: Exception) {}

        island?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {}
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
