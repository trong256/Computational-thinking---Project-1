"""Update N07 connectivity per project-owner decision.

Adds four owner-confirmed directed edges:
  E21: N07 -> N10
  E22: N10 -> N07
  E23: N07 -> N13
  E24: N13 -> N07

Reclassifies the legacy Excel edges as rejected:
  E19: N08 -> N07 (owner: N07 must NOT connect to N08)
  E20: N09 -> N07 (owner: N07 must NOT connect to N09)

No distances, coordinates, or Excel/photo attributions are invented.
"""

from __future__ import annotations

import json
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[1]

ACTIVE_DATASETS = [
    "data/campus.surveyed.json",
    "data/surveyed/campus.surveyed.json",
]
DRAFT_DATASETS = [
    "data/campus.draft.json",
    "data/synthetic/campus.draft.json",
]

OWNER_DATE = "2026-11-26"

NEW_EDGES_ACTIVE = [
    {
        "id": "E21",
        "from_id": "N07",
        "to_id": "N10",
        "length_m": None,
        "action": "go_straight",
        "way_type": "open_yard",
        "landmarks": [
            {"type": "structural", "text_vi": "Từ bệ Cột cờ thẳng tới bồn cây Tòa B"}
        ],
        "accessibility_note": "Mặt sân thoáng phẳng, chưa đo đạc và chưa kiểm chứng độ an toàn thực địa.",
        "surveyed_at": OWNER_DATE,
        "routing_status": "NEEDS_SURVEY",
        "unit_cost": None,
        "metadata": {
            "branch_assignment": "B10 (Cột cờ -> Tòa B, owner-confirmed)",
            "photos_corroborating": [],
            "photo_keys_excel": [],
            "evidence_provenance": "project_owner_connectivity_confirmation_2026_11_26",
            "notes": "Owner-confirmed bidirectional connection N07<->N10. Not independently field-safety-verified.",
        },
    },
    {
        "id": "E22",
        "from_id": "N10",
        "to_id": "N07",
        "length_m": None,
        "action": "go_straight",
        "way_type": "open_yard",
        "landmarks": [
            {"type": "structural", "text_vi": "Từ bồn cây Tòa B thẳng tới bệ Cột cờ"}
        ],
        "accessibility_note": "Mặt sân thoáng phẳng, chưa đo đạc và chưa kiểm chứng độ an toàn thực địa.",
        "surveyed_at": OWNER_DATE,
        "routing_status": "NEEDS_SURVEY",
        "unit_cost": None,
        "metadata": {
            "branch_assignment": "B10 (Tòa B -> Cột cờ, owner-confirmed)",
            "photos_corroborating": [],
            "photo_keys_excel": [],
            "evidence_provenance": "project_owner_connectivity_confirmation_2026_11_26",
            "notes": "Owner-confirmed bidirectional connection N07<->N10. Not independently field-safety-verified.",
        },
    },
    {
        "id": "E23",
        "from_id": "N07",
        "to_id": "N13",
        "length_m": None,
        "action": "go_straight",
        "way_type": "open_yard",
        "landmarks": [
            {"type": "structural", "text_vi": "Từ bệ Cột cờ thẳng tới lối vào hành lang Tòa A"}
        ],
        "accessibility_note": "Mặt sân thoáng phẳng, chưa đo đạc và chưa kiểm chứng độ an toàn thực địa.",
        "surveyed_at": OWNER_DATE,
        "routing_status": "NEEDS_SURVEY",
        "unit_cost": None,
        "metadata": {
            "branch_assignment": "B10 (Cột cờ -> Tòa A, owner-confirmed)",
            "photos_corroborating": [],
            "photo_keys_excel": [],
            "evidence_provenance": "project_owner_connectivity_confirmation_2026_11_26",
            "notes": "Owner-confirmed bidirectional connection N07<->N13. Not independently field-safety-verified.",
        },
    },
    {
        "id": "E24",
        "from_id": "N13",
        "to_id": "N07",
        "length_m": None,
        "action": "go_straight",
        "way_type": "open_yard",
        "landmarks": [
            {"type": "structural", "text_vi": "Từ lối vào hành lang Tòa A thẳng tới bệ Cột cờ"}
        ],
        "accessibility_note": "Mặt sân thoáng phẳng, chưa đo đạc và chưa kiểm chứng độ an toàn thực địa.",
        "surveyed_at": OWNER_DATE,
        "routing_status": "NEEDS_SURVEY",
        "unit_cost": None,
        "metadata": {
            "branch_assignment": "B10 (Tòa A -> Cột cờ, owner-confirmed)",
            "photos_corroborating": [],
            "photo_keys_excel": [],
            "evidence_provenance": "project_owner_connectivity_confirmation_2026_11_26",
            "notes": "Owner-confirmed bidirectional connection N07<->N13. Not independently field-safety-verified.",
        },
    },
]

NEW_EDGES_DRAFT = [
    {
        "id": "E21",
        "from_id": "N07",
        "to_id": "N10",
        "length_m": None,
        "action": "go_straight",
        "way_type": "open_yard",
        "landmarks": [
            {"type": "structural", "text_vi": "Từ bệ Cột cờ thẳng tới bồn cây Tòa B"}
        ],
        "accessibility_note": "Mặt sân thoáng phẳng, chưa đo đạc và chưa kiểm chứng độ an toàn thực địa.",
        "surveyed_at": OWNER_DATE,
        "metadata": {
            "excel_row": None,
            "original_id": "OWNER_N07_N10",
            "photo_refs": [],
            "direction_semantics": "BIDIRECTIONAL (Owner-confirmed; reverse edge E22)",
            "evidence_provenance": "project_owner_connectivity_confirmation_2026_11_26",
            "status": "OWNER_CONFIRMED",
            "notes": "Owner-confirmed connection. Not independently field-safety-verified.",
        },
    },
    {
        "id": "E22",
        "from_id": "N10",
        "to_id": "N07",
        "length_m": None,
        "action": "go_straight",
        "way_type": "open_yard",
        "landmarks": [
            {"type": "structural", "text_vi": "Từ bồn cây Tòa B thẳng tới bệ Cột cờ"}
        ],
        "accessibility_note": "Mặt sân thoáng phẳng, chưa đo đạc và chưa kiểm chứng độ an toàn thực địa.",
        "surveyed_at": OWNER_DATE,
        "metadata": {
            "excel_row": None,
            "original_id": "OWNER_N10_N07",
            "photo_refs": [],
            "direction_semantics": "BIDIRECTIONAL (Owner-confirmed; reverse edge E21)",
            "evidence_provenance": "project_owner_connectivity_confirmation_2026_11_26",
            "status": "OWNER_CONFIRMED",
            "notes": "Owner-confirmed connection. Not independently field-safety-verified.",
        },
    },
    {
        "id": "E23",
        "from_id": "N07",
        "to_id": "N13",
        "length_m": None,
        "action": "go_straight",
        "way_type": "open_yard",
        "landmarks": [
            {"type": "structural", "text_vi": "Từ bệ Cột cờ thẳng tới lối vào hành lang Tòa A"}
        ],
        "accessibility_note": "Mặt sân thoáng phẳng, chưa đo đạc và chưa kiểm chứng độ an toàn thực địa.",
        "surveyed_at": OWNER_DATE,
        "metadata": {
            "excel_row": None,
            "original_id": "OWNER_N07_N13",
            "photo_refs": [],
            "direction_semantics": "BIDIRECTIONAL (Owner-confirmed; reverse edge E24)",
            "evidence_provenance": "project_owner_connectivity_confirmation_2026_11_26",
            "status": "OWNER_CONFIRMED",
            "notes": "Owner-confirmed connection. Not independently field-safety-verified.",
        },
    },
    {
        "id": "E24",
        "from_id": "N13",
        "to_id": "N07",
        "length_m": None,
        "action": "go_straight",
        "way_type": "open_yard",
        "landmarks": [
            {"type": "structural", "text_vi": "Từ lối vào hành lang Tòa A thẳng tới bệ Cột cờ"}
        ],
        "accessibility_note": "Mặt sân thoáng phẳng, chưa đo đạc và chưa kiểm chứng độ an toàn thực địa.",
        "surveyed_at": OWNER_DATE,
        "metadata": {
            "excel_row": None,
            "original_id": "OWNER_N13_N07",
            "photo_refs": [],
            "direction_semantics": "BIDIRECTIONAL (Owner-confirmed; reverse edge E23)",
            "evidence_provenance": "project_owner_connectivity_confirmation_2026_11_26",
            "status": "OWNER_CONFIRMED",
            "notes": "Owner-confirmed connection. Not independently field-safety-verified.",
        },
    },
]


def update_active(data: dict) -> dict:
    nodes = {n["id"]: n for n in data["nodes"]}
    edges = data["edges"]
    edge_ids = {e["id"] for e in edges}

    # Validate no collision with new IDs.
    for new in NEW_EDGES_ACTIVE:
        if new["id"] in edge_ids:
            raise RuntimeError(f"Edge {new['id']} already exists")

    # Add new edges.
    edges.extend(NEW_EDGES_ACTIVE)

    # Reclassify legacy N08/N09 -> N07 edges as REJECTED.
    for e in edges:
        if e["id"] == "E19":
            e["routing_status"] = "REJECTED"
            e["unit_cost"] = None
            meta = e.setdefault("metadata", {})
            meta["rejected_reason"] = (
                "Owner decision 2026-11-26: N07 must NOT connect to N08. "
                "Walking diagonally between N07 and N08 lacks a suitable support point for blind-user navigation."
            )
            meta["evidence_provenance"] = "project_owner_connectivity_confirmation_2026_11_26"
        elif e["id"] == "E20":
            e["routing_status"] = "REJECTED"
            e["unit_cost"] = None
            meta = e.setdefault("metadata", {})
            meta["rejected_reason"] = (
                "Owner decision 2026-11-26: N07 must NOT connect to N09. "
                "Walking diagonally between N07 and N09 lacks a suitable support point for blind-user navigation."
            )
            meta["evidence_provenance"] = "project_owner_connectivity_confirmation_2026_11_26"

    # Update N07 metadata.
    n07 = nodes["N07"]
    n07_meta = n07.setdefault("metadata", {})
    n07_meta["topological_role"] = (
        "Owner-confirmed connections to N10 and N13 (E21-E24, NEEDS_SURVEY). "
        "Legacy incoming paths from N08 and N09 (E19, E20) are REJECTED per owner decision."
    )
    n07_meta["correction_note"] = (
        "2026-11-26 owner confirmation: N07 connects bidirectionally to N10 and N13 only. "
        "N07-N08 and N07-N09 connections are excluded."
    )

    # Update branch summary.
    branch_summary = data.setdefault("metadata", {}).setdefault("branch_summary", {})
    needs = branch_summary.get("NEEDS_SURVEY_branches", [])
    needs = [s for s in needs if not s.startswith("B10")]
    needs.append(
        "B10 (Cột cờ: owner-confirmed N07<->N10 and N07<->N13, NEEDS_SURVEY pending field safety verification)"
    )
    branch_summary["NEEDS_SURVEY_branches"] = needs

    rejected = branch_summary.get("REJECTED_branches", [])
    rejected.append(
        "B10-legacy (N08->N07 and N09->N07 rejected per owner connectivity decision)"
    )
    branch_summary["REJECTED_branches"] = rejected

    # Dataset-level correction note.
    corrections = data.setdefault("metadata", {}).setdefault("user_confirmed_corrections", [])
    correction_text = (
        f"{OWNER_DATE}: Owner confirmed N07 (Cột cờ) connectivity: bidirectional "
        "connections to N10 and N13 only (E21-E24, NEEDS_SURVEY). Legacy Excel edges "
        "E19 (N08->N07) and E20 (N09->N07) are REJECTED because diagonal N07-N08/N09 "
        "paths lack suitable support points for blind-user navigation."
    )
    if correction_text not in corrections:
        corrections.append(correction_text)

    return data


def update_draft(data: dict) -> dict:
    nodes = {n["id"]: n for n in data["nodes"]}
    edges = data["edges"]
    edge_ids = {e["id"] for e in edges}

    for new in NEW_EDGES_DRAFT:
        if new["id"] in edge_ids:
            raise RuntimeError(f"Edge {new['id']} already exists")

    edges.extend(NEW_EDGES_DRAFT)

    for e in edges:
        if e["id"] == "E19":
            meta = e.setdefault("metadata", {})
            meta["status"] = "REJECTED"
            meta["rejected_reason"] = (
                "Owner decision 2026-11-26: N07 must NOT connect to N08. "
                "Walking diagonally between N07 and N08 lacks a suitable support point for blind-user navigation."
            )
            meta["evidence_provenance"] = "project_owner_connectivity_confirmation_2026_11_26"
        elif e["id"] == "E20":
            meta = e.setdefault("metadata", {})
            meta["status"] = "REJECTED"
            meta["rejected_reason"] = (
                "Owner decision 2026-11-26: N07 must NOT connect to N09. "
                "Walking diagonally between N07 and N09 lacks a suitable support point for blind-user navigation."
            )
            meta["evidence_provenance"] = "project_owner_connectivity_confirmation_2026_11_26"

    n07 = nodes["N07"]
    n07_meta = n07.setdefault("metadata", {})
    n07_meta["topological_role"] = (
        "Owner-confirmed connections to N10 and N13 (E21-E24, OWNER_CONFIRMED). "
        "Legacy incoming paths from N08 and N09 (E19, E20) are REJECTED per owner decision."
    )
    n07_meta["correction_note"] = (
        "2026-11-26 owner confirmation: N07 connects bidirectionally to N10 and N13 only. "
        "N07-N08 and N07-N09 connections are excluded."
    )

    summary = data.setdefault("metadata", {}).setdefault("summary_counts", {})
    summary["total_edges"] = summary.get("total_edges", 20) + 4
    summary["edges_with_missing_distance"] = summary.get("edges_with_missing_distance", 20) + 4
    summary["bidirectional_pairs"] = summary.get("bidirectional_pairs", 0) + 2
    sinks = summary.get("topological_sinks", [])
    if "N07" in sinks:
        sinks.remove("N07")
    summary["topological_sinks"] = sinks

    corrections = data.setdefault("metadata", {}).setdefault("user_confirmed_corrections", [])
    correction_text = (
        f"{OWNER_DATE}: Owner confirmed N07 (Cột cờ) connectivity: bidirectional "
        "connections to N10 and N13 only (E21-E24, OWNER_CONFIRMED). Legacy Excel edges "
        "E19 (N08->N07) and E20 (N09->N07) are REJECTED because diagonal N07-N08/N09 "
        "paths lack suitable support points for blind-user navigation."
    )
    if correction_text not in corrections:
        corrections.append(correction_text)

    return data


def main() -> None:
    for rel_path in ACTIVE_DATASETS + DRAFT_DATASETS:
        path = REPO_ROOT / rel_path
        print(f"Processing {path}")
        data = json.loads(path.read_text(encoding="utf-8"))
        if rel_path in ACTIVE_DATASETS:
            data = update_active(data)
        else:
            data = update_draft(data)
        path.write_text(
            json.dumps(data, ensure_ascii=False, indent=2) + "\n",
            encoding="utf-8",
        )
        print(f"  Wrote {len(data['nodes'])} nodes, {len(data['edges'])} edges.")


if __name__ == "__main__":
    main()
