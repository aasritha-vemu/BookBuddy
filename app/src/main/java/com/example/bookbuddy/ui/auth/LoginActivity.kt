package com.example.bookbuddy.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.bookbuddy.databinding.ActivityLoginBinding
import com.example.bookbuddy.ui.common.runEntranceAnimation
import com.example.bookbuddy.ui.common.showAppToast
import com.example.bookbuddy.ui.main.DashboardActivity

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: LoginViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bindUi()
        runAnimation()
        setupClicks()
    }

    private fun bindUi() {
        viewModel.uiState.observe(this) { state ->
            when (state) {
                LoginUiState.Idle -> renderLoading(false)
                is LoginUiState.Loading -> {
                    renderLoading(true)
                    binding.tvLoginStatus.text = state.message
                }

                is LoginUiState.Error -> {
                    renderLoading(false)
                    binding.tvLoginStatus.text = state.message
                    showAppToast(state.message)
                }

                LoginUiState.InvalidEmail -> {
                    renderLoading(false)
                    binding.etEmail.error = "Enter a valid email address"
                }

                LoginUiState.PasswordResetSent -> {
                    renderLoading(false)
                    binding.tvLoginStatus.text = "Password reset email sent."
                    showAppToast("Password reset email sent.")
                }

                LoginUiState.RouteToDashboard -> {
                    renderLoading(false)
                    navigate(DashboardActivity::class.java)
                }

                LoginUiState.RouteToProfileSetup -> {
                    renderLoading(false)
                    navigate(GenreSelectionActivity::class.java)
                }
            }
        }
    }

    private fun setupClicks() {
        binding.btnLogin.setOnClickListener {
            viewModel.login(
                email = binding.etEmail.text.toString().trim(),
                password = binding.etPassword.text.toString().trim()
            )
        }

        binding.tvRegisterLink.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        binding.tvForgotPassword.setOnClickListener {
            viewModel.resetPassword(binding.etEmail.text.toString().trim())
        }
    }

    private fun renderLoading(loading: Boolean) {
        binding.btnLogin.isEnabled = !loading
        binding.progressLogin.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnLogin.text = if (loading) "Authenticating..." else "Authenticate"
    }

    private fun runAnimation() {
        binding.loginCard.runEntranceAnimation()
    }

    private fun navigate(destination: Class<*>) {
        val intent = Intent(this, destination).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
