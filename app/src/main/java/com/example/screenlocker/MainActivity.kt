package com.example.screenlocker

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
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

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(36, 48, 36, 48)
            layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
        }

        val title = TextView(this).apply {
            text = "قفل خودکار صفحه"
            textSize = 25f
            gravity = Gravity.CENTER
        }
        val description = TextView(this).apply {
            text = "پس از پایان زمان، صفحه گوشی با قفل معمول اندروید قفل می‌شود."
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
            val minutes = input.text.toString().toLongOrNull()
            if (minutes == null || minutes < 1L || minutes > 10080L) {
                toast("زمان را بین ۱ تا ۱۰۰۸۰ دقیقه وارد کنید")
                return@setOnClickListener
            }

            if (!Settings.canDrawOverlays(this)) {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                )
                toast("دسترسی نمایش روی برنامه‌های دیگر را فعال کنید")
                return@setOnClickListener
            }

            val manager = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val admin = ComponentName(this, LockAdmin::class.java)
            if (!manager.isAdminActive(admin)) {
                startActivity(Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                    putExtra(
                        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "این دسترسی فقط برای قفل معمولی صفحه پس از پایان تایمر استفاده می‌شود."
                    )
                })
                toast("دسترسی قفل صفحه را تأیید کنید و دوباره شروع را بزنید")
                return@setOnClickListener
            }

            if (Build.VERSION.SDK_INT >= 33) {
                notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }

            val serviceIntent = Intent(this, TimerService::class.java)
                .putExtra(TimerService.EXTRA_DURATION, minutes * 60_000L)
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
