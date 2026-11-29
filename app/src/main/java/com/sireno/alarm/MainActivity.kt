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
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var alarmList: LinearLayout
    private lateinit var clockText: TextView
    private val prefs by lazy { getSharedPreferences("sireno", MODE_PRIVATE) }
    private val alarms = mutableListOf<AlarmItem>()

    data class AlarmItem(val id: Int, val time: Long, var enabled: Boolean)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadAlarms()
        buildScreen()
        requestNotificationPermission()
        refreshClock()
        rescheduleEnabledAlarms()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(22), dp(22), dp(20))
            setBackgroundColor(0xFF0B0D13.toInt())
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = TextView(this).apply {
            text = "SIRENØ"
            textSize = 27f
            setTextColor(0xFFFFFFFF.toInt())
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        val badge = TextView(this).apply {
            text = "ALARM MODE"
            textSize = 10f
            setTextColor(0xFF9B8CFF.toInt())
            setPadding(dp(10), dp(7), dp(10), dp(7))
            setBackgroundColor(0xFF211D39.toInt())
        }
        header.addView(brand)
        header.addView(badge)

        val welcome = TextView(this).apply {
            text = "Пора просыпаться по-новому."
            textSize = 15f
            setTextColor(0xFF9DA3B4.toInt())
            setPadding(0, dp(7), 0, dp(22))
        }

        val clockCard = card()
        val small = TextView(this).apply {
            text = "ТЕКУЩЕЕ ВРЕМЯ"
            textSize = 11f
            setTextColor(0xFF9DA3B4.toInt())
            letterSpacing = 0.12f
        }
        clockText = TextView(this).apply {
            textSize = 43f
            setTextColor(0xFFFFFFFF.toInt())
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setPadding(0, dp(5), 0, 0)
        }
        val helper = TextView(this).apply {
            text = "Создай будильник и начни день вовремя"
            textSize = 13f
            setTextColor(0xFF9DA3B4.toInt())
        }
        clockCard.addView(small)
        clockCard.addView(clockText)
        clockCard.addView(helper)
        root.addView(header)
        root.addView(welcome)
        root.addView(clockCard)

        val section = TextView(this).apply {
            text = "ТВОИ БУДИЛЬНИКИ"
            textSize = 12f
            letterSpacing = 0.1f
            setTextColor(0xFFB9B5D8.toInt())
            setPadding(0, dp(25), 0, dp(12))
        }
        root.addView(section)

        val scroll = ScrollView(this)
        alarmList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(alarmList)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val addButton = Button(this).apply {
            text = "+  ДОБАВИТЬ БУДИЛЬНИК"
            textSize = 14f
            setOnClickListener { chooseTime() }
        }
        root.addView(addButton, LinearLayout.LayoutParams(-1, dp(54)))
        val footer = TextView(this).apply {
            text = "Математическое задание для отключения уже включено"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(0xFF858B9D.toInt())
            setPadding(0, dp(12), 0, 0)
        }
        root.addView(footer)
        setContentView(root)
        renderAlarms()
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(17), dp(18), dp(17))
        setBackgroundColor(0xFF171A24.toInt())
        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = dp(10)
        layoutParams = params
    }

    private fun renderAlarms() {
        if (!::alarmList.isInitialized) return
        alarmList.removeAllViews()
        if (alarms.isEmpty()) {
            val empty = TextView(this).apply {
                text = "Пока нет будильников.\nНажми кнопку ниже, чтобы добавить первый."
                textSize = 14f
                setTextColor(0xFF9298AA.toInt())
                gravity = Gravity.CENTER
                setPadding(dp(18), dp(28), dp(18), dp(28))
                setBackgroundColor(0xFF171A24.toInt())
            }
            alarmList.addView(empty)
            return
        }

        alarms.sortedBy { it.time }.forEach { item ->
            val outer = card()
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val info = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            }
            val time = TextView(this).apply {
                text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(item.time)
                textSize = 34f
                setTextColor(if (item.enabled) 0xFFFFFFFF.toInt() else 0xFF777D8E.toInt())
                typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            }
            val date = TextView(this).apply {
                val now = Calendar.getInstance()
                val alarmDate = Calendar.getInstance().apply { timeInMillis = item.time }
                val label = if (now.get(Calendar.DAY_OF_YEAR) == alarmDate.get(Calendar.DAY_OF_YEAR) &&
                    now.get(Calendar.YEAR) == alarmDate.get(Calendar.YEAR)) "Сегодня"
                else "Завтра"
                text = "$label  •  Математическое задание"
                textSize = 12f
                setTextColor(0xFF9DA3B4.toInt())
            }
            info.addView(time)
            info.addView(date)
            val toggle = Button(this).apply {
                text = if (item.enabled) "ВКЛ" else "ВЫКЛ"
                textSize = 11f
                setOnClickListener { toggleAlarm(item) }
            }
            row.addView(info)
            row.addView(toggle)
            outer.addView(row)
            val delete = TextView(this).apply {
                text = "Удалить"
                textSize = 12f
                setTextColor(0xFFFF8B91.toInt())
                setPadding(0, dp(13), 0, 0)
                setOnClickListener { removeAlarm(item) }
            }
            outer.addView(delete)
            alarmList.addView(outer)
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
            val id = (System.currentTimeMillis() % 2_000_000_000L).toInt()
            val item = AlarmItem(id, target.timeInMillis, true)
            alarms.add(item)
            saveAlarms()
            if (scheduleAlarm(item)) {
                renderAlarms()
                Toast.makeText(this, "Будильник добавлен", Toast.LENGTH_SHORT).show()
            } else {
                alarms.remove(item)
                saveAlarms()
            }
        }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show()
    }

    private fun scheduleAlarm(item: AlarmItem): Boolean {
        val manager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms()) {
            Toast.makeText(this, "Разреши точные будильники и повтори", Toast.LENGTH_LONG).show()
            val settingsIntent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(settingsIntent)
            return false
        }
        val pending = alarmPendingIntent(item.id)
        manager.setAlarmClock(AlarmManager.AlarmClockInfo(item.time, null), pending)
        return true
    }

    private fun alarmPendingIntent(id: Int): PendingIntent {
        val intent = Intent(this, AlarmReceiver::class.java)
        return PendingIntent.getBroadcast(
            this, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun toggleAlarm(item: AlarmItem) {
        item.enabled = !item.enabled
        if (item.enabled) {
            if (!scheduleAlarm(item)) item.enabled = false
        } else {
            (getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(alarmPendingIntent(item.id))
        }
        saveAlarms()
        renderAlarms()
    }

    private fun removeAlarm(item: AlarmItem) {
        (getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(alarmPendingIntent(item.id))
        alarms.removeAll { it.id == item.id }
        saveAlarms()
        renderAlarms()
        Toast.makeText(this, "Будильник удалён", Toast.LENGTH_SHORT).show()
    }

    private fun loadAlarms() {
        alarms.clear()
        val data = prefs.getString("alarm_list", "[]") ?: "[]"
        try {
            val array = JSONArray(data)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                alarms.add(AlarmItem(obj.getInt("id"), obj.getLong("time"), obj.getBoolean("enabled")))
            }
        } catch (_: Exception) {
            alarms.clear()
        }
    }

    private fun saveAlarms() {
        val array = JSONArray()
        alarms.forEach { item ->
            array.put(JSONObject().put("id", item.id).put("time", item.time).put("enabled", item.enabled))
        }
        prefs.edit().putString("alarm_list", array.toString()).apply()
    }

    private fun rescheduleEnabledAlarms() {
        alarms.filter { it.enabled && it.time > System.currentTimeMillis() }.forEach { scheduleAlarm(it) }
        alarms.filter { it.time <= System.currentTimeMillis() }.forEach { it.enabled = false }
        saveAlarms()
        renderAlarms()
    }

    private fun refreshClock() {
        clockText.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(System.currentTimeMillis())
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 20)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
