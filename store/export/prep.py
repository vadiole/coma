import sys
from pathlib import Path

from PIL import Image

SHOTS = {
    "lock": "25-lock.png",
    "start": "08-start.png",
    "undo": "20-undo-hourly.png",
    "pause": "29-sheet-emergency-pause-3-times.png",
    "early": "33-lock-ending-early.png",
    "end": "35-end.png",
    "settings": "19-settings.png",
}
STATUS_BAR = 110

src = Path(sys.argv[1] if len(sys.argv) > 1 else "/tmp/coma-copy-shots/default")
out = Path(__file__).resolve().parent.parent / "ui"
for name, file in SHOTS.items():
    image = Image.open(src / file).convert("RGB")
    image.crop((0, STATUS_BAR, image.width, image.height)).save(out / f"{name}.png", optimize=True)
    print(name, file)

CROPS = {
    "widgets-lock": ("39-widgets-lock.png", 110, 1276),
    "widgets-presets": ("40-widgets-presets-total.png", 690, 1520),
}
for name, (file, top, bottom) in CROPS.items():
    image = Image.open(src / file).convert("RGB")
    image.crop((0, top, image.width, bottom)).save(out / f"{name}.png", optimize=True)
    print(name, file)
