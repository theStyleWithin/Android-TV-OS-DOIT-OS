#!/usr/bin/env python3
"""Regenerate bootanimation.zip from docs/media/boot-animation.mp4.

Needs ffmpeg and Pillow. Usage: python3 bootanimation/make_bootanimation.py
"""
import io
import subprocess
import tempfile
import zipfile
from pathlib import Path

from PIL import Image, ImageChops

HERE = Path(__file__).resolve().parent
VIDEO = HERE.parent / "docs" / "media" / "boot-animation.mp4"
OUT = HERE / "bootanimation.zip"
# The video is 30 fps. Every second frame is used, so the looping part takes
# half the memory on the box.
WIDTH, HEIGHT, FPS = 1920, 1080, 15
HOLD = 75  # a source frame with everything on screen

# Source frame ranges (end excluded), and the desc.txt type and repeat count.
# part0: intro, always plays in full. part1: the dot cycle (1 s), loops until
# boot finishes. part2: the fade out.
PARTS = [
    ("part0", range(0, 66, 2), "c", 1),
    ("part1", range(66, 96, 2), "p", 0),
    ("part2", range(106, 120, 2), "c", 1),
]
# Area of the dots at output size. In part1 only this changes, so the rest of
# each frame is copied from HOLD to keep video noise from shimmering.
DOTS = (870, 885, 1050, 980)
# Fixed 4x4 ordered-dither pattern. It hides banding in the background gradient,
# does not shimmer between frames and compresses far better than error diffusion.
BAYER = (0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
DITHER = 6  # strength, in colour levels


def dither_pattern():
    tile = Image.new("L", (4, 4))
    tile.putdata([int(128 + (v / 15 - 0.5) * DITHER) for v in BAYER])
    pattern = Image.new("L", (WIDTH, HEIGHT))
    for y in range(0, HEIGHT, 4):
        for x in range(0, WIDTH, 4):
            pattern.paste(tile, (x, y))
    return Image.merge("RGB", [pattern] * 3)


def build_palette(hold):
    """256 colours for all frames, weighted toward the small coloured areas."""
    faded = Image.blend(hold, Image.new("RGB", hold.size, hold.getpixel((960, 300))), 0.6)
    samples = [
        hold,
        faded,
        hold.crop((540, 645, 1380, 657)).resize((WIDTH, 600), Image.Resampling.NEAREST),
        hold.crop((510, 380, 1410, 750)).resize((WIDTH, 480), Image.Resampling.NEAREST),
        hold.crop((660, 695, 1260, 740)).resize((WIDTH, 300), Image.Resampling.NEAREST),
    ]
    sheet = Image.new("RGB", (WIDTH, sum(i.height for i in samples)))
    y = 0
    for image in samples:
        sheet.paste(image, (0, y))
        y += image.height
    return sheet.quantize(256, method=Image.Quantize.MEDIANCUT)


def main():
    with tempfile.TemporaryDirectory() as tmp:
        subprocess.run(
            ["ffmpeg", "-v", "error", "-i", str(VIDEO),
             "-vf", f"scale={WIDTH}:{HEIGHT}:flags=lanczos",
             "-start_number", "0", f"{tmp}/%04d.png"],
            check=True)

        def load(n):
            return Image.open(f"{tmp}/{n:04d}.png").convert("RGB")

        hold = load(HOLD)
        pattern = dither_pattern()

        def dithered(image):
            return ImageChops.add(image, pattern, 1, -128)

        # One palette for every frame, so colours don't change between frames.
        palette = build_palette(dithered(hold))
        # Colour around the animation on screens larger than it.
        background = "#%02x%02x%02x" % hold.getpixel((0, 0))

        desc = f"{WIDTH} {HEIGHT} {FPS}\n" + "".join(
            f"{kind} {count} 0 {name} {background}\n"
            for name, _, kind, count in PARTS)

        def add(archive, name, data):
            info = zipfile.ZipInfo(name, date_time=(1980, 1, 1, 0, 0, 0))
            info.compress_type = zipfile.ZIP_STORED
            info.external_attr = 0o644 << 16
            archive.writestr(info, data)

        with zipfile.ZipFile(OUT, "w") as archive:
            add(archive, "desc.txt", desc)
            for name, frames, _, _ in PARTS:
                for i, n in enumerate(frames):
                    frame = load(n)
                    if name == "part1":
                        still = hold.copy()
                        still.paste(frame.crop(DOTS), DOTS)
                        frame = still
                    data = io.BytesIO()
                    dithered(frame).quantize(palette=palette, dither=Image.Dither.NONE).save(
                        data, "PNG", optimize=True)
                    add(archive, f"{name}/{i:04d}.png", data.getvalue())

    print(f"{OUT}: {OUT.stat().st_size} bytes")


if __name__ == "__main__":
    main()
