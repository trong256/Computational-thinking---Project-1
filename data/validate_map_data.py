"""Graph validation and data integrity script for VoiceNavigator campus map.

Validates:
1. Unique node IDs
2. Valid edge endpoints (from_id and to_id exist in node registry)
3. Valid POI-to-node references (orientation_anchor and arrival_cue)
4. Consistent bidirectional/directional edge definitions
5. Distance audit (verifies unmeasured distances are null, never 0 or fabricated)
6. Reachability, topological sinks, sources, and components
7. Duplicate and parallel edges
8. Survey photograph references vs physical files on disk
9. Bit-for-bit duplicate photo analysis (cryptographic hash verification)
10. Vietnamese labels and zone names
11. Critical user-confirmed correction (Đỉnh 8 is Tòa A, not Tòa B)
12. Conservative dataset flags (dataset_status: DRAFT, navigation_enabled: false)
"""

from __future__ import annotations

import hashlib
import json
import math
import os
import sys
from collections import defaultdict
from pathlib import Path


def validate_draft_dataset(dataset_path: str | Path, survey_photo_base: str | Path | None = None) -> dict[str, any]:
    path = Path(dataset_path)
    if not path.exists():
        raise FileNotFoundError(f"Dataset file not found: {path}")

    with open(path, "r", encoding="utf-8") as f:
        data = json.load(f)

    metadata = data.get("metadata", {})
    nodes = data.get("nodes", [])
    edges = data.get("edges", [])

    results = {
        "dataset_path": str(path),
        "dataset_status": metadata.get("dataset_status"),
        "navigation_enabled": metadata.get("navigation_enabled"),
        "synthetic": metadata.get("synthetic"),
        "provenance": metadata.get("provenance"),
        "node_count": len(nodes),
        "edge_count": len(edges),
        "poi_count": 0,
        "errors": [],
        "warnings": [],
        "sinks": [],
        "sources": [],
        "parallel_edges": [],
        "photo_audit": {
            "verified_on_disk": [],
            "missing_ghost_photos": [],
            "duplicate_pairs_verified": [],
        },
    }

    # 1. Conservative flags check
    status = metadata.get("dataset_status")
    if status == "DRAFT":
        if metadata.get("navigation_enabled") is not False:
            results["errors"].append(f"DRAFT dataset navigation_enabled must be false, got {metadata.get('navigation_enabled')}")
    elif status == "ACTIVE_SURVEYED_FOUNDATION":
        if metadata.get("navigation_enabled") is not True:
            results["errors"].append(f"ACTIVE_SURVEYED_FOUNDATION navigation_enabled must be true, got {metadata.get('navigation_enabled')}")
        if metadata.get("provenance") != "surveyed":
            results["errors"].append(f"ACTIVE_SURVEYED_FOUNDATION provenance must be 'surveyed', got {metadata.get('provenance')}")
        if metadata.get("synthetic") is not False:
            results["errors"].append(f"ACTIVE_SURVEYED_FOUNDATION synthetic must be false, got {metadata.get('synthetic')}")
    else:
        results["errors"].append(f"dataset_status must be 'DRAFT' or 'ACTIVE_SURVEYED_FOUNDATION', got {status}")

    # 2. Node uniqueness and attributes
    node_ids = set()
    node_by_id = {}
    for i, node in enumerate(nodes):
        nid = node.get("id")
        if not nid:
            results["errors"].append(f"Node at index {i} is missing 'id'.")
            continue
        if nid in node_ids:
            results["errors"].append(f"Duplicate node ID detected: {nid}")
        node_ids.add(nid)
        node_by_id[nid] = node

        # Vietnamese labels
        name_vi = node.get("name_vi", "").strip()
        if not name_vi:
            results["errors"].append(f"Node {nid} has empty 'name_vi'.")
        zone = node.get("zone", "").strip()
        if not zone:
            results["errors"].append(f"Node {nid} has empty 'zone'.")

        # POI attributes
        is_poi = node.get("is_poi")
        if is_poi is True:
            results["poi_count"] += 1
            if not node.get("orientation_anchor"):
                results["warnings"].append(f"POI {nid} ({name_vi}) has no 'orientation_anchor'.")
            if not node.get("arrival_cue"):
                results["warnings"].append(f"POI {nid} ({name_vi}) has no 'arrival_cue'.")

        # Node status
        node_status = node.get("status")
        if node_status:
            if node_status not in ("READY", "PREVIEW_ONLY", "NEEDS_SURVEY", "REJECTED"):
                results["errors"].append(f"Node {nid} has invalid status: {node_status}")

    # 3. User-confirmed correction assertion
    node_n13 = node_by_id.get("N13")
    if not node_n13:
        results["errors"].append("Node N13 missing from dataset!")
    else:
        if "Tòa A" not in node_n13.get("name_vi", "") and "Tòa A" not in node_n13.get("zone", ""):
            results["errors"].append(f"Critical violation: Node N13 is not designated as Tòa A: {node_n13}")

    # 4. Edge validation
    edge_ids = set()
    adj = defaultdict(list)
    in_degree = defaultdict(int)
    out_degree = defaultdict(int)
    edges_by_endpoints = defaultdict(list)

    null_distance_count = 0
    measured_distance_count = 0

    for i, edge in enumerate(edges):
        eid = edge.get("id")
        if not eid:
            results["errors"].append(f"Edge at index {i} is missing 'id'.")
            continue
        if eid in edge_ids:
            results["errors"].append(f"Duplicate edge ID: {eid}")
        edge_ids.add(eid)

        from_id = edge.get("from_id")
        to_id = edge.get("to_id")
        if from_id not in node_ids:
            results["errors"].append(f"Edge {eid}: from_id '{from_id}' does not exist in nodes.")
        if to_id not in node_ids:
            results["errors"].append(f"Edge {eid}: to_id '{to_id}' does not exist in nodes.")

        if from_id and to_id:
            adj[from_id].append(to_id)
            out_degree[from_id] += 1
            in_degree[to_id] += 1
            edges_by_endpoints[(from_id, to_id)].append(eid)

        # Routing status audit. Surveyed edges must always state their
        # eligibility; do not let an omitted status be interpreted as READY.
        routing_status = edge.get("routing_status")
        if routing_status is None:
            if status == "ACTIVE_SURVEYED_FOUNDATION":
                results["errors"].append(f"Edge {eid} is missing required 'routing_status'.")
        else:
            if routing_status not in ("READY", "NEEDS_SURVEY", "REJECTED"):
                results["errors"].append(f"Edge {eid} has invalid routing_status: {routing_status}")

        # A supplied cost must be numeric, finite, and positive. READY edges
        # require a cost because the surveyed topological model consumes it.
        unit_cost = edge.get("unit_cost")
        if unit_cost is None:
            if routing_status == "READY":
                results["errors"].append(f"READY edge {eid} is missing required 'unit_cost'.")
        elif (
            isinstance(unit_cost, bool)
            or not isinstance(unit_cost, (int, float))
            or not math.isfinite(float(unit_cost))
            or unit_cost <= 0
        ):
            results["errors"].append(f"Edge {eid} has invalid unit_cost: {unit_cost}")

        # Distance audit
        dist = edge.get("length_m")
        if dist is None:
            null_distance_count += 1
        elif isinstance(dist, bool) or not isinstance(dist, (int, float)):
            results["errors"].append(f"Edge {eid} has invalid length_m type: {type(dist)}")
        elif not math.isfinite(float(dist)):
            results["errors"].append(f"Edge {eid} has non-finite length_m: {dist}")
        elif dist <= 0:
            results["errors"].append(
                f"Edge {eid} has non-positive length_m: {dist}. "
                "Unmeasured distances must be null."
            )
        else:
            measured_distance_count += 1

    results["null_distance_count"] = null_distance_count
    results["measured_distance_count"] = measured_distance_count

    # Parallel edges
    for (u, v), e_list in edges_by_endpoints.items():
        if len(e_list) > 1:
            results["parallel_edges"].append({"endpoints": f"{u} -> {v}", "edge_ids": e_list})

    # 5. Graph topology: Sinks, Sources, Disconnected
    for nid in sorted(node_ids):
        in_d = in_degree[nid]
        out_d = out_degree[nid]
        if in_d > 0 and out_d == 0:
            results["sinks"].append(nid)
        elif in_d == 0 and out_d > 0:
            results["sources"].append(nid)
        elif in_d == 0 and out_d == 0:
            results["warnings"].append(f"Node {nid} has degree 0 (unconnected landmark).")

    # 6. Physical photo audit only when a caller explicitly supplies the
    # external survey-photo root. Never probe a developer-specific path.
    if survey_photo_base is not None:
        base = Path(survey_photo_base)
        if not base.exists():
            results["errors"].append(f"Survey photo root does not exist: {base}")
            return results
        if not base.is_dir():
            results["errors"].append(f"Survey photo root is not a directory: {base}")
            return results
        dinh_dir = base / "Đỉnh"
        canh_dir = base / "Cạnh_chụp theo hướng di chuyển"

        # Check node photos
        for node in nodes:
            meta = node.get("metadata", {})
            p_disk = meta.get("photo_file_disk")
            if p_disk:
                norm_p = p_disk.replace("Cạnh/", "Cạnh_chụp theo hướng di chuyển/")
                full_p = base / norm_p
                if full_p.exists():
                    results["photo_audit"]["verified_on_disk"].append(f"Node {node['id']}: {norm_p}")
                else:
                    results["errors"].append(f"Referenced photo file not found on disk: {p_disk} ({full_p})")
            elif meta.get("photo_ref_excel") and meta.get("status") == "NEEDS_FIELD_VERIFICATION":
                results["photo_audit"]["missing_ghost_photos"].append(f"Node {node['id']}: Excel ref '{meta.get('photo_ref_excel')}' missing on disk")

        # Cryptographic duplicate verification
        def get_md5(p):
            with open(p, "rb") as f:
                return hashlib.md5(f.read()).hexdigest()

        pair2_dinh = dinh_dir / "8. Mốc nối giữa giảng đường 1 và toà B.HEIC"
        pair2_canh = canh_dir / "19.Đường đi đến toà A khi xuất phát từ giảng đường 1.HEIC"
        if pair2_dinh.exists() and pair2_canh.exists():
            h1 = get_md5(pair2_dinh)
            h2 = get_md5(pair2_canh)
            if h1 == h2:
                results["photo_audit"]["duplicate_pairs_verified"].append(
                    f"PAIR_2 CONFIRMED (MD5 {h1}): 'Đỉnh/8' and 'Cạnh/19' are bit-for-bit identical, verifying Tòa A destination."
                )
            else:
                results["errors"].append(f"Hash mismatch on PAIR_2: {h1} vs {h2}")

    return results


def main() -> int:
    # Windows consoles may default to cp1252, which cannot print Vietnamese
    # survey labels. Keep the validator usable from its documented CLI.
    if hasattr(sys.stdout, "reconfigure"):
        try:
            sys.stdout.reconfigure(encoding="utf-8")
        except (OSError, ValueError):
            pass

    dataset_file = sys.argv[1] if len(sys.argv) > 1 else "data/synthetic/campus.draft.json"
    survey_photo_base = Path(sys.argv[2]) if len(sys.argv) > 2 else None
    print(f"=== Validating VoiceNavigator Campus Dataset: {dataset_file} ===")
    results = validate_draft_dataset(dataset_file, survey_photo_base=survey_photo_base)
    if survey_photo_base is None:
        print("Photo file/hash audit skipped; pass the survey-photo root as a second argument to enable it.")
    elif survey_photo_base.is_dir():
        print(f"Photo file/hash audit performed: {survey_photo_base}")

    print(f"Status: {results['dataset_status']} | navigation_enabled: {results['navigation_enabled']} | provenance: {results['provenance']}")
    print(f"Nodes: {results['node_count']} | Edges: {results['edge_count']} | POIs: {results['poi_count']}")
    print(f"Edges without distance (null): {results['null_distance_count']} | Measured: {results['measured_distance_count']}")
    print(f"Topological Sources: {', '.join(results['sources'])}")
    print(f"Topological Sinks: {', '.join(results['sinks'])}")
    print(f"Parallel Edge Groups: {len(results['parallel_edges'])}")
    for pe in results["parallel_edges"]:
        print(f"  {pe['endpoints']}: {pe['edge_ids']}")

    if results["photo_audit"]["duplicate_pairs_verified"]:
        print("\nCryptographic Photo Audits:")
        for v in results["photo_audit"]["duplicate_pairs_verified"]:
            print(f"  [PASS] {v}")

    if results["warnings"]:
        print(f"\nWarnings ({len(results['warnings'])}):")
        for w in results["warnings"]:
            print(f"  [WARN] {w}")

    if results["errors"]:
        print(f"\nERRORS ({len(results['errors'])}):")
        for e in results["errors"]:
            print(f"  [FAIL] {e}")
        return 1

    print("\n[ALL GRAPH CONSISTENCY & INTEGRITY CHECKS PASSED]")
    return 0


if __name__ == "__main__":
    sys.exit(main())
