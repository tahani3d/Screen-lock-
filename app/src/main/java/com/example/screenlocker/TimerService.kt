package com.example.screenlocker

import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.CountDownTimer
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import java.util.Locale

class TimerService : Service() {

    companion object {
        const val EXTRA_DURATION = "duration_ms"
        const val PREFS_NAME = "screen_locker_state"
        const val KEY_ACTIVE_UNTIL = "active_until"
        private const val NOTIFICATION_ID = 41
        private const val CHANNEL_ID = "screen_lock_timer"
    }

    private var timer: CountDownTimer? = null
    private var windowManager: WindowManager? = null
    private var timerView: TextView? = null
    private var pulseAnimator: ValueAnimator? = null
    private var toneGenerator: ToneGenerator? = null
    private var lastBeepSecond = Long.MIN_VALUE
    private var lastPulseSecond = Long.MIN_VALUE
    private var finishedNormally = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (timer != null) return START_NOT_STICKY

        val duration = intent?.getLongExtra(EXTRA_DURATION, 0L) ?: 0L
        if (duration <= 0L) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_ACTIVE_UNTIL, System.currentTimeMillis() + duration)
            .apply()

        startAsForeground()
        lastBeepSecond = Long.MIN_VALUE
        lastPulseSecond = Long.MIN_VALUE
        toneGenerator?.release()
        toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, 100)

        timer = object : CountDownTimer(duration, 100L) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = (millisUntilFinished + 999L) / 1000L
                val label = String.format(Locale.US, "%02d:%02d", seconds / 60L, seconds % 60L)

                if (seconds in 1L..10L && seconds != lastBeepSecond) {
                    lastBeepSecond = seconds
                    try {
                        toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
                    } catch (_: Exception) {
                    }
                }

                if (seconds in 1L..10L) {
                    if (timerView == null) showFullScreenPulse()
                    pulseOncePerSecond(label, millisUntilFinished)
                } else {
                    removeTimerOverlay()
                }
            }

            override fun onFinish() {
                finishedNormally = true
                removeTimerOverlay()
                toneGenerator?.release()
                toneGenerator = null
                clearActiveTimer()
                ScreenOffAccessibilityService.turnScreenOff()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }.start()

        return START_NOT_STICKY
    }

    private fun showFullScreenPulse() {
        val view = TextView(this).apply {
            textSize = 104f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(Color.RED)
            setBackgroundColor(Color.TRANSPARENT)
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            alpha = 0f
            includeFontPadding = false
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        timerView = view
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }
        windowManager?.addView(view, params)
    }

    private fun pulseOncePerSecond(label: String, millisLeft: Long) {
        val view = timerView ?: return
        val secondBucket = (millisLeft + 999L) / 1000L
        if (secondBucket == lastPulseSecond) return
        lastPulseSecond = secondBucket
        view.text = label
        pulseAnimator?.cancel()
        view.alpha = 0f
        pulseAnimator = ValueAnimator.ofFloat(0f, 1f, 0f).apply {
            duration = 1000L
            addUpdateListener { animation -> view.alpha = animation.animatedValue as Float }
            start()
        }
    }

    private fun removeTimerOverlay() {
        pulseAnimator?.cancel()
        pulseAnimator = null
        timerView?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (_: Exception) {
            }
        }
        timerView = null
        lastPulseSecond = Long.MIN_VALUE
    }

    private fun clearActiveTimer() {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ACTIVE_UNTIL)
            .apply()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun startAsForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Screen lock timer", NotificationManager.IMPORTANCE_LOW)
        )
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("تایمر خاموش شدن صفحه فعال است")
            .setContentText("پس از پایان زمان، نمایشگر خاموش می‌شود")
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onDestroy() {
        timer?.cancel()
        timer = null
        removeTimerOverlay()
        toneGenerator?.release()
        toneGenerator = null
        if (!finishedNormally) clearActiveTimer()
        super.onDestroy()
    }
}