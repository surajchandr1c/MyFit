# MyFit — Complete Step-by-Step Hosting Guide

This guide covers everything needed to host **MyFit** in production:
1. **DBMS / Supabase URLs, Tables, RLS Policies, Triggers & Storage**
2. **Security Architecture** (`bcrypt` hashing, server-only env vars, hidden `/admin`)
3. **Next.js Public Download Website** (Vercel / self-hosted HTTPS)
4. **Android Release APK & AAB Distribution** (Direct HTTPS + Google Play Store)
5. **Latest Features Included, Future Updates & Troubleshooting**

> **Security Rule:** Never commit or publish `keystore/myfit-release.jks`, `keystore.properties`, `local.properties`, `website/.env.local`, your PostgreSQL password, `ADMIN_PASSWORD_HASH_B64`, `ADMIN_SESSION_SECRET`, or `SUPABASE_SERVICE_ROLE_KEY`.

---

## 1. DBMS & Backend URLs Reference (Supabase Project)

| Purpose | URL / Value | Exposure |
| --- | --- | --- |
| **Supabase Project Dashboard** | `https://supabase.com/dashboard/project/lntrwvbikvefuvxpsmrf` | Private (login required) |
| **Project / API Base URL** | `https://lntrwvbikvefuvxpsmrf.supabase.co` | Server env (`SUPABASE_URL`) & Android `local.properties` |
| **REST API (PostgREST)** | `https://lntrwvbikvefuvxpsmrf.supabase.co/rest/v1/` | Accessed with `apikey` + user JWT (RLS enforced) |
| **Auth API (GoTrue — bcrypt)** | `https://lntrwvbikvefuvxpsmrf.supabase.co/auth/v1/` | Health check: `/auth/v1/health` |
| **Edge Functions Base URL** | `https://lntrwvbikvefuvxpsmrf.supabase.co/functions/v1/` | Admin endpoint: `/functions/v1/publish-release` |
| **APK Public Storage URL Format** | `https://lntrwvbikvefuvxpsmrf.supabase.co/storage/v1/object/public/apk-releases/<filename>.apk` | Public HTTPS download |
| **PostgreSQL Direct Connection** | `postgresql://postgres:<YOUR_DB_PASSWORD>@db.lntrwvbikvefuvxpsmrf.supabase.co:5432/postgres` | **Server / DB Admin only** (copy exact pooler URI from Dashboard → **Connect**) |
| **Website Public Routes** | `/`, `/privacy`, `/terms` | Public |
| **Website Hidden Admin Route** | `/admin` *(removed from all navbars & footers; enter URL directly)* | Admin login required (`bcrypt` + `HttpOnly` cookie) |
| **Website Server API Routes** | `/api/auth/login`, `/api/auth/logout`, `/api/auth/me`, `/api/admin/publish` | Same-origin server-only |

---

## 2. What to Create in the Database (Complete Schema)

Run the single migration file **[supabase/migrations/20261231000001_initial_myfit_schema.sql](../supabase/migrations/20261231000001_initial_myfit_schema.sql)** in **Supabase Dashboard → SQL Editor → New query → Run**.

It creates all required database objects automatically:

### 2.1 Tables to Create (All 9 Have Row Level Security Enabled)

| # | Table Name | Purpose | Key Columns & Constraints | RLS Access Policy |
| --- | --- | --- | --- | --- |
| 1 | `public.profiles` | User profile & role | `id` (PK → `auth.users`), `email`, `display_name`, `photo_url`, `age`, `height_cm`, `weight_kg`, `fitness_goal`, `experience_level`, `is_admin` (default `false`), `updated_at`, `created_at` | User can read/insert/update/delete **only own row**; users **cannot** self-promote `is_admin` |
| 2 | `public.exercises` | Shared library + user custom exercises | `id` (PK), `owner_user_id` (FK nullable → `auth.users`), `name`, `muscle_group`, `difficulty`, `equipment`, `instructions`, `common_mistakes`, `recommended_sets_reps`, `image_key`, `is_custom`, `updated_at` | Read built-ins (`owner_user_id IS NULL`) or own custom rows; write/delete **only own custom rows** |
| 3 | `public.workout_days` | 6-day split + Sunday Rest Day per user | `id` (PK), `user_id` (FK → `auth.users`), `day_of_week` (`1–7`), `title`, `subtitle`, `target_muscles_csv`, `is_rest_day`, `updated_at` • `UNIQUE(user_id, day_of_week)` | Strict per-user (`auth.uid() = user_id`) |
| 4 | `public.routine_exercises` | Exercises assigned to each day | `id` (PK), `user_id` (FK), `workout_day_id` (FK → `workout_days`), `exercise_id`, `exercise_name`, `muscle_group`, `sets`, `reps`, `weight_kg`, `rest_seconds`, `instructions`, `image_key`, `order_index`, `updated_at` | Strict per-user (`auth.uid() = user_id`) |
| 5 | `public.workout_sessions` | Completed workout logs | `id` (PK), `user_id` (FK), `workout_title`, `date_iso`, `duration_seconds`, `total_sets`, `completed_sets`, `total_volume_kg`, `notes`, `completed_at` | Strict per-user (`auth.uid() = user_id`) |
| 6 | `public.exercise_logs` | Per-set history & PR tracking | `id` (PK), `user_id` (FK), `session_id` (FK → `workout_sessions`), `exercise_name`, `muscle_group`, `date_iso`, `set_number`, `reps_completed`, `weight_kg`, `completed_at` | Strict per-user (`auth.uid() = user_id`) |
| 7 | `public.body_weights` | Body weight log history | `id` (PK), `user_id` (FK), `date_iso`, `weight_kg`, `note`, `recorded_at` | Strict per-user (`auth.uid() = user_id`) |
| 8 | `public.alarm_configs` | Per-day workout/rest alarms | `id` (PK), `user_id` (FK), `day_of_week` (`1–7`), `workout_title`, `hour` (`0–23`), `minute` (`0–59`), `enabled`, `is_rest_reminder`, `sound_key`, `vibrate`, `snooze_minutes`, `updated_at` • `UNIQUE(user_id, day_of_week)` | Strict per-user (`auth.uid() = user_id`) |
| 9 | `public.app_releases` | Public APK release versions & downloads | `id` (UUID PK), `version_name` (UNIQUE), `version_code` (UNIQUE), `download_url`, `sha256_checksum`, `file_size_bytes`, `release_notes`, `is_latest`, `download_count`, `published_at` | **Public read**, **admin-only write** (`is_admin = true`) |

### 2.2 Extension, Functions, Triggers & Storage Bucket
- **Extension:** `pgcrypto` (UUID generation).
- **Trigger:** `on_auth_user_created` on `auth.users` → runs `public.handle_new_user()` to auto-create the user's `profiles` row, all 7 `workout_days` (Push A, Pull A, Legs A, Push B, Pull B, Legs B, Sunday Rest Day), and the exact 6 **Thursday – Push B** exercises (`Incline Bench Press 2×10`, `Dumbbell Flat Bench Press 2×10`, `Wide-Grip Push-ups 2×8–12`, `Dumbbell Arnold Press 2×10`, `Dumbbell Front Raises 2×12`, `Close-Grip Push-ups 2×8`).
- **RPC Function:** `public.increment_release_download(release_id uuid)` (atomic download counter safe for anonymous public clicks).
- **Storage Bucket:** `apk-releases` (`public = true` for direct HTTPS downloads; upload restricted to admins / service role).

### 2.3 Upload Signed APK & Seed `app_releases`
1. Go to **Storage → `apk-releases` → Upload file** and upload `app/build/outputs/apk/release/app-release.apk` (rename to `myfit-v1.0.0.apk`).
2. Copy its public HTTPS URL and run in **SQL Editor**:
```sql
insert into public.app_releases (
  version_name,
  version_code,
  download_url,
  sha256_checksum,
  file_size_bytes,
  release_notes,
  is_latest
) values (
  '1.0.0',
  1,
  'https://lntrwvbikvefuvxpsmrf.supabase.co/storage/v1/object/public/apk-releases/myfit-v1.0.0.apk',
  'c0889e25b0a470157129ae969866da3e28a5dd60d85b3d9874a24376c1a84bf2',
  3587648,
  E'Initial public release of MyFit\nSmooth obsidian launch animation (logo fade-in, MyFit reveal, Login/Signup)\nMandatory Login / Create Account gate with bcrypt password hashing\n6-day split (Push A/B, Pull A/B, Legs A/B + Sunday Rest Day)\nExact Thursday Push B workout preloaded\nPinned live top timer banner & interactive foreground notification\nPro Boxing Round Timer & Workout/Rest Timer with bell alerts\nSmart per-day workout alarms with reboot recovery\n10-category Exercise Library with custom exercise CRUD\nIn-app Updates & What\'s New notification center with automatic background update checks',
  true
);
```

### 2.4 Configure Supabase Authentication & Admin Role
1. **Authentication → Providers → Email:** keep enabled (`Confirm email` ON for production; toggle OFF only for quick testing).
2. **Authentication → URL Configuration:**
   - **Site URL:** `https://YOUR_DOMAIN`
   - **Redirect URLs:** `https://YOUR_DOMAIN/**` and `http://localhost:3005/**`
3. **Deploy Edge Function** (for Supabase-authenticated admins):
   ```powershell
   supabase login
   supabase link --project-ref lntrwvbikvefuvxpsmrf
   supabase functions deploy publish-release
   ```
4. **Promote your Supabase admin user** in SQL Editor (after registering once):
   ```sql
   update public.profiles
   set is_admin = true
   where email = 'surajcandr1cc@gmail.com';
   ```

---

## 3. Security Architecture & Password Hashing

- **Passwords everywhere use `bcrypt`:**
  - **Android offline/local accounts:** `org.mindrot:jbcrypt:0.4` (cost factor `12`, unique random salt per user), stored inside AES-256 `EncryptedSharedPreferences`.
  - **Supabase Cloud accounts:** Supabase GoTrue hashes all passwords server-side with `bcrypt`.
  - **Website hidden `/admin` login:** `bcryptjs` (cost factor `12`), compared server-side with timing-safe email verification.
- **Zero sensitive data in frontend JavaScript:**
  - No `NEXT_PUBLIC_` Supabase keys, no raw passwords, no hashes, no tokens, and no service-role keys are bundled into browser JS (verified clean in `.next/static/*.js`).
  - All auth/admin calls go through `/api/auth/*` and `/api/admin/publish` using **`HttpOnly`, `SameSite=Lax`, `Secure` (on HTTPS)** cookies signed with HMAC-SHA256.
- **Hidden Admin Route:**
  - All `Admin` / `Release Admin` links are removed from the navbar, mobile nav, and footer. Open `/admin` directly in the URL bar to sign in.

---

## 4. Environment Variables Reference (Server-Only)

### Website (`website/.env.local` locally, or Vercel → Settings → Environment Variables)

| Variable | Description | Required |
| --- | --- | :---: |
| `SUPABASE_URL` | `https://lntrwvbikvefuvxpsmrf.supabase.co` | Yes |
| `SUPABASE_PUBLISHABLE_KEY` | Your public Supabase publishable key (`sb_publishable_...`) — **do NOT add `NEXT_PUBLIC_`** | Yes |
| `SUPABASE_JWKS_URL` | `https://lntrwvbikvefuvxpsmrf.supabase.co/auth/v1/.well-known/jwks.json` (server JWT verification) | Yes (for `@supabase/server`) |
| `SUPABASE_SECRET_KEY` | Your `sb_secret_...` key from Dashboard → **API Keys** — **never commit, never prefix `NEXT_PUBLIC_`** | Optional (enables server-side admin DB writes) |
| `ADMIN_EMAIL` | Admin email (`surajcandr1cc@gmail.com`) | Yes (for `/admin`) |
| `ADMIN_PASSWORD_HASH_B64` | Base64-encoded `$2b$12$...` bcrypt hash (avoids `$` dotenv expansion issues) | Yes (for `/admin`) |
| `ADMIN_SESSION_SECRET` | Random 32-byte hex string used to HMAC-sign `HttpOnly` admin cookies | Yes (for `/admin`) |
| `SUPABASE_SERVICE_ROLE_KEY` | Optional on server host so `/api/admin/publish` writes directly to `app_releases` table (otherwise updates local `public/releases.json`) | Optional |

*(To generate a new bcrypt hash safely without exposing your password in source code, run `bcryptjs.hashSync(pw, 12)` in Node and base64-encode the result into `ADMIN_PASSWORD_HASH_B64`.)*

### Android (`local.properties` — gitignored)

```properties
sdk.dir=C\:\\Users\\YOUR_USER\\AppData\\Local\\Android\\Sdk
SUPABASE_URL=https://lntrwvbikvefuvxpsmrf.supabase.co
SUPABASE_ANON_KEY=sb_publishable_Oa-0b4P800CDHEMbIahhVw_SDuz6BRS
```

---

## 5. Host the Next.js Website

### Option A: Vercel (Recommended — Free HTTPS & Global CDN)
1. Push your repo to **GitHub** (verify `.gitignore` excludes `keystore/`, `keystore.properties`, `local.properties`, `*.apk`, `*.aab`, and `.env.local`).
2. Import the repo on [vercel.com](https://vercel.com) → set **Root Directory** to **`website`**.
3. Framework: **`Next.js`**, Build Command: **`npm run build`**, Output: **`.next`**.
4. Add the **server-only Environment Variables** from Section 4 above (**no `NEXT_PUBLIC_` prefix**).
5. Click **Deploy**, then copy your live `https://...` URL into **Supabase → Authentication → URL Configuration → Site URL & Redirect URLs**.

### Option B: Self-Host on Node.js + VPS
```bash
cd website
npm ci
# Create .env.local with all Section 4 server-only variables
npm run build
npx next start -p 3000
```
Put **Nginx** or **Caddy** in front of port `3000` with HTTPS (Let's Encrypt).

> **Note for Vercel:** Vercel's filesystem is read-only at runtime, so set `SUPABASE_SERVICE_ROLE_KEY` in Vercel's **server-only** env vars (and run `0001_initial_schema.sql`) so `/admin` persists new releases directly to Supabase `app_releases`.

---

## 6. Host & Distribute the Android App

### Current Verified Release Artifacts (`v1.0.0`, `versionCode 1`)
- **Signed APK (direct download):** `app/build/outputs/apk/release/app-release.apk` (`3.42 MB`, `3,587,648` bytes)
  - SHA-256: `c0889e25b0a470157129ae969866da3e28a5dd60d85b3d9874a24376c1a84bf2`
- **Signed AAB (Google Play):** `app/build/outputs/bundle/release/app-release.aab` (`5.79 MB`, `6,069,934` bytes)
  - SHA-256: `342ab7573e9f2d539399a7c6455299c9e59dd52e00c5d2f532981375613236ca`

### Rebuild, Sign & Verify Commands (PowerShell)
```powershell
$env:JAVA_HOME = "C:\Users\Suraj\.jdks\temurin-17"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :core:common:test :domain:test :core:database:testDebugUnitTest :data:testDebugUnitTest :app:assembleRelease :app:bundleRelease --no-daemon

& "$env:ANDROID_HOME\build-tools\36.1.0\apksigner.bat" verify --verbose app\build\outputs\apk\release\app-release.apk
Get-FileHash -Algorithm SHA256 app\build\outputs\apk\release\app-release.apk
(Get-Item app\build\outputs\apk\release\app-release.apk).Length
```

> **Back up** `keystore/myfit-release.jks` and `keystore.properties` securely offline — losing them prevents shipping updates over existing installs.

### Google Play Store (Optional)
1. Upload `app/build/outputs/bundle/release/app-release.aab` in **Google Play Console**.
2. Set **Privacy Policy URL** to `https://YOUR_DOMAIN/privacy`.
3. Complete **Data Safety**, **Exact Alarm**, and **Foreground Service (`specialUse` / `mediaPlayback`)** declarations.

---

## 7. Full Feature Checklist Included in This Build

- **Android App (`MyFit`):**
  - Smooth dark obsidian launch animation (zero white flash, logo fade-in, `MyFit` name reveal, crossfade into Login/Signup).
  - Mandatory first-launch Login / Create Account gate with `bcrypt` hashing and per-user data isolation.
  - 6-day split (`Push A/B`, `Pull A/B`, `Legs A/B` + `Sunday Rest Day`) with exact **Thursday – Push B** workout preloaded.
  - 10-category Exercise Library with search, filter, custom CRUD, and add-to-routine.
  - Dedicated **Workout/Rest Timer** & **Pro Boxing Round Timer** (presets, bells, 10s warning, screen-off accuracy).
  - **Pinned live top timer banner** when switching tabs + **interactive live notification** (progress bar, Pause/Resume, Stop, tap-to-return).
  - 12 synthesized WAV sounds, custom audio URI picker, vibration, and background workout beat.
  - Smart per-day workout alarms with snooze/dismiss, reboot & time-change recovery.
  - Progress charts, 28-day workout calendar, streaks, body weight log, and PR tracking.
  - Dark & light themes, account/data deletion, and optional Supabase cloud sync.
- **Public Distribution Website (`website/`):**
  - **Phone-first responsive** layout (phone `390px`, tablet `768px`, laptop `1280px+`, zero overflow).
  - Real **sliding emerald pill navigation** (`Features`, `Install Guide`, `Changelog`, `FAQ`) with click-scroll lock and scroll-spy tracking.
  - Clean header (no Download or Admin buttons cluttering navbar); hidden `/admin` URL with `Eye`/`EyeOff` password toggle.
  - Live `app_releases` fetch with `2s` timeout & automatic fallback to `public/releases.json`.
  - Unique `<title>` metadata and `mailto:` links on `/`, `/privacy`, `/terms`, `/admin`.
  - Zero secrets, passwords, hashes, or API keys in client JS bundles.

---

## 8. Publishing Future App Updates

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Run tests & build `:app:assembleRelease :app:bundleRelease`.
3. Upload the new APK to Supabase **Storage → `apk-releases`** and copy its HTTPS URL.
4. Visit **`https://YOUR_DOMAIN/admin`**, sign in, fill in version name, code, URL, SHA-256, byte size, and release notes, keep **Mark as latest public release** checked, and click **Publish Release**.
5. **Automatic In-App Update Notifications:** Once published to Supabase `app_releases` with a higher `versionCode`, every installed app automatically detects the update on launch and every 12 hours via `WorkManager`, posts a notification (`Update Now` + `What's New`), shows an unread orange dot on the Home bell icon, and displays a dismissible **Update Available** banner on Home. *(For instant push wake-ups even when an app is force-stopped, optional Firebase Cloud Messaging can be added later.)*

---

## 9. Production Verification & Troubleshooting

- [ ] `0001_initial_schema.sql` executed with all 9 tables, trigger, RPC, and `apk-releases` bucket created.
- [ ] `GET https://lntrwvbikvefuvxpsmrf.supabase.co/rest/v1/app_releases?limit=1` (with `apikey` header) returns `200 OK`.
- [ ] Website opens over HTTPS; hero **Download APK** downloads cleanly and SHA-256 matches the page.
- [ ] `/admin` loads directly by URL, rejects wrong passwords (`401`), accepts admin login with `HttpOnly; Secure` cookie, and publishes releases.
- [ ] Two test users registered in the Android app cannot see each other's workouts, logs, weights, or alarms.
- [ ] `keystore/myfit-release.jks` & `keystore.properties` backed up safely.

| Issue | Fix |
| --- | --- |
| `404` on `app_releases` | Run `supabase/migrations/20261231000001_initial_myfit_schema.sql` in Supabase SQL Editor. |
| Website shows old APK checksum | Ensure latest row in `app_releases` has `is_latest = true` (or update `website/public/releases.json`). |
| `/admin` login fails on Vercel | Confirm `ADMIN_EMAIL`, `ADMIN_PASSWORD_HASH_B64`, and `ADMIN_SESSION_SECRET` are added as **Server** env vars in Vercel (use base64 so `$` is never stripped). |
| `/admin` publish fails on Vercel | Set `SUPABASE_SERVICE_ROLE_KEY` in Vercel server env vars (never `NEXT_PUBLIC_`), or sign in with a Supabase user whose `profiles.is_admin = true`. |
| Android alarm delayed when sleeping | Enable **Exact Alarms** and disable aggressive battery optimization for **MyFit** (OEM power savers can still delay background alarms). |
