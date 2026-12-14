"""Render a two-second Android boot animation and original four-note chime."""
import io
import math
import struct
import wave
import zipfile
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

FPS = 30
RATE = 48000
OUT = Path("out")
OUT.mkdir(exist_ok=True)


def chime():
    pcm = bytearray()
    for i in range(2 * RATE):
        value = 0
        for start, hz in [(0.08, 329.63), (0.26, 493.88), (0.43, 659.25), (0.78, 739.99)]:
            t = i / RATE - start
            if t > 0:
                angle = math.tau * hz * t
                envelope = min(1, t * 35) * math.exp(-3.6 * t)
                value += envelope * (math.sin(angle) + .18 * math.sin(2 * angle))
        sample = int(6200 * value * min(1, (2 * RATE - i) / 4800))
        pcm.extend(struct.pack("<hh", sample, sample))
    buf = io.BytesIO()
    with wave.open(buf, "wb") as sound:
        sound.setparams((2, 2, RATE, 0, "NONE", ""))
        sound.writeframes(pcm)
    return buf.getvalue()


def frame(index):
    image = Image.new("RGB", (1280, 720), "#090f1c")
    pen = ImageDraw.Draw(image)
    for j, rgb in enumerate([(119, 245, 209), (144, 202, 255), (193, 164, 255)]):
        stage = min(1, max(0, (index - j * 5) / 19))
        x = 565 + 49 * j
        y = 314 + round(84 * (1 - stage)**3)
        pen.polygon([(x, y), (x+35, y), (x+77, y-91), (x+42, y-91)],
                    tuple(round(v * stage) for v in rgb))
    alpha = min(1, max(0, (index - 16) / 17))
    for text, y, size, rgb in [
        ("StileOS TV", 392, 72, (245, 249, 255)),
        ("P S 4    E D I T I O N", 471, 21, (119, 245, 209)),
        ("@pyetrokkjk", 650, 19, (157, 173, 199)),
    ]:
        font = ImageFont.truetype("DejaVuSans.ttf", size)
        tint = tuple(round(a + (b-a)*alpha) for a, b in zip((9, 15, 28), rgb))
        pen.text((640, y + round(16*(1-alpha))), text, tint, font=font, anchor="mm")
    data = io.BytesIO()
    image.save(data, "PNG")
    return data.getvalue()


with zipfile.ZipFile(OUT / "bootanimation.zip", "w", zipfile.ZIP_STORED) as archive:
    archive.writestr("desc.txt", f"1280 720 {FPS}\nc 1 0 part0\np 0 0 part1\n")
    for i in range(60):
        archive.writestr(f"part0/{i:04}.png", frame(i))
    archive.writestr("part0/audio.wav", chime())
    archive.writestr("part1/0000.png", frame(59))
