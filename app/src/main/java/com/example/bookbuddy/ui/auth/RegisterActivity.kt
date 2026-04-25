package com.example.bookbuddy.ui.auth

import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.bookbuddy.databinding.ActivityRegisterBinding
import com.example.bookbuddy.ui.common.runEntranceAnimation
import com.example.bookbuddy.ui.common.showAppToast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        runAnimation()

        binding.btnRegister.setOnClickListener {
            registerUser()
        }

        binding.tvLoginLink.setOnClickListener {
            finish()
        }
    }

    private fun registerUser() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val pass = binding.etPassword.text.toString().trim()
        val confirmPass = binding.etConfirmPassword.text.toString().trim()

        if (name.isEmpty()) {
            binding.etName.error = "Enter your full name"
            return
        }

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.error = "Enter a valid email address"
            return
        }

        if (pass.length < 6) {
            binding.etPassword.error = "Password must be at least 6 characters"
            return
        }

        if (pass != confirmPass) {
            binding.etConfirmPassword.error = "Passwords do not match"
            return
        }

        binding.btnRegister.isEnabled = false
        binding.btnRegister.text = "Initializing Account..."

        auth.createUserWithEmailAndPassword(email, pass)
            .addOnSuccessListener { result ->
                val user = result.user
                val uid = user?.uid ?: return@addOnSuccessListener

                val userMap = hashMapOf(
                    "uid" to uid,
                    "name" to name,
                    "email" to email,
                    "isProfileComplete" to false,
                    "timestamp" to System.currentTimeMillis()
                )

                // 1. Create the User Record in Firestore
                db.collection("users").document(uid).set(userMap)
                    .addOnSuccessListener {

                        // 2. Dispatch Verification Scroll (Email)
                        user.sendEmailVerification()
                            .addOnCompleteListener { task ->
                                if (task.isSuccessful) {
                                    showAppToast("Account created. Verification email sent to $email.", Toast.LENGTH_LONG)
                                } else {
                                    showAppToast("Account created, but verification email failed to send.", Toast.LENGTH_LONG)
                                }

                                // 3. Clean up and force login verification
                                auth.signOut()
                                finish()
                            }
                    }
                    .addOnFailureListener { e ->
                        binding.btnRegister.isEnabled = true
                        binding.btnRegister.text = "Create Account"
                        showAppToast(e.localizedMessage ?: "Could not create your profile.")
                    }
            }
            .addOnFailureListener { e ->
                binding.btnRegister.isEnabled = true
                binding.btnRegister.text = "Create Account"
                showAppToast(e.localizedMessage ?: "Registration failed.")
            }
    }

    private fun runAnimation() {
        binding.registerCard.runEntranceAnimation()
    }
}
