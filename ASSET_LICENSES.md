# Asset License & Attribution Inventory — Ripple Grove 2.0

All 3D diorama sprites, procedural UI NinePatches, synthesized audio tracks, and AngelCode bitmap fonts in **Ripple Grove — Living Rings** are **100% original, clean-room generated assets** produced specifically for this project. No third-party copyrighted or restricted-license assets are bundled.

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

## 4. Synthesized Audio (`android/assets/audio/`)

Generated via [`scripts/generate_audio_and_store_assets.py`](file:///Users/alien/.gemini/antigravity/scratch/ripple-grove/scripts/generate_audio_and_store_assets.py) as 44.1 kHz 16-bit PCM WAV files:
- `forest_ambience.wav`, `water_flow.wav`, `ring_click.wav`, `ui_tap.wav`, `channel_connect.wav`, `plant_bloom.wav`, `petal_reward.wav`, `victory_chime.wav`.
