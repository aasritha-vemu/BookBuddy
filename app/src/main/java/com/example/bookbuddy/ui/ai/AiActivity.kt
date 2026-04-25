package com.example.bookbuddy.ui.ai

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.provider.MediaStore
import android.Manifest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.bookbuddy.BuildConfig
import com.example.bookbuddy.databinding.ActivityAiBinding
import com.example.bookbuddy.ui.common.isNetworkAvailable
import com.example.bookbuddy.ui.common.requireAuthenticatedUser
import com.example.bookbuddy.ui.common.runEntranceAnimation
import com.example.bookbuddy.ui.common.showAppToast
import com.example.bookbuddy.ui.data.model.ChatMessage
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.launch

class AiActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAiBinding
    private lateinit var adapter: ChatAdapter
    private val messages = mutableListOf<ChatMessage>()
    private var capturedBitmap: Bitmap? = null

    private val aiModel by lazy {
        GenerativeModel(
            modelName = "gemini-2.0-flash",
            apiKey = BuildConfig.GEMINI_API_KEY
        )
    }

    private val cameraLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                capturedBitmap = result.data?.extras?.get("data") as? Bitmap
                showAppToast("Cover ready for analysis.")
            }
        }

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                launchCamera()
            } else {
                showAppToast("Camera permission is required to scan a cover.")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAiBinding.inflate(layoutInflater)
        setContentView(binding.root)

        requireAuthenticatedUser() ?: return
        setupChat()
        binding.inputArea.runEntranceAnimation()
        binding.btnSend.setOnClickListener { sendPrompt() }
        binding.btnAttach.setOnClickListener { handleCameraAction() }
    }

    private fun setupChat() {
        adapter = ChatAdapter(messages)
        binding.rvChat.layoutManager = LinearLayoutManager(this).apply { stackFromEnd = true }
        binding.rvChat.adapter = adapter
        addMessage("Greetings Architect. How shall we expand the library today?", false)
    }

    private fun sendPrompt() {
        val userText = binding.etMessage.text.toString().trim()
        if (userText.isEmpty() && capturedBitmap == null) return

        binding.btnSend.isEnabled = false
        addMessage(userText.ifEmpty { "Scanning cover..." }, true)
        binding.etMessage.text?.clear()
        addMessage("Architect is thinking...", false)

        if (BuildConfig.GEMINI_API_KEY.isBlank() || !isNetworkAvailable()) {
            respondWithFallback(userText)
            return
        }

        lifecycleScope.launch {
            try {
                val response = if (capturedBitmap != null) {
                    val input = content {
                        image(capturedBitmap!!)
                        text("Context: You are a librarian. $userText")
                    }
                    aiModel.generateContent(input)
                } else {
                    aiModel.generateContent("Context: You are a librarian. $userText")
                }

                removeTyping()
                addMessage(response.text ?: "The Architect has no answer for this.", false)
                capturedBitmap = null
            } catch (e: Exception) {
                removeTyping()
                respondWithFallback(userText, e.localizedMessage)
            } finally {
                binding.btnSend.isEnabled = true
            }
        }
    }

    private fun respondWithFallback(userText: String, errorMessage: String? = null) {
        removeTyping()
        val fallback = buildFallbackReply(userText, errorMessage, capturedBitmap != null)
        addMessage(fallback, false)
        capturedBitmap = null
        binding.btnSend.isEnabled = true
    }

    private fun buildFallbackReply(userText: String, errorMessage: String?, hasImage: Boolean): String {
        val normalized = userText.trim().lowercase()
        val prefix = when {
            errorMessage.isNullOrBlank() -> "Offline assistant mode is active."
            errorMessage.contains("quota", ignoreCase = true) ||
                errorMessage.contains("resource exhausted", ignoreCase = true) ->
                "Gemini quota is unavailable right now, so I switched to free offline assistant mode."
            errorMessage.contains("not found", ignoreCase = true) ->
                "The cloud AI model is unavailable, so I switched to offline assistant mode."
            else -> "The cloud AI is unavailable right now, so I switched to offline assistant mode."
        }

        val reply = when {
            hasImage -> "I cannot analyze images without the online AI, but if you type the book title or author, I can still help you organize it or suggest similar genres."
            normalized.isBlank() -> "Ask me for a reading recommendation, summary help, or study motivation."
            normalized in setOf("hi", "hello", "hey") -> "Hi. I can still help with book suggestions, reading plans, quiz prep, and shelf organization."
            "recommend" in normalized || "suggest" in normalized ->
                "Tell me your favorite genre, mood, or a book you liked, and I will suggest what to read next."
            "summary" in normalized || "summarize" in normalized ->
                "Type the title and author, and I will help you draft a short study-style summary."
            "exam" in normalized || "study" in normalized || "quiz" in normalized ->
                "I can help you revise by making quick questions on author, genre, and key ideas from your books."
            "motivate" in normalized || "motivation" in normalized ->
                "Try reading just 10 pages today. Small progress is enough, especially when you are busy."
            "book" in normalized || "read" in normalized ->
                "I can help you choose your next book, track reading goals, or turn a book into quiz questions."
            else ->
                "I can still help in offline mode. Ask for recommendations, summaries, reading goals, or quiz questions."
        }

        return "$prefix\n\n$reply"
    }

    private fun addMessage(text: String, isUser: Boolean) {
        adapter.addMessage(ChatMessage(text, isUser))
        binding.rvChat.smoothScrollToPosition(messages.size - 1)
    }

    private fun removeTyping() {
        if (messages.isNotEmpty() && messages.last().message == "Architect is thinking...") {
            val index = messages.size - 1
            messages.removeAt(index)
            adapter.notifyItemRemoved(index)
        }
    }

    private fun handleCameraAction() {
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
            showAppToast("This device does not have a camera.")
            return
        }

        val cameraPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
        if (cameraPermission == PackageManager.PERMISSION_GRANTED) {
            launchCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCamera() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        if (intent.resolveActivity(packageManager) != null) {
            cameraLauncher.launch(intent)
        } else {
            showAppToast("No camera app is available on this device.")
        }
    }
}
