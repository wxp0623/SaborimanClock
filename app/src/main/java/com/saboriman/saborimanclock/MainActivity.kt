package com.saboriman.saborimanclock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var timeText: TextView
    private lateinit var dateText: TextView
    private lateinit var weekdayText: TextView
    private lateinit var batteryText: TextView

    private val handler = Handler(Looper.getMainLooper())

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.JAPAN)
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy/M/d", Locale.JAPAN)
    private val weekdayFormatter = DateTimeFormatter.ofPattern("EEEE", Locale.JAPAN)

    private val minuteUpdater = object : Runnable {
        override fun run() {
            updateClock()
            scheduleNextMinute()
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            intent?.let(::updateBattery)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLowPowerWindow()
        setContentView(R.layout.activity_main)
        bindViews()
        updateClock()
    }

    override fun onStart() {
        super.onStart()
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    override fun onResume() {
        super.onResume()
        enterImmersiveMode()
        scheduleNextMinute()
    }

    override fun onPause() {
        handler.removeCallbacks(minuteUpdater)
        super.onPause()
    }

    override fun onStop() {
        unregisterReceiver(batteryReceiver)
        super.onStop()
    }

    private fun configureLowPowerWindow() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableShowWhenLocked()
        window.attributes = window.attributes.apply {
            screenBrightness = LOW_SCREEN_BRIGHTNESS
        }
    }

    @Suppress("DEPRECATION")
    private fun enableShowWhenLocked() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
    }

    private fun bindViews() {
        timeText = findViewById(R.id.timeText)
        dateText = findViewById(R.id.dateText)
        weekdayText = findViewById(R.id.weekdayText)
        batteryText = findViewById(R.id.batteryText)
    }

    private fun enterImmersiveMode() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun updateClock() {
        val now = ZonedDateTime.now()
        timeText.text = timeFormatter.format(now)
        dateText.text = dateFormatter.format(now)
        weekdayText.text = weekdayFormatter.format(now).toCharArray().joinToString("　")
    }

    private fun scheduleNextMinute() {
        handler.removeCallbacks(minuteUpdater)
        val delay = MILLIS_PER_MINUTE - (System.currentTimeMillis() % MILLIS_PER_MINUTE)
        handler.postDelayed(minuteUpdater, delay)
    }

    private fun updateBattery(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val percentage = level * 100 / scale
        val status = intent.getIntExtra(
            BatteryManager.EXTRA_STATUS,
            BatteryManager.BATTERY_STATUS_UNKNOWN
        )
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        batteryText.text = getString(
            if (charging) R.string.battery_charging else R.string.battery_level,
            percentage
        )
    }

    companion object {
        private const val LOW_SCREEN_BRIGHTNESS = 0.06f
        private const val MILLIS_PER_MINUTE = 60_000L
    }
}
