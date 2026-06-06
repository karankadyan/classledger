package com.example.tutionapp.network

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.tutionapp.data.TuitionRepository

class SyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        Log.i("SyncWorker", "Background daily database synchronization triggered...")
        return try {
            val repository = TuitionRepository(applicationContext)
            val success = repository.syncWithServer()
            if (success) {
                Log.i("SyncWorker", "Daily database synchronization completed successfully!")
                Result.success()
            } else {
                Log.w("SyncWorker", "Daily database synchronization failed.")
                Result.retry()
            }
        } catch (e: Exception) {
            Log.e("SyncWorker", "Error executing sync worker: ${e.message}", e)
            Result.retry()
        }
    }
}
