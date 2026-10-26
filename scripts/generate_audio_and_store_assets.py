#!/usr/bin/env python3
"""Generate Android launcher icons and the Play Store feature graphic.

The historical filename is retained for existing tooling. Licensed game audio
is maintained by prepare_audio.py and must never be replaced with prototypes.
"""
import os

BASE_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
RES_DIR = os.path.join(BASE_DIR, "android", "src", "main", "res")
STORE_DIR = os.path.join(BASE_DIR, "store_assets")
os.makedirs(STORE_DIR, exist_ok=True)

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
    generate_icons_and_feature_graphic()
