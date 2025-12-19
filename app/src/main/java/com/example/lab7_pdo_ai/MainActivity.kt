package com.example.lab7_pdo_ai

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val etTopic = findViewById<EditText>(R.id.etTopic)
        val btnStart = findViewById<Button>(R.id.btnStart)
        val tvCountLabel = findViewById<TextView>(R.id.tvCountLabel)
        val seekBarCount = findViewById<SeekBar>(R.id.seekBarCount)

        var questionsCount = 5

        seekBarCount.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                questionsCount = progress + 3
                tvCountLabel.text = "Кількість питань: $questionsCount"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        btnStart.setOnClickListener {
            val topic = etTopic.text.toString().trim()
            if (topic.isNotEmpty()) {
                val intent = Intent(this, GameActivity::class.java)
                intent.putExtra("TOPIC", topic)
                intent.putExtra("COUNT", questionsCount) // Передаємо кількість
                startActivity(intent)
            } else {
                Toast.makeText(this, "Введіть тему!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}