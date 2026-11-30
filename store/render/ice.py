import os
import sys

import numpy as np
from PIL import Image
from scipy import ndimage

SEED = 3
W = int(sys.argv[1]) if len(sys.argv) > 1 else 1024
OUT = os.path.dirname(os.path.abspath(__file__))
rng = np.random.default_rng(SEED)
f32 = np.float32


def nrm(v):
    return v / np.linalg.norm(v, axis=-1, keepdims=True)


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def hash3(ix, iy, iz, s):
    h = (ix * 374761393 + iy * 668265263 + iz * 1274126177 + s * 144665) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    h = h ^ (h >> 16)
    return (h & 0xFFFFFF).astype(f32) / f32(16777215.0)


def vnoise(p, s=0):
    fl = np.floor(p)
    f = (p - fl).astype(f32)
    i = fl.astype(np.int64)
    u = f * f * f * (f * (f * 6 - 15) + 10)
    x, y, z = i[..., 0], i[..., 1], i[..., 2]
    ux, uy, uz = u[..., 0], u[..., 1], u[..., 2]
    c = [[[hash3(x + a, y + b, z + cc, s) for cc in (0, 1)] for b in (0, 1)] for a in (0, 1)]
    l = lambda a, b, t: a + (b - a) * t
    x00 = l(c[0][0][0], c[1][0][0], ux)
    x10 = l(c[0][1][0], c[1][1][0], ux)
    x01 = l(c[0][0][1], c[1][0][1], ux)
    x11 = l(c[0][1][1], c[1][1][1], ux)
    return l(l(x00, x10, uy), l(x01, x11, uy), uz)


ROT = nrm(np.array([[0.8, 0.6, 0.1], [-0.6, 0.8, 0.2], [-0.1, -0.2, 0.97]], f32))


def fbm(p, octaves=4, s=0, lac=2.03, gain=0.5):
    acc = np.zeros(p.shape[:-1], f32)
    amp, tot = 1.0, 0.0
    q = p.astype(f32)
    for o in range(octaves):
        acc += amp * vnoise(q, s + o * 17)
        tot += amp
        q = (q @ ROT.T) * lac + 3.1
        amp *= gain
    return acc / tot


def fbm2(x, y, octaves=5, s=0):
    return fbm(np.stack([x, y, np.full_like(x, 0.37)], -1), octaves, s)


def rotation(ax, ay, az):
    cx, sx, cy, sy, cz, sz = np.cos(ax), np.sin(ax), np.cos(ay), np.sin(ay), np.cos(az), np.sin(az)
    rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return (rz @ ry @ rx).astype(f32)


# shard: jittered planes on a stretched sphere, rounded edges, conchoidal scoops
NP = 13
gold = np.pi * (3 - np.sqrt(5))
k = np.arange(NP) + 0.5
zz = 1 - 2 * k / NP
rr = np.sqrt(1 - zz * zz)
base = np.stack([rr * np.cos(gold * k), rr * np.sin(gold * k), zz], -1)
base = nrm(base + rng.normal(0, 0.38, base.shape))
H = rng.uniform(0.62, 1.0, NP)
SCALE = np.array([1.55, 0.86, 0.8])
nw = base / SCALE
ln = np.linalg.norm(nw, axis=1)
R = rotation(0.55, -0.35, 0.62)
PN = ((nw / ln[:, None]) @ R.T).astype(f32)
PH = (H / ln).astype(f32)
KS = f32(0.022)
nsc = 3
sd = nrm(rng.normal(0, 1, (nsc, 3)))
SC = (sd * SCALE * 1.55 @ R.T).astype(f32)
SR = rng.uniform(0.8, 0.95, nsc).astype(f32)


def smax(a, b, kk):
    h = np.clip(0.5 - 0.5 * (b - a) / kk, 0, 1)
    return b + (a - b) * h + kk * h * (1 - h)


def sdf_base(p):
    d = p @ PN.T - PH
    m = d.max(-1)
    d = m + KS * np.log(np.exp((d - m[..., None]) / KS).sum(-1))
    for c, r in zip(SC, SR):
        d = smax(d, r - np.linalg.norm(p - c, axis=-1), f32(0.02))
    return d


def bump(p):
    return 0.006 * fbm(p * 7.0, 3, 5) + 0.0025 * vnoise(p * 31.0, 9)


def sdf(p):
    return sdf_base(p) + bump(p)


def light_path(p, L):
    nl = PN @ L
    num = PH[None] - p @ PN.T
    t = np.where(nl[None] > 1e-4, num / np.maximum(nl[None], 1e-4), 1e9)
    return np.clip(t.min(-1), 0, 4)


L = nrm(np.array([-0.62, 0.6, 0.32], f32))
LCOL = np.array([1.0, 0.94, 0.86], f32) * 3.4

BG_IN = np.array([0.030, 0.034, 0.105], f32)
BG_OUT = np.array([0.004, 0.005, 0.020], f32)


def env(r):
    up = np.clip(r[..., 1:2], -1, 1)
    c = BG_OUT + (BG_IN - BG_OUT) * (0.5 + 0.5 * up)
    cosk = (r @ L)[..., None]
    soft = smooth(0.955, 0.985, cosk)
    c = c + soft * np.array([10.0, 9.5, 8.8], f32)
    c = c + np.exp((cosk - 1) * 3.0) * np.array([0.35, 0.36, 0.42], f32)
    c = c + np.array([0.12, 0.2, 0.42], f32) * (0.6 + 0.4 * up)
    strip = smooth(0.15, 0.0, np.abs(r[..., 0:1] - 0.75)) * smooth(-0.2, 0.3, r[..., 1:2]) * smooth(0.1, 0.4, r[..., 2:3])
    c = c + strip * np.array([0.25, 0.42, 0.8], f32)
    return c


def render():
    hw = 3.5
    cam = np.array([0, 0, 7.0], f32)
    ys, xs = np.mgrid[0:W, 0:W].astype(f32)
    px = (xs + 0.5) / W * 2 - 1
    py = 1 - (ys + 0.5) / W * 2
    rd = nrm(np.stack([px * hw, py * hw, np.full_like(px, -7.0)], -1)).reshape(-1, 3)
    n = rd.shape[0]
    pixang = f32(2 * hw / 7.0 / W)

    b = rd @ cam
    cc = cam @ cam - 1.75 ** 2
    disc = b * b - cc
    t = np.where(disc > 0, -b - np.sqrt(np.maximum(disc, 0)), 1e9).astype(f32)
    hit = np.zeros(n, bool)
    act = np.where(disc > 0)[0]
    tmax = (-b + np.sqrt(np.maximum(disc, 0)))
    for _ in range(160):
        if act.size == 0:
            break
        p = cam + rd[act] * t[act, None]
        d = sdf_base(p)
        done = d < 4e-4 * t[act]
        hit[act[done]] = True
        t[act] += np.where(done, 0, d * 0.9)
        act = act[~done & (t[act] < tmax[act])]

    idx = np.where(hit)[0]
    P = cam + rd[idx] * t[idx, None]
    for _ in range(4):
        P = P + rd[idx] * sdf(P)[:, None]
    e = f32(0.0018)
    ex = np.array([e, 0, 0], f32)
    ey = np.array([0, e, 0], f32)
    ez = np.array([0, 0, e], f32)
    sb = [sdf_base(P + o) for o in (ex, -ex, ey, -ey, ez, -ez)]
    N = nrm(np.stack([sdf(P + ex) - sdf(P - ex), sdf(P + ey) - sdf(P - ey), sdf(P + ez) - sdf(P - ez)], -1))
    curv = (sum(sb) - 6 * sdf_base(P)) / (e * e)
    edge = smooth(3.0, 18.0, curv)
    V = -rd[idx]

    ao = np.ones(len(idx), f32)
    for i, h in enumerate([0.03, 0.08, 0.16, 0.3]):
        ao -= (h - sdf_base(P + N * h)) * (1.6 / (i + 1))
    ao = np.clip(ao, 0.25, 1)

    cosv = np.clip((N * V).sum(-1), 0, 1)
    F = 0.02 + 0.98 * (1 - cosv) ** 5

    frostn = fbm(P * 4.5, 5, 21)
    frost = smooth(0.66, 0.8, frostn + 0.4 * (1 - ao) + 0.08 * N[:, 1] + 0.1 * edge)
    frost = np.clip(frost * 0.85, 0, 1)
    dustn = fbm(P * np.array([5.0, 9.0, 5.0], f32), 5, 33)
    sdust = smooth(0.68, 0.76, dustn) * (1 - 0.6 * frost) * (0.35 + 0.65 * (1 - ao) * 2.5).clip(0, 1) * 0.85

    eta = 1 / 1.31
    ci = cosv
    k2 = 1 - eta * eta * (1 - ci * ci)
    rin = nrm(eta * rd[idx] + ((eta * ci - np.sqrt(np.maximum(k2, 0)))[:, None]) * N)

    sig_a = np.array([1.7, 0.62, 0.2], f32)
    sig_s0 = f32(0.18)
    Tr = np.ones((len(idx), 3), f32)
    Li = np.zeros((len(idx), 3), f32)
    q = P - N * 0.004
    g = 0.45
    cth = (rin @ -L)
    phase = (1 - g * g) / (1 + g * g - 2 * g * cth) ** 1.5 / (4 * np.pi) * 4 * np.pi
    alive = np.ones(len(idx), bool)
    for _ in range(56):
        d = sdf_base(q)
        inside = d < 0
        alive &= inside
        if not alive.any():
            break
        ds = np.clip(-d, 0.015, 0.12) * alive
        w = q @ np.array([0.3, 0.9, -0.2], f32)
        cloud = smooth(0.6, 0.84, fbm(q * 1.9 + 4.0, 5, 41))
        veil = smooth(0.06, 0.0, np.abs(fbm(q * 1.1, 3, 77) - 0.5)) * 0.9
        bandw = w * 4.2 + fbm(q * 1.3, 3, 57) * 3.5
        band = smooth(0.9, 0.99, np.abs(np.sin(bandw))) * smooth(0.3, 0.55, fbm(q * 2.5, 3, 59))
        dust = band * 26.0 + smooth(0.71, 0.77, fbm(q * 11.0, 3, 55)) * 26.0
        sig_s = sig_s0 * (1 + 24 * cloud + 22 * veil)
        lp = light_path(q, L)
        lt = np.exp(-(sig_a.mean() * 0.6 + sig_s0 * 2.0) * lp)[:, None] * np.exp(-sig_a * lp[:, None] * 0.5)
        src = (sig_s[:, None] * phase[:, None] * lt * LCOL * 0.45
               + dust[:, None] * 0.012 * lt * LCOL * np.array([0.6, 0.45, 0.32], f32)
               + sig_s[:, None] * np.array([0.05, 0.10, 0.22], f32))
        Li += Tr * src * ds[:, None]
        Tr *= np.exp(-(sig_a + sig_s[:, None] + dust[:, None]) * ds[:, None])
        q = q + rin * ds[:, None]
    Li += Tr * (env(rin) * 0.25 + np.array([0.06, 0.13, 0.4], f32))

    ndl = (N @ L)
    wrap = np.clip((ndl + 0.35) / 1.35, 0, 1)
    Rv = nrm(rd[idx] - 2 * (rd[idx] * N).sum(-1, keepdims=True) * N)
    Hh = nrm(L + V)
    ndh = np.clip((N * Hh).sum(-1), 0, 1)
    spec_ice = ndh ** 900 * 60 + ndh ** 120 * 3.0
    spec_frost = ndh ** 18 * 0.5

    frost_col = np.array([0.82, 0.88, 0.95], f32) * (wrap[:, None] * LCOL * 0.22 + np.array([0.05, 0.07, 0.13], f32)) * ao[:, None]
    frost_col += Li * 0.35
    dust_col = np.array([0.03, 0.022, 0.017], f32) * (np.clip(ndl, 0, 1)[:, None] * LCOL * 0.5 + 0.05)

    refl = env(Rv)
    ice = (1 - F)[:, None] * Li + F[:, None] * refl + spec_ice[:, None] * LCOL * 0.05 * np.clip(ndl, 0, 1)[:, None] ** 0.2
    col = ice * (1 - frost[:, None]) + (frost_col + spec_frost[:, None] * LCOL * 0.08 + F[:, None] * refl * 0.3) * frost[:, None]
    col = col * (1 - sdust[:, None]) + dust_col * sdust[:, None]
    col *= (0.55 + 0.45 * ao)[:, None]
    rim = edge * (0.15 + np.clip(ndl + 0.2, 0, 1)) * (1 - sdust) * (0.3 + 0.9 * fbm(P * 6.0, 3, 91))
    col += rim[:, None] * np.array([0.7, 0.9, 1.1], f32) * 0.9

    img_obj = np.zeros((n, 3), f32)
    img_obj[idx] = col
    hitm = hit.reshape(W, W)
    img_obj = img_obj.reshape(W, W, 3)
    _, (iy, ix) = ndimage.distance_transform_edt(~hitm, return_indices=True)
    img_fill = img_obj[iy, ix]
    cov = ndimage.gaussian_filter(hitm.astype(f32), 0.55)
    return img_fill, cov, hitm, (px.reshape(W, W), py.reshape(W, W))


def coma_field(px, py, hitm):
    s2 = nrm(np.array([L[0], L[1]], f32))
    ys, xs = np.nonzero(hitm)
    cx = px[ys, xs].mean()
    cy = py[ys, xs].mean()
    dx, dy = px - cx, py - cy
    u = -(dx * s2[0] + dy * s2[1])
    v = dx * -s2[1] + dy * s2[0]
    dist = ndimage.distance_transform_edt(~hitm) * (2.0 / W)
    r = np.sqrt(dx * dx + dy * dy)
    stretch = 1 + 1.6 * smooth(-0.1, 1.0, u)
    ue = u / stretch
    re = np.sqrt((ue - 0.1) ** 2 + v * v)
    warp_x = fbm2(px * 2.2, py * 2.2, 3, 101) - 0.5
    warp_y = fbm2(px * 2.2 + 7, py * 2.2, 3, 103) - 0.5
    streak = fbm2((u + warp_x * 0.3) * 1.6, (v + warp_y * 0.3) * 6.5 / (1 + 1.2 * np.clip(u, 0, None)), 5, 107)
    wisps = smooth(0.35, 0.8, streak)
    halo = np.exp(-re / 0.17) * 1.5 + np.exp(-re / 0.4) * 0.45 + np.exp(-re / 0.9) * 0.1
    halo *= 0.55 + 0.9 * wisps
    ang = np.arctan2(v, -u)
    sunside = smooth(0.2, 1.0, np.cos(ang)) * smooth(-0.6, 0.2, -u)
    jets_n = fbm2(ang * 3.2, dist * 2.0 - 0.0, 4, 113)
    jets = smooth(0.48, 0.8, jets_n) * np.exp(-dist / 0.14) * (0.25 + sunside * 1.4)
    near = np.exp(-dist / 0.05) * 0.35 * (0.3 + sunside)
    dens = halo * 0.55 + jets * 1.3 + near
    tail = smooth(0.0, 0.5, u) * np.exp(-np.abs(v) / (0.14 + 0.18 * np.clip(u, 0, None))) * np.exp(-np.clip(u, 0, None) / 1.4) * 0.5 * (0.5 + wisps)
    dens += tail
    tint = smooth(0.0, 1.4, re)
    c_in = np.array([0.75, 0.9, 1.0], f32)
    c_out = np.array([0.18, 0.38, 1.0], f32)
    col = c_in + (c_out - c_in) * tint[..., None]
    lit = 0.6 + 0.6 * sunside
    return dens[..., None] * col * lit[..., None] * 0.5


def main():
    img_obj, cov, hitm, (px, py) = render()
    r = np.sqrt(px * px + py * py)
    bg = BG_IN + (BG_OUT - BG_IN) * smooth(0.0, 1.5, r)[..., None]
    bg = bg + np.array([0.02, 0.012, 0.05], f32) * smooth(0.7, 0.2, np.sqrt((px - 0.55) ** 2 + (py + 0.6) ** 2))[..., None]
    star = vnoise(np.stack([px * 300, py * 300, np.zeros_like(px)], -1), 201)
    stars = smooth(0.985, 1.0, star) * smooth(0.4, 0.9, r)
    bg = bg + stars[..., None] * 0.25

    coma = coma_field(px, py, hitm)
    covc = cov[..., None]
    img = bg + coma * (1 - covc * 0.85)
    img = img * (1 - covc) + img_obj * covc

    bright = np.clip(img - 1.4, 0, None)
    bloom = ndimage.gaussian_filter(bright, (W * 0.006, W * 0.006, 0)) * 0.5
    bloom += ndimage.gaussian_filter(bright, (W * 0.025, W * 0.025, 0)) * 0.35
    bloom += ndimage.gaussian_filter(img, (W * 0.06, W * 0.06, 0)) * 0.06
    img = img + bloom

    vig = 1 - 0.35 * smooth(0.6, 1.45, r)
    img *= vig[..., None]

    a, b2, c, d, e = 2.51, 0.03, 2.43, 0.59, 0.14
    x = img * 0.9
    tm = np.clip((x * (a * x + b2)) / (x * (c * x + d) + e), 0, 1)
    srgb = np.where(tm <= 0.0031308, tm * 12.92, 1.055 * np.power(tm, 1 / 2.4) - 0.055)
    grain = np.random.default_rng(SEED + 1).normal(0, 0.012, (W, W, 1)).astype(f32)
    srgb = np.clip(srgb + grain * (0.4 + 0.6 * (1 - srgb.mean(-1, keepdims=True))), 0, 1)
    out = Image.fromarray((srgb * 255 + 0.5).astype(np.uint8))
    out.save(os.path.join(OUT, "ice.png"))
    preview(out)


def preview(icon):
    s = icon.size[0]
    m = int(round(s * (1 - 0.667) / 2))
    crop = icon.crop((m, m, s - m, s - m))
    canvas = Image.new("RGB", (1360, 680), (0, 0, 0))
    halves = [((238, 238, 238), 0), ((22, 22, 26), 680)]
    for bgc, x0 in halves:
        canvas.paste(Image.new("RGB", (680, 680), bgc), (x0, 0))
        for size, pos in ((512, (x0 + 40, 84)), (96, (x0 + 572, 292))):
            ss = size * 4
            mask = Image.new("L", (ss, ss), 0)
            from PIL import ImageDraw
            ImageDraw.Draw(mask).ellipse((0, 0, ss - 1, ss - 1), fill=255)
            mask = mask.resize((size, size), Image.LANCZOS)
            canvas.paste(crop.resize((size, size), Image.LANCZOS), pos, mask)
    canvas.save(os.path.join(OUT, "ice-preview.png"))


if __name__ == "__main__":
    main()
