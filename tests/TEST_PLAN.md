# MyFit Routine — Verification & Test Plan

## Automated Checks Executed in CI/Build
- `:core:common:test` — `CommonUtilsTest` (time formatting, 12h clock conversion, email/password validation, reps parsing)
- `:domain:test` — `ComputeProgressSummaryUseCaseTest` (session totals, volume, streaks preserving Sunday rest day, PR calculation)
- `:core:database:testDebugUnitTest` — `DefaultSeedDataTest` (all 6 workout days, Sunday rest day, exact Thursday Push B 6 exercises & sets/reps, multi-user ID isolation, 10 muscle groups, default alarms)
- `:data:testDebugUnitTest` — `AlarmSchedulerTest` (same-day upcoming scheduling & weekly wrap-around)
- `:app:assembleDebug` — Full 15-module Android debug APK build
- `:app:assembleRelease` & `:app:bundleRelease` — R8-minified, resource-shrunk, signed release APK and AAB
- `apksigner verify --verbose` — v1/v2/v3 APK signature verification
- Next.js `15.5.31` `npm run build` — TypeScript check, lint check, and static prerender of `/`, `/admin`, `/privacy`, `/terms`

## Device / Emulator Manual QA Checklist (Run Before Store Launch)
1. **Six-day routine & Sunday rest day:** Verify Monday–Saturday display editable exercises and Sunday displays the active recovery rest screen.
2. **Thursday Push B:** Confirm exact default order: Incline Bench Press (2×10), Dumbbell Flat Bench Press (2×10), Wide-Grip Push-ups (2×8–12), Dumbbell Arnold Press (2×10), Dumbbell Front Raises (2×12), Close-Grip Push-ups (2×8).
3. **Alarms & Notifications (Android 8–16):**
   - Set an alarm 2 minutes ahead, lock screen, verify full-screen/high-priority notification with workout name.
   - Test **Snooze**, **Dismiss**, and **Open Workout** actions.
   - Reboot emulator/device and confirm `BootAndTimeReceiver` reschedules enabled alarms.
   - Verify honest warning banner appears when `SCHEDULE_EXACT_ALARM` or `POST_NOTIFICATIONS` is denied.
4. **Workout & Boxing Timers:**
   - Start Standard 3×3m boxing round timer, turn screen off for 60s, unlock and verify elapsed countdown stayed accurate via `SystemClock.elapsedRealtime()`.
   - Confirm boxing bell start, 10-second warning clapper, and triple round-end bell fire audibly.
   - Verify Pause, Resume, Skip Round, Skip Rest, Restart.
5. **Sound System:** Toggle Master Volume, Sound On/Off, Vibration, individual cues, custom SAF audio URI, and background beat preview.
6. **Offline & Multi-User Isolation:**
   - Enable Airplane Mode and confirm workouts, timers, alarms, exercise library, and progress tracking all work.
   - Register two accounts (or Guest + Account) and confirm custom exercises, routines, logs, weights, and alarms never bleed between users.
7. **Cloud Sync (after Supabase config):** Deploy `supabase/migrations/20261231000001_initial_myfit_schema.sql`, configure `SUPABASE_URL`/`SUPABASE_ANON_KEY`, test email signup/login/password reset, sync, RLS isolation across two accounts, and `Delete Account & All Data`.
