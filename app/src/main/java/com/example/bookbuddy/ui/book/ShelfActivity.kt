package com.example.bookbuddy.ui.book

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.bookbuddy.ui.data.model.Book
import com.example.bookbuddy.databinding.ActivityShelfBinding
import com.example.bookbuddy.ui.common.requireAuthenticatedUser
import com.example.bookbuddy.ui.common.runEntranceAnimation
import com.example.bookbuddy.ui.common.showAppToast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class ShelfActivity : AppCompatActivity() {

    private lateinit var binding: ActivityShelfBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private lateinit var adapter: BookAdapter
    private val bookList = mutableListOf<Book>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityShelfBinding.inflate(layoutInflater)
        setContentView(binding.root)

        requireAuthenticatedUser(auth) ?: return

        adapter = BookAdapter(bookList) { openBook(book = it) }
        binding.rvShelf.layoutManager = LinearLayoutManager(this)
        binding.rvShelf.adapter = adapter
        binding.rvShelf.runEntranceAnimation()

        binding.fabUpload.setOnClickListener {
            startActivity(Intent(this, AddBookActivity::class.java))
        }

        loadBooks()
    }

    private fun loadBooks() {
        val uid = requireAuthenticatedUser(auth)?.uid ?: return
        binding.progressShelf.isVisible = true

        db.collection("users").document(uid).collection("my_shelf")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, e ->
                binding.progressShelf.isVisible = false
                if (e != null) {
                    showAppToast("Could not load your shelf.")
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val books = snapshot.toObjects(Book::class.java)
                    adapter.updateList(books)
                    binding.tvShelfEmpty.isVisible = books.isEmpty()
                }
            }
    }

    private fun openBook(book: Book) {
        startActivity(Intent(this, BookDetailActivity::class.java).apply {
            putExtra("book_id", book.id)
            putExtra("book_title", book.title)
            putExtra("book_author", book.author)
            putExtra("book_genre", book.genre)
            putExtra("book_pages", book.pages)
            putExtra("book_status", book.status)
        })
    }
}
