"""Real-map check for the Bước trước → Báo đoạn bị chặn scenario (N01 → N10, block E05 at N04)."""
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

print("== 1. Original route N01 -> N10 ==")
original = json.loads(bridge.route(DATA, CONFIG, "N01", "N10", "surveyed"))
print("ok:", original["ok"], "status:", original["status"])
print("node_ids:", original["node_ids"])
print("edge_ids:", original["edge_ids"])
print("steps:")
for s in original["steps"]:
    print(f"  {s['step_number']}. [{s['edge_id'] or '-'}|{s['action']}] {s['instruction_vi']}")

print()
print("== 2. Block E05 at N04, completed [E01, E02] ==")
result = json.loads(bridge.reroute(DATA, CONFIG, "N04", "N10", "surveyed",
                                    json.dumps(["E01", "E02"]), json.dumps(["E05"])))
print("ok:", result["ok"], "status:", result["status"])
print("node_ids:", result["node_ids"])
print("edge_ids:", result["edge_ids"])
print("origin:", result.get("origin_id"), "destination:", result.get("destination_id"))
print("steps:")
for s in result["steps"]:
    print(f"  {s['step_number']}. [{s['edge_id'] or '-'}|{s['action']}] {s['instruction_vi']}")

print()
print("== 3. Block E05 at N04 but completed prefix ends at the wrong node ==")
try:
    bad = json.loads(bridge.reroute(DATA, CONFIG, "N04", "N10", "surveyed",
                                    json.dumps(["E01"]), json.dumps(["E05"])))
    print("unexpected ok:", bad.get("ok"), bad.get("status"))
except Exception as exc:  # bridge raises on graph integrity
    print("raised:", type(exc).__name__, exc)

print()
print("== 4. Graph sanity: edges out of N04 ==")
raw = json.loads(Path(DATA).read_text(encoding="utf-8"))
for e in raw["edges"]:
    if e["from_id"] == "N04":
        print(f"  {e['id']}: N04 -> {e['to_id']} status={e['routing_status']} "
              f"reverse_of={e.get('metadata', {}).get('reverse_of')}")
    if e["to_id"] == "N04":
        print(f"  {e['id']}: {e['from_id']} -> N04 status={e['routing_status']} "
              f"reverse_of={e.get('metadata', {}).get('reverse_of')}")
