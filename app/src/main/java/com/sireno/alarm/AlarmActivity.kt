package com.sireno.alarm

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.random.Random

class AlarmActivity : Activity() {
    private var ringtone: Ringtone? = null
    private lateinit var question: TextView
    private lateinit var answer: EditText
    private var correctAnswer = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
        showScreen()
        makeQuestion()
        startSound()
    }

    private fun makeQuestion() {
        val a = Random.nextInt(3, 20)
        val b = Random.nextInt(2, 15)
        correctAnswer = a + b
        question.text = "$a + $b = ?"
    }

    private fun showScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 32, 28, 32)
            setBackgroundColor(0xFF101116.toInt())
        }
        val title = TextView(this).apply {
            text = "ПОРА ПРОСЫПАТЬСЯ"
            textSize = 26f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        question = TextView(this).apply {
            textSize = 38f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 28, 0, 20)
        }
        answer = EditText(this).apply {
            hint = "Твой ответ"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFFB8BAC5.toInt())
            gravity = Gravity.CENTER
        }
        val button = Button(this).apply {
            text = "ВЫКЛЮЧИТЬ БУДИЛЬНИК"
            setOnClickListener { checkAnswer() }
        }
        root.addView(title)
        root.addView(question)
        root.addView(answer)
        root.addView(button)
        setContentView(root)
    }

    private fun startSound() {
        try {
            ringtone = RingtoneManager.getRingtone(
                this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            )
            if (Build.VERSION.SDK_INT >= 28) ringtone?.isLooping = true
            ringtone?.play()
        } catch (_: Exception) { }
    }

    private fun checkAnswer() {
        val value = answer.text.toString().toIntOrNull()
        if (value == correctAnswer) {
            ringtone?.stop()
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .cancel(AlarmReceiver.NOTIFICATION_ID)
            finish()
        } else {
            Toast.makeText(this, "Неверно. Попробуй ещё раз!", Toast.LENGTH_SHORT).show()
            answer.text.clear()
            makeQuestion()
        }
    }

    override fun onDestroy() {
        ringtone?.stop()
        super.onDestroy()
    }
}
