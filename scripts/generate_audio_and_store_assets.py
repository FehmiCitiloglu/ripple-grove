#!/usr/bin/env python3
"""
Generates:
1. Synthesized soothing WAV audio files in android/assets/audio/
   - water_flow.wav
   - ring_click.wav
   - channel_connect.wav
   - plant_bloom.wav
   - petal_reward.wav
   - forest_ambience.wav
   - victory_chime.wav
   - ui_tap.wav
2. Android mipmap launcher icons (mdpi, hdpi, xhdpi, xxhdpi, xxxhdpi) from store_assets/app_icon_512.png
3. Play Store Feature Graphic (1024x500) in store_assets/feature_graphic_1024x500.png
"""
import math
import os
import random
import struct
import wave

BASE_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
AUDIO_DIR = os.path.join(BASE_DIR, "android", "assets", "audio")
RES_DIR = os.path.join(BASE_DIR, "android", "src", "main", "res")
STORE_DIR = os.path.join(BASE_DIR, "store_assets")
os.makedirs(AUDIO_DIR, exist_ok=True)
os.makedirs(STORE_DIR, exist_ok=True)

SAMPLE_RATE = 44100

def write_wav(filename, samples):
    path = os.path.join(AUDIO_DIR, filename)
    with wave.open(path, "w") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SAMPLE_RATE)
        buf = bytearray()
        for s in samples:
            clamped = max(-0.98, min(0.98, s))
            buf.extend(struct.pack("<h", int(clamped * 32767)))
        wf.writeframes(bytes(buf))
    print(f"Generated audio: {path} ({len(samples)/SAMPLE_RATE:.2f}s)")

def generate_ring_click():
    # Gentle wooden/stone tactile click (0.065s)
    n = int(SAMPLE_RATE * 0.065)
    samples = []
    for i in range(n):
        t = i / SAMPLE_RATE
        env = math.exp(-t * 85.0)
        tone = 0.55 * math.sin(2 * math.pi * 410.0 * t) + 0.35 * math.sin(2 * math.pi * 820.0 * t)
        samples.append(env * tone * 0.45)
    write_wav("ring_click.wav", samples)

def generate_ui_tap():
    # Soft water-droplet UI tap (0.08s)
    n = int(SAMPLE_RATE * 0.08)
    samples = []
    for i in range(n):
        t = i / SAMPLE_RATE
        env = math.exp(-t * 60.0)
        freq = 520.0 + 280.0 * (t / 0.08)
        samples.append(env * math.sin(2 * math.pi * freq * t) * 0.4)
    write_wav("ui_tap.wav", samples)

def generate_channel_connect():
    # Warm resonant marimba/kalimba harmonic interval (C5 + G5, 0.32s)
    n = int(SAMPLE_RATE * 0.32)
    samples = []
    for i in range(n):
        t = i / SAMPLE_RATE
        env = math.exp(-t * 14.0) * min(1.0, t / 0.008)
        c5 = math.sin(2 * math.pi * 523.25 * t)
        g5 = math.sin(2 * math.pi * 783.99 * t) if t > 0.03 else 0.0
        e6 = 0.3 * math.sin(2 * math.pi * 1318.5 * t) * math.exp(-t * 25.0)
        samples.append(env * (0.45 * c5 + 0.40 * g5 + e6) * 0.55)
    write_wav("channel_connect.wav", samples)

def generate_plant_bloom():
    # Ascending celesta/harp botanical arpeggio (C5 - E5 - G5 - B5 - D6, 0.65s)
    notes = [523.25, 659.25, 783.99, 987.77, 1174.66]
    n = int(SAMPLE_RATE * 0.68)
    samples = [0.0] * n
    for idx, freq in enumerate(notes):
        start = int(idx * 0.085 * SAMPLE_RATE)
        for i in range(start, n):
            t = (i - start) / SAMPLE_RATE
            env = math.exp(-t * 7.5) * min(1.0, t / 0.01)
            val = (0.7 * math.sin(2 * math.pi * freq * t) +
                   0.3 * math.sin(2 * math.pi * (freq * 2) * t)) * env * 0.25
            samples[i] += val
    write_wav("plant_bloom.wav", samples)

def generate_petal_reward():
    # Sparkling two-note bell chime (G5 -> D6, 0.45s)
    notes = [(0.0, 783.99), (0.09, 1174.66), (0.18, 1567.98)]
    n = int(SAMPLE_RATE * 0.48)
    samples = [0.0] * n
    for delay, freq in notes:
        start = int(delay * SAMPLE_RATE)
        for i in range(start, n):
            t = (i - start) / SAMPLE_RATE
            env = math.exp(-t * 10.0) * min(1.0, t / 0.006)
            samples[i] += env * math.sin(2 * math.pi * freq * t) * 0.3
    write_wav("petal_reward.wav", samples)

def generate_victory_chime():
    # Soothing lush Fmaj9 -> Cmaj9 chord cascade (1.6s)
    chord = [
        (0.00, 261.63), # C4
        (0.06, 329.63), # E4
        (0.12, 392.00), # G4
        (0.18, 493.88), # B4
        (0.24, 587.33), # D5
        (0.32, 783.99), # G5
        (0.42, 1046.50) # C6
    ]
    n = int(SAMPLE_RATE * 1.6)
    samples = [0.0] * n
    for delay, freq in chord:
        start = int(delay * SAMPLE_RATE)
        for i in range(start, n):
            t = (i - start) / SAMPLE_RATE
            env = math.exp(-t * 2.8) * min(1.0, t / 0.02)
            harm = 0.75 * math.sin(2 * math.pi * freq * t) + 0.25 * math.sin(2 * math.pi * freq * 2.0 * t)
            samples[i] += env * harm * 0.16
    write_wav("victory_chime.wav", samples)

def generate_water_flow():
    # Soft filtered babbling water sound (1.5s seamless loop)
    random.seed(42)
    n = int(SAMPLE_RATE * 1.5)
    raw = [random.uniform(-1.0, 1.0) for _ in range(n)]
    # Band-pass / low-pass smoothing + gentle ripple modulation
    samples = []
    lp1 = 0.0
    lp2 = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        lp1 = 0.92 * lp1 + 0.08 * raw[i]
        lp2 = 0.85 * lp2 + 0.15 * lp1
        mod = 0.65 + 0.35 * math.sin(2 * math.pi * 4.0 * t) * math.cos(2 * math.pi * 1.333 * t)
        droplet = 0.08 * math.sin(2 * math.pi * (680.0 + 180.0 * math.sin(2 * math.pi * 6.0 * t)) * t)
        # Crossfade loop ends smoothly
        fade = 1.0
        if i < 2000:
            fade = i / 2000.0
        elif i > n - 2000:
            fade = (n - i) / 2000.0
        samples.append((lp2 * mod * 0.32 + droplet * 0.25) * fade)
    write_wav("water_flow.wav", samples)

def generate_forest_ambience():
    # Calm ambient harmonic pad loop (4.0s seamless loop: C4 - G4 - B4 - E5 warm drone)
    n = int(SAMPLE_RATE * 4.0)
    freqs = [261.63, 392.00, 493.88, 659.25]
    samples = []
    for i in range(n):
        t = i / SAMPLE_RATE
        # Smooth loop envelope
        loop_env = 0.85 - 0.15 * math.cos(2 * math.pi * t / 4.0)
        val = 0.0
        for idx, f in enumerate(freqs):
            lfo = 1.0 + 0.2 * math.sin(2 * math.pi * (0.25 * (idx + 1)) * t)
            val += math.sin(2 * math.pi * f * t) * lfo * (0.12 / (idx + 1))
        samples.append(val * loop_env)
    write_wav("forest_ambience.wav", samples)

def generate_icons_and_feature_graphic():
    try:
        from PIL import Image, ImageDraw, ImageFilter
    except ImportError:
        print("Pillow not installed; using Blender icon directly")
        return

    icon_src = os.path.join(STORE_DIR, "app_icon_512.png")
    if os.path.exists(icon_src):
        img = Image.open(icon_src).convert("RGBA")
        # Copy to store_assets/app_icon_512x512.png
        img.save(os.path.join(STORE_DIR, "app_icon_512x512.png"))
        sizes = {
            "mipmap-mdpi": 48,
            "mipmap-hdpi": 72,
            "mipmap-xhdpi": 96,
            "mipmap-xxhdpi": 144,
            "mipmap-xxxhdpi": 192,
        }
        for folder, sz in sizes.items():
            out_dir = os.path.join(RES_DIR, folder)
            os.makedirs(out_dir, exist_ok=True)
            resized = img.resize((sz, sz), Image.Resampling.LANCZOS)
            resized.save(os.path.join(out_dir, "ic_launcher.png"))
            # Round icon mask
            mask = Image.new("L", (sz, sz), 0)
            draw = ImageDraw.Draw(mask)
            draw.ellipse((0, 0, sz - 1, sz - 1), fill=255)
            round_img = Image.new("RGBA", (sz, sz), (0, 0, 0, 0))
            round_img.paste(resized, (0, 0), mask)
            round_img.save(os.path.join(out_dir, "ic_launcher_round.png"))
        print("Generated all mipmap launcher icons (mdpi through xxxhdpi)")

    # Generate 1024x500 Feature Graphic
    fg = Image.new("RGBA", (1024, 500), (14, 38, 32, 255))
    draw = ImageDraw.Draw(fg)
    # Soft gradient background
    for y in range(500):
        r = int(14 + (y / 500.0) * 18)
        g = int(42 + (y / 500.0) * 48)
        b = int(38 + (y / 500.0) * 42)
        draw.line([(0, y), (1024, y)], fill=(r, g, b, 255))

    # Decorative glowing water rings on right side
    cx, cy = 760, 250
    for rad, col in [(210, (45, 160, 140, 90)), (160, (55, 210, 235, 140)), (110, (90, 235, 255, 180))]:
        draw.ellipse((cx - rad, cy - rad, cx + rad, cy + rad), outline=col, width=8)

    if os.path.exists(icon_src):
        diorama = Image.open(icon_src).convert("RGBA").resize((360, 360), Image.Resampling.LANCZOS)
        fg.paste(diorama, (cx - 180, cy - 180), diorama)

    # Paste blooming trees and flowers from sprites
    for sp_name, pos, sz in [
        ("tree_sakura_bloom.png", (520, 60), 140),
        ("tree_pine_bloom.png", (860, 310), 135),
        ("flower_lotus_bloom.png", (560, 330), 110),
        ("creature_butterfly.png", (460, 140), 75),
    ]:
        sp_path = os.path.join(BASE_DIR, "android", "assets", "sprites", sp_name)
        if os.path.exists(sp_path):
            sp_img = Image.open(sp_path).convert("RGBA").resize((sz, sz), Image.Resampling.LANCZOS)
            fg.paste(sp_img, pos, sp_img)

    # Title banner card on left
    draw.rounded_rectangle((56, 110, 520, 390), radius=28, fill=(10, 28, 24, 215), outline=(85, 225, 195, 255), width=3)
    fg.convert("RGB").save(os.path.join(STORE_DIR, "feature_graphic_1024x500.png"))
    print("Generated store_assets/feature_graphic_1024x500.png")

if __name__ == "__main__":
    generate_ring_click()
    generate_ui_tap()
    generate_channel_connect()
    generate_plant_bloom()
    generate_petal_reward()
    generate_victory_chime()
    generate_water_flow()
    generate_forest_ambience()
    generate_icons_and_feature_graphic()
