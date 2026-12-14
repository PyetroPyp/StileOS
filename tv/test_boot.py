import io
import wave
import zipfile
from PIL import Image

with zipfile.ZipFile("out/bootanimation.zip") as z:
    assert z.testzip() is None
    assert all(f.compress_type == zipfile.ZIP_STORED for f in z.infolist())
    assert z.read("desc.txt").splitlines() == [b"1280 720 30", b"c 1 0 part0", b"p 0 0 part1"]
    for i in range(60):
        with Image.open(io.BytesIO(z.read(f"part0/{i:04}.png"))) as image:
            assert image.size == (1280, 720)
            image.verify()
    assert z.read("part0/0000.png") != z.read("part0/0059.png") == z.read("part1/0000.png")
    with wave.open(io.BytesIO(z.read("part0/audio.wav"))) as audio:
        assert audio.getparams()[:4] == (2, 2, 48000, 96000)
        assert any(audio.readframes(96000))
print("Boot animation and PCM track passed")
