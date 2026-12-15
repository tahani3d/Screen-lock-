package com.example.screenlocker

import android.app.*
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.CountDownTimer
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView

class TimerService : Service() {

    private var timer: CountDownTimer? = null
    private var wm: WindowManager? = null
    private var tv: TextView? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val total = intent?.getLongExtra("ms", 0L) ?: 0L
        if (total <= 0) { stopSelf(); return START_NOT_STICKY }
        startAsForeground()
        timer?.cancel()
        removeOverlay()

        val showAt = (total * 0.2).toLong()   // وقتی ۲۰٪ باقی مانده
        timer = object : CountDownTimer(total, 250) {
            override fun onTick(left: Long) {
                if (left <= showAt) {
                    if (tv == null) addOverlay()
                    val s = (left + 999) / 1000
                    tv?.text = "%02d:%02d".format(s / 60, s % 60)
                    tv?.setTextColor(if (s <= 20) Color.RED else Color.WHITE)
                }
            }
            override fun onFinish() {
                val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                if (dpm.isAdminActive(ComponentName(this@TimerService, LockAdmin::class.java)))
                    dpm.lockNow()
                removeOverlay()
                stopSelf()
            }
        }.start()
        return START_NOT_STICKY
    }

    private fun addOverlay() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        tv = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.WHITE)
            setShadowLayer(4f, 0f, 0f, Color.BLACK) // خوانایی روی هر زمینه
            setBackgroundColor(Color.TRANSPARENT)
            isClickable = false
            isFocusable = false
            setTextIsSelectable(false)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 24
        }
        wm?.addView(tv, lp)
    }

    private fun removeOverlay() {
        tv?.let { runCatching { wm?.removeView(it) } }
        tv = null
    }

    private fun startAsForeground() {
        val ch = "lock_timer"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(ch, "Lock timer", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, ch)
            .setContentTitle("تایمر قفل صفحه فعال است")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .build()
        if (Build.VERSION.SDK_INT >= 34)
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)
    }

    override fun onDestroy() {
        timer?.cancel()
        removeOverlay()
        super.onDestroy()
    }
}
