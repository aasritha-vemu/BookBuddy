package com.example.bookbuddy.ui.common

import com.example.bookbuddy.ui.data.model.Book
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

object BookShelfStore {
    fun addBook(
        auth: FirebaseAuth,
        db: FirebaseFirestore,
        book: Book,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        val user = auth.currentUser
        val uid = user?.uid ?: run {
            onFailure("Please sign in again.")
            return
        }

        val parentProfile = mapOf(
            "uid" to uid,
            "name" to (user.displayName ?: user.email?.substringBefore("@") ?: "Reader"),
            "email" to (user.email ?: ""),
            "isProfileComplete" to true
        )

        db.collection("users").document(uid)
            .set(parentProfile, SetOptions.merge())
            .addOnSuccessListener {
                db.collection("users").document(uid).collection("my_shelf").add(book)
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { e -> onFailure(e.localizedMessage ?: "Could not save the book.") }
            }
            .addOnFailureListener { e ->
                onFailure(e.localizedMessage ?: "Could not prepare your profile.")
            }
    }
}
