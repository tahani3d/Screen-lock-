package com.example.screenlocker

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val activeUntil = getSharedPreferences(TimerService.PREFS_NAME, MODE_PRIVATE)
            .getLong(TimerService.KEY_ACTIVE_UNTIL, 0L)
        if (activeUntil > System.currentTimeMillis()) {
            toast("تایمر در حال اجراست؛ امکان شروع تایمر جدید وجود ندارد")
            finish()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(36, 48, 36, 48)
            layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
        }

        val title = TextView(this).apply {
            text = "خاموشی خودکار صفحه"
            textSize = 25f
            gravity = Gravity.CENTER
        }
        val description = TextView(this).apply {
            text = "در پایان زمان، فقط نمایشگر خاموش می‌شود؛ برنامه رمز یا قفل امنیتی جدیدی تنظیم نمی‌کند."
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 24)
        }
        val input = EditText(this).apply {
            hint = "مدت زمان به دقیقه"
            setText("10")
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            gravity = Gravity.CENTER
        }
        val start = Button(this).apply { text = "شروع تایمر" }
        val stop = Button(this).apply { text = "لغو تایمر" }

        root.addView(title)
        root.addView(description)
        root.addView(input)
        root.addView(start)
        root.addView(stop)
        setContentView(root)

        start.setOnClickListener {
            val currentEnd = getSharedPreferences(TimerService.PREFS_NAME, MODE_PRIVATE)
                .getLong(TimerService.KEY_ACTIVE_UNTIL, 0L)
            if (currentEnd > System.currentTimeMillis()) {
                toast("یک تایمر از قبل فعال است")
                finish()
                return@setOnClickListener
            }

            val minutes = input.text.toString().toLongOrNull()
            if (minutes == null || minutes < 1L || minutes > 10080L) {
                toast("زمان را بین ۱ تا ۱۰۰۸۰ دقیقه وارد کنید")
                return@setOnClickListener
            }

            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                toast("دسترسی نمایش روی برنامه‌های دیگر را فعال کنید")
                return@setOnClickListener
            }

            if (!ScreenOffAccessibilityService.isEnabled(this)) {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                toast("سرویس دسترس‌پذیری قفل صفحه را فعال کنید")
                return@setOnClickListener
            }

            val duration = minutes * 60_000L
            getSharedPreferences(TimerService.PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putLong(TimerService.KEY_ACTIVE_UNTIL, System.currentTimeMillis() + duration)
                .commit()

            if (Build.VERSION.SDK_INT >= 33) {
                notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }

            val serviceIntent = Intent(this, TimerService::class.java)
                .putExtra(TimerService.EXTRA_DURATION, duration)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(serviceIntent)
            else startService(serviceIntent)

            toast("تایمر شروع شد")
            moveTaskToBack(true)
        }

        stop.setOnClickListener {
            stopService(Intent(this, TimerService::class.java))
            toast("تایمر لغو شد")
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}