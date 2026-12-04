"""Validates the procedurally generated models against real-world dimensions and sanity rules."""
import math
import os
import sys
import tempfile

import numpy as np
import pytest

sys.path.insert(0, os.path.dirname(__file__))
sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "tools"))
from objutil import OBJ_DIR, ROOT, bounds, load_json, load_obj  # noqa: E402

AIRCRAFT = {
    # name: (length, wingspan, height)
    "b29": (30.18, 43.05, 8.46),
    "b52h": (48.5, 56.4, 12.4),
}
BOMBS = {"little_boy": (3.0, 0.71), "fat_man": (3.25, 1.52), "tsar_bomba": (8.0, 2.1), "gbu_57_mop": (6.2, 0.8)}


@pytest.mark.parametrize("name", AIRCRAFT)
def test_aircraft_real_dimensions(name):
    length, span, height = AIRCRAFT[name]
    v, vt, vn, groups = load_obj(name)
    mn, mx = bounds(v, groups, list(groups))
    assert (mx[2] - mn[2]) == pytest.approx(length, rel=0.01)
    assert (mx[0] - mn[0]) == pytest.approx(span, rel=0.01)
    assert mx[1] == pytest.approx(height, rel=0.01)
    assert mn[1] == pytest.approx(0.0, abs=0.05), "wheels must touch the ground plane"


@pytest.mark.parametrize("name", list(AIRCRAFT) + list(BOMBS))
def test_obj_is_well_formed(name):
    v, vt, vn, groups = load_obj(name)
    assert np.isfinite(v).all() and np.isfinite(vt).all() and np.isfinite(vn).all()
    assert len(v) == len(vt) == len(vn)
    for g, faces in groups.items():
        assert faces, g
        for f in faces:
            assert all(0 <= i < len(v) for i in f)
    lens = np.linalg.norm(vn, axis=1)
    assert np.allclose(lens, 1.0, atol=0.01)
    assert vt[:, 0].min() >= -1e-6 and vt[:, 0].max() <= 1 + 1e-6
    assert vt[:, 1].min() >= -1e-6 and vt[:, 1].max() <= 1 + 1e-6


@pytest.mark.parametrize("name", list(BOMBS))
def test_bomb_dimensions(name):
    length, dia = BOMBS[name]
    v, vt, vn, groups = load_obj(name)
    names = [g for g in groups if g != "parachute"]
    mn, mx = bounds(v, groups, names)
    assert (mx[2] - mn[2]) == pytest.approx(length, rel=0.01)
    bmn, bmx = bounds(v, groups, ["body"])
    assert (bmx[0] - bmn[0]) == pytest.approx(dia, rel=0.02)
    assert ((mx + mn) / 2)[2] == pytest.approx(0.0, abs=0.01), "bombs are centred on their origin"


def test_bomb_json_matches_spec():
    meta = load_json("bombs")
    for name, (length, dia) in BOMBS.items():
        assert meta[name]["length"] == length and meta[name]["diameter"] == dia


def test_tsar_bomba_has_parachute():
    v, vt, vn, groups = load_obj("tsar_bomba")
    assert "parachute" in groups


@pytest.mark.parametrize("name", AIRCRAFT)
def test_winding_matches_normals(name):
    v, vt, vn, groups = load_obj(name)
    ok = total = 0
    for g, faces in groups.items():
        if g in ("bay_interior",):  # intentionally inside-out
            continue
        for a, b, c in faces:
            n = np.cross(v[b] - v[a], v[c] - v[a])
            if np.linalg.norm(n) < 1e-9:
                continue
            total += 1
            ok += float(np.dot(n, vn[a] + vn[b] + vn[c])) > 0
    assert ok / total > 0.97


@pytest.mark.parametrize("name", AIRCRAFT)
def test_metadata(name):
    meta = load_json(name)
    v, vt, vn, groups = load_obj(name)
    for part in meta["parts"]:
        assert part in groups, part
    for g in groups:
        assert g in meta["parts"], g
    bay = meta["bay"]
    assert bay["z1"] > bay["z0"] and bay["width"] > 1.5 and bay["bottom_y"] > 0
    assert len(meta["seats"]) == 2
    assert meta["flight"]["takeoff_speed"] > meta["flight"]["stall_speed"]
    assert meta["parts"]["door_l"]["type"] == "door" and meta["parts"]["door_r"]["type"] == "door"
    assert any(p["type"] == "prop" for p in meta["parts"].values()) == (name == "b29")


def rot_axis(point, pivot, axis, deg):
    axis = np.array(axis, float)
    axis /= np.linalg.norm(axis)
    a = math.radians(deg)
    p = np.array(point, float) - pivot
    return (p * math.cos(a) + np.cross(axis, p) * math.sin(a) + axis * np.dot(axis, p) * (1 - math.cos(a))
            + pivot)


@pytest.mark.parametrize("name", AIRCRAFT)
def test_gear_retracts_off_the_ground(name):
    meta = load_json(name)
    v, vt, vn, groups = load_obj(name)
    for gname, part in meta["parts"].items():
        if part["type"] != "gear":
            continue
        idx = sorted({i for f in groups[gname] for i in f})
        pts = v[idx]
        down = pts.min(axis=0)[1]
        assert down < 1.0, "%s must reach the ground when extended" % gname
        for p in pts:
            q = rot_axis(p, part["pivot"], part["axis"], part["angle"])
            assert q[1] > 1.2, "%s still touches the ground when retracted" % gname


@pytest.mark.parametrize("name", AIRCRAFT)
def test_doors_open_upwards(name):
    meta = load_json(name)
    v, vt, vn, groups = load_obj(name)
    for dn in ("door_l", "door_r"):
        part = meta["parts"][dn]
        idx = sorted({i for f in groups[dn] for i in f})
        before = v[idx][:, 1].mean()
        after = np.mean([rot_axis(p, part["pivot"], part["axis"], part["angle"])[1] for p in v[idx]])
        assert after > before


def test_textures_exist_and_sizes():
    from PIL import Image
    for name, size in (("b29", (2048, 1024)), ("b52h", (2048, 1024)), ("little_boy", (1024, 512)),
                       ("fat_man", (1024, 512)), ("tsar_bomba", (1024, 512)), ("gbu_57_mop", (1024, 512))):
        img = Image.open(os.path.join(ROOT, "textures", "entity", name + ".png"))
        assert img.size == size


def test_generator_is_deterministic():
    import gen_models
    with tempfile.TemporaryDirectory() as tmp:
        gen_models.generate(tmp)
        for f in os.listdir(os.path.join(tmp, "models", "obj")):
            a = open(os.path.join(tmp, "models", "obj", f)).read()
            b = open(os.path.join(OBJ_DIR, f)).read()
            assert a == b, f
