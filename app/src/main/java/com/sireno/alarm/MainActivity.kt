package com.sireno.alarm

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var status: TextView
    private val requestCode = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        requestNotificationPermission()
        refreshStatus()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
            setBackgroundColor(0xFF101116.toInt())
        }
        val title = TextView(this).apply {
            text = "SIRENØ"
            textSize = 34f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "БУДИЛЬНИК, КОТОРЫЙ НЕ ДАСТ ПРОСПАТЬ"
            textSize = 12f
            setTextColor(0xFFB8BAC5.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 32)
        }
        status = TextView(this).apply {
            textSize = 18f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 28)
        }
        val setButton = Button(this).apply {
            text = "УСТАНОВИТЬ БУДИЛЬНИК"
            setOnClickListener { chooseTime() }
        }
        val cancelButton = Button(this).apply {
            text = "ОТМЕНИТЬ БУДИЛЬНИК"
            setOnClickListener { cancelAlarm() }
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(status)
        root.addView(setButton)
        root.addView(cancelButton)
        setContentView(root)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 20)
        }
    }

    private fun chooseTime() {
        val now = Calendar.getInstance()
        TimePickerDialog(this, { _, hour, minute ->
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
            }
            scheduleAlarm(target.timeInMillis)
        }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show()
    }

    private fun scheduleAlarm(time: Long) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            Toast.makeText(this, "Разреши точные будильники и нажми кнопку ещё раз", Toast.LENGTH_LONG).show()
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
            return
        }
        val intent = Intent(this, AlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            this, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(time, null), pending)
        getSharedPreferences("sireno", MODE_PRIVATE).edit().putLong("alarm_time", time).apply()
        refreshStatus()
        Toast.makeText(this, "Будильник установлен", Toast.LENGTH_SHORT).show()
    }

    private fun cancelAlarm() {
        val intent = Intent(this, AlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            this, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        (getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
        getSharedPreferences("sireno", MODE_PRIVATE).edit().remove("alarm_time").apply()
        refreshStatus()
        Toast.makeText(this, "Будильник отменён", Toast.LENGTH_SHORT).show()
    }

    private fun refreshStatus() {
        val time = getSharedPreferences("sireno", MODE_PRIVATE).getLong("alarm_time", 0L)
        status.text = if (time > System.currentTimeMillis()) {
            "Следующий сигнал: " + SimpleDateFormat("dd.MM  HH:mm", Locale.getDefault()).format(time)
        } else {
            "Будильник не установлен"
        }
    }
}
