# SkyHealth

SkyHealth is an Android application for managing medical specialties, appointments, rescheduling requests, notifications, QR check-in, and Google Wallet passes.

## Main features
- Email/password authentication and Google Sign-In
- Role-based experience for admin, doctor, and patient
- Specialty and schedule management
- Appointment booking and cancellation
- Rescheduling request workflow
- In-app notifications
- QR validation/check-in
- Google Wallet medical pass support

## Tech stack
- Kotlin
- Jetpack Compose
- Firebase Authentication
- Cloud Firestore
- Firebase Cloud Functions
- Google Wallet
- CameraX + ML Kit

## Roles
### Admin
- Create, edit, search, and delete specialties
- Add schedules
- Review and resolve rescheduling requests

### Doctor
- View assigned appointments
- Request rescheduling
- Cancel appointments
- Use QR check-in flow

### Patient
- Browse available specialties
- Book appointments
- Request rescheduling
- View notifications
- Save appointment pass to Google Wallet

## Project structure
- `app/`: Android application
- `functions/`: Firebase Cloud Functions backend
- `firestore.rules`: Firestore security rules
- `firebase.json`: Firebase project configuration

## Setup
1. Clone the repository.
2. Add your own Firebase project configuration.
3. Place your own `google-services.json` in `app/`.
4. Configure Firebase Authentication, Firestore, and Cloud Functions.
5. Provide your own Google Wallet issuer configuration and backend service account.

## Important
This repository does not include private credentials.
You must provide your own:
- Firebase configuration
- Google Wallet service account
- release signing keystore

## Build
Debug build:
```powershell
.\gradlew.bat :app:assembleDebug
```

Release bundle:
```powershell
.\gradlew.bat :app:bundleRelease
```

## Notes
- Google Play release uploads should use the generated `app-release.aab`.
- Backend deployment requires Firebase CLI and a properly configured Firebase project.
