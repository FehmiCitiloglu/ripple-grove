#!/usr/bin/env python3
"""Import the licensed audio palette, or verify the checked-in audio lock.

Requires numpy, scipy and soundfile (see docs/audio-refresh.md).
Downloads are opt-in. Original files are cached outside the shipped assets.
"""
import argparse
import hashlib
import io
import json
from pathlib import Path
import urllib.request
import zipfile

import numpy as np
import soundfile as sf
from scipy.signal import butter, resample_poly, sosfiltfilt

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "android/assets/audio"
LOCK = ROOT / "docs/audio-assets.lock.json"
RATE = 44100
SOURCES = {
    "interface.zip": {
        "title": "Interface Sounds", "author": "Kenney",
        "page": "https://kenney.nl/assets/interface-sounds",
        "download": "https://kenney.nl/media/pages/assets/interface-sounds/fa43c1dd4d-1677589452/kenney_interface-sounds.zip",
        "sha256": "f2193d072726d6758a5f7871b2dcc54dcce0d5c35c6f0a62f92549b327c81232",
    },
    "jingles.zip": {
        "title": "Music Jingles", "author": "Kenney",
        "page": "https://kenney.nl/assets/music-jingles",
        "download": "https://kenney.nl/media/pages/assets/music-jingles/f37e530b9e-1677590399/kenney_music-jingles.zip",
        "sha256": "b729ba57959bd58793d2c5cafa348aaf2655d354f3da35ec4729e03ec77197b8",
    },
    "water.zip": {
        "title": "40 CC0 water / splash / slime SFX", "author": "rubberduck",
        "page": "https://opengameart.org/content/40-cc0-water-splash-slime-sfx",
        "download": "https://opengameart.org/sites/default/files/water-splash-slime-sfx.zip",
        "sha256": "7cd39abb49d4362a37ba18dc0e454c7dc1d08029d4e5b683149046bc237b2eba",
    },
    "birds.ogg": {
        "title": "Ambient Bird Sounds", "author": "isaiah658",
        "page": "https://opengameart.org/content/ambient-bird-sounds",
        "download": "https://opengameart.org/sites/default/files/birds-isaiah658_0.ogg",
        "sha256": "359e4e3f9da9d75aac64cede511c7e3ef8b461f9d9f8c230f8f80e44c4b3e35f",
    },
    "river.wav": {
        "title": "Park ambiences (river)", "author": "Thimras",
        "page": "https://opengameart.org/content/park-ambiences",
        "download": "https://opengameart.org/sites/default/files/park_ambience_river.wav",
        "sha256": "da0c0c9b1249a83a1611cc116d5737b0864a8db9f45f1ae8dcc079d0f7c0bbbf",
    },
    "heavenly.flac": {
        "title": "Heavenly Loop", "author": "isaiah658",
        "page": "https://opengameart.org/content/heavenly-loop",
        "download": "https://opengameart.org/sites/default/files/Heavenly%20Loop.flac",
        "sha256": "1324464c995635ce1a7833c5b3f33eba7356b60e17e802ebbf286bd1abe0a5a4",
    },
}
RECIPES = {
    "ring_click.wav": {"source": "interface.zip", "member": "Audio/pluck_002.ogg", "rms_db": -22},
    "ui_tap.wav": {"source": "interface.zip", "member": "Audio/click_001.ogg", "rms_db": -24},
    "channel_connect.wav": {"source": "water.zip", "member": "bubble_02.ogg", "rms_db": -22},
    "plant_bloom.wav": {"source": "jingles.zip", "member": "Audio/Pizzicato jingles/jingles_PIZZI00.ogg", "rms_db": -22},
    "petal_reward.wav": {"source": "jingles.zip", "member": "Audio/Pizzicato jingles/jingles_PIZZI04.ogg", "rms_db": -22},
    "victory_chime.wav": {"source": "jingles.zip", "member": "Audio/Pizzicato jingles/jingles_PIZZI01.ogg", "rms_db": -20},
    "forest_ambience.ogg": {"source": "birds.ogg", "rms_db": -24, "loop": True, "crossfade_seconds": 2.0, "lowpass_hz": 10000},
    "water_flow.ogg": {"source": "river.wav", "rms_db": -24, "loop": True, "start_seconds": 45, "duration_seconds": 64, "crossfade_seconds": 4.0, "lowpass_hz": 6500},
    "grove_music.ogg": {"source": "heavenly.flac", "rms_db": -25, "loop": True, "preserve_source_loop": True},
}


def digest(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def crossfade_loop(samples, seconds):
    """Join tail to head without a silent gap; return N-crossfade frames."""
    count = round(seconds * RATE)
    angle = np.linspace(0, np.pi / 2, count)[:, None]
    overlap = samples[-count:] * np.cos(angle) + samples[:count] * np.sin(angle)
    return np.concatenate((samples[count:-count], overlap))


def metrics(path):
    samples, rate = sf.read(path, always_2d=True)
    peak = float(np.max(np.abs(samples)))
    rms = float(np.sqrt(np.mean(samples ** 2)))
    assert np.isfinite(samples).all() and 0 < peak < 0.95, f"Invalid/clipping audio: {path}"
    assert rate == RATE, f"Unexpected sample rate: {path}"
    return {
        "sha256": digest(path), "bytes": path.stat().st_size,
        "duration_seconds": round(len(samples) / rate, 6),
        "sample_rate": rate, "channels": samples.shape[1],
        "peak_dbfs": round(20 * np.log10(peak), 3),
        "rms_dbfs": round(20 * np.log10(rms), 3),
        "loop_seam_delta": round(float(np.max(np.abs(samples[-1] - samples[0]))), 7),
    }


def verify():
    lock = json.loads(LOCK.read_text())
    expected = set(RECIPES)
    actual = {p.name for p in ASSETS.iterdir() if p.suffix in (".ogg", ".wav", ".mp3")}
    assert actual == expected, f"Audio roster mismatch: {actual ^ expected}"
    for name, recipe in RECIPES.items():
        result = metrics(ASSETS / name)
        assert result == lock["assets"][name]["output"], f"Audio changed: {name}"
        if recipe.get("loop"):
            assert result["duration_seconds"] > 25, f"Loop too short: {name}"
            assert result["loop_seam_delta"] < 0.02, f"Discontinuous loop: {name}"
        else:
            assert result["channels"] == 1 and result["duration_seconds"] < 3
        print(f"Verified {name}: {result['duration_seconds']:.2f}s, peak {result['peak_dbfs']} dBFS")
    print(f"Verified all {len(expected)} audio assets and their SHA-256 hashes.")


def prepare(source_dir, download):
    source_dir.mkdir(parents=True, exist_ok=True)
    for name, source in SOURCES.items():
        path = source_dir / name
        if not path.exists() and download:
            print(f"Downloading {source['title']}...")
            urllib.request.urlretrieve(source["download"], path)
        if not path.is_file():
            raise SystemExit(f"Missing {path}; supply originals or use --download.")
        if digest(path) != source["sha256"]:
            raise SystemExit(f"Source hash mismatch: {name}; refusing changed download.")

    lock = {"version": 1, "verified_date": "2026-10-26", "license": "CC0-1.0", "license_url": "https://creativecommons.org/publicdomain/zero/1.0/", "sources": SOURCES, "assets": {}}
    ASSETS.mkdir(parents=True, exist_ok=True)
    for name, recipe in RECIPES.items():
        path = source_dir / recipe["source"]
        if "member" in recipe:
            # Read only the selected member; never extract provider paths to disk.
            with zipfile.ZipFile(path) as archive:
                source = io.BytesIO(archive.read(recipe["member"]))
                samples, rate = sf.read(source, always_2d=True)
        else:
            with sf.SoundFile(path) as source:
                rate = source.samplerate
                source.seek(round(recipe.get("start_seconds", 0) * rate))
                count = round(recipe["duration_seconds"] * rate) if "duration_seconds" in recipe else -1
                samples = source.read(count, always_2d=True)
        if rate != RATE:
            gcd = int(np.gcd(rate, RATE))
            samples = resample_poly(samples, RATE // gcd, rate // gcd)
        samples -= samples.mean(axis=0)
        if not recipe.get("loop"):
            samples = samples.mean(axis=1, keepdims=True)
        if not recipe.get("preserve_source_loop"):
            # Remove rumble and harsh top end, without shifting the musical pitch.
            cutoff = recipe.get("lowpass_hz", 6500)
            sos = butter(2, [65, cutoff], btype="bandpass", fs=RATE, output="sos")
            samples = sosfiltfilt(sos, samples, axis=0)
        if recipe.get("crossfade_seconds"):
            samples = crossfade_loop(samples, recipe["crossfade_seconds"])
        if not recipe.get("loop"):
            attack, release = min(88, len(samples)//4), min(441, len(samples)//4)
            samples[:attack] *= np.linspace(0, 1, attack)[:, None]
            samples[-release:] *= np.linspace(1, 0, release)[:, None]
        rms = np.sqrt(np.mean(samples ** 2))
        gain = min(10 ** (recipe["rms_db"] / 20) / rms, 10 ** (-8 / 20) / np.max(np.abs(samples)))
        samples *= gain
        output = ASSETS / name
        if recipe.get("loop"):
            sf.write(output, samples, RATE, format="OGG", subtype="VORBIS", compression_level=0.5)
        else:
            sf.write(output, samples, RATE, subtype="PCM_16")
        lock["assets"][name] = {"recipe": recipe, "output": metrics(output)}
    # Retire only the two known prototype loops after replacements are complete.
    for name in ("forest_ambience.wav", "water_flow.wav"):
        (ASSETS / name).unlink(missing_ok=True)
    LOCK.parent.mkdir(parents=True, exist_ok=True)
    LOCK.write_text(json.dumps(lock, indent=2) + "\n")
    verify()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--verify", action="store_true")
    parser.add_argument("--sources", type=Path, help="Original download cache directory")
    parser.add_argument("--download", action="store_true", help="Download missing sources; verify their pinned hashes")
    args = parser.parse_args()
    if args.verify:
        verify()
    elif args.sources:
        prepare(args.sources, args.download)
    else:
        parser.error("Use --verify or --sources DIR [--download]")
