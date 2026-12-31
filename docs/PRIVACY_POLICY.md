# Privacy Policy — MyFit Routine

**Effective Date:** December 31, 2026

MyFit Routine respects your privacy and keeps your fitness data under your control.

## 1. Data We Collect
- **Local-First Data (Default / Guest Mode):** Your workout routines, exercise logs, weights, body weight records, alarm schedules, and timer preferences are stored locally on your device using Android Room and DataStore. No internet connection or account is required.
- **Optional Cloud Account Data:** If you register for an account and enable Cloud Sync, we store your email address, display name, optional profile metrics (age, height, weight, fitness goal, experience level), workout history, and body weight logs securely in Supabase PostgreSQL over HTTPS.

## 2. User Isolation & Security
- Every cloud table enforces **Row Level Security (RLS)** so no user can view, modify, or delete another user's personal records.
- Authentication tokens are stored on-device using Android EncryptedSharedPreferences (AES-256).
- All network traffic uses TLS/HTTPS. Cleartext HTTP traffic is disabled.

## 3. Permissions Used
- `POST_NOTIFICATIONS` — Workout alarms and active foreground timer updates.
- `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` — Reliable workout reminder scheduling where permitted by Android.
- `RECEIVE_BOOT_COMPLETED` — Reschedule enabled alarms after device restart.
- `FOREGROUND_SERVICE` — Keep workout/boxing countdown timers and ringing alarms accurate when the screen turns off.
- `VIBRATE` — Optional haptic alerts for timers, boxing bells, and alarms.

## 4. Data & Account Deletion
You can permanently delete your account and all stored workout records at any time from **Profile → Delete Account & All Data**.

## 5. Contact
For privacy questions or deletion assistance, contact: `support@myfitroutine.app`.
