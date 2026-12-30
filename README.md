# AttendX Pro

Offline-first smart attendance system for educational institutions.

## Problem

Manual attendance is slow and proxy attendance is common. AttendX Pro lets a teacher start a session, shows a rotating QR code, and lets students mark attendance only after server-side verification of the QR token, location enrollment, and device.

## Components

- `android/` - Kotlin, Jetpack Compose app for students and teachers
- `backend/` - Spring Boot REST API, PostgreSQL, JWT authentication
- `frontend/` - React admin dashboard
- `docs/` - Architecture and design documents

## Key design decisions

- The backend is the source of truth. The app never decides whether attendance counts.
- QR tokens are signed, short-lived, and single-use per student.
- Location and device checks are layered, because no single check prevents proxy attendance.
- Viewing data works offline. Marking attendance requires a connection, because it needs live server verification.

## Status

Under development. Milestone 2 of 25.