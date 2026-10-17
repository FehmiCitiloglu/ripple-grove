# Ripple Grove — Living Rings

**Ripple Grove — Living Rings** is a premium, offline-first Android hyper-casual puzzle game built in **Kotlin** with **libGDX 1.14.2** targeting **Android API 36** (Android 16) with full **16 KB memory page size** compatibility.

---

## 1. Project Overview

- **Platform:** Android Only (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`)
- **Language & Build Stack:** Kotlin `2.2.21`, Java `17` toolchain, Android Gradle Plugin `8.13.0`, Gradle `9.1.0` (Kotlin DSL)
- **Rendering & Gameplay:** libGDX `1.14.2` OpenGL ES 2.0 2D renderer with Blender 5.2.1 3D pre-rendered diorama flora/fauna sprites and synthesized 44.1 kHz WAV audio
- **Campaign & Procedural Content:**
  - **60 verified campaign levels** across **6 distinct biome regions** (*First Spring*, *Moss Gardens*, *Crystal Streams*, *Wind Meadows*, *Moonlit Forest*, *Living Sanctuary*)
  - **Deterministic Seed-Based Procedural Generator** & **Breadth-First Search (BFS) Solver**
  - **Offline Daily Challenge** (deterministic daily puzzle with zero streak punishment)
  - **Persistent Sanctuary Garden**, **Flora & Fauna Discovery Journal**, **Cosmetic Customization**, and **Achievements**
- **Localization:** Full **English (`en`)** and **Turkish (`tr`)** localization selectable at runtime
- **Monetization & Privacy:**
  - **Opt-in Rewarded Ads Only** (`PUZZLE_HINT`, `BONUS_FLOWERS`, `GARDEN_DECORATION`, `DISCOVERY_BONUS`) via official **Google Mobile Ads SDK (`24.9.0`)**
  - **Google User Messaging Platform (UMP) SDK (`3.2.0`)** consent gathering and in-app privacy options
  - Zero forced ads, zero banner ads, and interstitial ads disabled in v1.0

---

## 2. Build & Installation Instructions

### Prerequisites
- **JDK 17** (verified with OpenJDK 17)
- **Android SDK Platform 36** & **Build-Tools 36.0.0** (`local.properties` pointing to your Android SDK)

### Run Automated Unit & Compliance Tests
```bash
./gradlew :core:test testDebugUnitTest
```

### Build Debug APK (for Local Device / Emulator Testing)
```bash
./gradlew assembleDebug
```
Output APK:
`android/build/outputs/apk/debug/android-debug.apk`

### Build Release Android App Bundle (`.aab`)
```bash
./gradlew bundleRelease
```
Output AAB:
`android/build/outputs/bundle/release/android-release.aab`

### Install & Launch on Connected Android Device or Emulator
```bash
adb install -r android/build/outputs/apk/debug/android-debug.apk
adb shell am start -n com.ripplegrove.livingrings.placeholder/com.ripplegrove.android.MainActivity
```

---

## 3. Production Signing & Publishing Configuration

1. **Application ID:**
   Update `applicationId = "com.ripplegrove.livingrings.placeholder"` in `android/build.gradle.kts` to your final Google Play package name before first store upload.
2. **Release Keystore Signing:**
   Never commit private keystores or credentials to version control. Configure signing via environment variables or an untracked `keystore.properties` file in `android/build.gradle.kts`:
   ```kotlin
   signingConfigs {
       create("release") {
           storeFile = file(System.getenv("KEYSTORE_PATH") ?: "release.keystore")
           storePassword = System.getenv("KEYSTORE_PASSWORD")
           keyAlias = System.getenv("KEY_ALIAS")
           keyPassword = System.getenv("KEY_PASSWORD")
       }
   }
   ```
3. **AdMob Production Authorization:**
   By default, `gradle.properties` sets:
   ```properties
   ripplegrove.adEnvMode=DEVELOPMENT
   ripplegrove.productionAdsAuthorized=false
   ripplegrove.interstitialAdsEnabled=false
   ```
   Development and internal test builds exclusively use official Google test ad unit IDs (`ca-app-pub-3940256099942544/5224354917`).
   Once your AdMob account, app, and `app-ads.txt` are verified and approved by Google:
   - Replace `manifestPlaceholders["admobAppId"]` and `PROD_REWARDED_AD_UNIT_ID` in `android/build.gradle.kts` with your real AdMob IDs.
   - Set `ripplegrove.productionAdsAuthorized=true` and `ripplegrove.adEnvMode=PRODUCTION` for your production release build.

---

## 4. Regenerating 3D Blender Sprites & Audio Assets (Optional)

All sprites and audio are already built and committed in `android/assets/` and `store_assets/`. To regenerate them from source scripts:
```bash
/Applications/Blender.app/Contents/MacOS/blender -b -P scripts/blender_render_sprites.py
python3 scripts/generate_audio_and_store_assets.py
```

---

## 5. Documentation Index

- [ARCHITECTURE.md](ARCHITECTURE.md) — Module boundaries, water simulation BFS graph, solver, and 16 KB alignment
- [PRIVACY_POLICY_AND_COMPLIANCE.md](PRIVACY_POLICY_AND_COMPLIANCE.md) — Privacy policy draft, Google Play Data Safety checklist, AdMob compliance checklist, and `app-ads.txt` setup
- [ASSET_LICENSES.md](ASSET_LICENSES.md) — Complete asset and third-party dependency license inventory
- [STORE_LISTING_EN_TR.md](STORE_LISTING_EN_TR.md) — English and Turkish Google Play Store listing copy
- [RELEASE_READINESS_REPORT.md](RELEASE_READINESS_REPORT.md) — Test verification results, known issues, and release readiness audit
