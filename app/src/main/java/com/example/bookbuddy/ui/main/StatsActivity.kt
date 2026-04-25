package com.example.bookbuddy.ui.main

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.bookbuddy.databinding.ActivityStatsBinding
import com.example.bookbuddy.ui.common.BookShelfStore
import com.example.bookbuddy.ui.common.isNetworkAvailable
import com.example.bookbuddy.ui.common.requireAuthenticatedUser
import com.example.bookbuddy.ui.common.runEntranceAnimation
import com.example.bookbuddy.ui.common.showAppToast
import com.example.bookbuddy.ui.data.model.ApiBook
import com.example.bookbuddy.ui.data.model.Book
import com.example.bookbuddy.ui.data.network.RetrofitClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class StatsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStatsBinding
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private lateinit var adapter: TrendBookAdapter

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                fillLocationFromDevice()
            } else {
                showAppToast("Permission denied. You can still type a city manually.")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStatsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        requireAuthenticatedUser(auth) ?: return

        binding.contentRoot.runEntranceAnimation()
        setupRecycler()

        binding.btnBack.setOnClickListener { finish() }
        // automatic
        binding.btnUseLocation.setOnClickListener { requestLocationOrFetch() }

        // manual
        binding.btnSearchTrends.setOnClickListener { searchLocalTrends() }
    }

    private fun setupRecycler() {
        adapter = TrendBookAdapter { showTrendActions(it) }
        binding.rvTrends.layoutManager = LinearLayoutManager(this)
        binding.rvTrends.adapter = adapter
    }

    private fun requestLocationOrFetch() {
        val permission = Manifest.permission.ACCESS_FINE_LOCATION
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            fillLocationFromDevice()
        } else {
            locationPermissionLauncher.launch(permission)
        }
    }

    @SuppressLint("MissingPermission") // Handled safely by the check above
    private fun fillLocationFromDevice() {
        // Double check permission to satisfy Android Studio linters
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            showAppToast("Location permission is required.")
            return
        }

        binding.progressBar.isVisible = true
        binding.tvStatsSummary.text = "Pinpointing your location..."

        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Use getCurrentLocation instead of lastLocation to force a fresh GPS read
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
            .addOnSuccessListener { location ->
                if (location == null) {
                    binding.progressBar.isVisible = false
                    showAppToast("Could not detect your location. Please ensure GPS is enabled or enter manually.")
                    return@addOnSuccessListener
                }

                CoroutineScope(Dispatchers.Main).launch {
                    val locationText = withContext(Dispatchers.IO) {
                        runCatching {
                            val geocoder = Geocoder(this@StatsActivity, Locale.getDefault())
                            val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                            val address = addresses?.firstOrNull()

                            // Filter out nulls and blanks to ensure a clean location string
                            listOfNotNull(address?.locality, address?.adminArea, address?.countryName)
                                .filter { it.isNotBlank() }
                                .distinct()
                                .joinToString(", ")
                        }.getOrNull()
                    }

                    if (locationText.isNullOrBlank()) {
                        binding.progressBar.isVisible = false
                        showAppToast("Location found, but the city name could not be resolved. Please type it manually.")
                    } else {
                        // Automatically fill the edit text and trigger the search
                        binding.etLocation.setText(locationText)
                        searchLocalTrends()
                    }
                }
            }
            .addOnFailureListener { e ->
                binding.progressBar.isVisible = false
                showAppToast("Could not read your location: ${e.localizedMessage}")
            }
    }

    private fun searchLocalTrends() {
        // This handles both manual input and the automatically filled location
        val location = binding.etLocation.text.toString().trim()

        if (location.isBlank()) {
            binding.etLocation.error = "Enter a city, state, or country"
            return
        }

        if (!isNetworkAvailable()) {
            showAppToast("Internet is required to search local trends.")
            return
        }

        binding.progressBar.isVisible = true
        binding.tvStatsSummary.text = "Searching what readers near $location might enjoy..."

        CoroutineScope(Dispatchers.Main).launch {
            try {
                val query = buildTrendQuery(location)
                val response = RetrofitClient.instance.searchBooks(query, 15)
                val books = response.docs.distinctBy { "${it.title}-${it.author_name?.firstOrNull()}" }

                adapter.submitList(books)

                binding.tvStatsEmpty.isVisible = books.isEmpty()
                binding.tvStatsEmpty.text = "No local trends found for $location yet."
                binding.tvStatsSummary.text =
                    if (books.isEmpty()) "Try another nearby city or broader region."
                    else "Trending around $location. Tap a book to add it or open it online."
            } catch (e: Exception) {
                binding.tvStatsSummary.text = "Could not load local trends right now."
                showAppToast(e.localizedMessage ?: "Trend search failed.")
            } finally {
                binding.progressBar.isVisible = false
            }
        }
    }

    private fun buildTrendQuery(location: String): String {
        val cleaned = location.substringBefore(",").ifBlank { location }
        val countryHints = listOf(
            "india" to "indian literature",
            "uk" to "british literature",
            "united kingdom" to "british literature",
            "usa" to "american literature",
            "united states" to "american literature",
            "japan" to "japanese literature"
        )
        val lower = location.lowercase(Locale.getDefault())
        val themedQuery = countryHints.firstOrNull { lower.contains(it.first) }?.second
        return themedQuery ?: "$cleaned literature fiction popular"
    }

    private fun showTrendActions(book: ApiBook) {
        val location = binding.etLocation.text.toString().trim()
        AlertDialog.Builder(this)
            .setTitle(book.title)
            .setMessage("Author: ${book.author_name?.firstOrNull() ?: "Unknown"}\nWhat would you like to do with this trend?")
            .setPositiveButton("Add To Shelf") { _, _ ->
                saveTrendBook(book, "Reading", location, "Saved from Local Trends")
            }
            .setNeutralButton("Want To Read") { _, _ ->
                saveTrendBook(book, "Want to Read", location, "Marked from Local Trends")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveTrendBook(book: ApiBook, status: String, location: String, activity: String) {
        val savedBook = Book(
            title = book.title,
            author = book.author_name?.firstOrNull() ?: "Unknown",
            genre = "Trending",
            pages = book.number_of_pages_median ?: 0,
            status = status,
            source = "Local Trends",
            locationTag = location,
            lastActivity = activity,
            lastUpdated = System.currentTimeMillis(),
            timestamp = System.currentTimeMillis()
        )

        BookShelfStore.addBook(
            auth = auth,
            db = db,
            book = savedBook,
            onSuccess = { showAppToast("${book.title} added to your shelf.") },
            onFailure = { showAppToast(it) }
        )
    }
}