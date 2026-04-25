package com.example.bookbuddy.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.bookbuddy.databinding.ActivityProfileBinding
import com.example.bookbuddy.ui.common.launchLoginAndClearTask
import com.example.bookbuddy.ui.common.requireAuthenticatedUser
import com.example.bookbuddy.ui.common.runEntranceAnimation
import com.example.bookbuddy.ui.common.showAppToast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val user = requireAuthenticatedUser(auth) ?: return

        binding.profileRoot.runEntranceAnimation()
        loadUserData(user.uid)

        // Button: Edit Genres
        binding.btnEditGenres.setOnClickListener {
            val intent = Intent(this, GenreSelectionActivity::class.java)
            intent.putExtra("edit_mode", true)
            startActivity(intent)
        }

        binding.btnEditProfile.setOnClickListener {
            showEditProfileDialog(user.uid)
        }

        // Button: Logout
        binding.btnLogout.setOnClickListener {
            confirmLogout()
        }

        // Button: Toggle Theme (Syllabus: Supporting different themes)
        binding.btnToggleTheme.setOnClickListener {
            val currentMode = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
            if (currentMode == android.content.res.Configuration.UI_MODE_NIGHT_YES) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
                showAppToast("Light mode enabled.")
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
                showAppToast("Dark mode enabled.")
            }
        }
    }

    private fun loadUserData(uid: String) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    binding.tvProfileName.text = doc.getString("name") ?: "Architect"
                    binding.tvProfileEmail.text = doc.getString("email") ?: "No Email"
                    binding.tvProfileGoal.text = doc.getString("readingGoal") ?: "No reading goal set"
                    binding.tvProfileCity.text = doc.getString("city") ?: "No city saved"
                    val genres = (doc.get("favoriteGenres") as? List<*>)?.filterIsInstance<String>().orEmpty()
                    binding.tvProfileGenres.text = if (genres.isEmpty()) {
                        "Favorite genres not set yet"
                    } else {
                        genres.joinToString(", ")
                    }
                }
            }
            .addOnFailureListener {
                showAppToast("Could not load your profile.")
            }
    }

    private fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle("Confirm Logout")
            .setMessage("Are you sure you want to leave the library?")
            .setPositiveButton("Yes") { _, _ ->
                auth.signOut()
                launchLoginAndClearTask()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showEditProfileDialog(uid: String) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 0)
        }

        val nameInput = EditText(this).apply {
            hint = "Display name"
            setText(binding.tvProfileName.text)
        }
        val goalInput = EditText(this).apply {
            hint = "Reading goal"
            setText(binding.tvProfileGoal.text)
        }
        val cityInput = EditText(this).apply {
            hint = "City or region"
            setText(binding.tvProfileCity.text)
        }

        container.addView(nameInput)
        container.addView(goalInput)
        container.addView(cityInput)

        AlertDialog.Builder(this)
            .setTitle("Edit Profile")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                val updates = mapOf(
                    "name" to nameInput.text.toString().trim().ifBlank { binding.tvProfileName.text.toString() },
                    "readingGoal" to goalInput.text.toString().trim(),
                    "city" to cityInput.text.toString().trim()
                )
                db.collection("users").document(uid)
                    .set(updates, com.google.firebase.firestore.SetOptions.merge())
                    .addOnSuccessListener {
                        showAppToast("Profile updated.")
                        loadUserData(uid)
                    }
                    .addOnFailureListener {
                        showAppToast("Could not update your profile.")
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
