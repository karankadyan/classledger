# ClassLedger

ClassLedger is a full-stack tuition management app built entirely in Kotlin, combining a Jetpack Compose Android client (`app/`) with a Ktor + PostgreSQL backend (`backend/`).

## Features

- **Dashboard**: Monthly net income overview, collection rate, total students, pending fees, expected vs. collected revenue, teacher salary expenses, and class-wise revenue breakdown.
- **Students**: Enroll, edit, and manage student profiles, classes, fees, and phone numbers.
- **Dues & Payments**: Track pending fees, record Cash/UPI payments, and generate shareable payment receipts.
- **Teachers**: Manage hired teachers and automatically deduct active salaries from net income.
- **Analytics**: 6-month income chart, collected vs. expected vs. pending breakdown, payment channel split, and expense ratio.
- **CSV Import/Export & Offline Sync**: Import/export student and payment CSV registries with local fallback and background sync via WorkManager.
- **Branding**: Customize tuition center name and brand logo directly from the home screen.

## Project Structure

```text
.
├── app/       # Android app (Jetpack Compose, Retrofit, WorkManager, Clerk)
└── backend/   # Ktor server (Netty, Exposed ORM, HikariCP, PostgreSQL)
```

## Tech Stack

- **Android (`app`)**: Kotlin, Jetpack Compose (Material 3), Clerk Android SDK, Retrofit, OkHttp, `kotlinx.serialization`, WorkManager
- **Backend (`backend`)**: Kotlin, Ktor (Netty), JetBrains Exposed, PostgreSQL, HikariCP, `dotenv-kotlin`, Logback

## Prerequisites

- **JDK 17** (or compatible JDK configured via `JAVA_HOME` / Android Studio)
- **Android Studio** (Android SDK API 36)
- **PostgreSQL** (local instance or hosted Neon database)
- **Clerk Account** (optional for auth)

## Getting Started

### 1. Clone the repository

```bash
git clone https://github.com/karankadyan/classledger.git
cd classledger
```

### 2. Configure the backend

Copy `.env.example` to `.env` in the repository root and fill in your database credentials:

```bash
cp .env.example .env
```

```env
DATABASE_URL=postgresql://user:password@localhost:5432/classledger?sslmode=require
PORT=8080
```

Run the backend server:

```bash
./gradlew :backend:run
```

The server exposes a health check at `GET /health` and REST endpoints under `/api/students`, `/api/payments`, and `/api/teachers`.

### 3. Configure and run the Android app

1. Open the project in Android Studio.
2. Update `CLERK_PUBLISHABLE_KEY` and `BACKEND_BASE_URL` in `app/src/main/java/com/example/tutionapp/Config.kt` as needed (`http://10.0.2.2:8080/` targets your host machine from the Android emulator).
3. Sync Gradle and run the `app` configuration on an emulator or device.

## Build Commands

```bash
# Compile Android debug Kotlin
./gradlew :app:compileDebugKotlin

# Build backend
./gradlew :backend:build

# Build Android release APK
./gradlew :app:assembleRelease
```
