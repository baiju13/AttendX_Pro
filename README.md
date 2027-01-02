# AttendX Pro

[![CI](https://github.com/baiju13/AttendX_Pro/actions/workflows/ci.yml/badge.svg)](https://github.com/baiju13/AttendX_Pro/actions/workflows/ci.yml)

Smart attendance system for educational institutions, built to prevent proxy attendance.

## Problem

Manual attendance is slow and proxy attendance is common. AttendX Pro lets a teacher start a session and display a rotating QR code. Students mark attendance only after server-side verification of the QR token, enrollment, and GPS location.

## Components

- `backend/` - Spring Boot REST API with PostgreSQL and JWT authentication (implemented)
- `android/` - Kotlin + Jetpack Compose app for students and teachers, with CameraX QR scanning and device binding
- `docs/` - Architecture and design documents


## Features

- **Teacher**: create classes, start a live session with a rotating QR code, watch marks arrive in real time (Server-Sent Events, polling fallback), mark students manually, and edit attendance for past sessions
- **Student**: scan the QR code with CameraX, attendance verified server-side against token, enrollment, GPS radius, and bound device
- **Roster export**: download the class roster with attendance counts as CSV or PDF from the app
- **Offline support**: classes and history cached in Room; offline marks sync automatically when connectivity returns, with a local notification on sync
- **Admin**: user management, account activation, password reset, and audit log
- **Auth**: JWT access tokens with rotating, revocable refresh tokens; passwords hashed with BCrypt
- **Pagination**: student history and teacher sessions paginated on the server with Load more in the app
- **CI/CD**: GitHub Actions runs backend tests against PostgreSQL, builds the Android app, and publishes a signed APK to GitHub Releases on every push

## Screenshots

**Teacher**

<p>
  <img src="docs/screenshots/teacher-home.png" width="200" alt="Teacher home">
  <img src="docs/screenshots/teacher-qr.png" width="200" alt="Live QR session">
  <img src="docs/screenshots/teacher-history.png" width="200" alt="Session history">
  <img src="docs/screenshots/teacher-edit.png" width="200" alt="Edit attendance">
</p>

**Student**

<p>
  <img src="docs/screenshots/login.png" width="200" alt="Login">
  <img src="docs/screenshots/student-home.png" width="200" alt="Student home">
  <img src="docs/screenshots/student-scan.png" width="200" alt="Scanning the QR code">
  <img src="docs/screenshots/student-marked-present.png" width="200" alt="Marked present">
</p>

## Key design decisions

- The backend is the source of truth. The client never decides whether attendance counts.
- QR tokens are signed JWTs with a 30 second lifetime and a single-use nonce per student, so screenshots expire before they can be shared.
- Location is verified server-side with a haversine distance check against the session radius.
- Identity always comes from the access token, never from client-supplied ids. Teachers and students can only access their own classes.
- Passwords are hashed with BCrypt. Refresh tokens are random, stored hashed, rotated on every use, and revocable on logout.
- Database schema is managed with Flyway migrations. Hibernate runs in validate mode and never modifies the schema.
- Live session updates use Server-Sent Events: when a student marks attendance, the teacher screen updates instantly, with polling as a fallback if the stream drops.
- Student history and teacher session lists are paginated on the server (`page`/`size`, capped at 100) with Load more in the app, so responses stay small as records grow.

## Tech stack

- Kotlin, Jetpack Compose, CameraX, Retrofit (Android app)
- Java 21, Spring Boot 4, Spring Security, Spring Data JPA
- PostgreSQL, Flyway
- JWT access tokens (30 minutes) plus rotating refresh tokens (7 days)
- JUnit 5 tests: unit tests for token services, integration tests for auth and pagination, run in CI with PostgreSQL


## Backend setup

Requirements: Java 21 and PostgreSQL.

Create the database and application user:

```sql
CREATE DATABASE attendx_pro;
CREATE USER attendx_app WITH PASSWORD 'choose_a_password';
GRANT ALL PRIVILEGES ON DATABASE attendx_pro TO attendx_app;
```

Set the required environment variables. `DB_PASSWORD` is the password chosen above. `JWT_SECRET` must be a Base64-encoded key of at least 32 bytes, used to sign access and QR tokens:

```powershell
$env:DB_PASSWORD = "choose_a_password"
$env:JWT_SECRET = [Convert]::ToBase64String([System.Security.Cryptography.RandomNumberGenerator]::GetBytes(64))
```

Optional overrides: `DB_URL`, `DB_USERNAME`, and `PORT` (defaults: `jdbc:postgresql://localhost:5432/attendx_pro`, `attendx_app`, `8080`).

Run the backend:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Flyway creates the schema on first startup.


## Android setup

Requirements: Android Studio or JDK 21 with the Android SDK.

Build variants point at different backends via `BuildConfig.BASE_URL`:

- `debug` - `http://localhost:8080/` for local backend development
- `staging` - the deployed Render backend, for testing without a local server
- `release` - the deployed Render backend, signed; CI publishes this APK to GitHub Releases

```powershell
cd android
.\gradlew.bat installStaging   # install on a connected device/emulator
```

To just try the app, download the latest APK from the [Releases](https://github.com/baiju13/AttendX_Pro/releases) page and log in with the demo accounts below.


## Live demo

Backend: https://attendx-backend-yuq3.onrender.com (free tier, kept warm by a 10-minute health-check ping)

- Teacher: demo.teacher@attendx.app / Demo@12345
- Student: demo.student@attendx.app / Demo@12345

Local dev accounts (localhost:8080, seeded in local DB, not the same as live demo):

- Admin: admin@attendx.local / password from ADMIN_PASSWORD env var
- Teacher: teacher1@attendx.local / password123
- Student: test.student@attendx.local / password123 (binds to first device; admin reset needed to switch)

