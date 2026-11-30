import sys
from pathlib import Path

from PIL import Image

src = Path(sys.argv[1])
out = Path(sys.argv[2])
thumb_h = int(sys.argv[3]) if len(sys.argv) > 3 else 960
shots = sorted(src.glob("coma-en-*.png"))
feature = src / "coma-feature-graphic.png"
gap = max(8, thumb_h // 40)
thumbs = [Image.open(p).convert("RGB").resize((thumb_h * 9 // 16, thumb_h), Image.LANCZOS) for p in shots]
row_w = sum(t.width for t in thumbs) + gap * (len(thumbs) + 1)
fg = Image.open(feature).convert("RGB") if feature.exists() else None
fg_h = 0
if fg:
    fg_w = min(row_w - 2 * gap, thumb_h * 1024 // 500)
    fg = fg.resize((fg_w, fg_w * 500 // 1024), Image.LANCZOS)
    fg_h = fg.height + gap
sheet = Image.new("RGB", (row_w, thumb_h + 2 * gap + fg_h), (24, 24, 28))
x = gap
for t in thumbs:
    sheet.paste(t, (x, gap))
    x += t.width + gap
if fg:
    sheet.paste(fg, (gap, thumb_h + 2 * gap))
sheet.save(out)
