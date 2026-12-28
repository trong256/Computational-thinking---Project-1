"""Recompute the 42-route SHA-256 for the unblocked survey and print per-pair paths."""
import hashlib
import json
import sys
from pathlib import Path

sys.stdout.reconfigure(encoding="utf-8", errors="replace")

REPO = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(REPO / "src"))
sys.path.insert(0, str(REPO / "android" / "app" / "src" / "main" / "python"))

import campus_nav_android_bridge as bridge  # noqa: E402

DATA = str(REPO / "data" / "surveyed" / "campus.surveyed.json")
CONFIG = str(REPO / "data" / "surveyed" / "routing_config.surveyed.json")

bridge.clear_cache()
payload = json.loads(bridge.list_pois(DATA, CONFIG, "surveyed"))
poi_ids = [p["id"] for p in payload["pois"]]
print("POIs:", poi_ids)

# Same shape as the pre-fix baseline: two loops over engine.campus.poi_ids(),
# skip identical pairs, each element uses find_route(a, z).to_dict().
# The engine is the exact one the Android bridge loads.
engine = bridge._engine(DATA, CONFIG, "surveyed")
routes = []
for a in engine.campus.poi_ids():
    for z in engine.campus.poi_ids():
        if a == z:
            continue
        routes.append(engine.find_route(a, z).to_dict())

digest = hashlib.sha256(json.dumps(routes, sort_keys=True).encode()).hexdigest()
print("routes:", len(routes))
print("sha256:", digest)
print("baseline (before core fix): 2e5fe35347f8fc4480b96b454197501fd4ff16a92ed3d91c048d0be0a30b5d1d")
print()
ok = sum(1 for r in routes if r["ok"])
print("ok routes:", ok, "no_route:", len(routes) - ok)
print("sample N01->N10:", next(r["edge_ids"] for r in routes if r["origin_id"] == "N01" and r["destination_id"] == "N10"))
