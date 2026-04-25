package com.example.bookbuddy.ui.data.model // ENSURING THIS MATCHES YOUR UI.DATA STRUCTURE

import com.google.firebase.firestore.DocumentId
import com.google.gson.annotations.SerializedName

data class ChatMessage(
    val message: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

data class Book(
    @DocumentId val id: String = "",
    val title: String = "",
    val author: String = "",
    val genre: String = "",
    val pages: Int = 0,
    val status: String = "To Read",
    val source: String = "Manual",
    val locationTag: String = "",
    val lastActivity: String = "Added to shelf",
    val lastUpdated: Long = 0,
    val timestamp: Long = 0
)

data class ApiBook(
    @SerializedName("title") val title: String,
    @SerializedName("author_name") val author_name: List<String>?,
    @SerializedName("number_of_pages_median") val number_of_pages_median: Int?
)

data class OpenLibrarySearchResponse(
    @SerializedName("docs") val docs: List<ApiBook>
)
