import os
import sys
import time

import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage

W = 1024
SS = int(sys.argv[1]) if len(sys.argv) > 1 else 2
SEED = 67
OUT = os.path.dirname(os.path.abspath(__file__))
f32 = np.float32
T0 = time.time()


def log(msg):
    print(f"{time.time() - T0:6.1f}s {msg}", flush=True)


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


def ridged(p, octaves=3, s=0):
    acc = np.zeros(p.shape[:-1], f32)
    amp, tot = 1.0, 0.0
    q = p.astype(f32)
    for o in range(octaves):
        n = 1 - np.abs(vnoise(q, s + o * 23) * 2 - 1)
        acc += amp * n * n
        tot += amp
        q = (q @ ROT.T) * 2.1 + 1.7
        amp *= 0.5
    return acc / tot


def fbm2(x, y, octaves=4, s=0, z=0.37):
    return fbm(np.stack([x, y, np.full_like(x, z)], -1), octaves, s)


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
CA = np.array([-0.19, 0.05, 0.0], f32)
RA = np.array([0.56, 0.5, 0.5], f32)
CB = np.array([0.36, -0.06, 0.03], f32)
RB = np.array([0.42, 0.38, 0.4], f32)
TDIR = nrm(np.array([0.3, 0.9, 0.3], f32))
TDIR2 = nrm(np.array([-0.4, 0.8, 0.45], f32))

CUT_N, CUT_C, CUT_H = [], [], []
for c_, r_, n_ in ((CA, RA, 11), (CB, RB, 9)):
    for _ in range(n_):
        nv = nrm(rng.normal(0, 1, 3)).astype(f32)
        CUT_N.append(nv)
        CUT_C.append(c_)
        CUT_H.append(float(np.linalg.norm(nv * r_)) * rng.uniform(0.68, 0.88))
CUT_N, CUT_C, CUT_H = np.array(CUT_N, f32), np.array(CUT_C, f32), np.array(CUT_H, f32)


def base(p):
    w = np.stack([fbm(p * 0.9, 2, 61), fbm(p * 0.9 + 3, 2, 62), fbm(p * 0.9 + 6, 2, 63)], -1) - 0.5
    q = p + 0.2 * w
    lobes = []
    for c0, r0 in ((CA, RA), (CB, RB)):
        d = ellipsoid(q - c0, r0)
        for n_, c_, h_ in zip(CUT_N, CUT_C, CUT_H):
            if c_ is c0 or np.array_equal(c_, c0):
                d = smax(d, (q - c_) @ n_ - h_ + 0.04 * (fbm(q * 3.0 + h_ * 9, 2, 7) - 0.5), f32(0.015))
        lobes.append(d)
    d = smin(lobes[0], lobes[1], f32(0.06))
    d = d + 0.065 * (fbm(q * 1.5 + 2.0, 3, 1) - 0.5) + 0.03 * (fbm(q * 3.2 + 5.0, 3, 13) - 0.5)
    e = 0.5 * fbm(q * 0.95 + 7.0, 4, 3) + 0.5 * (0.5 + 0.3 * (q @ TDIR))
    lev = e / 0.11
    fr = lev - np.floor(lev)
    d = d + 0.075 * (np.floor(lev) + smooth(0.9, 1.0, fr) - 0.5 / 0.11)
    d = d + 0.035 * smooth(0.05, 0.0, np.abs(fbm(q * 2.4 + 2.0, 3, 5) - 0.5)) * smooth(0.4, 0.55, fbm(q * 1.2 + 3.0, 2, 6))
    d = d + 0.018 * (ridged(q * 3.4 + 1.0, 2, 15) - 0.5) + 0.014 * (ridged(q * 8.0 + 4.0, 2, 17) - 0.5)
    return d, q


def surface_points(centers, dirs):
    lo = np.zeros(len(dirs), f32)
    hi = np.full(len(dirs), 1.4, f32)
    for _ in range(20):
        mid = (lo + hi) / 2
        inside = base(centers + dirs * mid[:, None])[0] < 0
        lo = np.where(inside, mid, lo)
        hi = np.where(inside, hi, mid)
    return centers + dirs * lo[:, None]


def scatter(n, bias):
    lobes = np.where(rng.random(n) < bias, 0, 1)
    c = np.where(lobes[:, None] == 0, CA, CB).astype(f32)
    d = nrm(rng.normal(0, 1, (n, 3))).astype(f32)
    return c, d


pc, pd = scatter(4, 0.6)
PIT_R = rng.uniform(0.04, 0.08, 4).astype(f32)
PIT_C = (surface_points(pc, pd) + pd * PIT_R[:, None] * 0.85).astype(f32)


def boulders(p, d, cell, prob, rmax, s):
    g = p / cell
    i = np.floor(g).astype(np.int64)
    x, y, z = i[..., 0], i[..., 1], i[..., 2]
    on = hash3(x, y, z, s) < prob
    c = np.stack([hash3(x, y, z, s + 1), hash3(x, y, z, s + 2), hash3(x, y, z, s + 3)], -1) * 0.4 + 0.3
    r = (0.35 + 0.65 * hash3(x, y, z, s + 4) ** 2) * rmax
    lp = (g - i - c) * cell
    bd = np.linalg.norm(lp * np.array([1.0, 1.25, 0.9], f32), axis=-1) * (1 + 0.3 * (vnoise(p / cell * 3.0, s + 5) - 0.5)) - r * cell
    bd = np.maximum(bd, d - 0.9 * r * cell)
    return np.where(on, smin(d, bd, f32(cell * 0.05)), d)


def coarse(pw):
    p = pw @ BR
    d, q = base(p)
    for c, r in zip(PIT_C, PIT_R):
        d = smax(d, r - np.linalg.norm(p - c, axis=-1), f32(0.025))
    dens = smooth(0.4, 0.65, fbm(q * 2.0 + 11, 2, 71))
    d = boulders(p, d, 0.13, 0.12 + 0.3 * dens, 0.2, 300)
    return d, q, p


def fine(q, p, d):
    plains = smooth(0.5, 0.62, fbm(q * 1.9 + 4.0, 3, 81))
    rough = 1 - 0.85 * plains
    crack = smooth(0.016, 0.0, np.abs(fbm(q * 2.3 + 1.0, 3, 91) - 0.5)) * smooth(0.45, 0.6, fbm(q * 1.1, 2, 93))
    h2 = q @ TDIR2 * 18.0 + 5.0 * fbm(q * 2.4, 3, 95)
    ledge = smooth(0.85, 1.0, h2 - np.floor(h2)) * smooth(0.55, 0.68, fbm(q * 1.6 + 9, 3, 97))
    out = d + rough * (0.026 * (ridged(q * 12.0, 3, 101) - 0.5) + 0.008 * (fbm(q * 32.0, 2, 103) - 0.5)
                       + 0.007 * ledge) + rough * 0.005 * (ridged(q * 55.0, 2, 107) - 0.5) + 0.0025 * (vnoise(q * 140.0, 105) - 0.5) + 0.01 * crack
    out = boulders(p, out, 0.05, 0.08 + 0.25 * (1 - plains), 0.2, 400)
    return out, plains


def sdf_full(pw):
    d, q, p = coarse(pw)
    return fine(q, p, d)


BR = rotation(-1.2, 0.8, 0.2)
B = 0.95
G = 240


def grid_axis(n):
    return np.linspace(-B, B, n, dtype=f32)


def eval_grid(n, chunk=10):
    a = grid_axis(n)
    out = np.zeros((n, n, n), f32)
    for z0 in range(0, n, chunk):
        X, Y, Z = np.meshgrid(a, a, a[z0:z0 + chunk], indexing="ij")
        out[:, :, z0:z0 + chunk] = coarse(np.stack([X, Y, Z], -1))[0]
    return out


def sample(grid, p):
    n = grid.shape[0]
    c = (p + B) / (2 * B) * (n - 1)
    return ndimage.map_coordinates(grid, c.reshape(-1, 3).T, order=1, mode="nearest").reshape(p.shape[:-1])


L = nrm(np.array([-0.84, 0.48, 0.22], f32))
HW = 1.66
CX = CY = 0.0


def chunked(fn, P, n_out, size=200000):
    outs = [np.zeros(len(P), f32) for _ in range(n_out)]
    for i in range(0, len(P), size):
        r = fn(P[i:i + size])
        r = r if isinstance(r, tuple) else (r,)
        for o, v in zip(outs, r):
            o[i:i + size] = v
    return outs


def march(sd, px, py):
    cand = np.where(px * px + py * py < B * B * 0.98)[0]
    t = np.full(len(cand), f32(B))
    org = np.stack([px[cand], py[cand]], -1)
    hit = np.zeros(len(cand), bool)
    act = np.arange(len(cand))
    for _ in range(300):
        if act.size == 0:
            break
        P = np.concatenate([org[act], t[act, None]], -1)
        d = sample(sd, P)
        done = d < 0.0012
        hit[act[done]] = True
        t[act] -= np.where(done, 0, np.maximum(d * 0.75, 0.0015))
        act = act[~done & (t[act] > -B)]
    return cand, hit, org, t


def frame(sd):
    n = 384
    a = ((np.arange(n, dtype=f32) + 0.5) / n * 2 - 1) * B
    px, py = np.meshgrid(a, -a)
    px, py = px.ravel(), py.ravel()
    cand, hit, _, _ = march(sd, px, py)
    hx, hy = px[cand[hit]], py[cand[hit]]
    cx, cy = (hx.min() + hx.max()) / 2, (hy.min() + hy.max()) / 2
    rmax = np.sqrt((hx - cx) ** 2 + (hy - cy) ** 2).max()
    pts = np.stack([hx, hy], -1)
    cov = np.cov(pts.T)
    ev = np.sqrt(np.linalg.eigvalsh(cov))
    log(f"bbox {hx.max() - hx.min():.3f} x {hy.max() - hy.min():.3f}, pca aspect {ev[1] / ev[0]:.2f}, rmax {rmax:.3f}")
    return cx, cy, rmax / (0.27 * 2)


def render_body():
    global CX, CY, HW
    R = W * SS
    sd = eval_grid(G)
    log(f"grid {G}^3")
    CX, CY, HW = frame(sd)
    ys, xs = np.mgrid[0:R, 0:R].astype(f32)
    px = ((xs + 0.5) / R * 2 - 1) * HW + CX
    py = (1 - (ys + 0.5) / R * 2) * HW + CY
    px, py = px.ravel(), py.ravel()
    cand, hit, org, t = march(sd, px, py)
    idx = cand[hit]
    P = np.concatenate([org[hit], t[hit, None]], -1).astype(f32)
    log(f"march {len(idx)} hits")
    for _ in range(4):
        dd = chunked(lambda x: sdf_full(x)[0], P, 1)[0]
        P[:, 2] -= np.clip(dd, -0.02, 0.02) * 0.9
    e = f32(0.0022)
    grads = []
    for ax in range(3):
        off = np.zeros(3, f32)
        off[ax] = e
        a = chunked(lambda x: sdf_full(x)[0], P + off, 1)[0]
        b = chunked(lambda x: sdf_full(x)[0], P - off, 1)[0]
        grads.append(a - b)
    N = nrm(np.stack(grads, -1))
    _, plains = chunked(sdf_full, P, 2)
    log("normals")

    sh = np.ones(len(P), f32)
    ts = np.full(len(P), 0.03, f32)
    P0 = P + N * (np.clip(-sample(sd, P), 0, None) + 0.008)[:, None]
    for _ in range(90):
        d = sample(sd, P0 + L * ts[:, None])
        sh = np.minimum(sh, np.clip(24 * d / ts + 0.5, 0, 1))
        ts += np.clip(d * 0.8, 0.006, 0.08)
    tm = np.full(len(P), 0.004, f32)
    for _ in range(14):
        d = chunked(lambda x: sdf_full(x)[0], P + N * 0.002 + L * tm[:, None], 1)[0]
        sh = np.minimum(sh, np.clip(30 * d / tm + 0.5, 0, 1))
        tm += np.clip(d, 0.003, 0.012)
    sh = smooth(0.15, 0.85, sh)
    log("shadows")

    Pb = P @ BR
    mu0 = np.clip(N @ L, 0, 1)
    mu = np.clip(N[:, 2], 0, 1)
    ls = 2 * mu0 / (mu0 + mu + 0.06)
    refl = 0.7 * ls + 0.3 * mu0 * 1.5
    alb = 1 + 0.3 * (fbm(Pb * 4.0, 4, 111) - 0.5) + 0.16 * (fbm(Pb * 24.0, 3, 113) - 0.5) + 0.08 * plains
    rad = refl * alb * sh
    img = np.zeros(R * R, f32)
    img[idx] = rad
    cov = np.zeros(R * R, f32)
    cov[idx] = 1
    img = img.reshape(R, R)
    cov = cov.reshape(R, R)
    if SS > 1:
        img = img.reshape(W, SS, W, SS).mean((1, 3))
        cov = cov.reshape(W, SS, W, SS).mean((1, 3))
    return img, cov


def coma_layers(cov):
    ys, xs = np.mgrid[0:W, 0:W].astype(f32)
    px = ((xs + 0.5) / W * 2 - 1) * HW + CX
    py = (1 - (ys + 0.5) / W * 2) * HW + CY
    mask = cov > 0.5
    dist = ndimage.distance_transform_edt(~mask).astype(f32) * f32(2 * HW / W)
    my, mx = np.nonzero(mask)
    cx, cy = px[my, mx].mean(), py[my, mx].mean()
    dx, dy = px - cx, py - cy
    r = np.sqrt(dx * dx + dy * dy) + 1e-4
    s2 = nrm(np.array([L[0], L[1]], f32))
    sunc = (dx * s2[0] + dy * s2[1]) / r
    sunfac = 0.55 + 0.45 * smooth(-0.6, 1.0, sunc)

    theta = np.arctan2(dy, dx)
    lr = np.log(r + 0.2)
    stri = np.zeros_like(px)
    for k, amp, s in ((90, 0.5, 1), (190, 0.35, 2), (380, 0.25, 3)):
        ct, st = np.cos(theta) * k / (2 * np.pi), np.sin(theta) * k / (2 * np.pi)
        stri += amp * (fbm(np.stack([ct, st, lr * 1.2], -1), 2, 500 + s) - 0.5)
    stri = 1 + 1.3 * stri

    halo = 0.12 * np.exp(-dist / 0.018) + 0.09 / (1 + dist / 0.08) ** 1.5 + 0.07 / (1 + dist / 0.45) ** 1.3
    diffuse = halo * sunfac * (0.8 + 0.2 * stri)

    edge = mask & ~ndimage.binary_erosion(mask, iterations=2)
    ey, ex = np.nonzero(edge)
    bx, by = px[ey, ex], py[ey, ex]
    gy, gx = np.gradient(ndimage.gaussian_filter(mask.astype(f32), 6))
    snx, sny = -gx[ey, ex], gy[ey, ex]
    sl = np.hypot(snx, sny) + 1e-6
    snx, sny = snx / sl, sny / sl
    ang = np.arctan2(by - cy, bx - cx)
    jr = np.random.default_rng(SEED + 10)
    sun_a = np.arctan2(s2[1], s2[0])
    wt = (0.3 + np.clip(np.cos(ang - sun_a), 0, None)) ** 1.5
    wt /= wt.sum()
    jets = np.zeros_like(px)
    for j in range(30):
        k = jr.choice(len(bx), p=wt)
        rx_, ry_ = bx[k] - cx, by[k] - cy
        rl = np.hypot(rx_, ry_)
        dvx, dvy = rx_ / rl * 0.5 + snx[k] * 0.3 + s2[0] * 0.2, ry_ / rl * 0.5 + sny[k] * 0.3 + s2[1] * 0.2
        a0 = np.arctan2(dvy, dvx) + jr.normal(0, 0.1)
        bstr = jr.lognormal(0, 0.5)
        bw = jr.uniform(0.02, 0.07)
        for _ in range(int(jr.integers(5, 12))):
            off = jr.normal(0, bw)
            a = a0 + jr.normal(0, 0.05)
            jdx, jdy = np.cos(a), np.sin(a)
            sx = bx[k] - jdx * jr.uniform(0.03, 0.1) - jdy * off
            sy = by[k] - jdy * jr.uniform(0.03, 0.1) + jdx * off
            w0 = jr.uniform(0.012, 0.04)
            spread = jr.uniform(0.03, 0.08)
            strength = bstr * jr.lognormal(-0.3, 0.5) * 0.011
            lj = jr.uniform(0.8, 2.6)
            rx, ry = px - sx, py - sy
            s = rx * jdx + ry * jdy
            q = -rx * jdy + ry * jdx
            sp = np.clip(s, 0, None)
            w = w0 + spread * sp
            jets += strength * np.exp(-(q / w) ** 2) * (w0 / w) ** 0.3 * np.exp(-sp / lj) / (1 + sp / 0.4) * smooth(-0.01, 0.06, s)
    jets *= 0.75 + 0.5 * stri.clip(0, 2) * 0.5
    back = diffuse + jets
    front = 0.25 * halo * sunfac
    return back, front, dist, px, py


def stars(px, py):
    sr = np.random.default_rng(SEED + 20)
    img = np.zeros((W, W), f32)
    for _ in range(46):
        x, y = sr.integers(0, W, 2)
        img[y, x] += sr.pareto(2.2) * 0.12 + 0.05
    for _ in range(6):
        x, y = sr.integers(0, W, 2)
        img[y, x] += 0.5 + sr.random() * 0.6
    return ndimage.gaussian_filter(img, 0.55) * 4


def main():
    body, cov = render_body()
    back, front, dist, px, py = coma_layers(cov)
    log("coma")
    sky = 0.03
    expo = 0.95
    lit = 1 - np.exp(-body * expo * 1.9)
    bloom_src = np.clip(lit - 0.72, 0, None) * cov
    bloom = ndimage.gaussian_filter(bloom_src, 1.6) * 0.5 + ndimage.gaussian_filter(bloom_src, 7) * 0.35 + ndimage.gaussian_filter(bloom_src, 22) * 0.2
    bg = sky + back + stars(px, py)
    lin = bg * (1 - cov) + (lit + front * 0.6) * cov + bloom
    g = np.clip(lin, 0, None) ** (1 / 1.25)
    g = ndimage.gaussian_filter(g, 0.45)
    nr = np.random.default_rng(SEED + 30)
    n = nr.normal(0, 1, (W, W)).astype(f32)
    n = 0.75 * n + 0.6 * ndimage.gaussian_filter(n, 0.7)
    col = ndimage.gaussian_filter1d(nr.normal(0, 1, W).astype(f32), 0.6)[None, :]
    g = g + n * (0.011 + 0.018 * np.sqrt(np.clip(g, 0, 1))) + col * 0.003
    g = 0.035 + 0.95 * np.clip(g, 0, 1.02)
    glow = (1 - cov) * smooth(0.06, 0.3, g)
    tint = np.array([-0.048, 0.016, 0.002], f32)
    rgb = g[..., None] * (1 + tint * (0.35 + 0.65 * glow[..., None]) * (1 - cov[..., None] * 0.9))
    out = Image.fromarray((np.clip(rgb, 0, 1) * 255 + 0.5).astype(np.uint8))
    out.save(os.path.join(OUT, "rocky.png"))
    preview(out)
    log("done")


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
    canvas.save(os.path.join(OUT, "rocky-preview.png"))


if __name__ == "__main__":
    main()
