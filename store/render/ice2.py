import os
import sys

import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage

VARIANT = sys.argv[1] if len(sys.argv) > 1 else "a"
W = int(sys.argv[2]) if len(sys.argv) > 2 else 1024
SEED = 7
OUT = os.path.dirname(os.path.abspath(__file__))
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


def smin(a, b, k):
    h = np.clip(0.5 + 0.5 * (b - a) / k, 0, 1)
    return b + (a - b) * h - k * h * (1 - h)


def smax(a, b, k):
    return -smin(-a, -b, k)


def ellipsoid(p, r):
    k0 = np.linalg.norm(p / r, axis=-1)
    k1 = np.linalg.norm(p / (r * r), axis=-1)
    return k0 * (k0 - 1) / np.maximum(k1, 1e-6)


rng = np.random.default_rng(SEED)
CA = np.array([-0.40, 0.02, 0.0], f32)
RA = np.array([0.68, 0.52, 0.55], f32)
CB = np.array([0.6, 0.12, 0.02], f32)
RB = np.array([0.45, 0.4, 0.42], f32)
TDIR = nrm(np.array([0.35, 0.9, 0.25], f32))


CUT_N = nrm(np.array([[0.2, 1.0, 0.3], [-0.5, -0.9, 0.4], [-1.0, 0.2, -0.5], [0.3, 0.5, 1.0],
                      [0.9, 0.6, -0.4], [0.7, -0.8, -0.3], [-0.3, 0.2, -1.0]], f32))
CUT_C = np.array([CA, CA, CA, CA, CB, CB, CB], f32)
CUT_H = np.array([0.36, 0.4, 0.5, 0.42, 0.3, 0.32, 0.33], f32)


def body0(p):
    q = p + 0.14 * (np.stack([fbm(p * 0.9, 2, 61), fbm(p * 0.9 + 3, 2, 62), fbm(p * 0.9 + 6, 2, 63)], -1) - 0.5)
    d = smin(ellipsoid(q - CA, RA), ellipsoid(q - CB, RB), f32(0.11))
    for n_, c_, h_ in zip(CUT_N, CUT_C, CUT_H):
        d = smax(d, (q - c_) @ n_ - h_, f32(0.14))
    d = d + 0.12 * (fbm(q * 1.6 + 2.0, 3, 1) - 0.5)
    return d


def surface_points(centers, dirs):
    lo = np.zeros(len(dirs), f32)
    hi = np.full(len(dirs), 2.0, f32)
    for _ in range(18):
        mid = (lo + hi) / 2
        inside = body0(centers + dirs * mid[:, None]) < 0
        lo = np.where(inside, mid, lo)
        hi = np.where(inside, hi, mid)
    return centers + dirs * lo[:, None]


def scatter(n, lobe_bias):
    lobes = np.where(rng.random(n) < lobe_bias, 0, 1)
    c = np.where(lobes[:, None] == 0, CA, CB).astype(f32)
    d = nrm(rng.normal(0, 1, (n, 3))).astype(f32)
    return c, d


pc, pd = scatter(15, 0.55)
PIT_R = rng.uniform(0.08, 0.2, 15).astype(f32)
PIT_C = (surface_points(pc, pd) + pd * PIT_R[:, None] * 0.62).astype(f32)

bc, bd = scatter(18, 0.5)
nb = 4
nd = nrm(np.stack([np.zeros(nb), rng.normal(0, 1, nb), rng.normal(0, 1, nb)], -1) + np.array([[0.15, 0, 0]])).astype(f32)
bc = np.concatenate([bc, np.tile(np.array([[0.12, 0.03, 0.02]], f32), (nb, 1))])
bd = np.concatenate([bd, nd])
BOUL_R = np.concatenate([rng.uniform(0.018, 0.04, 18), rng.uniform(0.018, 0.032, nb)]).astype(f32)
BOUL_C = (surface_points(bc, bd) + bd * BOUL_R[:, None] * -0.1).astype(f32)

BR = rotation(0.5, 0.25, 0.45)


def sdf(pw, detail=True):
    p = pw @ BR
    d = body0(p)
    h = p @ TDIR * 4.0 + 2.2 * fbm(p * 1.1, 2, 7)
    f = h - np.floor(h)
    prof = f - smooth(0.62, 1.0, f)
    mask = smooth(0.38, 0.55, fbm(p * 1.4 + 5, 2, 9))
    d = d + 0.09 * prof * mask
    for c, r in zip(PIT_C, PIT_R):
        d = smax(d, r - np.linalg.norm(p - c, axis=-1), f32(0.05))
    d = d + 0.055 * (fbm(p * 3.6, 3, 3) - 0.5)
    bn = 1 + 0.5 * (vnoise(p * 30.0, 13) - 0.5)
    for c, r in zip(BOUL_C, BOUL_R):
        d = smin(d, np.linalg.norm(p - c, axis=-1) - r * bn, f32(0.03))
    if detail:
        d = d + 0.016 * (fbm(p * 11.0, 3, 5) - 0.5) + 0.006 * vnoise(p * 34.0, 11) + 0.003 * vnoise(p * 80.0, 12)
    return d


B = 1.5
G = 150
G2 = 96


def grid_coords(n):
    a = np.linspace(-B, B, n, dtype=f32)
    return a


def eval_grid(fn, n, chunk=12):
    a = grid_coords(n)
    out = np.zeros((n, n, n), f32)
    for z0 in range(0, n, chunk):
        zs = a[z0:z0 + chunk]
        X, Y, Z = np.meshgrid(a, a, zs, indexing="ij")
        out[:, :, z0:z0 + chunk] = fn(np.stack([X, Y, Z], -1))
    return out


def sample(grid, p, order=1):
    n = grid.shape[0]
    c = (p + B) / (2 * B) * (n - 1)
    return ndimage.map_coordinates(grid, c.T.reshape(3, -1), order=order, mode="nearest").reshape(p.shape[:-1])


L = nrm(np.array([-0.75, 0.6, 0.12], f32))
LCOL = np.array([1.0, 0.95, 0.88], f32) * 3.2


def interior_fields(pw):
    p = pw @ BR
    cloud = smooth(0.52, 0.8, fbm(p * 1.7 + 4.0, 4, 41))
    veil = smooth(0.05, 0.0, np.abs(fbm(p * 1.05, 3, 77) - 0.5))
    veil2 = smooth(0.035, 0.0, np.abs(fbm(p * 2.1 + 9, 3, 79) - 0.5))
    h = p @ TDIR * 5.0 + 2.2 * fbm(p * 1.1, 2, 7)
    strata = smooth(0.9, 0.985, np.abs(np.sin(h * np.pi))) * smooth(0.35, 0.6, fbm(p * 2.2, 3, 59))
    sig_s = 0.25 + 9.0 * cloud + 14.0 * veil + 8.0 * veil2
    dust = 5.0 * strata
    return sig_s.astype(f32), dust.astype(f32)


def build_volume():
    sd = eval_grid(lambda q: sdf(q, False), G)
    s2 = eval_grid(lambda q: sdf(q, False), G2)
    sig, dust = [], []
    a = grid_coords(G2)
    sig = np.zeros((G2,) * 3, f32)
    dust = np.zeros((G2,) * 3, f32)
    for z0 in range(0, G2, 16):
        X, Y, Z = np.meshgrid(a, a, a[z0:z0 + 16], indexing="ij")
        s, dd = interior_fields(np.stack([X, Y, Z], -1))
        sig[:, :, z0:z0 + 16] = s
        dust[:, :, z0:z0 + 16] = dd
    inside = smooth(0.01, -0.02, s2)
    sig_a_mean = 0.6
    sig_t = (sig * 0.55 + dust + sig_a_mean) * inside
    X, Y, Z = np.meshgrid(a, a, a, indexing="ij")
    P = np.stack([X, Y, Z], -1).reshape(-1, 3)
    tau = np.zeros(len(P), f32)
    step = f32(0.035)
    for i in range(1, 70):
        tau += sample(sig_t, P + L * (step * i)) * step
    tau = tau.reshape((G2,) * 3)
    return sd, sig, dust, tau


def env(r, coma_tint):
    up = np.clip(r[..., 1:2], -1, 1)
    c = np.array([0.01, 0.012, 0.03], f32) + coma_tint * (0.55 + 0.25 * up)
    cosk = (r @ L)[..., None]
    c = c + smooth(0.96, 0.99, cosk) * np.array([9.0, 8.6, 8.0], f32)
    c = c + np.exp((cosk - 1) * 2.5) * np.array([0.5, 0.52, 0.55], f32)
    return c


def render(coma_tint, off=0.0):
    sd, sig, dust, tau = build_volume()
    cd = f32(8.0)
    S = f32(2.9)
    cam = np.array([0, 0, cd], f32)
    ys, xs = np.mgrid[0:W, 0:W].astype(f32)
    px = (xs + 0.5) / W * 2 - 1
    py = 1 - (ys + 0.5) / W * 2
    s2 = nrm(np.array([L[0], L[1]], f32))
    ox, oy = s2 * off - np.array([0.011, -0.024], f32) * f32(2.45 / 2.9)
    rd = nrm(np.stack([(px - ox) * S, (py - oy) * S, np.full_like(px, -cd)], -1)).reshape(-1, 3)
    n = rd.shape[0]
    pixang = f32(2 * S / cd / W)

    br = 1.45
    b = rd @ cam
    disc = b * b - (cam @ cam - br * br)
    t = np.where(disc > 0, -b - np.sqrt(np.maximum(disc, 0)), 1e9).astype(f32)
    tmax = -b + np.sqrt(np.maximum(disc, 0))
    hit = np.zeros(n, bool)
    mind = np.full(n, 1e9, f32)
    act = np.where(disc > 0)[0]
    for _ in range(200):
        if act.size == 0:
            break
        p = cam + rd[act] * t[act, None]
        d = sample(sd, p)
        mind[act] = np.minimum(mind[act], d / (t[act] * pixang))
        done = d < 0.0015
        hit[act[done]] = True
        t[act] += np.where(done, 0, np.maximum(d * 0.8, 0.002))
        act = act[~done & (t[act] < tmax[act])]

    idx = np.where(hit)[0]
    P = cam + rd[idx] * t[idx, None]
    for _ in range(5):
        P = P + rd[idx] * sdf(P)[:, None] * 0.9
    e = f32(0.0025)
    ex, ey, ez = (np.array(v, f32) * e for v in ([1, 0, 0], [0, 1, 0], [0, 0, 1]))
    N = nrm(np.stack([sdf(P + ex) - sdf(P - ex), sdf(P + ey) - sdf(P - ey), sdf(P + ez) - sdf(P - ez)], -1))
    Nc = nrm(np.stack([sdf(P + ex * 8, False) - sdf(P - ex * 8, False), sdf(P + ey * 8, False) - sdf(P - ey * 8, False),
                       sdf(P + ez * 8, False) - sdf(P - ez * 8, False)], -1))
    V = -rd[idx]
    Pb = P @ BR

    ao = np.ones(len(idx), f32)
    for i, hh in enumerate([0.04, 0.1, 0.2, 0.35, 0.55]):
        ao -= np.clip(hh - sample(sd, P + Nc * hh), 0, None) * (1.3 / (i + 1))
    ao = np.clip(ao, 0.15, 1)
    cav = np.clip(1 - (sdf(P + Nc * 0.06, False) / 0.06), 0, 1) * 0.4 + np.clip(1 - sample(sd, P + Nc * 0.18) / 0.18, 0, 1) * 1.2

    sh = np.ones(len(idx), f32)
    ts = np.full(len(idx), 0.03, f32)
    for _ in range(48):
        d = sample(sd, P + N * 0.01 + L * ts[:, None])
        sh = np.minimum(sh, np.clip(10 * d / ts, 0, 1))
        ts += np.clip(d, 0.02, 0.15)
    sh = smooth(0.0, 1.0, sh)

    ndl = (N @ L)
    cosv = np.clip((N * V).sum(-1), 0, 1)
    F = 0.02 + 0.98 * (1 - cosv) ** 5

    dustn = fbm(Pb * 2.0 + 1.0, 5, 33)
    crust = smooth(0.62, 0.74, 0.75 * dustn + 0.25 * fbm(Pb * 7.0, 3, 37) + 0.3 * cav + 0.5 * (1 - ao))
    crust = crust * (0.55 + 0.45 * smooth(0.3, 0.7, fbm(Pb * 10.0, 3, 35)))
    frostn = fbm(Pb * 3.2, 4, 21)
    frost = smooth(0.56, 0.7, frostn + 0.2 * np.clip(N @ L, 0, 1) - 0.1 * cav) * (1 - crust)
    frost = np.clip(frost, 0, 0.92)

    eta = 1 / 1.31
    k2 = 1 - eta * eta * (1 - cosv * cosv)
    rin = nrm(eta * rd[idx] + ((eta * cosv - np.sqrt(np.maximum(k2, 0)))[:, None]) * N)
    sig_a = np.array([2.6, 0.95, 0.3], f32)
    g = 0.4
    cth = rin @ L
    phase = 0.6 + 0.8 * (1 - g * g) / (1 + g * g - 2 * g * cth) ** 1.5 * 0.25
    Tr = np.ones((len(idx), 3), f32)
    Li = np.zeros((len(idx), 3), f32)
    q = P - N * 0.006
    alive = np.ones(len(idx), bool)
    ds = f32(0.028)
    amb = coma_tint * 0.9 + np.array([0.04, 0.08, 0.2], f32)
    for _ in range(50):
        d = sample(sd, q)
        alive &= d < 0.0
        if not alive.any():
            break
        a = alive.astype(f32)[:, None] * ds
        ss = sample(sig, q)[:, None]
        du = sample(dust, q)[:, None]
        ta = sample(tau, q)[:, None]
        lt = np.exp(-ta * 2.2) * np.exp(-sig_a * ta * 0.6)
        src = ss * phase[:, None] * lt * LCOL * 0.3 + ss * amb * 0.08 + du * lt * LCOL * np.array([0.05, 0.04, 0.03], f32)
        Li += Tr * src * a
        Tr *= np.exp(-(sig_a + ss * 0.55 + du) * a)
        q = q + rin * ds
    Li += Tr * (amb * 0.8 + np.array([0.02, 0.07, 0.22], f32))

    Hh = nrm(L + V)
    ndh = np.clip((N * Hh).sum(-1), 0, 1)
    Rv = nrm(rd[idx] - 2 * (rd[idx] * N).sum(-1, keepdims=True) * N)
    refl = env(Rv, coma_tint)
    lit = np.clip(ndl, 0, 1) * sh
    wrap = np.clip((ndl + 0.12) / 1.12, 0, 1) * (0.1 + 0.9 * sh)

    spec_ice = (ndh ** 600 * 40 + ndh ** 80 * 1.5) * sh
    ice = (1 - F)[:, None] * Li * (0.25 + 1.0 * wrap)[:, None] + F[:, None] * refl * 0.55 + (lit * 0.025)[:, None] * LCOL + spec_ice[:, None] * LCOL * 0.06
    frost_col = np.array([0.86, 0.91, 0.97], f32) * (wrap[:, None] * LCOL * 0.34 + amb * 0.22 * ao[:, None]) + Li * 0.07
    frost_col += (ndh ** 20 * 0.35 * sh)[:, None] * LCOL * 0.1
    dust_col = np.array([0.1, 0.085, 0.075], f32) * (lit[:, None] * LCOL * 0.7 + amb * 0.5 + 0.02)
    dust_col += (ndh ** 30 * sh * 0.25)[:, None] * LCOL * 0.04
    col = ice * (1 - frost[:, None]) + frost_col * frost[:, None]
    col = col * (1 - crust[:, None]) + dust_col * crust[:, None]
    col *= (0.45 + 0.55 * ao)[:, None]

    cell = np.floor(Pb * 140).astype(np.int64)
    hv = hash3(cell[:, 0], cell[:, 1], cell[:, 2], 999)
    glint = smooth(0.988, 1.0, hv) * ndh ** 10 * sh * (1 - crust)
    col += glint[:, None] * np.array([1.0, 1.0, 1.0], f32) * 9.0

    rim = (1 - cosv) ** 3 * (0.35 + 0.65 * np.clip(ndl + 0.4, 0, 1)) * (1 - crust)
    col += rim[:, None] * (coma_tint * 2.0 + 0.15)

    img = np.zeros((n, 3), f32)
    img[idx] = col
    hitm = hit.reshape(W, W)
    img = img.reshape(W, W, 3)
    _, (iy, ix) = ndimage.distance_transform_edt(~hitm, return_indices=True)
    img = img[iy, ix]
    cov = np.where(hit, 1.0, np.clip(0.5 - mind, 0, 1)).reshape(W, W).astype(f32)
    return img, cov, hitm, px.reshape(W, W), py.reshape(W, W)


VARIANTS = {
    "a": dict(bg_in=(0.014, 0.02, 0.052), bg_out=(0.003, 0.005, 0.016), tint=(0.05, 0.10, 0.14), off=0.05),
    "b": dict(bg_in=(0.016, 0.01, 0.04), bg_out=(0.004, 0.002, 0.012), tint=(0.04, 0.11, 0.10), off=0.07),
    "c": dict(bg_in=(0.01, 0.018, 0.045), bg_out=(0.002, 0.004, 0.014), tint=(0.05, 0.09, 0.14), off=0.08),
}


def coma_field(px, py, hitm):
    s2 = nrm(np.array([L[0], L[1]], f32))
    ys, xs = np.nonzero(hitm)
    cx, cy = px[ys, xs].mean(), py[ys, xs].mean()
    dx, dy = px - cx, py - cy
    u = -(dx * s2[0] + dy * s2[1])
    w = dx * -s2[1] + dy * s2[0]
    dist = ndimage.distance_transform_edt(~hitm) * (2.0 / W)
    ang = np.arctan2(w, -u)
    sunside = smooth(-0.3, 1.0, np.cos(ang))
    wx = fbm2(px * 3.0, py * 3.0, 4, 101) - 0.5
    wy = fbm2(px * 3.0 + 7, py * 3.0, 4, 103) - 0.5
    fil = smooth(0.25, 0.8, fbm2((u + wx * 0.3) * 2.2, (w + wy * 0.3) * 10.0 / (1 + 2.0 * np.clip(u, 0, None)), 5, 107))

    def envelope(R, back, shift, soft, rough):
        ue = u - shift
        ue = np.where(ue > 0, ue / (1 + back), ue)
        re = np.sqrt(ue * ue + w * w) + rough * (wx * 0.8 + wy * 0.5)
        return re, smooth(R + soft, R - soft, re)

    anti = smooth(-0.05, 0.5, u)
    streak = 0.75 + 0.6 * fil * anti + 0.15 * (1 - anti)

    def profile(core, mid, plat):
        return (core * np.exp(-dist / 0.05) + mid / (1 + dist / 0.045) + plat * (1 - 0.15 * anti)) * streak

    jets = np.zeros_like(px)
    for a0, jw, jb, jl, bend in ((-1.0, 0.012, 0.6, 0.13, 0.5), (-0.4, 0.02, 1.1, 0.24, -0.4), (0.1, 0.01, 0.8, 0.16, 0.6),
                                 (0.7, 0.016, 0.5, 0.11, -0.5), (-0.7, 0.008, 0.5, 0.09, 0.3)):
        dvec = np.array([-np.cos(a0), np.sin(a0)], f32)
        dvec = np.array([dvec[0] * -s2[0] + dvec[1] * -s2[1], dvec[0] * -s2[1] + dvec[1] * s2[0]], f32)
        k = np.argmax((px[ys, xs] - cx) * dvec[0] + (py[ys, xs] - cy) * dvec[1])
        src = np.array([px[ys[k], xs[k]], py[ys[k], xs[k]]], f32)
        src = src - dvec * 0.01
        jdir = nrm(dvec + np.array([s2[0], s2[1]], f32) * 0.5)
        jn = np.array([-jdir[1], jdir[0]], f32)
        rx, ry = px - src[0], py - src[1]
        al = rx * jdir[0] + ry * jdir[1]
        pp = rx * jn[0] + ry * jn[1] - bend * al * al
        alc = np.clip(al, 0, None)
        beam = np.exp(-(pp / (jw + 0.17 * alc)) ** 2) * np.exp(-alc / jl) * smooth(-0.01, 0.02, al) * jb
        beam *= 0.6 + 0.7 * smooth(0.3, 0.75, fbm2(alc * 10.0 + a0 * 3, pp * 6.0 + a0, 3, 117))
        jets += beam
    jets = jets * smooth(0.0, 0.01, dist)
    near = np.exp(-dist / 0.014) * (0.08 + 0.75 * sunside)
    white = np.array([0.9, 0.97, 1.0], f32)

    if VARIANT == "a":
        re, edge = envelope(0.42, 0.4, -0.04, 0.045, 0.035)
        dens = profile(0.55, 0.22, 0.07) * edge
        dens += np.exp(-np.clip(re - 0.42, 0, None) / 0.04) * (1 - edge) * 0.03
        dens += (near * 0.9 + jets * 0.6) * edge
        tcol = smooth(0.0, 0.42, re)[..., None]
        col = white + (np.array([0.3, 0.78, 1.0], f32) - white) * tcol
        return dens[..., None] * col
    if VARIANT == "b":
        re, edge = envelope(0.33, 0.35, -0.03, 0.03, 0.03)
        ro, edge_o = envelope(0.47, 0.7, -0.06, 0.05, 0.06)
        di = profile(0.5, 0.2, 0.06) * edge
        do = (0.035 + 0.05 * smooth(0.47, 0.25, ro)) * edge_o * (0.75 + 0.5 * fil)
        teal = np.array([0.38, 1.0, 0.7], f32)
        ci = white + (teal - white) * smooth(0.02, 0.22, re)[..., None]
        col = di[..., None] * ci + do[..., None] * np.array([0.35, 0.5, 1.0], f32)
        col += ((near * 0.9 + jets * 0.6) * edge)[..., None] * white
        return col
    re, edge = envelope(0.34, 0.35, -0.03, 0.03, 0.035)
    dens = profile(0.55, 0.22, 0.065) * edge + (near * 0.9 + jets * 0.6) * edge
    dens += np.exp(-np.clip(re - 0.34, 0, None) / 0.04) * (1 - edge) * 0.03
    uu = np.clip(u, 0, None)
    wc = w + 0.75 * uu * uu
    tw = 0.07 + 0.2 * uu
    tail = smooth(-0.1, 0.15, u) * np.exp(-(wc / tw) ** 2) * (0.42 * np.exp(-uu / 0.42) + 0.07 * smooth(0.85, 0.45, uu))
    tail *= 0.55 + 0.9 * smooth(0.3, 0.75, fbm2(uu * 2.0, wc * 22.0 / (1 + 2.5 * uu), 4, 131))
    tcol = smooth(0.0, 0.34, re)[..., None]
    col = (white + (np.array([0.32, 0.78, 1.0], f32) - white) * tcol) * dens[..., None]
    col += tail[..., None] * np.array([0.55, 0.85, 1.0], f32)
    return col


def main():
    v = VARIANTS[VARIANT]
    tint = np.array(v["tint"], f32)
    img_obj, cov, hitm, px, py = render(tint, v["off"])
    r = np.sqrt(px * px + py * py)
    bg_in = np.array(v["bg_in"], f32)
    bg_out = np.array(v["bg_out"], f32)
    bg = bg_in + (bg_out - bg_in) * smooth(0.0, 1.3, r)[..., None]
    star = vnoise(np.stack([px * 300, py * 300, np.zeros_like(px)], -1), 201)
    bg = bg + (smooth(0.985, 1.0, star) * smooth(0.45, 0.9, r))[..., None] * 0.2

    coma = coma_field(px, py, hitm)
    covc = cov[..., None]
    img = bg + coma
    img = img * (1 - covc) + (img_obj * 0.85 + coma * 0.04) * covc

    bright = np.clip(img - 1.5, 0, None)
    bloom = ndimage.gaussian_filter(bright, (W * 0.005, W * 0.005, 0)) * 0.45
    bloom += ndimage.gaussian_filter(bright, (W * 0.02, W * 0.02, 0)) * 0.3
    img = img + bloom
    img *= (1 - 0.3 * smooth(0.7, 1.45, r))[..., None]

    a, b2, c, d, e = 2.51, 0.03, 2.43, 0.59, 0.14
    x = img * 0.95
    tm = np.clip((x * (a * x + b2)) / (x * (c * x + d) + e), 0, 1)
    srgb = np.where(tm <= 0.0031308, tm * 12.92, 1.055 * np.power(tm, 1 / 2.4) - 0.055)
    grain = np.random.default_rng(SEED + 1).normal(0, 0.01, (W, W, 1)).astype(f32)
    srgb = np.clip(srgb + grain * (0.4 + 0.6 * (1 - srgb.mean(-1, keepdims=True))), 0, 1)
    out = Image.fromarray((srgb * 255 + 0.5).astype(np.uint8))
    out.save(os.path.join(OUT, f"ice-{VARIANT}.png"))
    preview(out)


def preview(icon):
    s = icon.size[0]
    m = int(round(s * (1 - 0.667) / 2))
    crop = icon.crop((m, m, s - m, s - m))
    canvas = Image.new("RGB", (1360, 680), (0, 0, 0))
    for bgc, x0 in (((238, 238, 238), 0), ((22, 22, 26), 680)):
        canvas.paste(Image.new("RGB", (680, 680), bgc), (x0, 0))
        for size, pos in ((512, (x0 + 40, 84)), (96, (x0 + 572, 292))):
            ss = size * 4
            mask = Image.new("L", (ss, ss), 0)
            ImageDraw.Draw(mask).ellipse((0, 0, ss - 1, ss - 1), fill=255)
            mask = mask.resize((size, size), Image.LANCZOS)
            canvas.paste(crop.resize((size, size), Image.LANCZOS), pos, mask)
    canvas.save(os.path.join(OUT, f"ice-{VARIANT}-preview.png"))


if __name__ == "__main__":
    main()
