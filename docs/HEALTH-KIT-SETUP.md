# HUAWEI Health Kit Setup & Verification

Nexora Launcher integrates with **HUAWEI Health** exclusively through the official **HMS Core Health Kit SDK** (`com.huawei.hms:health:6.11.0.303`). It never writes directly to Huawei Health's internal databases or bypasses package/signature checks.

## 1. Build & Gradle Configuration (already wired)

- `settings.gradle.kts` includes `https://developer.huawei.com/repo/` in both `pluginManagement` and `dependencyResolutionManagement`.
- `build.gradle.kts` declares `com.huawei.agconnect:agcp:1.9.6.301`.
- `app/build.gradle.kts` applies `com.huawei.agconnect` automatically whenever `app/agconnect-services.json` is present, and includes `com.huawei.hms:health:6.11.0.303`.

## 2. AppGallery Connect Setup (required before on-device sync)

1. Open [AppGallery Connect](https://developer.huawei.com/consumer/en/service/josp/agc/index.html) and create/select the project for package `dev.vulcanlauncher`.
2. Register your **SHA-256 signing certificate fingerprint** (debug and/or release keystore) in **Project settings → General information**.
   - Debug keystore SHA-256 on macOS:
     `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android`
3. Download **`agconnect-services.json`** and place it at `app/agconnect-services.json` (git-ignored/local).
4. In **Huawei Developers Console → Health Kit**, enable Health Kit for the app ID and request the read/write scopes used by `HuaweiHealthKitWriter`:
   - Steps: `HEALTHKIT_STEP_READ`, `HEALTHKIT_STEP_WRITE` (`HEALTHKIT_STEP_BOTH`)
   - Height & Weight: `HEALTHKIT_HEIGHTWEIGHT_READ`, `HEALTHKIT_HEIGHTWEIGHT_WRITE` (`HEALTHKIT_HEIGHTWEIGHT_BOTH`)
   - Heart Rate: `HEALTHKIT_HEARTRATE_READ`, `HEALTHKIT_HEARTRATE_WRITE` (`HEALTHKIT_HEARTRATE_BOTH`)
   - Calories: `HEALTHKIT_CALORIES_READ`, `HEALTHKIT_CALORIES_WRITE` (`HEALTHKIT_CALORIES_BOTH`)

## 3. Target Audience: Internal Testing vs Public AppGallery Review

- **Current target: Internal / personal testing** on the owner's MatePad Mini.
- Sensitive Health Kit scopes (such as **Heart Rate**, **Body Weight / Height**, and **Write** scopes) require **Huawei Health Kit review/approval** before public release on AppGallery.
- For internal testing before full public review, register your Huawei ID as a **sandbox/test account** in AppGallery Connect Health Kit so extended authorization succeeds on-device.

## 4. Runtime & Architecture Invariants (`health/HealthWriter.kt`, `health/HuaweiHealthKitWriter.kt`)

- **Abstraction:** `HealthWriter` decouples launcher/Settings UI from HMS Core SDK types.
- **Interactive Activity:** Huawei ID extended authorization (`HuaweiIdAuthManager.getExtendedAuthResult(HiHealthOptions)`) and HMS availability resolution run from an `Activity` (`SettingsActivity`).
- **Awake/Unlocked Screen Guard:** `HuaweiHealthKitWriter` checks `PowerManager.isInteractive` and `!KeyguardManager.isKeyguardLocked` before every `DataController` call (avoiding `INTERNAL_ERROR` in background/screen-off states) and holds `FLAG_KEEP_SCREEN_ON` for the duration of the call.
- **Timestamps:** All start/end epoch values are validated to be strictly after `2014-01-01T00:00:00Z` (`1388534400000L`), and `readDailySummation` dates must be `>= 20140101`.
- **Ownership:** `updateSample` and `deleteSamples` enforce `callerPackage == ownerPackage` (`dev.vulcanlauncher`).
- **Idempotency & Retry Queue:** `writeSamples` queries existing windows via `DataController.read(ReadOptions)` before `insert(SampleSet)`, calls `syncAll()` on success, and persists transient failures in `HealthWriteQueue` for retry.

## 5. On-Device Verification Checklist

1. Place `app/agconnect-services.json`, rebuild (`./gradlew :app:clean :app:assembleDebug`), and install on the MatePad Mini (`adb install -r`).
2. Open **Settings → Health**, tap **Authorize Huawei ID**, and confirm all requested read/write scopes are granted (`HealthAuthState.canWrite == true`).
3. With screen awake and unlocked, tap **Sync Zepp to Huawei Health** (runs `insert()`/`update()` → `syncAll()`).
4. Tap **Read today's steps** and open **Huawei Health** to confirm the synced entry appears.
