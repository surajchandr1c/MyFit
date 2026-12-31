# Release Signing & Public APK Distribution Guide

## 1. Keystore Setup (Do Not Commit!)
Keep your keystore file and `keystore.properties` **out of version control** (both are listed in `.gitignore`).

```powershell
keytool -genkeypair -v -keystore keystore/myfit-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias myfit-release
```

Create `keystore.properties` at the repository root:
```properties
storeFile=keystore/myfit-release.jks
storePassword=YOUR_STRONG_PASSWORD
keyAlias=myfit-release
keyPassword=YOUR_STRONG_PASSWORD
```

## 2. Build Signed APK & AAB
```powershell
.\gradlew.bat :app:assembleRelease :app:bundleRelease
```
Outputs:
- Signed APK: `app/build/outputs/apk/release/app-release.apk`
- Signed AAB: `app/build/outputs/bundle/release/app-release.aab`
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`

## 3. Compute SHA-256 Checksum & File Size
```powershell
Get-FileHash -Algorithm SHA256 app\build\outputs\apk\release\app-release.apk
(Get-Item app\build\outputs\apk\release\app-release.apk).Length
```

## 4. Verify APK Signature
```powershell
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.1.0\apksigner.bat" verify --verbose app\build\outputs\apk\release\app-release.apk
```

## 5. Publish to Public Website
1. Upload the signed APK to HTTPS object storage (e.g., Supabase Storage bucket `apk-releases`, Cloudflare R2, or GitHub Releases).
2. Update `website/public/releases.json` or publish via `/admin` (backed by the `publish-release` Supabase Edge Function).
3. Deploy `website/` to Vercel, Netlify, or Cloudflare Pages.
4. For Google Play Store, upload `app-release.aab` via Google Play Console.
