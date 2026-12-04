import json, os
import numpy as np

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "loyaldestroyer")
OBJ_DIR = os.path.join(ROOT, "models", "obj")


def load_obj(name):
    """Returns {group: dict(v=Nx3, vt=Nx2, vn=Nx3, f=list of (i,j,k) 0-based global indices)}."""
    v, vt, vn, groups = [], [], [], {}
    cur = None
    with open(os.path.join(OBJ_DIR, name + ".obj")) as fh:
        for line in fh:
            p = line.split()
            if not p or p[0] == "#":
                continue
            if p[0] == "o":
                cur = groups.setdefault(p[1], [])
            elif p[0] == "v":
                v.append([float(x) for x in p[1:4]])
            elif p[0] == "vt":
                vt.append([float(x) for x in p[1:3]])
            elif p[0] == "vn":
                vn.append([float(x) for x in p[1:4]])
            elif p[0] == "f":
                cur.append(tuple(int(t.split("/")[0]) - 1 for t in p[1:4]))
    return np.array(v), np.array(vt), np.array(vn), groups


def load_json(name):
    with open(os.path.join(OBJ_DIR, name + ".json")) as fh:
        return json.load(fh)


def bounds(v, groups, names):
    idx = sorted({i for g in names for f in groups[g] for i in f})
    p = v[idx]
    return p.min(axis=0), p.max(axis=0)
