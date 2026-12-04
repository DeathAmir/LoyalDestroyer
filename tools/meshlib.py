"""Tiny procedural mesh toolkit used to generate every 3D model of LoyalDestroyer.

Conventions (all models): 1 unit = 1 metre, +Y up, +Z = nose / forward, +X = port (left) side.
"""
import math
import numpy as np


class Region:
    """Normalised rectangle inside a texture atlas (origin top-left, v grows downwards)."""

    def __init__(self, x0, y0, x1, y1):
        self.x0, self.y0, self.x1, self.y1 = x0, y0, x1, y1

    def map(self, u, v):
        return (self.x0 + (self.x1 - self.x0) * u, self.y0 + (self.y1 - self.y0) * v)


class Surface:
    """Indexed triangle surface. `smooth` welds vertices by position when computing normals."""

    def __init__(self, smooth=True):
        self.v = []
        self.uv = []
        self.f = []
        self.smooth = smooth
        self.n = None

    # ---- construction -------------------------------------------------
    def grid(self, pts, uvs, skip=None, flip=False):
        pts = np.asarray(pts, dtype=float)
        uvs = np.asarray(uvs, dtype=float)
        rows, cols = pts.shape[0], pts.shape[1]
        base = len(self.v)
        for i in range(rows):
            for j in range(cols):
                self.v.append(pts[i, j])
                self.uv.append(uvs[i, j])
        for i in range(rows - 1):
            for j in range(cols - 1):
                if skip is not None and skip[i][j]:
                    continue
                a = base + i * cols + j
                b = base + i * cols + j + 1
                c = base + (i + 1) * cols + j
                d = base + (i + 1) * cols + j + 1
                if flip:
                    self.f.append((a, c, b))
                    self.f.append((b, c, d))
                else:
                    self.f.append((a, b, c))
                    self.f.append((b, d, c))
        return self

    def tri(self, p0, p1, p2, uv0, uv1, uv2):
        base = len(self.v)
        self.v += [np.asarray(p0, float), np.asarray(p1, float), np.asarray(p2, float)]
        self.uv += [uv0, uv1, uv2]
        self.f.append((base, base + 1, base + 2))
        return self

    def quad(self, p0, p1, p2, p3, uv0, uv1, uv2, uv3):
        self.tri(p0, p1, p2, uv0, uv1, uv2)
        self.tri(p0, p2, p3, uv0, uv2, uv3)
        return self

    # ---- transforms ---------------------------------------------------
    def transform(self, m):
        m = np.asarray(m, dtype=float)
        r, t = m[:3, :3], m[:3, 3]
        self.v = [r @ p + t for p in self.v]
        if np.linalg.det(r) < 0:
            self.f = [(a, c, b) for (a, b, c) in self.f]
        return self

    def flip(self):
        self.f = [(a, c, b) for (a, b, c) in self.f]
        return self

    def centroid(self):
        return np.mean(np.array(self.v), axis=0)

    def orient_away_from(self, point):
        """Flip faces if (on average) they point towards `point`."""
        v = np.array(self.v)
        score = 0.0
        for a, b, c in self.f:
            n = np.cross(v[b] - v[a], v[c] - v[a])
            cen = (v[a] + v[b] + v[c]) / 3.0
            score += float(np.dot(n, cen - np.asarray(point, float)))
        if score < 0:
            self.flip()
        return self

    def copy(self):
        s = Surface(self.smooth)
        s.v = [p.copy() for p in self.v]
        s.uv = list(self.uv)
        s.f = list(self.f)
        return s

    def _compact(self):
        used = sorted({i for f in self.f for i in f})
        remap = {old: new for new, old in enumerate(used)}
        self.v = [self.v[i] for i in used]
        self.uv = [self.uv[i] for i in used]
        self.f = [(remap[a], remap[b], remap[c]) for a, b, c in self.f]

    # ---- normals ------------------------------------------------------
    def finalize(self):
        if self.n is not None:
            return self
        self._compact()
        v = np.array(self.v)
        face_n = []
        for a, b, c in self.f:
            n = np.cross(v[b] - v[a], v[c] - v[a])
            face_n.append(n)
        if self.smooth:
            acc = {}
            for (a, b, c), n in zip(self.f, face_n):
                for idx in (a, b, c):
                    key = tuple(np.round(v[idx], 4))
                    acc[key] = acc.get(key, np.zeros(3)) + n
            normals = []
            for p in v:
                n = acc[tuple(np.round(p, 4))]
                ln = np.linalg.norm(n)
                normals.append(n / ln if ln > 1e-12 else np.array([0.0, 1.0, 0.0]))
            self.n = normals
        else:
            nv, nuv, nf, nn = [], [], [], []
            for (a, b, c), n in zip(self.f, face_n):
                ln = np.linalg.norm(n)
                n = n / ln if ln > 1e-12 else np.array([0.0, 1.0, 0.0])
                base = len(nv)
                nv += [v[a], v[b], v[c]]
                nuv += [self.uv[a], self.uv[b], self.uv[c]]
                nn += [n, n, n]
                nf.append((base, base + 1, base + 2))
            self.v, self.uv, self.f, self.n = nv, nuv, nf, nn
        return self


class Mesh:
    def __init__(self):
        self.groups = {}

    def add(self, name, *surfaces):
        for s in surfaces:
            if isinstance(s, (list, tuple)):
                self.add(name, *s)
            else:
                self.groups.setdefault(name, []).append(s)

    def bounds(self, names=None):
        pts = []
        for g, surfs in self.groups.items():
            if names is not None and g not in names:
                continue
            for s in surfs:
                pts.extend(s.v)
        a = np.array(pts)
        return a.min(axis=0), a.max(axis=0)

    def write_obj(self, path, header):
        lines = ["# " + header, "# generated by tools/generate_assets.py - do not edit by hand"]
        vo = 1
        for name, surfs in self.groups.items():
            vs, vts, vns, fs = [], [], [], []
            for s in surfs:
                s.finalize()
                base = len(vs)
                for p, uv, n in zip(s.v, s.uv, s.n):
                    vs.append("v %.5f %.5f %.5f" % (p[0], p[1], p[2]))
                    vts.append("vt %.5f %.5f" % (uv[0], 1.0 - uv[1]))
                    vns.append("vn %.4f %.4f %.4f" % (n[0], n[1], n[2]))
                for a, b, c in s.f:
                    ia, ib, ic = vo + base + a, vo + base + b, vo + base + c
                    fs.append("f %d/%d/%d %d/%d/%d %d/%d/%d" % (ia, ia, ia, ib, ib, ib, ic, ic, ic))
            lines.append("o " + name)
            lines += vs + vts + vns + fs
            vo += len(vs)
        with open(path, "w", newline="\n") as fh:
            fh.write("\n".join(lines) + "\n")


# ---------------------------------------------------------------- matrices
def mat_translate(x, y, z):
    m = np.eye(4)
    m[:3, 3] = (x, y, z)
    return m


def mat_scale(x, y, z):
    return np.diag([x, y, z, 1.0])


def mat_rot(axis, deg):
    axis = np.asarray(axis, float)
    axis = axis / np.linalg.norm(axis)
    a = math.radians(deg)
    c, s = math.cos(a), math.sin(a)
    x, y, z = axis
    r = np.array([
        [c + x * x * (1 - c), x * y * (1 - c) - z * s, x * z * (1 - c) + y * s],
        [y * x * (1 - c) + z * s, c + y * y * (1 - c), y * z * (1 - c) - x * s],
        [z * x * (1 - c) - y * s, z * y * (1 - c) + x * s, c + z * z * (1 - c)],
    ])
    m = np.eye(4)
    m[:3, :3] = r
    return m


def mat_mirror_x():
    return np.diag([-1.0, 1.0, 1.0, 1.0])


def mat_align_z(direction):
    """Rotation taking +Z onto `direction`."""
    d = np.asarray(direction, float)
    d = d / np.linalg.norm(d)
    z = np.array([0.0, 0.0, 1.0])
    c = float(np.dot(z, d))
    if c > 0.999999:
        return np.eye(4)
    if c < -0.999999:
        return mat_rot((1, 0, 0), 180)
    axis = np.cross(z, d)
    return mat_rot(axis, math.degrees(math.acos(c)))


# ---------------------------------------------------------------- curves
def smooth_profile(points, per_segment=6):
    """Monotone cubic (Fritsch-Carlson) interpolation of (z, r) control points."""
    pts = sorted(points)
    x = np.array([p[0] for p in pts], float)
    y = np.array([p[1] for p in pts], float)
    n = len(x)
    h = np.diff(x)
    d = np.diff(y) / h
    m = np.zeros(n)
    m[0], m[-1] = d[0], d[-1]
    for i in range(1, n - 1):
        m[i] = 0.0 if d[i - 1] * d[i] <= 0 else 2 * d[i - 1] * d[i] / (d[i - 1] + d[i])
    out = []
    for i in range(n - 1):
        for k in range(per_segment):
            t = k / per_segment
            h00 = 2 * t ** 3 - 3 * t ** 2 + 1
            h10 = t ** 3 - 2 * t ** 2 + t
            h01 = -2 * t ** 3 + 3 * t ** 2
            h11 = t ** 3 - t ** 2
            out.append((x[i] + t * h[i],
                        max(0.0, h00 * y[i] + h10 * h[i] * m[i] + h01 * y[i + 1] + h11 * h[i] * m[i + 1])))
    out.append((x[-1], y[-1]))
    return out


def ellipse_nose(z_base, z_tip, r, n=10, power=2.0):
    """Points of an ellipsoidal / ogive-ish cap from (z_base, r) to (z_tip, 0)."""
    out = []
    for k in range(n + 1):
        t = k / n
        out.append((z_base + (z_tip - z_base) * t, r * (1 - t ** power) ** (1.0 / power)))
    return out


# ---------------------------------------------------------------- primitives
def revolve(profile, region, segs=32, center=(0.0, 0.0), sx=1.0, sy=1.0, skip_fn=None,
            uv_len=None, uv_z0=None, smooth=True, closed_ends=False):
    """Surface of revolution around the Z axis. profile = [(z, r), ...] (increasing z for outward normals).
    UV: u along the axis, v around (v=0 is the bottom of the surface)."""
    prof = list(profile)
    rows = len(prof)
    z0, z1 = prof[0][0], prof[-1][0]
    span = (z1 - z0) if z1 != z0 else 1.0
    zo = z0 if uv_z0 is None else uv_z0
    pts = np.zeros((rows, segs + 1, 3))
    uvs = np.zeros((rows, segs + 1, 2))
    for i, (z, r) in enumerate(prof):
        for j in range(segs + 1):
            phi = -math.pi / 2 + 2 * math.pi * j / segs
            pts[i, j] = (center[0] + r * math.cos(phi) * sx, center[1] + r * math.sin(phi) * sy, z)
            uvs[i, j] = region.map((z - zo) / (span if uv_len is None else uv_len), j / segs)
    skip = None
    if skip_fn is not None:
        skip = [[skip_fn(0.5 * (prof[i][0] + prof[i + 1][0]), (j + 0.5) / segs) for j in range(segs)]
                for i in range(rows - 1)]
    return Surface(smooth).grid(pts, uvs, skip=skip, flip=False)


def disc(z, r, region, segs=24, facing=+1, center=(0.0, 0.0)):
    s = Surface(False)
    c = (center[0], center[1], z)
    for j in range(segs):
        p0 = -math.pi / 2 + 2 * math.pi * j / segs
        p1 = -math.pi / 2 + 2 * math.pi * (j + 1) / segs
        a = (center[0] + r * math.cos(p0), center[1] + r * math.sin(p0), z)
        b = (center[0] + r * math.cos(p1), center[1] + r * math.sin(p1), z)
        uvc = region.map(0.5, 0.5)
        uva = region.map(0.5 + 0.5 * math.cos(p0), 0.5 + 0.5 * math.sin(p0))
        uvb = region.map(0.5 + 0.5 * math.cos(p1), 0.5 + 0.5 * math.sin(p1))
        if facing > 0:
            s.tri(c, a, b, uvc, uva, uvb)
        else:
            s.tri(c, b, a, uvc, uvb, uva)
    return s


def cylinder(p0, p1, r0, r1, region, segs=16, caps=True, cap_region=None):
    p0 = np.asarray(p0, float)
    p1 = np.asarray(p1, float)
    d = p1 - p0
    length = float(np.linalg.norm(d))
    side = revolve([(0.0, r0), (length, r1)], region, segs=segs)
    out = [side]
    if caps:
        cr = cap_region or region
        if r0 > 0:
            out.append(disc(0.0, r0, cr, segs, facing=-1))
        if r1 > 0:
            out.append(disc(length, r1, cr, segs, facing=+1))
    m = mat_translate(*p0) @ mat_align_z(d)
    for s in out:
        s.transform(m)
    return out


def box(center, size, region, faces_uv=None):
    cx, cy, cz = center
    hx, hy, hz = size[0] / 2, size[1] / 2, size[2] / 2
    s = Surface(False)
    c = [(cx + sx * hx, cy + sy * hy, cz + sz * hz) for sx in (-1, 1) for sy in (-1, 1) for sz in (-1, 1)]

    def p(sx, sy, sz):
        return (cx + sx * hx, cy + sy * hy, cz + sz * hz)

    uv = [region.map(0, 0), region.map(1, 0), region.map(1, 1), region.map(0, 1)]
    # +X, -X, +Y, -Y, +Z, -Z (counter-clockwise seen from outside)
    s.quad(p(1, -1, -1), p(1, 1, -1), p(1, 1, 1), p(1, -1, 1), *uv)
    s.quad(p(-1, -1, 1), p(-1, 1, 1), p(-1, 1, -1), p(-1, -1, -1), *uv)
    s.quad(p(-1, 1, -1), p(-1, 1, 1), p(1, 1, 1), p(1, 1, -1), *uv)
    s.quad(p(-1, -1, 1), p(-1, -1, -1), p(1, -1, -1), p(1, -1, 1), *uv)
    s.quad(p(1, -1, 1), p(1, 1, 1), p(-1, 1, 1), p(-1, -1, 1), *uv)
    s.quad(p(-1, -1, -1), p(-1, 1, -1), p(1, 1, -1), p(1, -1, -1), *uv)
    return s


def sphere(center, r, region, segs=20, rings=12, sy=1.0):
    prof = []
    for i in range(rings + 1):
        a = math.pi * i / rings
        prof.append((-r * math.cos(a), r * math.sin(a)))
    s = revolve(prof, region, segs=segs)
    s.transform(mat_translate(*center))
    return s


# ---------------------------------------------------------------- wings
def airfoil_loop(n=10, thickness=0.12, camber=0.0):
    """Closed airfoil loop normalised to chord 1: list of (xc, y) from trailing edge (upper) round the leading edge."""
    xs = 0.5 * (1 - np.cos(np.linspace(0, math.pi, n)))
    yt = 5 * thickness * (0.2969 * np.sqrt(xs) - 0.1260 * xs - 0.3516 * xs ** 2 + 0.2843 * xs ** 3 - 0.1015 * xs ** 4)
    yc = camber * 4 * xs * (1 - xs)
    upper = [(xs[i], yc[i] + yt[i]) for i in range(n - 1, -1, -1)]  # TE -> LE
    lower = [(xs[i], yc[i] - yt[i]) for i in range(1, n)]            # LE -> TE
    loop = upper + lower
    loop.append(loop[0])
    return loop


def loft_wing(sections, region, n=10, mirror=False):
    """sections: dicts with x (span pos), y (centre height), z (leading edge z), chord, thick.
    Returns (skin surface, tip cap surface at the last section)."""
    loop = airfoil_loop(n, 0.12)
    rows = []
    uvs = []
    m = len(sections)
    for k, sec in enumerate(sections):
        pts = []
        uv_row = []
        loop_t = airfoil_loop(n, sec["thick"], sec.get("camber", 0.0))
        for idx, (xc, yy) in enumerate(loop_t):
            pts.append((sec["x"], sec["y"] + yy * sec["chord"], sec["z"] - xc * sec["chord"]))
            uv_row.append(region.map(idx / (len(loop_t) - 1), k / (m - 1)))
        rows.append(pts)
        uvs.append(uv_row)
    skin = Surface(True).grid(rows, uvs, flip=False)
    # tip cap (flat)
    cap = Surface(False)
    last = rows[-1]
    cen = np.mean(np.array(last), axis=0)
    ucen = region.map(0.5, 1.0)
    for i in range(len(last) - 1):
        cap.tri(cen, last[i + 1], last[i], ucen, region.map((i + 1) / (len(last) - 1), 1.0),
                region.map(i / (len(last) - 1), 1.0))
    return skin, cap


def mirrored(surfaces):
    out = []
    for s in surfaces:
        c = s.copy()
        c.transform(mat_mirror_x())
        out.append(c)
    return out


def lerp(a, b, t):
    return a + (b - a) * t
