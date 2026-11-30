import os
import numpy as np
from scipy.ndimage import gaussian_filter, map_coordinates, zoom
from PIL import Image, ImageDraw

SEED = 1729
N = 1024
SS = 2
W = N * SS
OUT = os.path.dirname(os.path.abspath(__file__))
rng = np.random.default_rng(SEED)


def fbm(shape, scales, weights, rng):
    acc = np.zeros(shape, np.float32)
    for s, w in zip(scales, weights):
        small = (max(4, int(shape[0] / s)), max(4, int(shape[1] / s)))
        f = rng.standard_normal(small).astype(np.float32)
        f = gaussian_filter(f, 1.0, mode="wrap")
        f = zoom(f, (shape[0] / small[0], shape[1] / small[1]), order=3)[: shape[0], : shape[1]]
        f /= f.std() + 1e-6
        acc += w * f
    return acc / np.sqrt(sum(w * w for w in weights))


def blackbody_rgb(t):
    t = np.clip(t, 2500, 25000) / 100.0
    tp = np.maximum(t - 60, 1e-3)
    r = np.where(t <= 66, 255, 329.7 * tp ** -0.1332)
    g = np.where(t <= 66, 99.47 * np.log(t) - 161.12, 288.12 * tp ** -0.0755)
    b = np.where(t >= 66, 255, np.where(t <= 19, 0, 138.52 * np.log(np.maximum(t - 10, 1e-3)) - 305.04))
    c = np.clip(np.stack([r, g, b], -1) / 255.0, 0, 1)
    c = c ** 2.2
    return c / c.max(-1, keepdims=True)


yy, xx = np.mgrid[0:W, 0:W].astype(np.float32)
img = np.zeros((W, W, 3), np.float32)

sky_n = fbm((W // 4, W // 4), [256, 96, 32], [1.0, 0.6, 0.3], rng)
sky_n = zoom(sky_n, 4, order=1)
grad = 1.0 + 0.35 * ((W - yy) / W) + 0.15 * (xx / W)
sky = 0.0010 * grad * (1 + 0.12 * sky_n)
img += sky[..., None] * np.array([0.55, 0.62, 1.0], np.float32)

cx, cy = 0.44 * W, 0.57 * W
ang = np.deg2rad(-38.0)
ux, uy = np.cos(ang), np.sin(ang)
dx, dy = xx - cx, yy - cy
u = dx * ux + dy * uy
v = -dx * uy + dy * ux
r = np.sqrt(u * u + v * v) + 1e-3
S = W / 1024.0

star_layer = np.zeros((W, W, 3), np.float32)
n_stars = 1900
sx = rng.uniform(0, W, n_stars)
sy = rng.uniform(0, W, n_stars)
flux = np.minimum(0.003 * rng.uniform(0, 1, n_stars) ** -1.55, 5.0)
temps = np.exp(rng.normal(np.log(6200), 0.26, n_stars))
cols = blackbody_rgb(temps)
sat = np.clip(0.35 + 0.4 * np.log10(flux / 0.003), 0.35, 1.0)[:, None]
cols = 1 - sat * (1 - cols)
trail = 0.9 * S
for i in np.argsort(flux):
    f = flux[i]
    sig = (0.55 + 0.55 * f ** 0.4) * S
    rad = int(np.ceil(sig * 5 + trail + (40 * S if f > 0.8 else 0)))
    x0, x1 = int(max(0, sx[i] - rad)), int(min(W, sx[i] + rad + 1))
    y0, y1 = int(max(0, sy[i] - rad)), int(min(W, sy[i] + rad + 1))
    if x1 <= x0 or y1 <= y0:
        continue
    px = xx[y0:y1, x0:x1] - sx[i]
    py = yy[y0:y1, x0:x1] - sy[i]
    along = px * ux + py * uy
    perp = -px * uy + py * ux
    a = np.clip(along, -trail, trail)
    d2 = (along - a) ** 2 + perp ** 2
    p = np.exp(-d2 / (2 * sig * sig)) / (2 * np.pi * sig * sig)
    wing = 0.25 * (1 + d2 / (2.5 * sig) ** 2) ** -2.5 / (np.pi * (2.5 * sig) ** 2) * 1.5
    p = p + wing
    if f > 0.8:
        halo_s = sig * 3.5
        p = p + 0.12 * np.exp(-d2 / (2 * halo_s ** 2)) / (2 * np.pi * halo_s ** 2)
    star_layer[y0:y1, x0:x1] += (f * 14 * S * S) * p[..., None] * cols[i]
img += star_layer * 0.55

theta_n = fbm((W // 2, W // 2), [64, 24, 8], [1.0, 0.7, 0.4], rng)
theta_n = zoom(theta_n, 2, order=1)
turb = fbm((W // 2, W // 2), [96, 32, 12], [1.0, 0.6, 0.35], rng)
turb = zoom(turb, 2, order=1)

rc = 105 * S
sun_comp = np.where(u < 0, 1.0 + 0.55 * np.maximum(-u / r, 0) ** 2, 1.0 - 0.12 * (u / r))
reff = r * sun_comp
coma = 1.0 / (reff / (11.0 * S) + 1.0)
coma *= np.exp(-(reff / rc) ** 1.35)
coma *= 1.0 + 0.10 * turb * np.clip(reff / (40 * S), 0, 1)
shell = np.exp(-((reff - 70 * S) / (22 * S)) ** 2) * 0.05 * np.clip(-u / r + 0.6, 0, 1.6)
jet_phi = np.arctan2(v, -u)
jets = (np.exp(-((jet_phi - 0.55) / 0.12) ** 2) + 0.7 * np.exp(-((jet_phi + 0.8) / 0.15) ** 2))
coma += 0.006 * jets * np.exp(-reff / (45 * S)) * (reff > 4 * S)

green = np.array([0.18, 1.0, 0.52], np.float32)
cyan_inner = np.array([0.55, 1.0, 0.85], np.float32)
mix = np.exp(-(r / (22 * S)) ** 1.2)[..., None]
coma_col = green * (1 - mix) + cyan_inner * mix
img += 3.0 * coma[..., None] * coma_col

up = np.maximum(u, 0)
phi = v / (up + 60 * S)
ion_env = np.clip(u / (40 * S), 0, 1) ** 1.3 * np.exp(-up / (900 * S))
ion_env *= 1.0 / (1 + up / (380 * S))
streamers = np.zeros_like(u)
st_rng = np.random.default_rng(SEED + 7)
for k in range(15):
    p0 = st_rng.normal(0, 0.028)
    w = st_rng.uniform(0.004, 0.016)
    amp = st_rng.uniform(0.25, 1.0) * np.exp(-abs(p0) / 0.07)
    bend = st_rng.normal(0, 0.00006)
    wig_f = st_rng.uniform(0.004, 0.012) / S
    wig_a = st_rng.uniform(0.002, 0.01)
    centre = p0 + bend * up / S + wig_a * np.sin(up * wig_f + st_rng.uniform(0, 6.28)) * np.clip(up / (300 * S), 0, 1)
    streamers += amp * np.exp(-((phi - centre) / w) ** 2)
core_ion = np.exp(-(phi / 0.03) ** 2) * 0.9
fine = map_coordinates(theta_n, [np.clip(phi * 1800 * S + W / 2, 0, W - 1), np.clip(up * 0.12 + 10, 0, W - 1)], order=1, mode="nearest")
ion = ion_env * (core_ion + 0.55 * streamers) * (1 + 0.35 * fine)
knot = np.exp(-((u - 430 * S) / (60 * S)) ** 2 - (v - 30 * S) ** 2 / (25 * S) ** 2)
ion += 0.4 * knot * ion_env
ion_col = np.array([0.32, 0.55, 1.0], np.float32)
img += 0.20 * ion[..., None] * ion_col

dang = np.deg2rad(24)
du = u * np.cos(dang) + v * np.sin(dang)
dv = -u * np.sin(dang) + v * np.cos(dang)
dup = np.maximum(du, 0)
dv_c = dv + 0.00028 / S * dup ** 2
dphi = dv_c / (dup + 50 * S)
dust = np.exp(-(dphi / 0.30) ** 2) * np.exp(-dup / (160 * S)) * np.clip(du / (30 * S), 0, 1)
dust *= np.exp(-((dphi - 0.12) / 0.18) ** 2) * 0.6 + 0.6
dust *= 1 + 0.12 * turb
dust_col = np.array([1.0, 0.94, 0.84], np.float32)
img += 0.085 * dust[..., None] * dust_col

nuc_s = 1.3 * S
nuc = np.exp(-(r ** 2) / (2 * nuc_s ** 2))
nuc_halo = np.exp(-(r ** 2) / (2 * (5 * S) ** 2))
img += (30 * nuc + 1.5 * nuc_halo)[..., None] * np.array([1.0, 0.98, 0.9], np.float32)

lum = img.mean(-1, keepdims=True)
bright = np.maximum(img - 0.6, 0)
bloom = (0.5 * gaussian_filter(bright, (6 * S, 6 * S, 0)) + 0.35 * gaussian_filter(bright, (24 * S, 24 * S, 0)) + 0.25 * gaussian_filter(bright, (80 * S, 80 * S, 0)))
img += bloom * 0.6

img = img.reshape(N, SS, N, SS, 3).mean((1, 3))
ny, nx = np.mgrid[0:N, 0:N].astype(np.float32)
rr = np.sqrt((nx - N / 2) ** 2 + (ny - N / 2) ** 2) / (N / 2)
img *= (1 - 0.18 * rr ** 2.2)[..., None]

nrng = np.random.default_rng(SEED + 99)
shot = np.sqrt(np.maximum(img, 0) * 0.0006 + 0.0000035)
img += shot * nrng.standard_normal(img.shape).astype(np.float32) * np.array([1.0, 0.85, 1.25], np.float32)
lumn = gaussian_filter(nrng.standard_normal((N, N)).astype(np.float32), 0.6) * 0.0012
img += lumn[..., None]

k = 14.0
img = np.arcsinh(np.maximum(img, 0) * k) / np.arcsinh(k * 1.4)
img = np.clip(img, 0, None)
img = img / (1 + 0.15 * img)
black = 0.012
img = np.clip((img - black) / (1 - black), 0, 1)
srgb = np.where(img <= 0.0031308, 12.92 * img, 1.055 * img ** (1 / 2.4) - 0.055)
srgb = srgb ** 1.08
dith = np.random.default_rng(SEED + 5).uniform(-0.5, 0.5, srgb.shape)
out = np.clip(srgb * 255 + dith, 0, 255).astype(np.uint8)
icon = Image.fromarray(out, "RGB")
icon.save(os.path.join(OUT, "green-coma.png"))


def masked(size):
    vis = int(round(N * 0.667))
    o = (N - vis) // 2
    crop = icon.crop((o, o, o + vis, o + vis)).resize((size, size), Image.LANCZOS)
    m = Image.new("L", (size * 4, size * 4), 0)
    ImageDraw.Draw(m).ellipse((0, 0, size * 4 - 1, size * 4 - 1), fill=255)
    m = m.resize((size, size), Image.LANCZOS)
    return crop, m


pad = 40
big, bm = masked(512)
small, sm = masked(96)
pw = pad * 3 + 512 * 2
ph = pad * 3 + 512 + 96 + pad
prev = Image.new("RGB", (pw, ph), (18, 18, 22))
prev.paste(Image.new("RGB", (pw // 2, ph), (238, 238, 242)), (0, 0))
for i, bg in enumerate([(238, 238, 242), (18, 18, 22)]):
    x0 = pad + i * (512 + pad)
    prev.paste(big, (x0, pad), bm)
    for j in range(3):
        prev.paste(small, (x0 + j * (96 + 40) + 90, pad * 2 + 512), sm)
safe = icon.copy()
d = ImageDraw.Draw(safe)
rs = N * 0.61 / 2
d.ellipse((N / 2 - rs, N / 2 - rs, N / 2 + rs, N / 2 + rs), outline=(255, 80, 80), width=2)
vs = N * 0.667 / 2
d.rectangle((N / 2 - vs, N / 2 - vs, N / 2 + vs, N / 2 + vs), outline=(255, 200, 80), width=2)
prev.save(os.path.join(OUT, "green-coma-preview.png"))
if "SAFE_OUT" in os.environ:
    safe.resize((512, 512), Image.LANCZOS).save(os.environ["SAFE_OUT"])
