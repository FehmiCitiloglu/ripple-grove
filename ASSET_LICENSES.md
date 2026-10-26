# Asset License & Attribution Inventory — Ripple Grove 2.0

**Ripple Grove — Living Rings** combines project-generated visual assets with third-party audio released under CC0. The audio sources, authors and adaptations are recorded below; source and shipped-file hashes are recorded in [`docs/audio-assets.lock.json`](docs/audio-assets.lock.json). The visual-asset sections retain their existing generation records. This inventory does not establish the provenance or license of the underlying font used to rasterize the bitmap fonts, or replace a dependency-license review.

---

## 1. 3D Blender Diorama Sprites (`android/assets/sprites/`)

Generated via [`scripts/blender_render_sprites.py`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/scripts/blender_render_sprites.py) and [`scripts/blender_render_v2_assets.py`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/scripts/blender_render_v2_assets.py) using **Blender 5.2.1 LTS** (EEVEE orthographic camera with warm golden key lighting and sky fill lighting):

| Asset File | Resolution | Purpose | License / Provenance |
| :--- | :--- | :--- | :--- |
| `island_base_diorama.png` | `384×384` | Sculpted 3D floating miniature island cliff, sand collar, and grass crown | Original clean-room 3D render (Commercial-safe) |
| `spring_fountain.png` | `256×256` | Central mossy stone water basin & glowing crystal fountain | Original clean-room 3D render (Commercial-safe) |
| `tree_pine_dormant.png` | `256×256` | Dormant Emerald Dew Pine | Original clean-room 3D render (Commercial-safe) |
| `tree_pine_bloom.png` | `256×256` | Restored Emerald Dew Pine | Original clean-room 3D render (Commercial-safe) |
| `tree_sakura_dormant.png` | `256×256` | Dormant Whispering Sakura Tree | Original clean-room 3D render (Commercial-safe) |
| `tree_sakura_bloom.png` | `256×256` | Restored Whispering Sakura Tree | Original clean-room 3D render (Commercial-safe) |
| `flower_lotus_dormant.png` | `256×256` | Dormant Dawn Water Lotus | Original clean-room 3D render (Commercial-safe) |
| `flower_lotus_bloom.png` | `256×256` | Restored Dawn Water Lotus | Original clean-room 3D render (Commercial-safe) |
| `mushroom_cluster_dormant.png` | `256×256` | Dormant Starlight Mushroom Cluster | Original clean-room 3D render (Commercial-safe) |
| `mushroom_cluster_bloom.png` | `256×256` | Bioluminescent Starlight Mushroom Cluster | Original clean-room 3D render (Commercial-safe) |
| `crystal_spire_dormant.png` | `256×256` | Dormant Resonant Crystal Spire | Original clean-room 3D render (Commercial-safe) |
| `crystal_spire_bloom.png` | `256×256` | Glowing Resonant Crystal Spire | Original clean-room 3D render (Commercial-safe) |
| `decorative_rock.png` | `256×256` | Moss-capped stepping stone boulder | Original clean-room 3D render (Commercial-safe) |
| `grass_tuft.png` | `128×128` | Stylized 3D grass blades & clover flowers | Original clean-room 3D render (Commercial-safe) |
| `flower_bush.png` | `128×128` | Cozy wildflower cluster with golden & lavender blooms | Original clean-room 3D render (Commercial-safe) |
| `cloud_puff.png` | `192×192` | Soft atmospheric cloud for Main Menu parallax | Original clean-room 3D render (Commercial-safe) |
| `creature_butterfly.png` | `256×256` | Golden Sun Butterfly | Original clean-room 3D render (Commercial-safe) |
| `hand_cursor.png` | `128×128` | Stylized 3D pointing hand for interactive tutorial | Original clean-room 3D render (Commercial-safe) |
| `icon_petal.png` | `96×96` | 3D Flower Petal currency icon | Original clean-room 3D render (Commercial-safe) |
| `icon_star_filled.png` | `96×96` | 3D Golden Star icon (earned) | Original clean-room 3D render (Commercial-safe) |
| `icon_star_empty.png` | `96×96` | 3D Stone Star icon (unearned) | Original clean-room 3D render (Commercial-safe) |
| `icon_hint.png` | `96×96` | 3D Aqua Dewdrop Hint icon | Original clean-room 3D render (Commercial-safe) |

---

## 2. Procedural In-Memory UI & Glow Textures (`AudioAndAssetPool.kt`)

Generated deterministically at startup via signed-distance-field (`roundedBoxSdf`) and radial falloff `Pixmap` synthesis:
- `cardNinePatch` (`96×96`, 22px corner radius, soft sheen & top highlight rim)
- `pillNinePatch` (`96×64`, 26px corner radius)
- `softCircleRegion` (`128×128` anti-aliased solid circle)
- `softGlowRegion` (`128×128` quadratic radial glow)
- `whitePixelRegion` (`4×4` solid pixel for progress bars)

---

## 3. Multi-Tier Bitmap Fonts (`android/assets/fonts/`)

Generated via [`scripts/GenerateBitmapFont.java`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/scripts/GenerateBitmapFont.java) with full English and Turkish (`ÇçĞğİıÖöŞşÜüÂâ•★☆✓`) glyph coverage:
- `ripple_display.fnt` / `ripple_display.png` (40px Bold display & title font with soft dark-forest drop shadow)
- `ripple_body.fnt` / `ripple_body.png` (26px clean readable body, caption, and counter font)
- `ripple_font.fnt` / `ripple_font.png` (34px backward-compatible alias)

---

## 4. Third-Party Audio (`android/assets/audio/`)

The former synthesized sounds were replaced on 2026-10-26 with the following CC0 assets. Each linked publisher page identifies the license as [CC0 1.0 Universal](https://creativecommons.org/publicdomain/zero/1.0/), allowing commercial use and adaptation without required attribution. The credits below are retained voluntarily.

| Shipped file | Original file | Author and source | License |
| :--- | :--- | :--- | :--- |
| `ring_click.wav` | `Audio/pluck_002.ogg` | [Kenney — Interface Sounds](https://kenney.nl/assets/interface-sounds) | CC0 1.0 |
| `ui_tap.wav` | `Audio/click_001.ogg` | [Kenney — Interface Sounds](https://kenney.nl/assets/interface-sounds) | CC0 1.0 |
| `channel_connect.wav` | `bubble_02.ogg` | [rubberduck — 40 CC0 water / splash / slime SFX](https://opengameart.org/content/40-cc0-water-splash-slime-sfx) | CC0 1.0 |
| `plant_bloom.wav` | `Audio/Pizzicato jingles/jingles_PIZZI00.ogg` | [Kenney — Music Jingles](https://kenney.nl/assets/music-jingles) | CC0 1.0 |
| `petal_reward.wav` | `Audio/Pizzicato jingles/jingles_PIZZI04.ogg` | [Kenney — Music Jingles](https://kenney.nl/assets/music-jingles) | CC0 1.0 |
| `victory_chime.wav` | `Audio/Pizzicato jingles/jingles_PIZZI01.ogg` | [Kenney — Music Jingles](https://kenney.nl/assets/music-jingles) | CC0 1.0 |
| `forest_ambience.ogg` | `birds-isaiah658_0.ogg` | [isaiah658 — Ambient Bird Sounds](https://opengameart.org/content/ambient-bird-sounds) | CC0 1.0 |
| `water_flow.ogg` | `park_ambience_river.wav` | [Thimras — Park ambiences](https://opengameart.org/content/park-ambiences) | CC0 1.0 |
| `grove_music.ogg` | `Heavenly Loop.flac` | [isaiah658 — Heavenly Loop](https://opengameart.org/content/heavenly-loop) | CC0 1.0 |

Adaptations are prepared by [`scripts/prepare_audio.py`](scripts/prepare_audio.py). Short effects are exported as PCM WAV; longer layers are encoded as Ogg Vorbis. The bird recording has a two-second crossfade at the loop join (28.688-second output). The river uses seconds 45–109 of the original recording with a four-second crossfade (60-second output). Heavenly Loop retains its approximately 33.652-second musical cycle. Level balancing and file-specific processing are documented by the preparation script and lock file.

[`docs/audio-refresh.md`](docs/audio-refresh.md) documents playback behavior and regeneration. `scripts/generate_audio_and_store_assets.py` now generates store icons only and must not recreate the retired synthesized audio.
