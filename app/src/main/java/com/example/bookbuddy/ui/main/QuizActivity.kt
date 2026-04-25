package com.example.bookbuddy.ui.main

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.bookbuddy.databinding.ActivityQuizBinding
import com.example.bookbuddy.ui.common.requireAuthenticatedUser
import com.example.bookbuddy.ui.common.runEntranceAnimation
import com.example.bookbuddy.ui.common.showAppToast
import com.google.firebase.auth.FirebaseAuth

class QuizActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQuizBinding
    private val auth = FirebaseAuth.getInstance()
    private var score = 0
    private var currentQuestionIndex = 0

    private val questionBank = listOf(
        QuizQuestion("Who wrote Pride and Prejudice?", "Jane Austen"),
        QuizQuestion("Which genre is The Hobbit best known for?", "Fantasy"),
        QuizQuestion("Who created Sherlock Holmes?", "Arthur Conan Doyle"),
        QuizQuestion("What is the surname of Harry Potter's author?", "Rowling"),
        QuizQuestion("Which author wrote 1984?", "George Orwell"),
        QuizQuestion("What type of book is a biography about a person's own life called?", "Autobiography"),
        QuizQuestion("Who wrote The Alchemist?", "Paulo Coelho"),
        QuizQuestion("Which genre focuses on future technology and space travel?", "Science Fiction")
    ).shuffled()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQuizBinding.inflate(layoutInflater)
        setContentView(binding.root)

        requireAuthenticatedUser(auth) ?: return
        binding.quizCard.runEntranceAnimation()

        showQuestion()
        binding.btnBack.setOnClickListener { finish() }
        binding.btnNextQuestion.setOnClickListener { nextQuestion() }
        binding.btnSubmitQuiz.setOnClickListener { submitAnswer() }
    }

    private fun submitAnswer() {
        val answer = binding.etQuizAnswer.text.toString().trim()
        if (answer.isBlank()) {
            binding.etQuizAnswer.error = "Enter your answer"
            return
        }

        val expected = questionBank[currentQuestionIndex].answer
        if (answer.equals(expected, ignoreCase = true) || expected.contains(answer, ignoreCase = true)) {
            score += 1
            binding.tvQuizFeedback.text = "Correct answer."
            showAppToast("Correct. Nice work.")
        } else {
            binding.tvQuizFeedback.text = "Correct answer: $expected"
            showAppToast("Good try. Keep going.")
        }
        updateScore()
    }

    private fun nextQuestion() {
        currentQuestionIndex = (currentQuestionIndex + 1) % questionBank.size
        binding.etQuizAnswer.text?.clear()
        binding.tvQuizFeedback.text = ""
        showQuestion()
    }

    private fun showQuestion() {
        binding.tvQuizQuestion.text = questionBank[currentQuestionIndex].question
        updateScore()
    }

    private fun updateScore() {
        binding.tvQuizScore.text = "Score: $score / ${questionBank.size}"
    }

    data class QuizQuestion(
        val question: String,
        val answer: String
    )
}
