import sys
from pathlib import Path

import numpy as np
from PIL import Image

SHOTS = ["lock", "start", "undo", "pause", "early", "end", "settings"]
STATUS_BAR = 110
GALLERY = ["lock", "presets"]
SKIP_FIRST_ROW = {"presets"}
GALLERY_TOP, GALLERY_BOTTOM = 125, 2200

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
for name in GALLERY:
    dark, light = src / f"w-{name}-k.png", src / f"w-{name}-w.png"
    if not dark.exists() or not light.exists():
        print("missing", name)
        continue
    k = np.asarray(Image.open(dark).convert("RGB")).astype(float)
    w = np.asarray(Image.open(light).convert("RGB")).astype(float)
    bk, bw = k[-300:-200, -150:-50].reshape(-1, 3).mean(0), w[-300:-200, -150:-50].reshape(-1, 3).mean(0)
    alpha = np.clip(1 - ((w - k) / (bw - bk)).mean(axis=2), 0, 1)
    alpha[:GALLERY_TOP] = 0
    alpha[GALLERY_BOTTOM:] = 0
    color = (k - (1 - alpha[..., None]) * bk) / np.maximum(alpha[..., None], 1e-3)
    rows, cols = np.where((alpha > 0.03).any(axis=1))[0], np.where((alpha > 0.03).any(axis=0))[0]
    rgba = np.dstack([np.clip(color, 0, 255), alpha * 255]).astype(np.uint8)
    top = rows.min()
    if name in SKIP_FIRST_ROW:
        top = rows[np.flatnonzero(np.diff(rows) >= 15)[0] + 1]
    box = (cols.min() - 2, top - 2, cols.max() + 3, rows.max() + 3)
    whole = Image.fromarray(rgba, "RGBA").crop(box)
    whole.save(out / f"widgets-{name}.png", optimize=True)
    filled = (np.asarray(whole)[..., 3] > 8).any(axis=1)
    edges = np.flatnonzero(np.diff(np.concatenate([[0], filled.view(np.int8), [0]])))
    bands = [[a, b] for a, b in zip(edges[::2], edges[1::2])]
    merged = [bands[0]]
    for a, b in bands[1:]:
        if a - merged[-1][1] < 15:
            merged[-1][1] = b
        else:
            merged.append([a, b])
    for i, (a, b) in enumerate(merged, 1):
        whole.crop((0, a, whole.width, b)).save(out / f"widgets-{name}-{i}.png", optimize=True)
    print("widgets", name)
