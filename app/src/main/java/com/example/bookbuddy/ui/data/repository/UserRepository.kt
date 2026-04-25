package com.example.bookbuddy.ui.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class UserRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    suspend fun isProfileComplete(uid: String): Boolean {
        val doc = db.collection("users").document(uid).get().await()
        return doc.getBoolean("isProfileComplete") ?: false
    }

    suspend fun ensureProfileDocument(
        uid: String,
        name: String,
        email: String,
        isProfileComplete: Boolean = false
    ) {
        val profile = mapOf(
            "uid" to uid,
            "name" to name,
            "email" to email,
            "isProfileComplete" to isProfileComplete,
            "timestamp" to System.currentTimeMillis()
        )
        db.collection("users").document(uid).set(profile, SetOptions.merge()).await()
    }
}
