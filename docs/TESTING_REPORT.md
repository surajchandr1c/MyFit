# MyFit Routine — Build & Testing Report

**Date:** December 31, 2026
**Version:** `1.0.0` (versionCode `1`, minSdk `26` / Android 8.0, targetSdk `36`)

## 1. Automated Unit Tests (Gradle)
| Suite | Tests | Failures | Errors | Skipped | Status |
| --- | :---: | :---: | :---: | :---: | :---: |
| `com.myfitroutine.core.common.CommonUtilsTest` | 3 | 0 | 0 | 0 | PASS |
| `com.myfitroutine.core.database.seed.DefaultSeedDataTest` | 3 | 0 | 0 | 0 | PASS |
| `com.myfitroutine.domain.usecase.ComputeProgressSummaryUseCaseTest` | 1 | 0 | 0 | 0 | PASS |
| `com.myfitroutine.data.alarm.AlarmSchedulerTest` | 2 | 0 | 0 | 0 | PASS |
| **Total** | **9** | **0** | **0** | **0** | **PASS** |

## 2. Android Build Artifacts & Signatures
| Artifact | Size | Verification | SHA-256 |
| --- | --- | --- | --- |
| `app/build/outputs/apk/debug/app-debug.apk` | 21.09 MB (22,114,008 bytes) | Debuggable APK built | — |
| `app/build/outputs/apk/release/app-release.apk` | 3.37 MB (3,536,925 bytes) | `apksigner` **VERIFIES** (v2 + v3, 1 signer) | `da398866b155d6d9dad6b77105328d97c48196fbe0bb751e630b1a188905a3ac` |
| `app/build/outputs/bundle/release/app-release.aab` | 5.66 MB (5,932,720 bytes) | Signed release AAB (`:app:signReleaseBundle`) | `30ea92efd7e7a56d902a2716210e1812867554d7b6508e6bbfbbe6abb7223276` |

## 3. Release Lint & R8 Checks
- `lintVitalRelease` passed across all 15 Gradle modules with zero errors.
- R8 full minification and resource shrinking succeeded cleanly after adding `-dontwarn com.google.errorprone.annotations.**` for Tink's optional compile-time annotations.

## 4. Public Distribution Website (Next.js)
- Upgraded to **Next.js 15.5.31** (patched against `CVE-2025-66478`).
- `npm run build` passed with zero TypeScript/lint errors; statically prerendered `/`, `/admin`, `/privacy`, and `/terms`.
- `website/public/releases.json` populated with exact release APK size (`3.37 MB`, `3,536,925` bytes) and SHA-256 checksum.

## 5. Remaining Manual Device Checks & Production Hosting Steps
See [TEST_PLAN.md](../tests/TEST_PLAN.md) for the emulator/physical-device verification checklist covering:
- Live alarm ringing, snooze/dismiss, reboot recovery, and OEM battery optimization behavior.
- Screen-off boxing bell & workout timer verification on physical hardware.
- Multi-user cloud sync verification after deploying `supabase/migrations/20261231000001_initial_myfit_schema.sql` and passing `SUPABASE_URL` / `SUPABASE_ANON_KEY`.
- Hosting the signed release APK on HTTPS object storage (e.g., Supabase Storage `apk-releases` bucket) before deploying `website/`.
