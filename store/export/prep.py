import sys
from pathlib import Path

from PIL import Image

SHOTS = ["lock", "start", "undo", "pause", "early", "end", "settings"]
STATUS_BAR = 110
CROPS = {
    "widgets-lock": (110, 1276),
    "widgets-presets": (690, 1520),
}

src = Path(sys.argv[1])
out = Path(__file__).resolve().parent.parent / "ui"
for name in SHOTS:
    file = src / f"{name}.png"
    if not file.exists():
        print("missing", name)
        continue
    image = Image.open(file).convert("RGB")
    image.crop((0, STATUS_BAR, image.width, image.height)).save(out / f"{name}.png", optimize=True)
    print(name)
for name, (top, bottom) in CROPS.items():
    file = src / f"{name}.png"
    if not file.exists():
        print("missing", name)
        continue
    image = Image.open(file).convert("RGB")
    image.crop((0, top, image.width, bottom)).save(out / f"{name}.png", optimize=True)
    print(name)
