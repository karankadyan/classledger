package com.example.tutionapp

object Config {
    // Clerk Publishable Key corresponding to the backend issuer (precise-flounder-72.clerk.accounts.dev)
    const val CLERK_PUBLISHABLE_KEY = "pk_test_cHJlY2lzZS1mbG91bmRlci03Mi5jbGVyay5hY2NvdW50cy5kZXYk"

    // Base URL of your local or hosted Ktor backend.
    // "http://10.0.2.2:8080" is how the Android emulator connects to your Mac's localhost:8080.
    const val BACKEND_BASE_URL = "http://10.0.2.2:8080/"

    // Runtime state tracking
    var isClerkInitialized: Boolean = false
}
