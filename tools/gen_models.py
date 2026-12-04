"""Builds the OBJ models + JSON metadata for the B-29 "Enola Gay", the B-52H and the four bombs.

All dimensions are real-world metres (1 block = 1 m)."""
import json
import math
import os

import numpy as np

from meshlib import (Mesh, Region, Surface, box, cylinder, disc, ellipse_nose, loft_wing, mat_rot,
                     mat_translate, mirrored, revolve, smooth_profile, sphere)

# ----------------------------------------------------------------- texture atlas layout (shared with gen_textures)
AIRCRAFT_ATLAS = (2048, 1024)
FUS = Region(0.0, 0.0, 1.0, 0.5)
WING = Region(0.0, 0.5, 0.5, 0.75)
TAIL = Region(0.5, 0.5, 1.0, 0.75)
DARK = Region(0.0, 0.75, 0.25, 1.0)
GLASS = Region(0.25, 0.75, 0.5, 1.0)
ENGINE = Region(0.5, 0.75, 0.75, 1.0)
TIRE = Region(0.75, 0.75, 1.0, 1.0)

BOMB_ATLAS = (1024, 512)
BODY = Region(0.0, 0.0, 1.0, 0.75)
FIN = Region(0.0, 0.75, 0.6, 1.0)
CHUTE = Region(0.6, 0.75, 1.0, 1.0)


# ----------------------------------------------------------------- helpers
def r_at(dense, z):
    zs = [p[0] for p in dense]
    rs = [p[1] for p in dense]
    return float(np.interp(z, zs, rs))


def slice_profile(dense, z0, z1):
    out = [(z0, r_at(dense, z0))]
    out += [p for p in dense if z0 < p[0] < z1]
    out.append((z1, r_at(dense, z1)))
    return out


def bay_half_angle(r, w):
    return math.asin(min(1.0, w / max(r, 1e-6)))


def tire(center, radius, width, segs=16):
    cx, cy, cz = center
    return cylinder((cx - width / 2, cy, cz), (cx + width / 2, cy, cz), radius, radius, TIRE, segs=segs,
                    caps=True, cap_region=DARK)


def propeller(hub, blades=4, radius=2.53, chord=0.34):
    surfs = []
    for k in range(blades):
        b = box((0, 0, 0), (chord, radius - 0.3, 0.07), ENGINE)
        b.transform(mat_rot((0, 1, 0), 24))
        b.transform(mat_translate(0, 0.3 + (radius - 0.3) / 2, 0))
        b.transform(mat_rot((0, 0, 1), k * 360.0 / blades))
        b.transform(mat_translate(*hub))
        surfs.append(b)
    spinner = revolve([(0.0, 0.0), (0.18, 0.2), (0.45, 0.3), (0.7, 0.32)], DARK, segs=14)
    spinner.transform(mat_translate(hub[0], hub[1], hub[2] - 0.05))
    surfs.append(spinner)
    return surfs


def vertical_surface(sections, region, base_y, mirror=False):
    """Fin built like a wing then rotated so span becomes +Y. sections' x = height above base."""
    skin, cap = loft_wing(sections, region)
    out = []
    for s in (skin, cap):
        rot = np.array([[0, -1, 0, 0], [1, 0, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]], float)
        s.transform(rot)
        s.transform(mat_translate(0, base_y, 0))
        out.append(s)
    out[0].orient_away_from(out[0].centroid() + np.array([0, 0, 0]))
    return out


def wing_pair(sections, region):
    skin, cap = loft_wing(sections, region)
    centre = skin.centroid()
    inner = np.array([0.0, centre[1], centre[2]])
    skin.orient_away_from(inner * 0 + skin.centroid())
    cap.orient_away_from(skin.centroid())
    return [skin, cap] + mirrored([skin, cap])


def fix_closed(surfaces):
    for s in surfaces:
        s.orient_away_from(s.centroid())
    return surfaces


# =================================================================== B-29
def build_b29():
    L, z_tail, z_nose = 30.18, -17.18, 13.0
    y0 = 3.45
    mesh = Mesh()
    meta_parts = {}

    ctrl = [(-17.18, 0.05), (-16.9, 0.16), (-16.0, 0.27), (-14.0, 0.46), (-11.0, 0.74), (-8.0, 1.06),
            (-5.0, 1.36), (-2.0, 1.5), (5.0, 1.5), (7.5, 1.46), (9.5, 1.38), (10.8, 1.28), (11.9, 1.08),
            (12.6, 0.78), (13.0, 0.0)]
    dense = smooth_profile(ctrl, 6)
    bay = dict(z0=-6.2, z1=2.2, width=2.4, depth=2.4, gap=0.2)
    w = bay["width"] / 2

    def in_bay(z):
        return bay["z0"] <= z <= bay["z1"]

    def hav(z):
        return bay_half_angle(r_at(dense, z), w) / (2 * math.pi)

    def hole(z, v):
        return in_bay(z) and (v < hav(z) or v > 1 - hav(z))

    fus_prof = slice_profile(dense, z_tail, 10.2)
    mesh.add("fuselage", revolve(fus_prof, FUS, segs=32, center=(0, y0), skip_fn=hole, uv_len=L, uv_z0=z_tail))
    nose_prof = slice_profile(dense, 10.2, z_nose)
    mesh.add("nose_glass", revolve(nose_prof, GLASS, segs=32, center=(0, y0)))
    canopy = [(z, r * 1.006) for z, r in slice_profile(dense, 6.6, 10.2)]
    mesh.add("canopy_glass", revolve(canopy, GLASS, segs=32, center=(0, y0),
                                     skip_fn=lambda z, v: not (0.30 < v < 0.70)))

    # bay doors (portions of the hull that are cut out)
    zr = (bay["z0"], bay["z1"])
    door_prof = slice_profile(dense, zr[0], zr[1])
    d_port = revolve(door_prof, FUS, segs=32, center=(0, y0), uv_len=L, uv_z0=z_tail,
                     skip_fn=lambda z, v: not (v < hav(z)))
    d_star = revolve(door_prof, FUS, segs=32, center=(0, y0), uv_len=L, uv_z0=z_tail,
                     skip_fn=lambda z, v: not (v > 1 - hav(z)))
    rbar = r_at(dense, 0.5 * (zr[0] + zr[1]))
    hinge_y = y0 - math.sqrt(rbar ** 2 - w ** 2)
    mesh.add("door_l", d_port)
    mesh.add("door_r", d_star)
    meta_parts["door_l"] = dict(type="door", pivot=[w, hinge_y, 0.0], axis=[0, 0, 1], angle=-80.0)
    meta_parts["door_r"] = dict(type="door", pivot=[-w, hinge_y, 0.0], axis=[0, 0, 1], angle=80.0)

    inner = box((0, y0 - 0.35, 0.5 * (zr[0] + zr[1])), (2.5, 2.5, zr[1] - zr[0] + 0.1), DARK)
    inner.flip()
    mesh.add("bay_interior", inner)

    # wings
    half = 21.525

    def wchord(x):
        return 6.0 - 3.7 * (x - 1.2) / (half - 1.2)

    def wle(x):
        return 1.7 - 0.07 * (x - 1.2)

    def wy(x):
        return y0 - 0.1 + (x - 1.2) * 0.045

    xs = [1.2, 4.0, 6.4, 9.0, 12.4, 16.0, 19.0, half]
    secs = [dict(x=x, y=wy(x), z=wle(x), chord=wchord(x), thick=0.16 - 0.06 * (x - 1.2) / (half - 1.2)) for x in xs]
    mesh.add("wings", wing_pair(secs, WING))

    # tail
    fin_secs = []
    for k in range(6):
        t = k / 5.0
        fin_secs.append(dict(x=4.31 * t, y=0.0, z=-8.8 - 3.0 * t, chord=5.5 - 2.9 * t, thick=0.10))
    mesh.add("tail", vertical_surface(fin_secs, TAIL, y0 + 0.7))
    stab = [dict(x=1.0 + 4.85 * k / 4.0, y=y0 + 0.1 + 0.02 * k, z=-10.4 - 0.4 * k / 4.0,
                 chord=3.6 - 1.9 * k / 4.0, thick=0.10) for k in range(5)]
    mesh.add("tail", wing_pair(stab, TAIL))

    # engines
    for side, sx in (("l", 1), ("r", -1)):
        for idx, x in enumerate((6.4, 12.4)):
            front = wle(x) + 2.6
            rear = wle(x) - wchord(x) * 0.9
            cy = wy(x) - 0.55
            prof = smooth_profile([(rear, 0.25), (rear + 1.4, 0.72), (front - 4.4, 0.88), (front - 1.2, 0.9),
                                   (front - 0.05, 0.78)], 5)
            n = revolve(prof, ENGINE, segs=20, center=(sx * x, cy))
            ring = revolve([(front - 0.05, 0.78), (front, 0.55)], ENGINE, segs=20, center=(sx * x, cy))
            face = disc(front - 0.2, 0.55, DARK, 20, facing=+1, center=(sx * x, cy))
            mesh.add("nacelles", n, ring, face)
            name = "prop_%s%d" % (side, idx)
            hub = (sx * x, cy, front + 0.5)
            mesh.add(name, propeller(hub, 4, 2.53))
            meta_parts[name] = dict(type="prop", pivot=[hub[0], hub[1], hub[2]], axis=[0, 0, 1],
                                    dir=1.0 if (idx + (0 if sx > 0 else 1)) % 2 == 0 else -1.0)
            # main landing gear (one per inboard engine only)
            if idx == 0:
                gname = "gear_main_" + side
                top = (sx * x, cy - 0.35, wle(x) - 0.2)
                wheel_y = 0.725
                strut = cylinder(top, (top[0], wheel_y, top[2]), 0.11, 0.09, DARK, segs=10)
                fork = box((top[0], wheel_y + 0.05, top[2]), (1.2, 0.12, 0.14), DARK)
                mesh.add(gname, strut, fork)
                meta_parts[gname] = dict(type="gear", pivot=list(top), axis=[1, 0, 0], angle=90.0)
                for wi, off in enumerate((-0.32, 0.32)):
                    wn = "wheel_main_%s%d" % (side, wi)
                    mesh.add(wn, tire((top[0] + off, wheel_y, top[2]), 0.725, 0.5))
                    meta_parts[wn] = dict(type="wheel", parent=gname, pivot=[top[0] + off, wheel_y, top[2]],
                                          axis=[1, 0, 0])

    # nose gear
    ntop = (0.0, y0 - 1.25, 9.0)
    mesh.add("gear_nose", cylinder(ntop, (0, 0.5, 9.0), 0.1, 0.08, DARK, segs=10),
             box((0, 0.55, 9.0), (1.0, 0.1, 0.12), DARK))
    meta_parts["gear_nose"] = dict(type="gear", pivot=list(ntop), axis=[1, 0, 0], angle=90.0)
    for wi, off in enumerate((-0.28, 0.28)):
        wn = "wheel_nose%d" % wi
        mesh.add(wn, tire((off, 0.5, 9.0), 0.5, 0.36))
        meta_parts[wn] = dict(type="wheel", parent="gear_nose", pivot=[off, 0.5, 9.0], axis=[1, 0, 0])

    # gun turrets (remote controlled barbettes)
    turrets = []
    for (tx, ty, tz) in [(0, y0 + 1.42, 5.6), (0, y0 + 1.42, -7.0), (0, y0 - 1.38, 5.6), (0, y0 - 1.05, -9.8)]:
        turrets.append(sphere((tx, ty, tz), 0.34, DARK, segs=12, rings=8))
    turrets += cylinder((-0.1, y0 - 0.05, -16.7), (-0.1, y0 - 0.05, -17.18), 0.04, 0.04, DARK, 6)
    turrets += cylinder((0.1, y0 - 0.05, -16.7), (0.1, y0 - 0.05, -17.18), 0.04, 0.04, DARK, 6)
    mesh.add("turrets", turrets)

    # cockpit interior (first-person only)
    ci = [box((0, y0 + 0.15, 9.25), (1.9, 0.55, 0.45), DARK),
          box((0.5, y0 - 0.2, 7.7), (0.55, 0.12, 0.6), DARK), box((0.5, y0 + 0.15, 7.45), (0.55, 0.7, 0.1), DARK),
          box((-0.5, y0 - 0.2, 7.7), (0.55, 0.12, 0.6), DARK), box((-0.5, y0 + 0.15, 7.45), (0.55, 0.7, 0.1), DARK)]
    for sx in (1, -1):
        ci += cylinder((sx * 0.5, y0 + 0.05, 8.7), (sx * 0.5, y0 - 0.1, 9.05), 0.025, 0.025, DARK, 6)
        ci += cylinder((sx * 0.5, y0 - 0.1, 8.55), (sx * 0.5, y0 - 0.1, 8.7), 0.14, 0.14, DARK, 10)
    for sx in (1, -1):
        ci += cylinder((sx * 1.15, y0 + 0.2, 9.6), (sx * 0.15, y0 + 1.3, 8.0), 0.035, 0.035, DARK, 6)
        ci += cylinder((sx * 0.75, y0 + 0.3, 10.6), (sx * 0.1, y0 + 0.5, 10.1), 0.03, 0.03, DARK, 6)
    ci += cylinder((0, y0 + 1.35, 9.2), (0, y0 + 0.9, 10.2), 0.035, 0.035, DARK, 6)
    mesh.add("cockpit_interior", ci)
    meta_parts["cockpit_interior"] = dict(type="static", fpv_only=True)

    for g in ("nose_glass", "canopy_glass"):
        meta_parts[g] = dict(type="static", glass=True)

    meta = dict(
        id="b29", name='Boeing B-29 Superfortress "Enola Gay"', length=L, wingspan=2 * half, height=8.46,
        pivot_y=y0, hitbox=[7.0, 4.7], camera_distance=38.0,
        seats=[[0.5, y0 + 0.62, 7.6], [-0.5, y0 + 0.62, 7.6]],
        bay=dict(z0=bay["z0"], z1=bay["z1"], width=bay["width"], bottom_y=y0 - 1.46, depth=bay["depth"],
                 gap=bay["gap"], max_layers=2),
        flight=dict(max_speed=2.05, takeoff_speed=0.9, stall_speed=0.68, accel=0.012),
        hide_in_first_person=["fuselage"], parts=meta_parts,
    )
    for e in ("fuselage",):
        meta_parts[e] = dict(type="static")
    for g in ("wings", "tail", "nacelles", "turrets", "bay_interior"):
        meta_parts[g] = dict(type="static")
    return mesh, meta


# =================================================================== B-52H
def build_b52h():
    L, z_tail, z_nose = 48.5, -23.6, 24.9
    y0 = 4.0
    mesh = Mesh()
    meta_parts = {}

    ctrl = [(-23.6, 0.12), (-22.5, 0.55), (-19.5, 0.95), (-16.0, 1.3), (-12.0, 1.62), (-8.0, 1.75),
            (6.0, 1.75), (12.0, 1.72), (18.0, 1.55), (21.5, 1.25), (23.5, 0.8), (24.5, 0.35), (24.9, 0.0)]
    dense = smooth_profile(ctrl, 6)
    bay = dict(z0=-5.0, z1=4.2, width=2.4, depth=2.8, gap=0.2)
    w = bay["width"] / 2

    def in_bay(z):
        return bay["z0"] <= z <= bay["z1"]

    def hav(z):
        return bay_half_angle(r_at(dense, z), w) / (2 * math.pi)

    def hole(z, v):
        return in_bay(z) and (v < hav(z) or v > 1 - hav(z))

    mesh.add("fuselage", revolve(slice_profile(dense, z_tail, 17.3), FUS, segs=32, center=(0, y0), skip_fn=hole,
                                 uv_len=L, uv_z0=z_tail))
    mesh.add("nose_glass", revolve(slice_profile(dense, 17.3, z_nose), FUS, segs=32, center=(0, y0),
                                   uv_len=L, uv_z0=z_tail))
    canopy = [(z, r * 1.006) for z, r in slice_profile(dense, 17.6, 21.2)]
    mesh.add("canopy_glass", revolve(canopy, GLASS, segs=32, center=(0, y0),
                                     skip_fn=lambda z, v: not (0.32 < v < 0.68)))

    zr = (bay["z0"], bay["z1"])
    door_prof = slice_profile(dense, zr[0], zr[1])
    mesh.add("door_l", revolve(door_prof, FUS, segs=32, center=(0, y0), uv_len=L, uv_z0=z_tail,
                               skip_fn=lambda z, v: not (v < hav(z))))
    mesh.add("door_r", revolve(door_prof, FUS, segs=32, center=(0, y0), uv_len=L, uv_z0=z_tail,
                               skip_fn=lambda z, v: not (v > 1 - hav(z))))
    rbar = r_at(dense, 0.5 * (zr[0] + zr[1]))
    hinge_y = y0 - math.sqrt(rbar ** 2 - w ** 2)
    meta_parts["door_l"] = dict(type="door", pivot=[w, hinge_y, 0.0], axis=[0, 0, 1], angle=-80.0)
    meta_parts["door_r"] = dict(type="door", pivot=[-w, hinge_y, 0.0], axis=[0, 0, 1], angle=80.0)
    inner = box((0, y0 - 0.4, 0.5 * (zr[0] + zr[1])), (2.7, 3.0, zr[1] - zr[0] + 0.1), DARK)
    inner.flip()
    mesh.add("bay_interior", inner)

    half = 28.2

    def wle(x):
        return 6.2 - 0.70 * (x - 1.5)

    def wchord(x):
        return 11.2 - 8.6 * (x - 1.5) / (half - 1.5)

    def wy(x):
        return y0 + 1.05 - 2.2 * ((x - 1.5) / (half - 1.5)) ** 1.6

    xs = [1.5, 5.0, 9.0, 14.0, 19.0, 24.0, half]
    secs = [dict(x=x, y=wy(x), z=wle(x), chord=wchord(x), thick=0.13 - 0.04 * (x - 1.5) / (half - 1.5)) for x in xs]
    mesh.add("wings", wing_pair(secs, WING))

    fin = []
    for k in range(6):
        t = k / 5.0
        fin.append(dict(x=7.4 * t, y=0.0, z=-14.2 - 4.8 * t, chord=8.0 - 5.0 * t, thick=0.09))
    mesh.add("tail", vertical_surface(fin, TAIL, y0 + 1.0))
    stab = [dict(x=1.0 + 6.2 * k / 4.0, y=y0 + 0.25 + 0.05 * k, z=-17.5 - 3.4 * k / 4.0,
                 chord=5.6 - 3.4 * k / 4.0, thick=0.09) for k in range(5)]
    mesh.add("tail", wing_pair(stab, TAIL))

    # eight TF33 engines in four pods
    for sx in (1, -1):
        for px in (5.6, 12.0):
            for off in (-0.95, 0.95):
                x = px + off
                front = wle(px) + 1.6
                rear = front - 6.9
                cy = wy(px) - 1.35
                prof = smooth_profile([(rear, 0.28), (rear + 1.0, 0.62), (front - 3.0, 0.72), (front - 0.3, 0.72),
                                       (front, 0.6)], 5)
                n = revolve(prof, ENGINE, segs=18, center=(sx * x, cy))
                intake = disc(front - 0.25, 0.5, DARK, 18, facing=+1, center=(sx * x, cy))
                exhaust = disc(rear + 0.05, 0.25, DARK, 18, facing=-1, center=(sx * x, cy))
                mesh.add("nacelles", n, intake, exhaust)
            pylon = box((sx * px, wy(px) - 0.75, wle(px) - 2.5), (0.5, 0.9, 5.2), WING)
            mesh.add("nacelles", pylon)

    # tail gun + chin blister
    mesh.add("turrets", sphere((0, y0 - 0.2, -22.7), 0.4, DARK, 12, 8),
             cylinder((0, y0 - 0.2, -22.9), (0, y0 - 0.2, -23.6), 0.07, 0.07, DARK, 8),
             sphere((0, y0 - 1.5, 21.0), 0.55, GLASS, 12, 8))

    # landing gear: 2 tandem main trucks (twin struts each) + wing outriggers
    def strut_gear(name, x, z, top_y, wheel_r, twin=True, retract_axis=(1, 0, 0), width=0.42):
        top = (x, top_y, z)
        wy_c = wheel_r
        mesh.add(name, cylinder(top, (x, wy_c, z), 0.13, 0.1, DARK, segs=10),
                 box((x, wy_c + 0.05, z), (0.9 if twin else 0.2, 0.12, 0.14), DARK))
        meta_parts[name] = dict(type="gear", pivot=list(top), axis=list(retract_axis), angle=90.0)
        offs = (-0.28, 0.28) if twin else (0.0,)
        for wi, off in enumerate(offs):
            wn = "wheel_%s_%d" % (name[5:], wi)
            mesh.add(wn, tire((x + off, wy_c, z), wheel_r, width))
            meta_parts[wn] = dict(type="wheel", parent=name, pivot=[x + off, wy_c, z], axis=[1, 0, 0])

    for sx, s in ((1, "l"), (-1, "r")):
        strut_gear("gear_front_" + s, sx * 0.75, 9.0, y0 - 1.5, 0.62)
        strut_gear("gear_rear_" + s, sx * 0.75, -7.5, y0 - 1.5, 0.62)
        ox = sx * 24.0
        strut_gear("gear_out_" + s, ox, wle(24.0) - 2.4, wy(24.0) - 0.15, 0.42, twin=False, width=0.3)

    # cockpit interior
    ci = [box((0, y0 + 0.2, 20.4), (2.0, 0.55, 0.5), DARK),
          box((0.55, y0 - 0.1, 19.0), (0.6, 0.12, 0.6), DARK), box((0.55, y0 + 0.3, 18.75), (0.6, 0.8, 0.1), DARK),
          box((-0.55, y0 - 0.1, 19.0), (0.6, 0.12, 0.6), DARK), box((-0.55, y0 + 0.3, 18.75), (0.6, 0.8, 0.1), DARK)]
    for sx in (1, -1):
        ci += cylinder((sx * 0.55, y0 + 0.15, 19.9), (sx * 0.55, y0 - 0.05, 20.2), 0.03, 0.03, DARK, 6)
        ci += cylinder((sx * 1.3, y0 + 0.3, 20.8), (sx * 0.2, y0 + 1.35, 19.3), 0.04, 0.04, DARK, 6)
    mesh.add("cockpit_interior", ci)
    meta_parts["cockpit_interior"] = dict(type="static", fpv_only=True)

    for g in ("nose_glass", "canopy_glass"):
        meta_parts[g] = dict(type="static", glass=(g == "canopy_glass"))
    for g in ("fuselage", "wings", "tail", "nacelles", "turrets", "bay_interior"):
        meta_parts[g] = dict(type="static")

    meta = dict(
        id="b52h", name="Boeing B-52H Stratofortress", length=L, wingspan=2 * half, height=12.4,
        pivot_y=y0, hitbox=[9.0, 5.2], camera_distance=55.0,
        seats=[[0.55, y0 + 0.78, 19.1], [-0.55, y0 + 0.78, 19.1]],
        bay=dict(z0=bay["z0"], z1=bay["z1"], width=bay["width"], bottom_y=y0 - 1.7, depth=bay["depth"],
                 gap=bay["gap"], max_layers=3),
        flight=dict(max_speed=2.7, takeoff_speed=1.0, stall_speed=0.75, accel=0.014),
        hide_in_first_person=["fuselage"], parts=meta_parts,
    )
    return mesh, meta


# =================================================================== bombs
def fin_plate(angle, r0, r1, z0, z1, thick=0.03, region=FIN):
    b = box((0, (r0 + r1) / 2, (z0 + z1) / 2), (thick, r1 - r0, z1 - z0), region)
    b.transform(mat_rot((0, 0, 1), angle))
    return b


def box_tail(half, z0, z1, thick, strut_r0=0.2):
    """Four plates forming a square shroud + four radial struts (Little Boy / Fat Man tail assembly)."""
    surfs = []
    for k in range(4):
        b = box((0, half, (z0 + z1) / 2), (2 * half + thick, thick, z1 - z0), FIN)
        b.transform(mat_rot((0, 0, 1), 90.0 * k))
        surfs.append(b)
        s = box((0, (strut_r0 + half) / 2, (z0 + z1) / 2), (thick, half - strut_r0, (z1 - z0) * 0.6), FIN)
        s.transform(mat_rot((0, 0, 1), 90.0 * k + 45.0 if False else 90.0 * k))
        surfs.append(s)
    return surfs


def build_little_boy():
    m = Mesh()
    ctrl = [(-1.5, 0.22), (-1.2, 0.28), (-0.9, 0.355), (0.9, 0.355), (1.1, 0.34), (1.3, 0.26), (1.45, 0.12),
            (1.5, 0.0)]
    m.add("body", revolve(smooth_profile(ctrl, 6), BODY, segs=28))
    m.add("body", disc(-1.5, 0.22, FIN, 20, facing=-1))
    m.add("fins", box_tail(0.4, -1.5, -0.55, 0.03))
    return m


def build_fat_man():
    m = Mesh()
    ctrl = [(-0.95, 0.42), (-0.55, 0.62), (0.0, 0.76), (0.6, 0.76), (1.1, 0.66), (1.45, 0.38), (1.625, 0.0)]
    body = revolve(smooth_profile(ctrl, 8), BODY, segs=36)
    m.add("body", body)
    m.add("body", revolve([(-1.4, 0.38), (-0.95, 0.42)], BODY, segs=24), disc(-1.4, 0.38, FIN, 20, -1))
    m.add("fins", box_tail(0.62, -1.625, -0.85, 0.035, 0.35))
    return m


def build_tsar():
    m = Mesh()
    ctrl = [(-4.0, 0.5), (-3.8, 0.7), (-3.3, 0.95), (-2.5, 1.05), (0.0, 1.05), (1.8, 1.05), (2.7, 0.95),
            (3.4, 0.7), (3.85, 0.35), (4.0, 0.0)]
    m.add("body", revolve(smooth_profile(ctrl, 8), BODY, segs=40))
    m.add("body", disc(-4.0, 0.5, FIN, 24, -1))
    for k in range(4):
        m.add("fins", fin_plate(90.0 * k, 0.9, 1.7, -4.0, -2.5, 0.06))
    return m


def build_tsar_chute():
    cm = Mesh()
    r, z_rim, height = 22.0, -26.0, 11.0
    prof = []
    for k in range(13):
        t = (math.pi / 2) * k / 12.0
        prof.append((z_rim - height * math.cos(t), r * math.sin(t)))
    canopy = revolve(prof, CHUTE, segs=32)
    cm.add("parachute", canopy)
    for k in range(24):
        a = 2 * math.pi * k / 24.0
        top = (r * math.cos(a), r * math.sin(a), z_rim)
        bot = (0.9 * math.cos(a), 0.9 * math.sin(a), -4.05)
        # cylinder() works along +Z from p0; lines go from the bomb tail to the canopy rim
        cm.add("parachute", cylinder(bot, top, 0.035, 0.035, CHUTE, segs=4, caps=False))
    return cm


def build_gbu57():
    m = Mesh()
    ctrl = [(-3.1, 0.3), (-2.6, 0.37), (-2.2, 0.4), (1.2, 0.4), (2.0, 0.37), (2.6, 0.27), (3.0, 0.1), (3.1, 0.0)]
    m.add("body", revolve(smooth_profile(ctrl, 8), BODY, segs=32))
    m.add("body", disc(-3.1, 0.3, FIN, 20, -1))
    for k in range(4):
        m.add("fins", fin_plate(45.0 + 90.0 * k, 0.3, 0.95, -3.1, -2.2, 0.03))
    for z in (-0.8, 0.8):
        m.add("body", box((0, 0.43, z), (0.1, 0.07, 0.18), FIN))
    return m


BOMBS = {
    "little_boy": (build_little_boy, 3.0, 0.71),
    "fat_man": (build_fat_man, 3.25, 1.52),
    "tsar_bomba": (build_tsar, 8.0, 2.1),
    "gbu_57_mop": (build_gbu57, 6.2, 0.8),
}


def generate(out_dir):
    obj_dir = os.path.join(out_dir, "models", "obj")
    os.makedirs(obj_dir, exist_ok=True)
    for name, fn in (("b29", build_b29), ("b52h", build_b52h)):
        mesh, meta = fn()
        mesh.write_obj(os.path.join(obj_dir, name + ".obj"), meta["name"])
        with open(os.path.join(obj_dir, name + ".json"), "w", newline="\n") as fh:
            json.dump(meta, fh, indent=1)
            fh.write("\n")
    bomb_meta = {}
    for name, (fn, length, dia) in BOMBS.items():
        mesh = fn()
        if name == "tsar_bomba":
            for g, s in build_tsar_chute().groups.items():
                mesh.add(g, s)
        mesh.write_obj(os.path.join(obj_dir, name + ".obj"), name)
        bomb_meta[name] = dict(length=length, diameter=dia)
    with open(os.path.join(obj_dir, "bombs.json"), "w", newline="\n") as fh:
        json.dump(bomb_meta, fh, indent=1)
        fh.write("\n")


if __name__ == "__main__":
    generate(os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "loyaldestroyer"))
