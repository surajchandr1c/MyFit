# MyFit Routine — Production Android Fitness Application

A complete, modular, offline-first Android fitness app built with **Kotlin, Jetpack Compose, Material 3, Room, DataStore, Hilt, WorkManager, AlarmManager, Foreground Services, Supabase backend**, and a **Next.js + TypeScript + Tailwind CSS** public APK distribution website.

## Project Structure

```
Myfit/
├── app/                     # Main app, Navigation, DI, AndroidManifest, signing config
├── core/
│   ├── common/              # AppResult, TimeUtils, ValidationUtils, constants
│   ├── database/            # Room DB, DAOs, isolated entities, default 6-day seed + 39 exercises
│   ├── network/             # Supabase HTTPS Auth/REST/Release client (no hardcoded secrets)
│   └── designsystem/        # Dark/light Material 3 theme, 12 WAV sounds, muscle vector images
├── domain/                  # Domain models, repository interfaces, progress summary use case
├── data/                    # Repositories, DataStore, EncryptedSharedPreferences, SoundManager,
│                            # AlarmScheduler/Receivers/Service, Workout & Boxing Timer Engines
├── feature/
│   ├── dashboard/           # Home dashboard with hero workout card, stats, quick tools
│   ├── workout/             # 6-day split + Sunday rest, Thursday Push B exact list, editor
│   ├── exercises/           # 10-category library, search, filter, custom CRUD, add to routine
│   ├── boxing/              # Pro boxing round timer (presets, bell, warning, background service)
│   ├── timer/               # Exercise & rest timer (+/-/pause/skip/restart, screen-awake)
│   ├── alarms/              # Daily alarms, custom sounds, snooze/dismiss, boot recovery
│   ├── progress/            # Charts, 28-day calendar, body weight log, PRs, history
│   └── profile/             # Auth (email/guest/reset), profile, sound system, cloud sync, delete
├── backend/                 # Supabase SQL migrations, RLS policies, publish-release Edge Function
├── website/                 # Next.js + TS + Tailwind public APK download portal + admin page
├── docs/                    # Privacy policy, Terms, Release guide, Testing report
└── tests/                   # Test plan & verification notes
```

## Default Weekly Workout Schedule
- **Monday – Push A:** Chest, Shoulders, Triceps
- **Tuesday – Pull A:** Back, Biceps, Rear deltoids
- **Wednesday – Legs A:** Quadriceps, Hamstrings, Glutes, Calves, Core
- **Thursday – Push B (exact preset):**
  1. Incline Bench Press – 2 × 10
  2. Dumbbell Flat Bench Press – 2 × 10
  3. Wide-Grip Push-ups – 2 × 8–12
  4. Dumbbell Arnold Press – 2 × 10
  5. Dumbbell Front Raises – 2 × 12
  6. Close-Grip Push-ups – 2 × 8
- **Friday – Pull B:** Back, Biceps, Rear deltoids
- **Saturday – Legs B:** Legs, Glutes, Calves, Core
- **Sunday – Rest Day:** Active recovery & mobility

## Documentation
- **[Complete Step-by-Step Hosting Guide](docs/HOSTING_GUIDE.md)** (Supabase + Vercel/Next.js + APK/Play Store + updates)
- [Release & Signing Guide](docs/RELEASE_AND_DISTRIBUTION.md)
- [Backend Setup](backend/README.md)
- [Testing Report](docs/TESTING_REPORT.md) & [QA Test Plan](tests/TEST_PLAN.md)
- [Privacy Policy](docs/PRIVACY_POLICY.md) & [Terms & Conditions](docs/TERMS_AND_CONDITIONS.md)

## Build Instructions (Windows PowerShell)

```powershell
$env:JAVA_HOME = "C:\Users\Suraj\.jdks\temurin-17"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"

# Run unit tests
.\gradlew.bat :core:common:test :domain:test :core:database:testDebugUnitTest :data:testDebugUnitTest

# Build debug APK
.\gradlew.bat :app:assembleDebug

# Build signed release APK & AAB (requires keystore.properties — see docs/RELEASE_AND_DISTRIBUTION.md)
.\gradlew.bat :app:assembleRelease :app:bundleRelease
```

## Optional Supabase Cloud Configuration
Pass public project details via `gradle.properties` or CLI `-P` flags (never commit private keys):
```
SUPABASE_URL=https://YOUR_PROJECT.supabase.co
SUPABASE_ANON_KEY=YOUR_PUBLIC_ANON_KEY
```
When unset, the app operates seamlessly in 100% offline local mode (Guest Mode + isolated local email accounts).
