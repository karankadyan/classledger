package com.example.tutionapp.network

import com.clerk.api.Clerk
import com.clerk.api.network.serialization.ClerkResult
import com.example.tutionapp.Config
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking

object NetworkClient {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val requestBuilder = chain.request().newBuilder()
                
                // Retrieve Clerk session token safely
                try {
                    val token = if (Config.isClerkInitialized) {
                        val result = runBlocking {
                            Clerk.auth.getToken()
                        }
                        when (result) {
                            is ClerkResult.Success -> result.value
                            else -> null
                        }
                    } else {
                        null
                    }
                    if (!token.isNullOrEmpty()) {
                        requestBuilder.addHeader("Authorization", "Bearer $token")
                    } else {
                        // fallback mock header for development
                        requestBuilder.addHeader("Authorization", "Bearer dev_mock_token")
                    }
                } catch (e: Exception) {
                    // Clerk is either not initialized or token retrieval failed.
                    requestBuilder.addHeader("Authorization", "Bearer dev_mock_token")
                }

                chain.proceed(requestBuilder.build())
            }
            .addInterceptor(logging)
            .build()
    }

    val apiService: ApiService by lazy {
        val contentType = "application/json".toMediaType()
        Retrofit.Builder()
            .baseUrl(Config.BACKEND_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(ApiService::class.java)
    }
}
