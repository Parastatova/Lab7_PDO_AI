package com.example.lab7_pdo_ai

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.lifecycle.lifecycleScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class QuestionItem(
    val question: String, val answer: String, val options: List<String>?, val explanation: String?
)
data class GeminiResponse(val candidates: List<Candidate>?)
data class Candidate(val content: Content?)
data class Content(val parts: List<Part>?)
data class Part(val text: String?)

class GameActivity : AppCompatActivity() {

    private val API_KEY = "AIzaSyCb5ZSIpWygKxRLKgA9Eft-fs5W7lXO2KE"

    private lateinit var loadingLayout: LinearLayout
    private lateinit var gameContentLayout: ConstraintLayout
    private lateinit var tvLoadingText: TextView
    private lateinit var tvQuestion: TextView
    private lateinit var tvProgressText: TextView
    private lateinit var tvScore: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvExplanation: TextView
    private lateinit var progressBarGame: ProgressBar
    private lateinit var optionsContainer: LinearLayout
    private lateinit var btnNext: Button

    private var questionsList: List<QuestionItem> = emptyList()
    private var currentQuestionIndex = 0
    private var score = 0
    private var isAnswered = false
    private var targetCount = 5

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)

        loadingLayout = findViewById(R.id.loadingLayout)
        gameContentLayout = findViewById(R.id.gameContentLayout)
        tvLoadingText = findViewById(R.id.tvLoadingText)
        tvQuestion = findViewById(R.id.tvQuestion)
        tvProgressText = findViewById(R.id.tvProgressText)
        tvScore = findViewById(R.id.tvScore)
        tvStatus = findViewById(R.id.tvStatus)
        tvExplanation = findViewById(R.id.tvExplanation)
        progressBarGame = findViewById(R.id.progressBarGame)
        optionsContainer = findViewById(R.id.optionsContainer)
        btnNext = findViewById(R.id.btnNext)

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }

        targetCount = intent.getIntExtra("COUNT", 5)
        btnNext.setOnClickListener {
            currentQuestionIndex++
            showQuestion()
        }

        loadQuestions()
    }

    private fun loadQuestions() {
        val topic = intent.getStringExtra("TOPIC") ?: "Загальне"
        loadingLayout.visibility = View.VISIBLE
        gameContentLayout.visibility = View.GONE
        tvLoadingText.text = "ШІ створює $targetCount питань про $topic..."

        lifecycleScope.launch {
            try {
                val jsonResult = withContext(Dispatchers.IO) {
                    val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$API_KEY")
                    val conn = url.openConnection() as HttpURLConnection
                    conn.requestMethod = "POST"
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.doOutput = true
                    val prompt = "Створи $targetCount питань на тему '$topic'. Дай 4 варіанти, 1 правильний, пояснення на 1 речення. JSON: [{\"question\":\"...\",\"options\":[\"...\"],\"answer\":\"...\",\"explanation\":\"...\"}]. Мова: Українська."
                    val safePrompt = prompt.replace("\"", "\\\"").replace("\n", " ")
                    val writer = OutputStreamWriter(conn.outputStream)
                    writer.write("{ \"contents\": [{ \"parts\": [{ \"text\": \"$safePrompt\" }] }] }")
                    writer.flush()
                    conn.inputStream.bufferedReader().use { it.readText() }
                }
                val response = Gson().fromJson(jsonResult, GeminiResponse::class.java)
                val rawText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                if (rawText != null) {
                    val cleanJson = rawText.replace("```json", "").replace("```", "").trim()
                    questionsList = Gson().fromJson(cleanJson, object : TypeToken<List<QuestionItem>>() {}.type)
                    loadingLayout.visibility = View.GONE
                    gameContentLayout.visibility = View.VISIBLE
                    showQuestion()
                }
            } catch (e: Exception) {
                tvLoadingText.text = "Помилка ШІ. Спробуйте іншу тему."
                e.printStackTrace()
            }
        }
    }

    private fun showQuestion() {
        if (currentQuestionIndex >= questionsList.size) { showFinalResult(); return }
        val q = questionsList[currentQuestionIndex]
        tvQuestion.text = q.question
        tvProgressText.text = "ПИТАННЯ ${currentQuestionIndex + 1} з ${questionsList.size}"
        progressBarGame.progress = ((currentQuestionIndex + 1) * 100) / questionsList.size
        tvStatus.text = ""; tvExplanation.visibility = View.GONE; isAnswered = false; btnNext.visibility = View.GONE
        optionsContainer.removeAllViews()
        q.options?.shuffled()?.forEach { option ->
            val btn = Button(this).apply {
                text = option; isAllCaps = false; setTextColor(Color.parseColor("#334155"))
                setBackgroundResource(R.drawable.bg_option_default)
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, 24) }
                setOnClickListener { if (!isAnswered) checkAnswer(this, option, q.answer, q.explanation) }
            }
            optionsContainer.addView(btn)
        }
    }

    private fun checkAnswer(btn: Button, selected: String, correct: String, explanation: String?) {
        isAnswered = true; btnNext.visibility = View.VISIBLE
        if (selected.trim().equals(correct.trim(), true)) {
            score++; tvScore.text = "Очки: $score"
            setButtonStyle(btn, "#F0FDF4", "#16A34A"); tvStatus.text = "✅ Вірно!"
            tvStatus.setTextColor(Color.parseColor("#16A34A"))
        } else {
            setButtonStyle(btn, "#FEF2F2", "#DC2626"); tvStatus.text = "❌ Невірно"
            tvStatus.setTextColor(Color.parseColor("#DC2626"))
        }
        if (!explanation.isNullOrEmpty()) {
            tvExplanation.text = explanation
            tvExplanation.visibility = View.VISIBLE
        }
    }

    private fun setButtonStyle(btn: Button, bg: String, border: String) {
        btn.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE; cornerRadius = 40f
            setColor(Color.parseColor(bg)); setStroke(5, Color.parseColor(border))
        }
        btn.setTextColor(Color.parseColor(border))
    }

    private fun showFinalResult() {
        optionsContainer.removeAllViews(); tvQuestion.text = "Гру завершено!"
        tvStatus.text = "Ваш результат: $score / ${questionsList.size}"; tvExplanation.visibility = View.GONE; btnNext.visibility = View.GONE
        val restart = Button(this).apply {
            text = "Грати ще раз"; setBackgroundResource(R.drawable.bg_button_primary)
            setTextColor(Color.WHITE); setOnClickListener { loadQuestions() }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, 40, 0, 0) }
        }
        optionsContainer.addView(restart)
    }
}