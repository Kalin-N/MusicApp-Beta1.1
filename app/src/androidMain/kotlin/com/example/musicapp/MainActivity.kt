package com.example.musicapp

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.initialize
import dev.gitlive.firebase.FirebaseOptions
import com.google.firebase.FirebaseApp

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Re-enabled Firebase initialization with fallback options
        try {
            // Check if Firebase is already initialized (e.g. by FirebaseInitProvider)
            val isInitialized = try {
                FirebaseApp.getInstance()
                true
            } catch (e: Exception) {
                false
            }

            if (!isInitialized) {
                Firebase.initialize(
                    this,
                    options = FirebaseOptions(
                        apiKey = "AIzaSyCZil5fTKhUqgX93j9kPrxQX1suuREMqms",
                        authDomain = "musicplusplus-61816.firebaseapp.com",
                        projectId = "musicplusplus-61816",
                        storageBucket = "musicplusplus-61816.firebasestorage.app",
                        applicationId = "com.example.musicapp"
                    )
                )
            } else {
                Firebase.initialize(this)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        AppContext.context = applicationContext

        // Request permissions for Android 13+ and older
        val permissionsToRequest = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionsToRequest.add(Manifest.permission.READ_MEDIA_AUDIO)
            permissionsToRequest.add(Manifest.permission.READ_MEDIA_VIDEO)
            permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            permissionsToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        
        var vmInstance: MusicViewModel? = null
        
        val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            if (results.values.any { it }) {
                // If permissions granted, trigger scan
                vmInstance?.scanForMusic()
            }
        }
        permissionLauncher.launch(permissionsToRequest.toTypedArray())

        setContent {
            val vm: MusicViewModel = viewModel()
            
            // Trigger scan if permissions were already granted
            LaunchedEffect(Unit) {
                vm.scanForMusic()
            }
            App(vm)
        }
    }
}
