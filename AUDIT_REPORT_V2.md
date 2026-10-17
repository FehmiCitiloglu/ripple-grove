# Ripple Grove 2.0 — Technical, Visual, UX & Performance Audit Report (Phase A)

## 1. Existing Repository & Toolchain Summary

- **Project Path:** `/Users/alien/.gemini/antigravity/scratch/ripple-grove`
- **Target Platform:** Android ONLY (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, ARM64 + x86_64 with 16 KB page alignment).
- **Core Stack:** Kotlin `2.2.21`, libGDX `1.14.2`, Android Gradle Plugin `8.13.0`, Gradle `9.1.0` (Kotlin DSL), JDK `17.0.20.1`.
- **Ad & Privacy Stack:** Google Mobile Ads SDK `24.9.0` + Google UMP SDK `3.2.0` isolated behind `:core` interfaces (`AdService`, `RewardedAdCoordinator`).
- **Module Structure:**
  - `:core` — `PuzzleModels`, `WaterSimulationEngine`, `PuzzleSession`, `PuzzleSolver`, `ProceduralLevelGenerator`, `LevelRepository` (60 campaign levels + Daily + Endless), `SaveManager`, `RewardedAdCoordinator`, `RippleGroveGame`.
  - `:android` — `MainActivity`, `AdMobAdService`, `UmpConsentManager`, `AndroidHapticController`.

---

## 2. Visual & UX Problems Identified (From Code & v1.0 Screenshots)

1. **Header Back Button Overlap Bug (`WORLD BIOMES` — `screenshot_07_region_map.png`):**
   - `renderHeaderBar()` places the `BACK` button at `y = h - 115f` (`height = 52f`, top at `h - 63f`), while `renderRegionMapScreen()` places the first biome card at `y = h - 210f` (`height = 122f`, top at `h - 88f`). This causes a **27-virtual-pixel vertical collision** where the `BACK` button overlaps Card #1 (`1. First Spring`).
2. **Main Menu Visual Hierarchy & Unused Screen Space (`screenshot_01_main_menu_en.png`):**
   - Displays 7 full-width/half-width rectangular buttons with harsh top borders and all-caps labels stacked vertically.
   - Leaves ~35% of the lower vertical screen on modern 20:9 displays empty (`y = 140..420`).
   - The floating island preview at the top is small (`r = 140f`) and lacks layered terrain depth, flowing water waterfalls, clouds, and organic framing.
3. **Flat Gameplay Ring & Water Channel Rendering (`screenshot_03_gameplay_level1_dormant.png`):**
   - Concentric rings are drawn as flat, untextured `ShapeRenderer` circles without cliff depth, grass rims, soil texture, pebbles, or mossy accents.
   - Water channels are drawn as flat `rectLine` segments without carved channel banks, directional water ripples/chevrons, or distinct states for dry vs. connected-inactive vs. active flowing channels.
   - Environmental decorations (rocks, grass tufts, moss, small flowers) are absent on the island shoreline and ring surfaces.
4. **Simplistic Vegetation Growth (`screenshot_04_gameplay_level1_victory.png`):**
   - Plant restoration swaps abruptly from dormant to bloom sprite at `bloom >= 0.45f` with a linear scale change, rather than a staged transformation (water arrival $\rightarrow$ soil darkening $\rightarrow$ grass ring growth $\rightarrow$ foliage expansion $\rightarrow$ blossom + particle burst).
5. **Cluttered Gameplay HUD & Static Text Tutorial:**
   - Top HUD renders 3 large rectangular buttons (`BACK`, `DRAG RING`, `RESET`) alongside raw pipe-delimited status text.
   - The persistent `DRAG RING` / `TAP RING` toggle button in the primary HUD looks like a developer debug button rather than an intuitive accessibility toggle.
   - Level 1 relies on a multi-line text paragraph instead of an interactive ring highlight and animated translucent guiding hand gesture.
6. **Basic Victory Overlay (`screenshot_04_gameplay_level1_victory.png`):**
   - Uses a plain dark rectangle at the bottom of the screen without sequential star pop-in animations, camera zoom/emphasis, or clear breakdown of base level petals vs. achievement bonuses.
7. **Plain World Biomes & Level Selection Grids (`screenshot_06_level_select.png`, `screenshot_07_region_map.png`):**
   - World Biomes uses dark gray/green rectangular blocks without miniature biome diorama illustrations, star counters, or progress bars.
   - Level Select uses a 2×5 rectangular table instead of a winding garden path of circular island nodes with star badges.

---

## 3. State Consistency & Bug Audit

1. **Top HUD `RESET` Button After Victory Bug (`RippleGroveGame.kt:835`):**
   - Pressing the top `RESET` button calls `session.reset()` without resetting `lastCompletionOutcome = null`. If a player triggers victory and then taps top `RESET` instead of the victory card's `REPLAY`, `lastCompletionOutcome` stays cached from the previous run.
2. **Petals Balance Transparency (`SaveManager.kt:132-240`):**
   - In v1.0, `recordLevelCompleted` folded one-time achievement petal rewards (`FIRST_AWAKENING` +15, `PURE_MIND_NO_HINTS` +25) directly into `petalsAwarded`, causing the first completion of Level 1 to jump from `20` to `87` Petals (`+67`), while subsequent replays showed `+3 Petals` (`87` $\rightarrow$ `90`).
   - **Fix:** Separate `basePetalsAwarded` and `achievementPetalsAwarded` in `LevelCompletionOutcome` so the Victory screen and achievement banner clearly display both quantities, and trigger completion state recording deterministically inside `PuzzleSession` / transition logic rather than lazily inside the UI render method.
3. **Replay vs. First-Time Completion Guard:**
   - Replaying an already-completed level with the same star rating awards a small replay appreciation (`+3` petals), which should be capped or clearly labeled as a replay bonus so players cannot farm unlimited currency by resetting a 1-move level.

---

## 4. Rendering & Performance Risks

1. **Per-Frame Heap Allocations in `render()`:**
   - `RippleGroveGame.kt` allocates dozens of transient `Color(...)` instances and `Color.cpy().lerp(...)` objects every frame (including inside the particle loop at line 763 and ring loop at line 614).
   - `activeButtons.reversed()` in `touchDown` allocates a new list on every touch.
2. **Repeated Trigonometry in `drawRingArcSegment`:**
   - Calls `Math.toRadians`, `cos`, `sin` 14 times per lateral arc segment per frame.
3. **Lack of Safe-Area Insets & Quality Profiles:**
   - Does not query Android `WindowInsets` (status bar, display cutout, gesture navigation bar).
   - Does not provide `LOW`, `MEDIUM`, and `HIGH` graphics quality tiers with automatic FPS-based fallback.

---

## 5. Priority-Ranked Improvement Plan

1. **Design Token System, Safe-Area Insets & Reusable UI Components (`DesignTokens.kt`, `UiComponents.kt`):**
   - Warm cozy nature palette (`#102F28` deep forest, `#204D40` surface, `#56BE86` fresh grass, `#43CDD1` turquoise water, `#DDC59C` warm sand, `#FFF5DC` cream text, `#FFD877` gold accent, `#AA96DF` soft lavender).
   - Mixed-case typography hierarchy (`Display`, `ScreenTitle`, `SectionTitle`, `ButtonLabel`, `Body`, `Caption`, `Counter`) with full Turkish glyph support (`ç, ğ, ı, İ, ö, ş, ü`).
   - Rounded pill/card rendering with soft drop shadows, inner highlights, and badge icons.
2. **Professional 3D Blender Asset Expansion (`scripts/blender_render_sprites.py`):**
   - Render crisp stylized nature props and UI icons (ring terrain textures, mossy stones, grass tufts, water lily pads, glowing crystals, star icons, petal icon, hint bulb icon, lock icon, settings gear icon, hand tutorial cursor) at consistent camera lighting.
3. **Gameplay Visual Overhaul (Terrain Rings, Animated Water & Staged Restoration):**
   - Layered miniature terrain rings with beveled stone/soil rims, grass borders, deterministic decorative pebbles/moss/tufts, and clear selection/hint halos.
   - Multi-layer water channels: carved dry stone troughs, connected-inactive damp channels, active glowing turquoise streams with animated flow ripples/chevrons, and junction pools.
   - 5-stage plant growth animation (water arrival $\rightarrow$ soil darkening $\rightarrow$ grass ring $\rightarrow$ foliage canopy $\rightarrow$ flower bloom + particle burst).
4. **Main Menu, World Biomes, Winding Level Path & Victory Overhaul:**
   - Animated Hero Island on Main Menu with flowing waterfall, swaying trees, drifting clouds, orbiting butterflies, top resource bar, prominent central `Continue / Play` button, and compact bottom navigation cards.
   - Illustrated World Biome cards (fixing the Back button overlap and adding star/completion progress bars).
   - Winding garden path Level Selection screen with circular island nodes, star indicators, and a dedicated Endless Grove card.
   - Sequenced Victory celebration with subtle camera zoom, sequential star pop-in, clear petal breakdown, prominent `Next Level`, and secondary optional rewarded ad button.
5. **Interactive Guided Tutorial & Touch Feel:**
   - Translucent animated hand gesture and pulsing ring highlight on Level 1 (replacing long text).
   - Pointer-aware input state machine with jitter deadband, active ring lock during drag, and clean compact HUD (moving control mode to pause/settings or compact icon toggle).
6. **Zero-Allocation Render Loop & Graphics Quality Profiles (`LOW / MEDIUM / HIGH`):**
   - Eliminate all per-frame `Color` and collection allocations in `render()`, precompute trig tables, and measure before/after `dumpsys gfxinfo` and `dumpsys meminfo`.
