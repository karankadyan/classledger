# Tution App

Tution App is a full-stack project consisting of a modern Android mobile application and a Ktor-based backend server. It is built entirely in Kotlin, providing a unified language experience across both the frontend and the backend.

## Project Structure

The project is structured as a multi-module Gradle project:

- **`app/`**: The Android application module. It uses modern Android development practices, including Jetpack Compose for the UI and Retrofit for networking.
- **`backend/`**: The server-side module built using Ktor, a framework for building asynchronous servers and clients in connected systems.

## Tech Stack

### Frontend (Android `app` module)
- **Language**: Kotlin
- **UI Framework**: Jetpack Compose
- **Authentication**: Clerk Android SDK
- **Networking**: Retrofit, OkHttp
- **JSON Serialization**: `kotlinx.serialization`
- **Architecture & Background Tasks**: Jetpack ViewModels, WorkManager

### Backend (`backend` module)
- **Language**: Kotlin
- **Framework**: Ktor Server (Netty engine)
- **Database ORM**: JetBrains Exposed
- **Database & Connection Pooling**: PostgreSQL, HikariCP
- **Authentication**: JWT Auth via Clerk (using JWKS RSA)
- **JSON Serialization**: Ktor Content Negotiation with `kotlinx.serialization`
- **Logging**: Logback

## Prerequisites

Before you begin, ensure you have the following installed:
- **JDK 17** (required for compiling both Android and Ktor)
- **Android Studio** (recommended for Android development)
- **PostgreSQL** (running locally or a remote connection)
- **Clerk Account** (for handling user authentication)

## Getting Started

### 1. Clone the repository

```bash
git clone <repository-url>
cd TutionApp
```

### 2. Backend Setup

1. Create a PostgreSQL database for the application.
2. In the root of the project or inside the `backend/` directory, create a `.env` file to store your environment variables:
   ```env
   # Example .env properties
   DB_URL=jdbc:postgresql://localhost:5432/your_db_name
   DB_USER=your_db_user
   DB_PASSWORD=your_db_password
   CLERK_SECRET_KEY=your_clerk_secret_key
   ```
3. Run the backend server using the Gradle wrapper:
   ```bash
   ./gradlew :backend:run
   ```
   The server will start running locally.

### 3. Android App Setup

1. Open the project in Android Studio.
2. Ensure you have the Android SDK installed up to API level 36.
3. If necessary, configure your Clerk Publishable Key for the Android application.
4. Select the `app` run configuration in Android Studio.
5. Build and run the app on an Android emulator or a physical device.

## Building for Production

To build the project for production:

- **Backend**: You can create a fat JAR using the shadow plugin or application plugin provided by Ktor.
  ```bash
  ./gradlew :backend:build
  ```
- **Android App**: Build a release APK or AAB via Android Studio or command line.
  ```bash
  ./gradlew :app:assembleRelease
  ```
