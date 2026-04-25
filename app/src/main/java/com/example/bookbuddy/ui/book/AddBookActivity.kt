package com.example.bookbuddy.ui.book

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.bookbuddy.databinding.ActivityAddBookBinding
import com.example.bookbuddy.ui.common.BookShelfStore
import com.example.bookbuddy.ui.common.requireAuthenticatedUser
import com.example.bookbuddy.ui.common.runEntranceAnimation
import com.example.bookbuddy.ui.common.showAppToast
import com.example.bookbuddy.ui.data.model.Book
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AddBookActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddBookBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    // Catch data from the Search Archives activity
    private val searchLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            binding.etBookTitle.setText(data?.getStringExtra("title"))
            binding.etAuthor.setText(data?.getStringExtra("author"))
            val pages = data?.getIntExtra("pages", 0) ?: 0
            if (pages > 0) binding.etPages.setText(pages.toString())

            showAppToast("Book details imported.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddBookBinding.inflate(layoutInflater)
        setContentView(binding.root)

        requireAuthenticatedUser(auth) ?: return
        setupGenreSpinner()
        binding.addBookHeader.runEntranceAnimation()

        binding.btnSearchOnline.setOnClickListener {
            val intent = Intent(this, BookSearchActivity::class.java)
            searchLauncher.launch(intent)
        }

        binding.btnAddBook.setOnClickListener { validateAndAdd() }
    }

    private fun setupGenreSpinner() {
        val genres = arrayOf("Philosophy", "Technical", "History", "Sci-Fi", "Classic", "Biography")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, genres)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerGenre.adapter = adapter
    }

    private fun validateAndAdd() {
        val title = binding.etBookTitle.text.toString().trim()
        val author = binding.etAuthor.text.toString().trim()
        val pagesStr = binding.etPages.text.toString().trim()
        val genre = binding.spinnerGenre.selectedItem.toString()
        val status = binding.spinnerStatus.selectedItem.toString()

        if (title.isEmpty() || author.isEmpty() || pagesStr.isEmpty()) {
            showAppToast("Fill in all book details before saving.")
            return
        }

        val pages = pagesStr.toIntOrNull()
        if (pages == null || pages <= 0) {
            binding.etPages.error = "Enter a valid page count"
            return
        }

        binding.btnAddBook.isEnabled = false
        binding.btnAddBook.text = "Saving..."

        val book = Book(
            title = title,
            author = author,
            genre = genre,
            pages = pages,
            status = status,
            source = "Manual Archive",
            lastActivity = "Archived manually",
            lastUpdated = System.currentTimeMillis(),
            timestamp = System.currentTimeMillis()
        )

        BookShelfStore.addBook(
            auth = auth,
            db = db,
            book = book,
            onSuccess = {
                showAppToast("$title added to your shelf.")
                startActivity(Intent(this, ShelfActivity::class.java))
                finish()
            },
            onFailure = { message ->
                binding.btnAddBook.isEnabled = true
                binding.btnAddBook.text = "Archive to Shelf"
                showAppToast(message)
            }
        )
    }
}
