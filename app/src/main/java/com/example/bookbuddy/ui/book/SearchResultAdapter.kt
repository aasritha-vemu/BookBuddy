package com.example.bookbuddy.ui.book

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.bookbuddy.R
import com.example.bookbuddy.ui.data.model.ApiBook // CORRECT

class SearchResultAdapter(private val onBookClick: (ApiBook) -> Unit) :
    RecyclerView.Adapter<SearchResultAdapter.SearchViewHolder>() {

    private var results = mutableListOf<ApiBook>()

    class SearchViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.tvBookTitle)
        val author: TextView = view.findViewById(R.id.tvAuthorName)
        val genre: TextView = view.findViewById(R.id.tvGenreTag)
        val status: TextView = view.findViewById(R.id.tvBookStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SearchViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_book, parent, false)
        return SearchViewHolder(view)
    }

    override fun onBindViewHolder(holder: SearchViewHolder, position: Int) {
        val book = results[position]
        holder.title.text = book.title
        holder.author.text = book.author_name?.joinToString(", ") ?: "Unknown Author"
        holder.genre.visibility = View.GONE
        holder.status.visibility = View.GONE

        holder.itemView.setOnClickListener { onBookClick(book) }
    }

    override fun getItemCount(): Int = results.size

    fun submitList(newList: List<ApiBook>) {
        results.clear()
        results.addAll(newList)
        notifyDataSetChanged()
    }
}
