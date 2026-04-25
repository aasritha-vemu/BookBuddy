package com.example.bookbuddy.ui.splash

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.bookbuddy.databinding.ActivitySplashBinding
import com.example.bookbuddy.ui.auth.GenreSelectionActivity
import com.example.bookbuddy.ui.auth.LoginActivity
import com.example.bookbuddy.ui.common.runEntranceAnimation
import com.example.bookbuddy.ui.common.showAppToast
import com.example.bookbuddy.ui.main.DashboardActivity

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private val viewModel: SplashViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bindUi()
        runHeroAnimation()
        viewModel.route()
    }

    private fun bindUi() {
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is SplashUiState.Loading -> {
                    binding.tvLoadingStatus.text = state.message
                    binding.progressSplash.isIndeterminate = true
                }

                is SplashUiState.Error -> {
                    binding.tvLoadingStatus.text = state.message
                    showAppToast(state.message)
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                }

                SplashUiState.RouteToDashboard -> navigate(DashboardActivity::class.java)
                SplashUiState.RouteToLogin -> navigate(LoginActivity::class.java)
                SplashUiState.RouteToProfileSetup -> navigate(GenreSelectionActivity::class.java)
            }
        }
    }

    private fun runHeroAnimation() {
        binding.ivSplashLogo.runEntranceAnimation()
        binding.tvSplashTitle.runEntranceAnimation()
    }

    private fun navigate(destination: Class<*>) {
        startActivity(Intent(this, destination))
        finish()
    }
}
