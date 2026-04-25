package com.example.bookbuddy.ui.book

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.bookbuddy.databinding.ActivityBookSearchBinding
import com.example.bookbuddy.ui.common.isNetworkAvailable
import com.example.bookbuddy.ui.common.requireAuthenticatedUser
import com.example.bookbuddy.ui.common.runEntranceAnimation
import com.example.bookbuddy.ui.common.showAppToast
import com.example.bookbuddy.ui.data.network.RetrofitClient
import kotlinx.coroutines.launch

class BookSearchActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBookSearchBinding
    private lateinit var searchAdapter: SearchResultAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBookSearchBinding.inflate(layoutInflater)
        setContentView(binding.root)

        requireAuthenticatedUser() ?: return
        setupRecyclerView()
        binding.searchHeader.runEntranceAnimation()

        binding.btnSearch.setOnClickListener {
            val query = binding.etSearchQuery.text.toString().trim()
            if (query.isNotEmpty()) {
                performSearch(query)
            } else {
                binding.etSearchQuery.error = "Enter a title or ISBN"
            }
        }
    }

    private fun setupRecyclerView() {
        searchAdapter = SearchResultAdapter { selectedBook ->
            val resultIntent = Intent().apply {
                putExtra("title", selectedBook.title)
                putExtra("author", selectedBook.author_name?.firstOrNull() ?: "Unknown")
                putExtra("pages", selectedBook.number_of_pages_median ?: 0)
            }
            setResult(Activity.RESULT_OK, resultIntent)
            finish()
        }

        binding.rvSearchResults.apply {
            layoutManager = LinearLayoutManager(this@BookSearchActivity)
            adapter = searchAdapter
        }
    }

    private fun performSearch(query: String) {
        if (!isNetworkAvailable()) {
            showAppToast("No internet connection available.")
            return
        }

        binding.searchProgress.visibility = View.VISIBLE

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.searchBooks(query)

                if (response.docs.isNotEmpty()) {
                    searchAdapter.submitList(response.docs)
                } else {
                    searchAdapter.submitList(emptyList())
                    showAppToast("No books found for \"$query\".")
                }
            } catch (e: Exception) {
                showAppToast(e.message ?: "Search failed.")
            } finally {
                binding.searchProgress.visibility = View.GONE
            }
        }
    }
}
