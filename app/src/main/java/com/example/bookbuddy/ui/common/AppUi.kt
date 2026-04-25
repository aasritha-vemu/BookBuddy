package com.example.bookbuddy.ui.common

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Toast
import androidx.annotation.AnimRes
import androidx.appcompat.app.AppCompatActivity
import com.example.bookbuddy.R
import com.example.bookbuddy.ui.auth.LoginActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser

fun AppCompatActivity.showAppToast(message: String, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(this, message, duration).show()
}

fun AppCompatActivity.launchLoginAndClearTask() {
    val intent = Intent(this, LoginActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }
    startActivity(intent)
    finish()
}

fun AppCompatActivity.requireAuthenticatedUser(
    auth: FirebaseAuth = FirebaseAuth.getInstance(),
    message: String = "Please sign in to continue."
): FirebaseUser? {
    val user = auth.currentUser
    if (user == null) {
        showAppToast(message)
        launchLoginAndClearTask()
    }
    return user
}

fun AppCompatActivity.isNetworkAvailable(): Boolean {
    val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = connectivityManager.activeNetwork ?: return false
    val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

fun View.runEntranceAnimation(@AnimRes animationRes: Int = R.anim.fade_in_up) {
    startAnimation(AnimationUtils.loadAnimation(context, animationRes))
}
