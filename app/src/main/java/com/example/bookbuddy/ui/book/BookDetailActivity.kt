package com.example.bookbuddy.ui.book

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.bookbuddy.databinding.ActivityBookDetailBinding
import com.example.bookbuddy.ui.common.requireAuthenticatedUser
import com.example.bookbuddy.ui.common.showAppToast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class BookDetailActivity : AppCompatActivity() {
    private lateinit var binding: ActivityBookDetailBinding
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private var bookId: String = ""
    private var currentStatus: String = "To Read"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        requireAuthenticatedUser(auth) ?: return

        bookId = intent.getStringExtra("book_id").orEmpty()
        val title = intent.getStringExtra("book_title").orEmpty()
        val author = intent.getStringExtra("book_author").orEmpty()
        val genre = intent.getStringExtra("book_genre").orEmpty()
        val pages = intent.getIntExtra("book_pages", 0)
        val source = intent.getStringExtra("book_source").orEmpty()
        val location = intent.getStringExtra("book_location").orEmpty()
        val activity = intent.getStringExtra("book_activity").orEmpty()
        currentStatus = intent.getStringExtra("book_status").orEmpty().ifBlank { "To Read" }

        bindBookDetails(title, author, genre, pages, source, location, activity)
        setupButtons(title)
        setupWebView(title)
        handleBackNavigation()
        markBookActivity("Viewed details")
    }

    private fun bindBookDetails(
        title: String,
        author: String,
        genre: String,
        pages: Int,
        source: String,
        location: String,
        activity: String
    ) {
        binding.tvDetailTitle.text = title.ifBlank { "Untitled Book" }
        binding.tvDetailAuthor.text = if (author.isBlank()) "Unknown author" else author
        binding.tvDetailMeta.text = listOfNotNull(
            genre.takeIf { it.isNotBlank() },
            pages.takeIf { it > 0 }?.let { "$it pages" }
        ).joinToString(" - ").ifBlank { "No metadata available" }
        binding.tvDetailActivity.text = listOfNotNull(
            source.takeIf { it.isNotBlank() }?.let { "Source: $it" },
            location.takeIf { it.isNotBlank() }?.let { "Location: $it" },
            activity.takeIf { it.isNotBlank() }?.let { "Last activity: $it" }
        ).joinToString("\n").ifBlank { "No recent activity yet" }
        renderStatus()
    }

    private fun setupButtons(title: String) {
        binding.btnBack.setOnClickListener { finish() }
        binding.btnMarkStatus.setOnClickListener { toggleReadStatus() }
        binding.btnDeleteBook.setOnClickListener { confirmDelete() }
        binding.btnOpenWeb.setOnClickListener {
            binding.webView.scrollTo(0, 0)
            showAppToast("Loading Open Library for $title")
        }
    }

    private fun setupWebView(bookTitle: String) {
        val encodedTitle = Uri.encode(bookTitle)
        val url = "https://openlibrary.org/search?q=$encodedTitle"

        binding.webView.apply {
            settings.javaScriptEnabled = false
            webViewClient = WebViewClient()
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    binding.webViewProgress.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
                    binding.webViewProgress.progress = newProgress
                }
            }
            loadUrl(url)
        }
    }

    private fun toggleReadStatus() {
        val uid = auth.currentUser?.uid ?: return
        if (bookId.isBlank()) {
            showAppToast("This book cannot be updated.")
            return
        }

        val newStatus = if (currentStatus == "Read") "To Read" else "Read"
        db.collection("users").document(uid).collection("my_shelf").document(bookId)
            .update(
                mapOf(
                    "status" to newStatus,
                    "lastActivity" to "Updated status to $newStatus",
                    "lastUpdated" to System.currentTimeMillis()
                )
            )
            .addOnSuccessListener {
                currentStatus = newStatus
                renderStatus()
                binding.tvDetailActivity.text = "Last activity: Updated status to $newStatus"
                showAppToast("Book status updated to $newStatus.")
            }
            .addOnFailureListener {
                showAppToast("Could not update book status.")
            }
    }

    private fun renderStatus() {
        binding.tvDetailStatus.text = currentStatus
        binding.btnMarkStatus.text = if (currentStatus == "Read") "Mark as To Read" else "Mark as Read"
    }

    private fun confirmDelete() {
        val uid = auth.currentUser?.uid ?: return
        if (bookId.isBlank()) {
            showAppToast("This book cannot be deleted.")
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Delete Book")
            .setMessage("Remove this book from your shelf?")
            .setPositiveButton("Delete") { _, _ ->
                db.collection("users").document(uid).collection("my_shelf").document(bookId)
                    .delete()
                    .addOnSuccessListener {
                        showAppToast("Book removed from your shelf.")
                        finish()
                    }
                    .addOnFailureListener {
                        showAppToast("Could not delete the book.")
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun handleBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.webView.canGoBack()) {
                    binding.webView.goBack()
                } else {
                    finish()
                }
            }
        })
    }

    private fun markBookActivity(activity: String) {
        val uid = auth.currentUser?.uid ?: return
        if (bookId.isBlank()) return

        db.collection("users").document(uid).collection("my_shelf").document(bookId)
            .update(
                mapOf(
                    "lastActivity" to activity,
                    "lastUpdated" to System.currentTimeMillis()
                )
            )
    }
}
