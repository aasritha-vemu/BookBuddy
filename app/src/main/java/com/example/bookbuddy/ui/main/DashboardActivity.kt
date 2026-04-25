package com.example.bookbuddy.ui.main

import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.bookbuddy.databinding.ActivityDashboardBinding
import com.example.bookbuddy.ui.ai.AiActivity
import com.example.bookbuddy.ui.auth.ProfileActivity
import com.example.bookbuddy.ui.book.AddBookActivity
import com.example.bookbuddy.ui.book.BookDetailActivity
import com.example.bookbuddy.ui.book.ShelfActivity
import com.example.bookbuddy.ui.common.requireAuthenticatedUser
import com.example.bookbuddy.ui.common.runEntranceAnimation
import com.example.bookbuddy.ui.common.showAppToast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlin.math.sqrt

class DashboardActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var binding: ActivityDashboardBinding
    private lateinit var sensorManager: SensorManager
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private var lastShakeAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager

        val user = requireAuthenticatedUser(auth) ?: return
        setupClicks()
        animateCards()
        loadWelcomeMessage(user.uid)
    }

    private fun loadWelcomeMessage(uid: String) {
        db.collection("users").document(uid).get().addOnSuccessListener {
            val name = it.getString("name")?.split(" ")?.firstOrNull() ?: "Reader"
            binding.tvWelcome.text = "Welcome back, $name"
        }
    }

    private fun setupClicks() {
        binding.cardMyBooks.setOnClickListener { startActivity(Intent(this, ShelfActivity::class.java)) }
        binding.cardAddBook.setOnClickListener { startActivity(Intent(this, AddBookActivity::class.java)) }
        binding.cardAiChat.setOnClickListener { startActivity(Intent(this, AiActivity::class.java)) }
        binding.cardQuiz.setOnClickListener { startActivity(Intent(this, QuizActivity::class.java)) }
        binding.cardWeb.setOnClickListener { startActivity(Intent(this, StatsActivity::class.java)) }
        binding.ivUserProfile.setOnClickListener { startActivity(Intent(this, ProfileActivity::class.java)) }
    }

    private fun animateCards() {
        listOf(
            binding.cardAiChat,
            binding.cardWeb,
            binding.cardQuiz,
            binding.cardMyBooks,
            binding.cardAddBook
        ).forEachIndexed { index, view ->
            view.alpha = 0f
            view.translationY = 36f
            view.postDelayed({
                view.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(280)
                    .start()
            }, index * 80L)
        }
        binding.headerDashboard.runEntranceAnimation()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val x = event?.values?.getOrNull(0) ?: 0f
        val y = event?.values?.getOrNull(1) ?: 0f
        val z = event?.values?.getOrNull(2) ?: 0f
        val acceleration = sqrt(x * x + y * y + z * z) - SensorManager.GRAVITY_EARTH

        val now = System.currentTimeMillis()
        if (acceleration > 12 && now - lastShakeAt > 1_500) {
            lastShakeAt = now
            suggestRandomBook()
        }
    }

    private fun suggestRandomBook() {
        val uid = auth.currentUser?.uid ?: return
        db.collection("users").document(uid).collection("my_shelf").get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    showAppToast("Add a few books first and then shake again.")
                    return@addOnSuccessListener
                }

                val book = snapshot.documents.random()
                val title = book.getString("title").orEmpty()
                val author = book.getString("author").orEmpty()
                showAppToast("Try reading $title by $author")

                startActivity(Intent(this, BookDetailActivity::class.java).apply {
                    putExtra("book_id", book.id)
                    putExtra("book_title", title)
                    putExtra("book_author", author)
                    putExtra("book_genre", book.getString("genre").orEmpty())
                    putExtra("book_pages", book.getLong("pages")?.toInt() ?: 0)
                    putExtra("book_status", book.getString("status").orEmpty())
                })
            }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onResume() {
        super.onResume()
        requireAuthenticatedUser(auth) ?: return
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }
}
