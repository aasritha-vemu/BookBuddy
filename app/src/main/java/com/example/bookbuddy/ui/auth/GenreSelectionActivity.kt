package com.example.bookbuddy.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.example.bookbuddy.databinding.ActivityGenreSelectionBinding
import com.example.bookbuddy.ui.common.requireAuthenticatedUser
import com.example.bookbuddy.ui.common.runEntranceAnimation
import com.example.bookbuddy.ui.common.showAppToast
import com.example.bookbuddy.ui.main.DashboardActivity
import com.google.android.material.chip.Chip
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class GenreSelectionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGenreSelectionBinding
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private var isEditMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityGenreSelectionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        requireAuthenticatedUser(auth) ?: return
        isEditMode = intent.getBooleanExtra("edit_mode", false)
        binding.root.runEntranceAnimation()

        if (isEditMode) {
            binding.btnFinishProfile.text = "Save Genres"
            loadExistingGenres()
        } else {
            preventBackExit()
        }

        binding.btnFinishProfile.setOnClickListener {
            validateAndSaveGenres()
        }
    }

    private fun validateAndSaveGenres() {

        val selectedGenres = mutableListOf<String>()

        for (i in 0 until binding.chipGroupGenres.childCount) {
            val chip = binding.chipGroupGenres.getChildAt(i) as Chip

            if (chip.isChecked) {
                selectedGenres.add(chip.text.toString())
            }
        }

        if (selectedGenres.size < 3) {
            showAppToast("Select at least 3 genres.")
            return
        }

        saveGenres(selectedGenres)
    }

    private fun saveGenres(genres: List<String>) {

        val uid = auth.currentUser?.uid

        if (uid == null) {
            showAppToast("Session expired. Please sign in again.")
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        binding.btnFinishProfile.isEnabled = false
        binding.btnFinishProfile.text = "Saving..."

        val map = hashMapOf(
            "favoriteGenres" to genres,
            "isProfileComplete" to true
        )

        db.collection("users").document(uid)
            .set(map as Map<String, Any>, SetOptions.merge())
            .addOnSuccessListener {

                showAppToast(if (isEditMode) "Genres updated." else "Profile completed.")

                if (isEditMode) {
                    finish()
                } else {
                    startActivity(Intent(this, DashboardActivity::class.java))
                    finish()
                }
            }
            .addOnFailureListener { e ->

                binding.btnFinishProfile.isEnabled = true
                binding.btnFinishProfile.text = if (isEditMode) "Save Genres" else "Initialize Profile"

                showAppToast(e.localizedMessage ?: "Failed to save profile.")
            }
    }

    private fun loadExistingGenres() {
        val uid = auth.currentUser?.uid ?: return

        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                val savedGenres = doc.get("favoriteGenres") as? List<*> ?: return@addOnSuccessListener
                for (i in 0 until binding.chipGroupGenres.childCount) {
                    val chip = binding.chipGroupGenres.getChildAt(i) as? Chip ?: continue
                    chip.isChecked = savedGenres.contains(chip.text.toString())
                }
            }
    }

    private fun preventBackExit() {
        onBackPressedDispatcher.addCallback(this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    Toast.makeText(
                        this@GenreSelectionActivity,
                        "Complete profile setup first.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }
}
