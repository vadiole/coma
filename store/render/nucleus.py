import sys
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage as ndi

SEED = 67
OUT = 1024
SS = int(sys.argv[1]) if len(sys.argv) > 1 else 2048
HERE = Path(__file__).resolve().parent

rng = np.random.default_rng(SEED)
S = SS
yy, xx = np.mgrid[0:S, 0:S].astype(np.float32)
X = (xx + 0.5) / S - 0.5
Y = (yy + 0.5) / S - 0.5

def _grid():
    g = ndi.gaussian_filter(rng.random((256, 256)), 0.8, mode="wrap")
    return ((g - g.mean()) / g.std() * 0.25 + 0.5).astype(np.float32)


GRIDS = [_grid() for _ in range(16)]


def noise(u, v, g=0):
    return ndi.map_coordinates(GRIDS[g], [v, u], order=3, mode="grid-wrap") * 2 - 1


def fbm(u, v, octaves, g=0, gain=0.5, lac=2.03):
    out = np.zeros_like(u)
    amp, f, norm = 1.0, 1.0, 0.0
    for i in range(octaves):
        ru, rv = rot(u, v, 0.61 * i)
        out += amp * noise(ru * f + 17.3 * i, rv * f + 31.7 * i, (g + i) % len(GRIDS))
        norm += amp
        amp *= gain
        f *= lac
    return out / norm


def ridged(u, v, octaves, g=0):
    out = np.zeros_like(u)
    amp, f, norm = 1.0, 1.0, 0.0
    for i in range(octaves):
        ru, rv = rot(u, v, 0.83 * i + 0.3)
        n = 1 - np.abs(noise(ru * f + 5.1 * i, rv * f + 9.3 * i, (g + i) % len(GRIDS)))
        out += amp * n * n
        norm += amp
        amp *= 0.5
        f *= 2.1
    return out / norm


def smoothstep(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def blur(img, sigma):
    if img.ndim == 3:
        return np.stack([ndi.gaussian_filter(img[..., c], sigma) for c in range(img.shape[2])], -1)
    return ndi.gaussian_filter(img, sigma)


def rot(x, y, a):
    c, s = np.cos(a), np.sin(a)
    return c * x + s * y, -s * x + c * y


L = np.array([0.92, -0.33, 0.16], np.float32)
L /= np.linalg.norm(L)

# ---------- nucleus base shape: two faceted lobes, smooth union of heights ----------
NS = 0.88
wx = (X + 0.014 * fbm(X * 7 + 3, Y * 7 + 1, 4, 1)) / NS
wy = (Y + 0.014 * fbm(X * 7 + 8, Y * 7 + 5, 4, 2)) / NS


def lobe(cx, cy, a, b, c, ang, cuts, seed):
    u, v = rot(wx - cx, wy - cy, ang)
    f = 1 - (u / a) ** 2 - (v / b) ** 2
    f = f + 0.09 * fbm(u * 6 + cx * 9, v * 6 + cy * 9, 5, 3) + 0.03 * fbm(u * 22, v * 22, 3, 7)
    f = f - 0.06 * ridged(u * 4 + seed, v * 4, 3, 6) - 0.035 * ridged(u * 18, v * 18 + seed, 3, 10) + 0.012 * fbm(u * 90, v * 90 + seed, 3, 14)
    cr = np.random.default_rng(seed)
    for _ in range(cuts):
        t = cr.uniform(0, 2 * np.pi)
        d = cr.uniform(0.78, 0.92)
        e = d - (u / a * np.cos(t) + v / b * np.sin(t)) + 0.07 * fbm(u * 9 + t, v * 9, 4, 9) + 0.025 * fbm(u * 40, v * 40 + t, 3, 12)
        e = 1.6 * e
        kk = 0.06
        hh = np.clip(0.5 + 0.5 * (e - f) / kk, 0, 1)
        f = e * (1 - hh) + f * hh - kk * hh * (1 - hh)
    return c * np.sqrt(np.clip(f, 0, None)), f


z1, f1 = lobe(-0.07, 0.05, 0.215, 0.165, 0.21, 0.35, 4, 11)
z2, f2 = lobe(0.125, -0.105, 0.135, 0.118, 0.15, -0.5, 4, 23)
k = 0.06
h = np.clip(0.5 + 0.5 * (z1 - z2) / k, 0, 1)
zb = z1 * h + z2 * (1 - h) + k * h * (1 - h) * (np.minimum(f1, f2) > -0.25)
fmax = np.maximum(f1, f2)
inside = fmax > 0
zb = np.where(inside, zb, 0.0) * NS

# ---------- surface detail heightfield (units of image width) ----------
disp = np.zeros_like(X)
tu, tv = X + 0.03 * fbm(X * 12, Y * 12, 3, 4), Y + 0.03 * fbm(X * 12 + 5, Y * 12, 3, 5)
terr = fbm(tu * 7, tv * 7, 4, 4)
tq = terr * 6
terr_h = (np.floor(tq) + smoothstep(0.55, 1.0, tq - np.floor(tq))) / 6
disp += 0.022 * terr_h
disp += 0.008 * fbm(X * 24, Y * 24, 5, 7)
disp += 0.006 * ridged(X * 45, Y * 45, 5, 9)
disp += 0.0018 * fbm(X * 160, Y * 160, 3, 11)
disp += 0.0007 * ridged(X * 420, Y * 420, 2, 13)

gzy, gzx = np.gradient(zb * S)
nb = np.stack([-gzx, -gzy, np.ones_like(X)], -1)
nb /= np.linalg.norm(nb, axis=-1, keepdims=True)

crng = np.random.default_rng(SEED + 1)
crater_list = []
tries = 0
while len(crater_list) < 8 and tries < 4000:
    tries += 1
    cx, cy = crng.uniform(-0.3, 0.3, 2)
    ix, iy = int((cx + 0.5) * S), int((cy + 0.5) * S)
    if not inside[iy, ix] or fmax[iy, ix] < 0.12:
        continue
    r = 0.006 * (1 - crng.random()) ** -0.6
    r = min(r, 0.045)
    crater_list.append((cx, cy, r))
for cx, cy, r in crater_list:
    ix, iy = int((cx + 0.5) * S), int((cy + 0.5) * S)
    n = nb[iy, ix]
    R = int(r * 2.2 * S) + 2
    y0, y1, x0, x1 = max(iy - R, 0), min(iy + R, S), max(ix - R, 0), min(ix + R, S)
    dx, dy = X[y0:y1, x0:x1] - cx, Y[y0:y1, x0:x1] - cy
    nxy = np.hypot(n[0], n[1]) + 1e-6
    ux, uy = n[0] / nxy, n[1] / nxy
    along = dx * ux + dy * uy
    perp = -dx * uy + dy * ux
    d = np.sqrt((along / max(n[2], 0.25)) ** 2 + perp ** 2) / r
    d = d * (1 + 0.12 * noise(dx / r * 2 + cx * 50, dy / r * 2, 12))
    bowl = np.where(d < 1, (d * d - 1), 0) * 0.24 * r
    rim = 0.06 * r * np.exp(-((d - 1) / 0.28) ** 2)
    disp[y0:y1, x0:x1] += (bowl + rim) * n[2]

brng = np.random.default_rng(SEED + 2)
for _ in range(700):
    cx, cy = brng.uniform(-0.3, 0.3, 2)
    ix, iy = int((cx + 0.5) * S), int((cy + 0.5) * S)
    if not inside[iy, ix]:
        continue
    r = 0.0018 * (1 - brng.random()) ** -0.45
    r = min(r, 0.009)
    R = int(r * 2.5 * S) + 2
    y0, y1, x0, x1 = max(iy - R, 0), min(iy + R, S), max(ix - R, 0), min(ix + R, S)
    dx, dy = X[y0:y1, x0:x1] - cx, Y[y0:y1, x0:x1] - cy
    d2 = (dx * dx + dy * dy) / (r * r)
    disp[y0:y1, x0:x1] += 0.8 * r * np.sqrt(np.clip(1 - d2, 0, 1)) ** 1.5

edge = smoothstep(0.0, 0.06, fmax)
H = (zb + disp * edge) * S
H = np.where(inside, H, -1e4).astype(np.float32)

# ---------- normals ----------
Hn = np.where(inside, H, 0)
gy, gx = np.gradient(Hn)
N = np.stack([-gx, -gy, np.ones_like(X)], -1)
N /= np.linalg.norm(N, axis=-1, keepdims=True)
NdL = N @ L
mu0 = np.clip(NdL, 0, None)
mu = np.clip(N[..., 2], 0.02, None)

# ---------- cast shadows by marching the heightfield toward the sun ----------
lxy = np.hypot(L[0], L[1])
dirx, diry, rise = L[0] / lxy, L[1] / lxy, L[2] / lxy
occl = np.zeros_like(X)
t = 1.0
iy_idx, ix_idx = np.nonzero(inside)
Hs = H[iy_idx, ix_idx]
occ = np.zeros_like(Hs)
while t < 0.45 * S:
    sx = ix_idx + dirx * t
    sy = iy_idx + diry * t
    hs = ndi.map_coordinates(H, [sy, sx], order=1, mode="constant", cval=-1e4)
    diff = hs - (Hs + rise * t)
    occ = np.maximum(occ, np.clip(diff / (0.004 * S + t * 0.02), 0, 1))
    t *= 1.07 if t > 6 else 1.0
    t += 0.7
occl[iy_idx, ix_idx] = occ
shadow = 1 - occl

# ---------- albedo ----------
mott = fbm(X * 14 + 2, Y * 14 + 7, 5, 13)
rock = np.array([0.050, 0.047, 0.045]) * (1 + 0.45 * mott[..., None] + 0.18 * fbm(X * 90, Y * 90, 3, 4)[..., None])
dust = smoothstep(0.80, 0.96, N[..., 2]) * smoothstep(-0.1, 0.3, fbm(X * 7, Y * 7, 3, 14))
rock = rock * (1 + 0.5 * dust[..., None])
icef = fbm(X * 70 + 9, Y * 70 + 4, 3, 15) + 0.6 * fbm(X * 9 + 1, Y * 9 + 3, 3, 5)
thr = np.quantile(icef[inside & (fmax > 0.1)], 0.988)
ice = blur(smoothstep(thr - 0.01, thr + 0.05, icef) * smoothstep(0.1, 0.2, fmax), S / 1024 * 0.8)
ice_col = np.array([0.10, 0.12, 0.145])
alb = rock * (1 - ice[..., None]) + ice_col * ice[..., None]

LS = 2 * mu0 / (mu0 + mu + 1e-4)
refl = 0.3 * LS + 0.7 * mu0
sun = np.array([1.0, 0.95, 0.87]) * 4.6
lit = alb * (refl * shadow)[..., None] * sun
hv = (L + np.array([0, 0, 1])) / np.linalg.norm(L + np.array([0, 0, 1]))
spec = ice * np.clip(N @ hv, 0, 1) ** 30 * shadow
lit += spec[..., None] * np.array([1.0, 0.97, 0.92]) * 0.2

alpha = smoothstep(0.0, 0.004, fmax).astype(np.float32)

# ---------- coma ----------
cxn, cyn = 0.01, -0.01
r = np.hypot(X - cxn, Y - cyn) + 1e-4
ang_sun = ((X - cxn) * L[0] + (Y - cyn) * L[1]) / (r * lxy)
coma = 0.05 / (r + 0.03) * np.exp(-(r / 0.34) ** 2)
coma *= 0.55 + 0.45 * (0.5 + 0.5 * ang_sun) ** 1.5
coma *= 1 + 0.3 * fbm(X * 4 + 4, Y * 4 + 2, 5, 6)

jrng = np.random.default_rng(SEED + 3)
sun_ang = np.arctan2(L[1], L[0])
oy, ox = np.nonzero(inside & (fmax < 0.12) & (NdL > 0.25))
outang = np.arctan2(Y[oy, ox] - cyn, X[oy, ox] - cxn)
facing = np.cos(outang - sun_ang) > 0.0
oy, ox, outang = oy[facing], ox[facing], outang[facing]
order = np.argsort(outang)
jet_specs = []
for i, q0 in enumerate(np.sort(jrng.uniform(0.0, 1.0, 13))):
    j = order[int(q0 * (len(order) - 1))]
    py, px = oy[j], ox[j]
    sxj, syj = X[py, px], Y[py, px]
    a = 0.55 * outang[j] + 0.45 * sun_ang + jrng.normal(0, 0.18)
    jet_specs.append((sxj, syj, a, jrng.uniform(0.2, 0.75), jrng.uniform(0.004, 0.012), jrng.uniform(0.12, 0.45), i % 3 != 1))
jet_specs.append((0.03 * NS, -0.055 * NS, sun_ang - 0.85, 0.9, 0.012, 0.25, False))
jet_specs.append((0.075 * NS, -0.035 * NS, sun_ang - 0.3, 0.5, 0.010, 0.3, False))
jets = np.zeros_like(X)
jets_front = np.zeros_like(X)
for sxj, syj, a, strength, w0, spread, front in jet_specs:
    dx, dy = X - sxj, Y - syj
    s = dx * np.cos(a) + dy * np.sin(a)
    q = -dx * np.sin(a) + dy * np.cos(a)
    sp = np.clip(s, 0, None)
    q = q - 0.25 * sp * sp * np.sign(np.sin(a * 7 + 1))
    w = w0 + spread * sp
    turb = 0.35 + 0.65 * np.clip(0.5 + fbm(s * 14 + a * 10, q / w * 0.7 + a * 3, 4, 8), 0, 1.5)
    streak = np.clip(0.5 + 0.9 * fbm(s * 2.5 + a, q * 140 / (1 + 8 * sp), 3, 10), 0.1, 1.6)
    prof = np.exp(-(q / w) ** 2) * smoothstep(-0.002, 0.03, s) * np.exp(-sp / 0.20) / (1 + 12 * sp)
    jet = strength * prof * turb * streak * (0.02 / w) ** 0.35
    if front:
        jets_front += jet
    else:
        jets += jet

coma += blur(jets + jets_front, S * 0.03) * 0.5
dust_col = np.array([1.0, 0.84, 0.62])
gas_col = np.array([0.38, 0.78, 1.0])
mixc = smoothstep(0.08, 0.35, r)[..., None]
coma_rgb = coma[..., None] * ((1 - mixc) * (0.5 * gas_col + 0.5 * dust_col) + mixc * gas_col) * 1.1
jets_rgb = jets[..., None] * dust_col * 1.6
jets_front_rgb = jets_front[..., None] * dust_col * 1.6

# ---------- stars ----------
img = np.zeros((S, S, 3), np.float32)
srng = np.random.default_rng(SEED + 4)
stars = np.zeros((S, S), np.float32)
for _ in range(110):
    sx, sy = srng.integers(0, S, 2)
    stars[sy, sx] += srng.pareto(1.8) * 0.5 + 0.08
stars = blur(stars, S / 2048 * 0.9) * (S / 1024) ** 2 * 3
img += stars[..., None] * np.array([1.0, 0.96, 0.92])

img = img * np.exp(-coma * 6)[..., None] + coma_rgb + jets_rgb
img = img * (1 - alpha[..., None]) + lit * alpha[..., None]
haze = (0.05 / (np.maximum(r, 0.16) + 0.03))[..., None] * gas_col * 0.025
img += haze * alpha[..., None] + jets_front_rgb

# ---------- lens: bloom, tonemap, grain ----------
lum = img @ np.array([0.2126, 0.7152, 0.0722])
bright = img * smoothstep(0.5, 2.0, lum)[..., None]
bloom = np.zeros_like(img)
for sig, wgt in ((S * 0.003, 0.2), (S * 0.012, 0.08), (S * 0.04, 0.05)):
    bloom += blur(bright, sig) * wgt
img += bloom

exposure = 1.25
img *= exposure
a_, b_, c_, d_, e_ = 2.51, 0.03, 2.43, 0.59, 0.14
img = np.clip((img * (a_ * img + b_)) / (img * (c_ * img + d_) + e_), 0, 1)
img = np.where(img <= 0.0031308, 12.92 * img, 1.055 * np.power(img, 1 / 2.4) - 0.055)

im = Image.fromarray((np.clip(img, 0, 1) * 255 + 0.5).astype(np.uint8)).resize((OUT, OUT), Image.LANCZOS)
arr = np.asarray(im).astype(np.float32) / 255
grng = np.random.default_rng(SEED + 5)
g = grng.normal(0, 1, (OUT, OUT)).astype(np.float32)
g = 0.7 * g + 0.3 * ndi.gaussian_filter(g, 0.8) * 2
lumo = arr.mean(-1, keepdims=True)
arr = arr + g[..., None] * (0.010 + 0.020 * lumo * (1 - lumo))
arr = np.clip(arr, 0, 1)
icon = Image.fromarray((arr * 255 + 0.5).astype(np.uint8))
icon.save(HERE / "nucleus.png")


def masked(size):
    big = icon.resize((size * 3 // 2, size * 3 // 2), Image.LANCZOS)
    off = (big.width - size) // 2
    crop = big.crop((off, off, off + size, off + size))
    m = Image.new("L", (size * 4, size * 4), 0)
    ImageDraw.Draw(m).ellipse((0, 0, size * 4 - 1, size * 4 - 1), fill=255)
    crop.putalpha(m.resize((size, size), Image.LANCZOS))
    return crop


pad = 48
prev = Image.new("RGB", (2 * (512 + 2 * pad + 96 + pad), 512 + 2 * pad))
for i, bg in enumerate([(238, 238, 238), (24, 24, 26)]):
    ox = i * (512 + 3 * pad + 96)
    tile = Image.new("RGB", (512 + 3 * pad + 96, 512 + 2 * pad), bg)
    tile.paste(masked(512), (pad, pad), masked(512))
    m96 = masked(96)
    tile.paste(m96, (512 + 2 * pad, pad + 512 // 2 - 48), m96)
    prev.paste(tile, (ox, 0))
prev.save(HERE / "nucleus-preview.png")
