# AttendX Pro Architecture

## Decisions

1. One institution. Designed so multi-institution support can be added.
2. One Android app. Screens change by user role.
3. Admin enrolls students into classes. Seed data used for demos.

## Components

The Android app talks to a Spring Boot REST API over HTTPS. A static landing page is served at the backend root. The API enforces security and business rules and stores data in PostgreSQL. Live session updates stream to the teacher app over Server-Sent Events, with polling as fallback. List endpoints are paginated server-side (page/size, capped at 100).

## Security model

- BCrypt password hashing
- Short-lived JWT access tokens, revocable refresh tokens
- Signed, expiring QR tokens with nonces for replay protection
- Server-side geofence and device checks
- Audit log for attendance changes

## Known limitation

A live photo of the QR code, sent to an enrolled student outside the classroom who spoofs GPS and uses his own registered device, can still succeed. The system raises the cost of cheating and records evidence. It does not claim perfect prevention.

The app caches classes and history in Room for offline viewing. Marks made offline queue locally and sync when connectivity returns. Roster CSV/PDF export is generated on-device from API data.
