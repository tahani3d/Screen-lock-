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
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {

    private val notifPerm = registerForActivityResult(
        ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
            layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
        }
        val input = EditText(this).apply {
            hint = "مدت (دقیقه)"
            setText("10")
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            gravity = Gravity.CENTER
        }
        val start = Button(this).apply { text = "شروع" }
        val stop = Button(this).apply { text = "توقف" }
        root.addView(input); root.addView(start); root.addView(stop)
        setContentView(root)

        start.setOnClickListener {
            val minutes = input.text.toString().toLongOrNull() ?: return@setOnClickListener
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
                toast("دسترسی نمایش روی بقیه برنامه‌ها را بدهید")
                return@setOnClickListener
            }
            val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val admin = ComponentName(this, LockAdmin::class.java)
            if (!dpm.isAdminActive(admin)) {
                startActivity(Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                    putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "برای قفل کردن صفحه پس از پایان تایمر لازم است")
                })
                return@setOnClickListener
            }
            if (Build.VERSION.SDK_INT >= 33) notifPerm.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            startForegroundService(Intent(this, TimerService::class.java)
                .putExtra("ms", minutes * 60_000L))
            toast("تایمر شروع شد")
            moveTaskToBack(true)
        }
        stop.setOnClickListener {
            stopService(Intent(this, TimerService::class.java))
        }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
