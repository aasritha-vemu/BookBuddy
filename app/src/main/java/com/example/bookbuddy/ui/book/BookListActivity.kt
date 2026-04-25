package com.example.bookbuddy.ui.book

import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import com.example.bookbuddy.R
import com.example.bookbuddy.databinding.ActivityBookListBinding
import com.example.bookbuddy.ui.common.requireAuthenticatedUser
import com.example.bookbuddy.ui.common.showAppToast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class BookListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBookListBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private lateinit var adapter: BookAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        requireAuthenticatedUser(auth) ?: return
        setupShelf()
        loadLibraryData()

        binding.btnBack.setOnClickListener { finish() }
    }

    private fun setupShelf() {
        binding.rvBookshelf.layoutManager = GridLayoutManager(this, 2)
        adapter = BookAdapter(mutableListOf()) { book ->
            startActivity(android.content.Intent(this, BookDetailActivity::class.java).apply {
                putExtra("book_id", book.id)
                putExtra("book_title", book.title)
                putExtra("book_author", book.author)
                putExtra("book_genre", book.genre)
                putExtra("book_pages", book.pages)
                putExtra("book_status", book.status)
            })
        }
        binding.rvBookshelf.adapter = adapter
    }

    private fun loadLibraryData() {
        val uid = auth.currentUser?.uid ?: return

        binding.progressBar.visibility = View.VISIBLE

        db.collection("users").document(uid).collection("my_shelf")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, e ->
                binding.progressBar.visibility = View.GONE

                if (e != null) {
                    showAppToast("Could not load your books.")
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val books = snapshot.toObjects(com.example.bookbuddy.ui.data.model.Book::class.java)
                    adapter.updateList(books)

                    if (books.isEmpty()) {
                        binding.tvEmptyState.visibility = View.VISIBLE
                    } else {
                        binding.tvEmptyState.visibility = View.GONE
                        binding.rvBookshelf.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_in_up))
                    }
                }
            }
    }
}
