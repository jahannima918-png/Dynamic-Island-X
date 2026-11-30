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
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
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

        val notificationAccess = Button(this).apply {
            text = "فعال‌سازی دسترسی اعلان‌ها و موزیک"
            setOnClickListener {
                startActivity(
                    Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
                )
            }
        }

        val stop = Button(this).apply {
            text = "خاموش کردن داینامیک آیلند"
            setOnClickListener {
                stopService(
                    Intent(this@MainActivity, IslandService::class.java)
                )
            }
        }

        val info = TextView(this).apply {
            text = "\nDARIA BOND II\n\nنسخه جدید با پشتیبانی صفحه قفل و موزیک"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(start)
        root.addView(notificationAccess)
        root.addView(stop)
        root.addView(info)

        setContentView(root)
    }
}
