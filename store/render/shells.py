import os
import numpy as np
from scipy import ndimage
from PIL import Image, ImageDraw

SEED = 7
N = 1024
SS = 2
OUT = os.path.dirname(os.path.abspath(__file__))

rng = np.random.default_rng(SEED)
W = N * SS


def fbm(shape, octaves, base, persistence=0.55):
    h, w = shape
    acc = np.zeros(shape, np.float32)
    amp, tot = 1.0, 0.0
    for o in range(octaves):
        cells = base * 2 ** o
        g = rng.standard_normal((cells + 3, cells + 3)).astype(np.float32)
        z = ndimage.zoom(g, (h / cells, w / cells), order=3)[:h, :w]
        acc += amp * z
        tot += amp
        amp *= persistence
    acc /= tot
    return acc / (acc.std() + 1e-6)


def sample(field, u, v):
    n = field.shape[0] - 1
    return ndimage.map_coordinates(field, [np.clip(v, 0, 1) * n, np.clip(u, 0, 1) * n], order=1)


def hood(r, rk, w_in, w_out):
    d = r - rk
    return np.where(d < 0, np.exp(np.minimum(d, 0) / w_in), np.exp(-(d / w_out) ** 2))


def main():
    y, x = np.mgrid[0:W, 0:W].astype(np.float32)
    u, v = x / W, y / W
    cx, cy = 0.525, 0.515
    dx, dy = u - cx, v - cy

    f1 = fbm((512, 512), 6, 3)
    f2 = fbm((512, 512), 6, 3)
    wx = sample(f1, u, v) * 0.006
    wy = sample(f2, u, v) * 0.006
    dxw, dyw = dx + wx, dy + wy

    r = np.sqrt(dxw ** 2 + dyw ** 2) + 1e-5
    th = np.arctan2(dyw, dxw)
    r0 = np.sqrt(dx ** 2 + dy ** 2) + 1e-5
    th0 = np.arctan2(dy, dx)

    sun = np.deg2rad(-140.0)
    cs = np.cos(th - sun)
    spin = 4.2
    thr = th + spin * r
    csr = np.cos(thr - sun)
    sunward = np.clip(0.5 + 0.5 * csr, 0, 1)

    tex = sample(fbm((512, 512), 7, 6, 0.6), u + wx * 2, v + wy * 2)
    tex2 = sample(fbm((512, 512), 5, 2), u, v)

    jets = np.zeros_like(r)
    for a, wdt, s in [(-150, 22, 1.0), (-112, 16, 0.6), (-185, 20, 0.5)]:
        d = np.angle(np.exp(1j * (thr - np.deg2rad(a))))
        jets += s * np.exp(-0.5 * (d / np.deg2rad(wdt)) ** 2)

    dust = np.zeros_like(r)
    radii = [0.024, 0.044, 0.068, 0.096, 0.128, 0.164, 0.204]
    for k, R in enumerate(radii):
        e = 0.42
        ck = np.cos(th - sun + 0.30 * (k - 2))
        rk = R * (1 + e) / (1 + e * ck)
        w_out = 0.0022 + 0.0012 * k
        w_in = 0.008 + 0.005 * k
        h = hood(r, rk, w_in, w_out)
        side = 0.06 + 0.94 * np.clip(0.5 + 0.5 * ck, 0, 1) ** 1.8
        fade = 1.0 / (1 + (R / 0.075) ** 1.5)
        var = 1 + 0.35 * sample(fbm((128, 128), 3, 2), u, v)
        dust += h * side * fade * (0.7 + 0.3 * np.cos(k * 2.4 + 1)) * np.clip(var, 0.3, None)

    dust *= np.clip(1 + 0.30 * tex, 0.2, None)

    halo = 0.0055 / (r + 0.004) * (0.35 + 0.65 * sunward ** 1.4)
    halo *= np.exp(-(r / 0.30) ** 2) * np.clip(1 + 0.12 * tex2, 0, None)

    dust *= 1 + 0.35 * jets * np.exp(-r / 0.18)
    rad = 0.42 + 0.6 * r
    streaks = sample(fbm((1024, 1024), 4, 24, 0.6), 0.5 + rad * np.cos(th), 0.5 + rad * np.sin(th))
    dust *= np.clip(1 + 0.11 * streaks, 0.6, None)
    halo *= 1 + 0.05 * streaks

    tail_dir = sun + np.pi + np.deg2rad(14)
    td = np.cos(th0 - tail_dir)
    along = r0 * np.clip(td, 0, None)
    perp = r0 * np.sin(th0 - tail_dir) - 0.45 * along ** 2
    tail_w = 0.03 + 0.30 * along
    tail = np.exp(-0.5 * (perp / tail_w) ** 2) * (td > 0)
    tail *= np.exp(-along / 0.45) * np.clip(along / 0.05, 0, 1)
    streak = sample(fbm((512, 512), 4, 3), np.clip(perp / tail_w * 0.12 + 0.5, 0, 1), np.clip(along, 0, 1) * 0.15)
    tail *= np.clip(1 + 0.35 * streak, 0, None)

    gas = 0.006 / (r + 0.025) * np.exp(-(r / 0.40) ** 2)
    gas *= 0.75 + 0.25 * np.clip(0.5 + 0.5 * cs, 0, 1)
    ion_dir = sun + np.pi
    ia = r0 * np.clip(np.cos(th0 - ion_dir), 0, None)
    ip = r0 * np.sin(th0 - ion_dir)
    ion = np.exp(-0.5 * (ip / (0.015 + 0.12 * ia)) ** 2) * (ia > 0) * np.exp(-ia / 0.6) * np.clip(ia / 0.04, 0, 1)

    nucleus = np.exp(-0.5 * (r0 / 0.0012) ** 2) * 60.0
    nucleus += np.exp(-0.5 * (r0 / 0.0045) ** 2) * 3.0
    nucleus += 0.00002 / (r0 ** 2 + 0.00002)

    dust_col = np.array([1.0, 0.64, 0.26], np.float32)
    halo_col = np.array([1.0, 0.80, 0.55], np.float32)
    gas_col = np.array([0.18, 0.55, 1.0], np.float32)
    tail_col = np.array([1.0, 0.76, 0.48], np.float32)
    core_col = np.array([1.0, 0.96, 0.90], np.float32)

    img = np.zeros((W, W, 3), np.float32)
    img += (dust * 0.75)[..., None] * dust_col
    img += (halo * 0.45)[..., None] * halo_col
    img += (gas * 0.55 + ion * 0.05)[..., None] * gas_col
    img += (tail * 0.10)[..., None] * tail_col
    img += nucleus[..., None] * core_col

    bloom = np.zeros_like(img)
    for s, wgt in [(2, 0.12), (8, 0.10), (28, 0.09), (90, 0.07)]:
        for c in range(3):
            bloom[..., c] += wgt * ndimage.gaussian_filter(img[..., c], s * SS, mode="constant")
    img = img * 0.8 + bloom

    for _ in range(22):
        sx, sy = rng.uniform(0.03, 0.97, 2)
        if np.hypot(sx - cx, sy - cy) < 0.36:
            continue
        mag = rng.uniform(0.05, 0.45) ** 2.5
        tint = np.array([1.0, 0.92 + rng.uniform(-0.08, 0.06), 0.82 + rng.uniform(-0.2, 0.2)], np.float32)
        rr = ((u - sx) ** 2 + (v - sy) ** 2) * (W / (1.1 * SS)) ** 2
        img += (mag * 3 * np.exp(-0.5 * rr))[..., None] * tint

    img += np.array([0.002, 0.0028, 0.005], np.float32)

    img = img.reshape(N, SS, N, SS, 3).mean(axis=(1, 3))

    k = 9.0
    img = np.arcsinh(img * k) / np.arcsinh(k * 1.1)
    lum = img.mean(axis=2, keepdims=True)
    img = lum + (img - lum) * 1.35
    img = np.clip(img, 0, None)
    img = 1 - np.exp(-img * 1.25)
    img /= 1 - np.exp(-1.25)

    g = np.random.default_rng(SEED + 1)
    grain = ndimage.gaussian_filter(g.standard_normal((N, N)).astype(np.float32), 0.6)[..., None]
    lumc = np.sqrt(np.clip(img.mean(axis=2, keepdims=True), 0, 1))
    img += grain * (0.012 + 0.03 * lumc) * (1 - lumc ** 4)
    img += g.standard_normal((N, N, 3)).astype(np.float32) * 0.0035

    yy, xx = np.mgrid[0:N, 0:N] / N
    img *= (1 - 0.35 * ((xx - 0.5) ** 2 + (yy - 0.5) ** 2))[..., None]

    img = np.clip(img, 0, 1)
    out = Image.fromarray((img * 255 + 0.5).astype(np.uint8))
    out.save(os.path.join(OUT, "shells.png"))
    preview(out)


def masked(icon, size):
    s = size * 3 // 2
    full = icon.resize((s, s), Image.LANCZOS)
    off = (s - size) // 2
    crop = full.crop((off, off, off + size, off + size))
    m = Image.new("L", (size * 4, size * 4), 0)
    ImageDraw.Draw(m).ellipse((0, 0, size * 4 - 1, size * 4 - 1), fill=255)
    return crop, m.resize((size, size), Image.LANCZOS)


def preview(icon):
    pad = 48
    w = pad * 3 + 512 + 96
    h = 512 + pad * 2
    sheet = Image.new("RGB", (w * 2, h), (242, 242, 240))
    ImageDraw.Draw(sheet).rectangle((w, 0, w * 2, h), fill=(18, 18, 20))
    for i in range(2):
        ox = i * w
        c, m = masked(icon, 512)
        sheet.paste(c, (ox + pad, pad), m)
        c, m = masked(icon, 96)
        sheet.paste(c, (ox + pad * 2 + 512, pad + 512 - 96), m)
    sheet.save(os.path.join(OUT, "shells-preview.png"))


if __name__ == "__main__":
    main()
