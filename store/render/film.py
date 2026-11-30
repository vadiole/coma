import os
import numpy as np
from scipy.ndimage import gaussian_filter, map_coordinates, zoom
from PIL import Image, ImageDraw

SEED = 1986
N = 1024
OUT = os.path.dirname(os.path.abspath(__file__))
rng = np.random.default_rng(SEED)
yy, xx = np.mgrid[0:N, 0:N].astype(np.float32)


def noise(scale, r=rng, shape=(N, N)):
    small = (max(4, int(shape[0] / scale)), max(4, int(shape[1] / scale)))
    f = gaussian_filter(r.standard_normal(small).astype(np.float32), 1.0, mode="wrap")
    f = zoom(f, (shape[0] / small[0], shape[1] / small[1]), order=3)[: shape[0], : shape[1]]
    return f / (f.std() + 1e-6)


def fbm(scales, weights, r=rng):
    acc = sum(w * noise(s, r) for s, w in zip(scales, weights))
    return acc / np.sqrt(sum(w * w for w in weights))


cx, cy = 392.0, 384.0
ang = np.deg2rad(37.0)
ux, uy = np.cos(ang), np.sin(ang)
dx, dy = xx - cx, yy - cy
u = dx * ux + dy * uy
v = -dx * uy + dy * ux
r = np.sqrt(u * u + v * v) + 1e-3

E = np.zeros((N, N), np.float32)

sky_low = fbm([700, 300], [1.0, 0.5])
fan = np.clip(u / 200, 0, 1) * np.exp(-np.maximum(u, 0) / 900) * np.exp(-((v - 60) / 260) ** 2)
sky_grad = 0.3 + 1.5 * np.clip((yy - 0.3 * xx) / N, 0, 1) ** 1.3 + 0.6 * np.exp(-(r / 330) ** 2)
E += 0.040 * sky_grad * (1 + 0.3 * sky_low) + 0.08 * fan * (1 + 0.4 * fbm([120, 50], [1, 0.6]))

lump = fbm([160, 60, 24], [1.0, 0.55, 0.3])
squash = np.where(u > 0, 1.0 - 0.42 * np.clip(u / r, 0, 1) ** 2.2, 1.0 + 0.08 * np.clip(-u / r, 0, 1))
squash *= 1.0 + 0.05 * np.clip(v / r, -1, 1)
reff = r * squash * (1 + 0.035 * lump)
E += 10 ** (3.0 - 2.6 * (reff / 85.0))
E += 0.45 / (1 + (reff / 120.0) ** 2.4) * (1 + 0.25 * lump)

up = np.maximum(u, 0)
along = np.clip(u / 110, 0, 1) ** 1.2
streak_tex = map_coordinates(
    gaussian_filter(rng.standard_normal((N * 2, N * 2)).astype(np.float32), (3.0, 40)),
    [np.clip(v * 1.0 + N, 0, 2 * N - 1), np.clip(u * 1.0 + N, 0, 2 * N - 1)],
    order=1,
    mode="nearest",
)
streak_tex /= streak_tex.std() + 1e-6
knots = map_coordinates(
    gaussian_filter(rng.standard_normal((64, 2 * N)).astype(np.float32), (2, 14)),
    [np.full_like(u, 20), np.clip(u + N, 0, 2 * N - 1)],
    order=1,
    mode="nearest",
)
knots /= knots.std() + 1e-6
tail = np.zeros_like(u)
srng = np.random.default_rng(SEED + 3)
for k in range(9):
    v0 = srng.normal(0, 18)
    spread = srng.normal(0.02, 0.05)
    w = srng.uniform(11, 26) + 0.05 * up
    amp = srng.uniform(0.4, 1.0)
    ph = srng.uniform(0, 100)
    kk = map_coordinates(knots, [np.full_like(u, 0), np.clip(u + N + ph * 7, 0, 2 * N - 1)], order=1, mode="nearest")
    wob = 6 * np.sin(up / srng.uniform(70, 160) + srng.uniform(0, 6.28)) * np.clip(up / 300, 0, 1)
    tail += amp * np.exp(-((v - v0 - spread * up - wob) / w) ** 2) * np.clip(1 + 0.8 * kk, 0.05, 3)
tail *= along * np.exp(-up / 1000) * (1 + 0.18 * streak_tex)
blob = 1.3 * np.exp(-((u - 430) / 42) ** 2 - ((v - 20) / 24) ** 2) * (1 + 0.5 * lump) + 1.4 * np.exp(-((u - 175) / 22) ** 2 - ((v + 4) / 9) ** 2)
gap = 1 - 0.6 * np.exp(-((u - 330) / 28) ** 2)
E += 0.42 * tail * gap + 0.35 * blob * (1 + 0.4 * streak_tex)

S = np.zeros((N, N), np.float32)
n_stars = 850
sx = rng.uniform(-20, N + 20, n_stars)
sy = rng.uniform(-20, N + 20, n_stars)
flux = np.minimum(0.22 * rng.uniform(0, 1, n_stars) ** -1.45, 150)
trail_ang = np.deg2rad(-62.0)
tx, ty = np.cos(trail_ang), np.sin(trail_ang)
for i in range(n_stars):
    f = flux[i]
    rad = int(10 + 6 * np.log1p(f))
    x0, x1 = int(max(0, sx[i] - rad)), int(min(N, sx[i] + rad + 1))
    y0, y1 = int(max(0, sy[i] - rad)), int(min(N, sy[i] + rad + 1))
    if x1 <= x0 or y1 <= y0:
        continue
    px = xx[y0:y1, x0:x1] - sx[i]
    py = yy[y0:y1, x0:x1] - sy[i]
    e = rng.uniform(0.93, 1.08)
    th = rng.uniform(0, np.pi)
    qx = (px * np.cos(th) + py * np.sin(th)) * e
    qy = (-px * np.sin(th) + py * np.cos(th)) / e
    trail = 1.0 + rng.uniform(-0.4, 0.6)
    a = np.clip(qx * tx + qy * ty, 0, trail)
    d2 = (qx - a * tx) ** 2 + (qy - a * ty) ** 2
    alpha = 1.8
    p = (1 + d2 / alpha ** 2) ** -2.6
    kind = rng.uniform()
    if kind < 0.05 and f > 4:
        ox, oy = rng.normal(0, 3.5, 2)
        d2b = (px - ox) ** 2 + (py - oy) ** 2
        p = p + rng.uniform(0.3, 0.8) * (1 + d2b / alpha ** 2) ** -2.6
    elif kind < 0.16 and f > 3:
        ca = rng.uniform(0, 2 * np.pi)
        cl = rng.uniform(3, 7)
        cxs, cys = np.cos(ca), np.sin(ca)
        b = np.clip(px * cxs + py * cys, 0, cl)
        d2c = (px - b * cxs) ** 2 + (py - b * cys) ** 2
        p = p + 0.25 * np.exp(-d2c / 2.0) * (1 - b / cl * 0.6)
    S[y0:y1, x0:x1] += f * p

wx, wy = 925.0, 300.0
wd = np.hypot(xx - wx, yy - wy)
S += 30 * (1 + wd ** 2 / 2.2) ** -2.6
wisp_t = np.linspace(0, 1, 60)
for t in wisp_t:
    S += 0.8 * np.exp(-((xx - (wx - 34 * t)) ** 2 + (yy - (wy - 9 * t - 6 * np.sin(t * 5))) ** 2) / 1.6) * (1 - t) / 3
E += S * 5.0

E = gaussian_filter(np.maximum(E, 0), 1.35)
hal = np.clip(E, 0, 20)
E += 0.012 * gaussian_filter(hal, 10) + 0.006 * gaussian_filter(hal, 30) + 0.003 * gaussian_filter(hal, 80)

grng = np.random.default_rng(SEED + 11)
g1 = gaussian_filter(grng.standard_normal((N, N)).astype(np.float32), 0.65)
g2 = gaussian_filter(grng.standard_normal((N, N)).astype(np.float32), 1.3)
g3 = gaussian_filter(grng.standard_normal((N, N)).astype(np.float32), 2.6)
grain = g1 / g1.std() * 0.7 + g2 / g2.std() * 0.6 + g3 / g3.std() * 0.2
grain = grain / grain.std()
clump = 1 + 0.2 * noise(9, grng)
L = np.log10(E + 0.004) + 0.11 * grain * clump

dev = 1 + 0.06 * fbm([500, 200], [1, 0.5], grng)
k = 3.6
mid = -0.42
t = 1 / (1 + np.exp(-k * (L - mid) * dev))
t0 = 1 / (1 + np.exp(-k * (np.log10(0.004) - mid)))
t = np.clip((t - t0 - 0.012) / (0.985 - t0 - 0.012), 0, 1)

t = gaussian_filter(t, 0.8)
prng = np.random.default_rng(SEED + 23)
pg = gaussian_filter(prng.standard_normal((N, N)).astype(np.float32), 0.7)
pg /= pg.std()
t = np.clip(t + 0.035 * pg * np.sqrt(t * (1 - t) + 0.01) * 2, 0, 1)
t = np.clip(t * (1 + 0.05 * fbm([400, 150], [1, 0.4], prng)) - 0.006, 0, 1)
t = t ** 1.15

drng = np.random.default_rng(SEED + 41)
for _ in range(22):
    x, y = drng.uniform(0, N, 2)
    s = drng.uniform(0.6, 1.6)
    d = np.exp(-((xx - x) ** 2 + (yy - y) ** 2) / (2 * s * s))
    t = np.clip(t - drng.uniform(0.3, 0.9) * d, 0, 1)
for _ in range(9):
    x, y = drng.uniform(0, N, 2)
    s = drng.uniform(0.7, 1.5)
    d = np.exp(-((xx - x) ** 2 + (yy - y) ** 2) / (2 * s * s))
    t = np.clip(t + drng.uniform(0.3, 0.7) * d, 0, 1)
for _ in range(2):
    x0, y0 = drng.uniform(100, N - 100, 2)
    a0 = drng.uniform(0, np.pi)
    ln = drng.uniform(30, 80)
    ts = np.linspace(0, 1, 120)
    curl = drng.normal(0, 0.03)
    hx = x0 + np.cumsum(np.cos(a0 + curl * np.arange(120)) * ln / 120)
    hy = y0 + np.cumsum(np.sin(a0 + curl * np.arange(120)) * ln / 120)
    fib = np.zeros((N, N), np.float32)
    for px_, py_ in zip(hx.astype(int), hy.astype(int)):
        if 0 <= px_ < N and 0 <= py_ < N:
            fib[py_, px_] = 1
    fib = gaussian_filter(fib, 0.6) * 4
    t = np.clip(t + 0.55 * np.clip(fib, 0, 1), 0, 1)
sc_x = 690 + 0.18 * (yy - 0) + 3 * np.sin(yy / 140)
scr = np.exp(-((xx - sc_x) / 0.7) ** 2) * (0.5 + 0.5 * np.clip(noise(40, drng), -1, 1)) * (yy > 120) * (yy < 980)
t = np.clip(t + 0.12 * scr, 0, 1)

tint_lo = np.array([0.014, 0.028, 0.024], np.float32)
expo = np.array([1.24, 1.0, 1.07], np.float32)
rgb = t[..., None] ** expo
rgb = rgb + tint_lo * (1 - t[..., None]) ** 3
rgb = np.clip(rgb, 0, 1)
dith = np.random.default_rng(SEED + 5).uniform(-0.5, 0.5, rgb.shape)
out = np.clip(rgb * 255 + dith, 0, 255).astype(np.uint8)
icon = Image.fromarray(out, "RGB")
icon.save(os.path.join(OUT, "film.png"))


def masked(size):
    vis = int(round(N * 0.667))
    o = (N - vis) // 2
    crop = icon.crop((o, o, o + vis, o + vis)).resize((size, size), Image.LANCZOS)
    m = Image.new("L", (size * 4, size * 4), 0)
    ImageDraw.Draw(m).ellipse((0, 0, size * 4 - 1, size * 4 - 1), fill=255)
    return crop, m.resize((size, size), Image.LANCZOS)


pad = 40
big, bm = masked(512)
small, sm = masked(96)
pw = pad * 3 + 512 * 2
ph = pad * 3 + 512 + 96 + pad
prev = Image.new("RGB", (pw, ph), (18, 18, 22))
prev.paste(Image.new("RGB", (pw // 2, ph), (238, 238, 242)), (0, 0))
for i in range(2):
    x0 = pad + i * (512 + pad)
    prev.paste(big, (x0, pad), bm)
    for j in range(3):
        prev.paste(small, (x0 + j * (96 + 40) + 90, pad * 2 + 512), sm)
prev.save(os.path.join(OUT, "film-preview.png"))
