#!/data/data/com.termux/files/usr/bin/bash
set -e

mkdir -p app/src/main/java/com/digino/dynamicisland
mkdir -p app/src/main/res/values
mkdir -p .github/workflows

cat > settings.gradle.kts <<'EOF'
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "DynamicIslandX"
include(":app")
EOF

cat > build.gradle.kts <<'EOF'
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
}
EOF

cat > gradle.properties <<'EOF'
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
EOF

cat > app/build.gradle.kts <<'EOF'
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.digino.dynamicisland"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.digino.dynamicisland"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
}
EOF

cat > app/src/main/res/values/styles.xml <<'EOF'
<resources>
    <style name="AppTheme" parent="@android:style/Theme.Material.Light.NoActionBar">
        <item name="android:fontFamily">sans</item>
        <item name="android:colorAccent">#D9B76E</item>
        <item name="android:statusBarColor">#080808</item>
        <item name="android:navigationBarColor">#080808</item>
        <item name="android:windowLightStatusBar">false</item>
    </style>
</resources>
EOF

cat > app/src/main/AndroidManifest.xml <<'EOF'
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW"/>
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE"/>
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE"/>
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>

    <application
        android:theme="@style/AppTheme"
        android:label="Dynamic Island X"
        android:allowBackup="false">

        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN"/>
                <category android:name="android.intent.category.LAUNCHER"/>
            </intent-filter>
        </activity>

        <service
            android:name=".IslandService"
            android:exported="false"
            android:foregroundServiceType="specialUse">
            <property
                android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE"
                android:value="Display interactive Dynamic Island overlay"/>
        </service>

    </application>
</manifest>
EOF

cat > app/src/main/java/com/digino/dynamicisland/MainActivity.kt <<'EOF'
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
        root.addView(start)
        root.addView(stop)
        root.addView(info)

        setContentView(root)
    }
}
EOF

cat > app/src/main/java/com/digino/dynamicisland/IslandService.kt <<'EOF'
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
EOF

cat > .github/workflows/build.yml <<'EOF'
name: Build Dynamic Island X

on:
  workflow_dispatch:
  push:
    branches: [main]

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout
        uses: actions/checkout@v4

      - name: Setup Java
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: 17

      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: 8.9

      - name: Build APK
        run: gradle assembleDebug

      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: Dynamic-Island-X-APK
          path: app/build/outputs/apk/debug/*.apk
EOF

echo "ALL PROJECT FILES CREATED"
