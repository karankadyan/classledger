package com.example.tutionapp

import android.app.Application
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.clerk.api.Clerk
import com.example.tutionapp.network.SyncWorker
import java.util.concurrent.TimeUnit

class TutionApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            // Initialize Clerk SDK with the publishable key from Config
            if (Config.CLERK_PUBLISHABLE_KEY.isNotEmpty() && !Config.CLERK_PUBLISHABLE_KEY.contains("placeholder")) {
                Clerk.initialize(this, Config.CLERK_PUBLISHABLE_KEY)
                Config.isClerkInitialized = true
                Log.d("TutionApplication", "Clerk initialized successfully")
            } else {
                Log.w("TutionApplication", "Clerk Publishable Key is missing or default. App will run in Mock Auth mode.")
            }
        } catch (e: Exception) {
            Log.e("TutionApplication", "Failed to initialize Clerk SDK: ${e.message}", e)
        }

        // Schedule daily background sync with WorkManager
        try {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val syncRequest = PeriodicWorkRequestBuilder<SyncWorker>(24, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "DailyDatabaseSync",
                ExistingPeriodicWorkPolicy.KEEP,
                syncRequest
            )
            Log.d("TutionApplication", "Scheduled daily database sync worker successfully.")
        } catch (e: Exception) {
            Log.e("TutionApplication", "Failed to schedule daily sync worker: ${e.message}", e)
        }
    }
}

