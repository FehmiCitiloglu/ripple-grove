# 17 Ekim 2026 — Reklamsız yayın doğrulaması

Bu bölüm güncel sürümü açıklar; aşağıdaki önceki rapor tarihsel kayıttır.

- Paket: `com.ripplegrove.livingrings`, sürüm `1.0.0`, versionCode `1`, minimum API 26, hedef API 36.
- Kullanıcının kararıyla reklamlar kaldırıldı. Android paketinde AdMob/UMP SDK, reklam kimliği, INTERNET veya AD_ID izni yok. Yerel tanılama kapalı.
- Türkçe/İngilizce uygulama içi tam gizlilik politikası eklendi. Bulut yedekleme ve cihaz aktarımı kapalı.
- Mevcut Android yükleme anahtarının yerel ve iCloud kopyaları eşleşiyor; yayın imzası doğrulandı. Anahtar yoksa release derlemesi duruyor.
- 28 core testi geçti; Android unit test görevi `NO-SOURCE`. Lint: 0 hata, 20 uyarı. AAB bundletool, APK imza ve 16 KB hizalama kontrolleri geçti.
- Gerçek imzalı release API 35 emülatörde çalıştırıldı. Gerçek cihaz/API 26 ve API 36 çalışma zamanı henüz doğrulanmadı.
- Canlı testte bulunan Keşif Günlüğü metin taşması düzeltildi ve EN/TR doğrulandı; son AAB hash ve doğrulama kanıtları `Publishing/Evidence/20261017/release-validation.json` dosyasında tutulur.
- Gizlilik adresi: https://fehmicitiloglu.github.io/ripple-grove-privacy/ (HTTPS 200 doğrulandı).
- Play Console: `fehmi@kaizokuoni.com`, uygulama kimliği `4974984155318984080`; hesap karıştırılmadan yeni oyun oluşturuldu. Production 1.0.0 (1) ve 12 değişiklik gönderildi; konsolda “Changes in review” görünüyor. Google otomatik ön kontrolleri sürüyor. 177 ülke/bölge + dünyanın geri kalanı seçildi; Google onayından sonra otomatik yayınlanacak. Henüz kamuya açık yayın doğrulanmadı. Son durum: `Publishing/Evidence/20261017/publishing-status.json`.

---

# Ripple Grove 2.0 — Living Rings: Release Readiness & Performance Report

## 1. Executive Summary
**Ripple Grove 2.0 — Living Rings** has completed a comprehensive visual, UX, gameplay, and rendering performance overhaul. The game is built natively for Android using **Kotlin (`2.2.21`)** and **libGDX (`1.14.2`)** targeting **Android API 36 (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)** with full 16 KB ELF memory-page alignment (`0x4000`) on `arm64-v8a`.

All 26 automated JUnit 4 unit tests (covering BFS water simulation, procedural puzzle generation, solver verification across all 60 campaign levels, schema v1→v3 save migration, transactional reward accounting, replay farming caps, and graphics quality tiers) pass with zero failures, and both the installable **Debug APK** and signed **Release Android App Bundle (`.aab`)** have been verified on an Android 16 (API 36) emulator.

---

## 2. Measured Performance Comparison (v1.0 Baseline vs. v2.0 Overhaul)

| Metric | v1.0 Baseline ([`timestats_v1.txt`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/v1_baseline/timestats_v1.txt)) | v2.0 Optimized ([`timestats_v2.txt`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/timestats_v2.txt) / [`ripple_perf_v2.txt`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/ripple_perf_v2.txt)) | Root Cause & Optimization Applied |
| :--- | :--- | :--- | :--- |
| **Steady-State Gameplay FPS** | `29.66 FPS` | **`60.0 FPS`** (`SurfaceFlinger` overall avg `55.18 FPS` across cold start + transitions) | Removed full-screen `numSamples = 2` MSAA bottleneck (`numSamples = 0`) and replaced immediate-mode `ShapeRenderer` UI cards/circles/halos with pre-anti-aliased SDF `NinePatch`, `softCircleRegion`, and `softGlowRegion` textures inside a single `SpriteBatch`. |
| **Median Frame Time (`p50`)** | `33.0 ms` | **`16.6 ms`** | Eliminated multiple `ShapeRenderer` / `SpriteBatch` flushes per UI button and reduced circle tessellation segments. |
| **95th / 99th Percentile Frame Time (`p95` / `p99`)** | `34.0 ms` / `82.0 ms` | **`18.3 ms` / `18.7 ms`** (`0` dropped frames, `0` janky frames in `SurfaceFlinger`) | Eliminated per-frame heap allocations (`Color`, `List`, `Set`, `FloatArray`) inside `render()` and `touchDown()`. |
| **Memory Footprint (`dumpsys meminfo`)** | `154,965 KB` Total PSS (`20,240 KB` Java Heap, `34,272 KB` Native Heap) | **`166,621 KB` Total PSS** (`24,714–32,608 KB` Java Heap, `32,688 KB` Native Heap) | Added 9 new 3D Blender sprites (including `384×384` sculpted island diorama base) and 2 new multi-tier font atlases (`ripple_display`, `ripple_body`) with only `+11.4 MB` PSS delta and flat GC-free Java heap residency during gameplay. |
| **16 KB Page Size Alignment (`arm64-v8a`)** | `0x4000` (16,384 bytes) | **`0x4000` (16,384 bytes)** (`compress_type = 0` uncompressed in APK) | Verified ELF `PT_LOAD` `p_align = 0x4000` on `lib/arm64-v8a/libgdx.so`. |

---

## 3. Visual, Gameplay & UX Overhaul Highlights

1. **Centralized Design System & Multi-Tier Typography:**
   - Established `DesignTokens` in [`BiomeThemes.kt`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/core/src/main/kotlin/com/ripplegrove/presentation/BiomeThemes.kt) with the cozy nature diorama palette (`#102F28` deep forest, `#204D40` forest surface, `#56BE86` fresh grass, `#43CDD1` turquoise water, `#DDC59C` warm sand, `#FFF5DC` cream text, `#FFD877` gold accent, `#AA96DF` soft lavender).
   - Upgraded [`GenerateBitmapFont.java`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/scripts/GenerateBitmapFont.java) to generate crisp multi-tier AngelCode bitmap fonts (`ripple_display.fnt` 40px Bold with drop shadow, `ripple_body.fnt` 26px crisp 1:1 readable font) with full Turkish glyph coverage (`Ç, ç, Ğ, ğ, İ, ı, Ö, ö, Ş, ş, Ü, ü`) and warm Title/Sentence case strings in [`Localization.kt`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/core/src/main/kotlin/com/ripplegrove/presentation/Localization.kt).
2. **22 Custom 3D Blender Diorama Assets:**
   - Added [`blender_render_v2_assets.py`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/scripts/blender_render_v2_assets.py) and rendered 9 new 3D assets via Blender 5.2.1 LTS (`island_base_diorama.png`, `grass_tuft.png`, `flower_bush.png`, `cloud_puff.png`, `hand_cursor.png`, `icon_petal.png`, `icon_star_filled.png`, `icon_star_empty.png`, `icon_hint.png`), bringing the total to 22 custom 3D isometric diorama sprites.
3. **Hero Main Menu & Navigation Hierarchy:**
   - Redesigned [`RippleGroveGame.kt`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/core/src/main/kotlin/com/ripplegrove/presentation/RippleGroveGame.kt) Main Menu around a `476×476` animated 3D Hero Floating Island (drifting clouds, flowing waterfall, swaying sakura/pine trees, lotus lagoon, orbiting butterflies, and golden pollen particles), a top resource pill (`Petals`, `Hints`, `Stars`) + `EN / TR` language switcher, a primary `Start Journey / Continue Journey` CTA button, two secondary feature cards (`World Biomes`, `Daily Island`), and a 4-item bottom dock (`Sanctuary`, `Journal`, `Themes`, `Settings`).
4. **Miniature Terrain Rings, 4-State Water Channels & 5-Stage Plant Restoration:**
   - Upgraded gameplay rings into sculpted miniature terrain rings resting on `island_base_diorama.png` that transition from warm dry soil to lush mossy grass as channels hydrate, with sandstone channel banks, animated water droplets, shoreline rocks/bushes, and 5-stage plant restoration (root conduit water arrival → soil darkening → fresh grass & tufts → elastic flower/tree bloom with particle burst → orbiting butterfly).
   - Added an interactive 3D hand gesture tutorial (`hand_cursor.png`) on Level 1 (`moveCount == 0`) that sweeps along the highlighted outer ring.
5. **World Biomes, Winding River Level Select & Persistent Sanctuary:**
   - Fixed the v1.0 `BACK` button overlap on `World Biomes` via the unified `renderHeaderBar()` layout and added 3D flora icons, progress bars, and star counters to all 6 biome cards.
   - Replaced the rectangular Level Select grid with an organic winding river path of 10 circular island nodes (`ButtonStyle.LEVEL_NODE`) plus a featured `Endless Procedural Grove` card.
   - Added layout arrangement (`Arrange Garden Layout (#1..#3)`) and interactive Petal unlocks to the persistent 3D `Sanctuary Garden`.
6. **Transactional Currency Accounting & Replay Farming Protection:**
   - Updated [`SaveManager.kt`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/core/src/main/kotlin/com/ripplegrove/progression/SaveManager.kt) and [`ProgressionModels.kt`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/core/src/main/kotlin/com/ripplegrove/progression/ProgressionModels.kt) (`schemaVersion = 3`) so `LevelCompletionOutcome` explicitly separates `basePetalsAwarded` (+27 on Level 1) from `achievementPetalsAwarded` (+40 for unlocking `FIRST_SPROUT` and `PAR_MASTER`), displayed transparently on the Victory Card (`Level Reward: +27 Petals • Achievement Bonus: +40`), and capped replay appreciation rewards at 3 replays per level.

---

## 4. Before-and-After Screenshot Gallery

| Screen | v1.0 Baseline Screenshot | v2.0 Overhauled Screenshot |
| :--- | :--- | :--- |
| **Main Menu (EN)** | [`v1_baseline/screenshot_01_main_menu_en.png`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/v1_baseline/screenshot_01_main_menu_en.png) | [`screenshot_01_main_menu_en.png`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/screenshot_01_main_menu_en.png) |
| **Main Menu (TR)** | [`v1_baseline/screenshot_02_main_menu_tr.png`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/v1_baseline/screenshot_02_main_menu_tr.png) | [`screenshot_02_main_menu_tr.png`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/screenshot_02_main_menu_tr.png) |
| **Level 1 Dormant + Tutorial** | [`v1_baseline/screenshot_03_gameplay_level1_dormant.png`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/v1_baseline/screenshot_03_gameplay_level1_dormant.png) | [`screenshot_03_gameplay_level1_dormant.png`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/screenshot_03_gameplay_level1_dormant.png) |
| **Level 1 Victory Overlay** | [`v1_baseline/screenshot_04_gameplay_level1_victory.png`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/v1_baseline/screenshot_04_gameplay_level1_victory.png) | [`screenshot_04_gameplay_level1_victory.png`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/screenshot_04_gameplay_level1_victory.png) |
| **Level 2 Gameplay** | [`v1_baseline/screenshot_05_gameplay_level2.png`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/v1_baseline/screenshot_05_gameplay_level2.png) | [`screenshot_05_gameplay_level2.png`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/screenshot_05_gameplay_level2.png) |
| **Level Select (Winding Path)** | [`v1_baseline/screenshot_06_level_select.png`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/v1_baseline/screenshot_06_level_select.png) | [`screenshot_06_level_select.png`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/screenshot_06_level_select.png) |
| **World Biomes (Region Map)** | [`v1_baseline/screenshot_07_region_map.png`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/v1_baseline/screenshot_07_region_map.png) | [`screenshot_07_region_map.png`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/screenshot_07_region_map.png) |
| **Sanctuary Garden** | [`v1_baseline/screenshot_08_sanctuary_garden.png`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/v1_baseline/screenshot_08_sanctuary_garden.png) | [`screenshot_08_sanctuary_garden.png`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/store_assets/screenshot_08_sanctuary_garden.png) |

---

## 5. Honest Commercial Release Assessment & Required Manual Publisher Steps
- **Ready Now for Closed/Open Testing & Internal Distribution:**
  - Gameplay, 60 solver-verified campaign levels + procedural generator, 3D diorama visuals, multi-tier EN/TR localization, save migration (`v1`→`v3`), accessibility options (`Drag`/`Tap` mode, `Reduced Motion`, `High-Contrast Channels`, `Graphics Quality`), UMP consent orchestration, and 16 KB page-aligned native libraries are complete and tested.
- **Required Before Public Production Rollout on Google Play & AdMob:**
  1. **Production Keystore Signing:** Replace the local placeholder keystore in `keystore.properties` with your production Play App Signing upload key.
  2. **AdMob Production IDs:** Replace the Google-provided test App ID and Rewarded Ad Unit IDs in [`android/build.gradle.kts`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/android/build.gradle.kts) (`release` buildType) with your verified AdMob production IDs and host [`app-ads.txt`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/app-ads.txt) at your developer domain root.
  3. **Privacy Policy URL:** Host [`PRIVACY_POLICY.md`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/PRIVACY_POLICY.md) at a public HTTPS URL and link it in Google Play Console → App Content.
