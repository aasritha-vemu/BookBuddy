package com.example.bookbuddy.ui.main

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.bookbuddy.R
import com.example.bookbuddy.ui.data.model.ApiBook

class TrendBookAdapter(
    private val onBookClick: (ApiBook) -> Unit
) : RecyclerView.Adapter<TrendBookAdapter.TrendBookViewHolder>() {

    private val items = mutableListOf<ApiBook>()

    class TrendBookViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.tvBookTitle)
        val author: TextView = view.findViewById(R.id.tvAuthorName)
        val genre: TextView = view.findViewById(R.id.tvGenreTag)
        val status: TextView = view.findViewById(R.id.tvBookStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrendBookViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_book, parent, false)
        return TrendBookViewHolder(view)
    }

    override fun onBindViewHolder(holder: TrendBookViewHolder, position: Int) {
        val book = items[position]
        holder.title.text = book.title
        holder.author.text = book.author_name?.joinToString(", ") ?: "Unknown author"
        holder.genre.text = "Trending"
        holder.status.text = book.number_of_pages_median?.let { "$it pages" } ?: "Open Library"
        holder.itemView.setOnClickListener { onBookClick(book) }
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<ApiBook>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }
}
