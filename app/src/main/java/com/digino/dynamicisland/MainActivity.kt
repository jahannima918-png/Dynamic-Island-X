package com.digino.dynamicisland

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 30, 28, 30)
            setBackgroundColor(Color.rgb(12, 12, 15))
        }

        val title = TextView(this).apply {
            text = "DYNAMIC ISLAND X"
            textSize = 27f
            setTextColor(Color.rgb(225, 194, 125))
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "Premium Island Experience"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        val start = Button(this).apply {
            text = "فعال‌سازی داینامیک آیلند"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                } else {
                    startForegroundService(
                        Intent(this@MainActivity, IslandService::class.java)
                    )
                    Toast.makeText(
                        this@MainActivity,
                        "Dynamic Island فعال شد",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        val stop = Button(this).apply {
            text = "خاموش کردن داینامیک آیلند"
            setOnClickListener {
                stopService(Intent(this@MainActivity, IslandService::class.java))
            }
        }

        val info = TextView(this).apply {
            text = "\nDARIA BOND II\n\nنسخه 1.0\n\nبرای نمایش روی برنامه‌های دیگر، مجوز پنجره شناور را فعال کنید."
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(start)\n
        val notificationAccess = Button(this).apply {
            text = "فعال‌سازی دسترسی اعلان‌ها"
            setOnClickListener {
                startActivity(
                    Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
                )
            }
        }

        root.addView(notificationAccess)

        root.addView(stop)
        root.addView(info)

        setContentView(root)
    }
}
