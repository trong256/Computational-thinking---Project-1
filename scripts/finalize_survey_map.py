"""Finalize the survey-confirmed campus map.

Applies owner decisions from docs/SURVEY_TEAM_DECISION_REGISTER.md and
POST_SURVEY_TOPOLOGY_RECONCILIATION.md to the active surveyed datasets.

Key changes:
- Correct N17 identity: intermediate waypoint on left N06-N09 path, not GD1 entrance.
- Add N18 = actual Lecture Hall 1 entrance (owner-confirmed, PREVIEW_ONLY POI).
- Split left N06-N09 path: E18 (N06->N17) + E07 (N17->N09).
- Keep E08 as direct right N06-N09 path.
- Add E25 (N17->N18) horizontal branch.
- Promote N10, N14, N16 to POIs.
- Update landmarks, names, and guidance per owner answers.
- Preserve E17/E19/E20 REJECTED and E21-E24 NEEDS_SURVEY.
"""

from __future__ import annotations

import json
from collections import defaultdict
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[1]

ACTIVE_FILES = [
    REPO_ROOT / "data" / "campus.surveyed.json",
    REPO_ROOT / "data" / "surveyed" / "campus.surveyed.json",
]
DRAFT_FILES = [
    REPO_ROOT / "data" / "campus.draft.json",
    REPO_ROOT / "data" / "synthetic" / "campus.draft.json",
]

SURVEY_DATE = "2026-11-12"
OWNER_DATE = "2026-11-26"


def compute_topology_counts(nodes, edges):
    node_ids = {n["id"] for n in nodes}
    out_degree = defaultdict(int)
    in_degree = defaultdict(int)
    for e in edges:
        if e["from_id"] in node_ids and e["to_id"] in node_ids:
            out_degree[e["from_id"]] += 1
            in_degree[e["to_id"]] += 1
    sinks = sorted(nid for nid in node_ids if in_degree[nid] > 0 and out_degree[nid] == 0)
    sources = sorted(nid for nid in node_ids if in_degree[nid] == 0 and out_degree[nid] > 0)
    return sinks, sources


def update_active(data: dict) -> dict:
    nodes = {n["id"]: n for n in data["nodes"]}
    edges = {e["id"]: e for e in data["edges"]}

    # --- N08: remove flagpole reference ---
    n08 = nodes["N08"]
    n08["name_vi"] = "Góc bồn cây Tòa I bên tay trái"
    n08["aliases"] = [
        "góc bồn cây tòa i bên tay trái",
        "bồn cây tòa i",
        "ngã ba tòa i"
    ]
    n08["metadata"]["landmark_vi"] = "Góc bồn cây Tòa I bên tay trái, dọc theo dãy bồn cây dài bên Tòa I"
    n08["metadata"]["correction_note"] = (
        f"{OWNER_DATE}: Owner confirmed N08 is the left-side planter near Building I. "
        "Removed distant flagpole references from name and landmark."
    )

    # --- N03: remove temporary conference board cue ---
    n03 = nodes["N03"]
    n03["metadata"]["landmark_vi"] = "Mốc vỉa hè cổng phụ trái, ghế đá; bảng thông báo hội nghị không dùng làm mốc cố định"
    n03["metadata"]["correction_note"] = (
        f"{OWNER_DATE}: Left-side sidewalk is the cane landmark; conference notice board is temporary/unreliable."
    )

    # --- N05: right-side sidewalk cue ---
    n05 = nodes["N05"]
    n05["metadata"]["landmark_vi"] = "Vỉa hè cổng phụ phải, vỉa hè bên phải dùng gậy dò đường"
    n05["metadata"]["correction_note"] = (
        f"{OWNER_DATE}: Right-side sidewalk landmark, analogous to N03."
    )

    # --- N11 / N12: sharpen arrival cues ---
    nodes["N11"]["arrival_cue"] = "Cửa vào Tòa I, dãy ghế đá và hành lang Tòa I."
    nodes["N11"]["metadata"]["correction_note"] = f"{OWNER_DATE}: Owner confirmed N11 is the Building I entrance."
    nodes["N12"]["arrival_cue"] = "Cửa vào hành lang Tòa C, đối diện Tòa I; bậc thang Tòa C ở phía trước."
    nodes["N12"]["metadata"]["correction_note"] = f"{OWNER_DATE}: Owner confirmed N12 is the Hallway C entrance, opposite N11."

    # --- N13: bollard landmark ---
    n13 = nodes["N13"]
    n13["metadata"]["landmark_vi"] = (
        "Lối vào hành lang Tòa A. Hàng cột chắn inox bên phải N13, chạy thẳng xuống tầm N09, "
        "dùng làm mốc dò đường bằng gậy, không phải node độc lập."
    )
    n13["metadata"]["correction_note"] = (
        f"{OWNER_DATE}: Owner confirmed bollard row is a tactile landmark to the right of N13, not a separate node."
    )

    # --- N16: two-pillar landmark and POI ---
    n16 = nodes["N16"]
    n16["is_poi"] = True
    n16["orientation_anchor"] = (
        "Bạn đang đứng tại điểm giao Tòa C và Tòa F, trong hành lang Tòa F. "
        "Khi đi từ Tòa C, hai cột trụ bê tông nằm hai bên."
    )
    n16["arrival_cue"] = "Hai cột trụ bê tông hai bên hành lang, điểm giao Tòa C và Tòa F."
    n16["metadata"]["landmark_vi"] = "Điểm giao Tòa C và Tòa F; hai cột trụ bê tông hai bên khi đi từ Tòa C"
    n16["metadata"]["correction_note"] = f"{OWNER_DATE}: Owner confirmed N16 POI identity and two-pillar landmark."

    # --- N10: POI and physical approach ---
    n10 = nodes["N10"]
    n10["is_poi"] = True
    n10["orientation_anchor"] = (
        "Bạn đang đứng tại bồn cây trước Tòa B, quay mặt vào tường Tòa B. "
        "Chậu cây nằm ngay trước mặt, cần đi vòng qua chậu cây để tiến vào hành lang."
    )
    n10["arrival_cue"] = (
        "Bồn cây trước Tòa B, tường Tòa B phía sau. Đường lên hành lang Tòa B cao hơn mặt đường, "
        "hãy quay mặt vào tòa nhà khi bước lên."
    )
    n10["metadata"]["correction_note"] = (
        f"{OWNER_DATE}: Owner confirmed N10 is the planter immediately in front of Building B and a selectable POI."
    )

    # --- N14: POI ---
    n14 = nodes["N14"]
    n14["is_poi"] = True
    n14["orientation_anchor"] = (
        "Bạn đang đứng tại điểm giao Tòa B và Tòa F, trong hành lang Tòa F. "
        "Có thể đến đây bằng đường hành lang Tòa B thẳng hoặc đường ngoài rẽ trái vào hành lang."
    )
    n14["arrival_cue"] = "Điểm giao Tòa B và Tòa F trong hành lang, tường gạch và cột tròn."
    n14["metadata"]["correction_note"] = f"{OWNER_DATE}: Owner confirmed N14 POI identity."

    # --- N17: corrected identity (no longer POI, not GD1 entrance) ---
    n17 = nodes["N17"]
    n17["name_vi"] = "Khe giữa hai bồn cây Giảng đường 1 (nhánh trái)"
    n17["aliases"] = [
        "khe giữa hai bồn cây giảng đường 1",
        "nhánh trái giảng đường 1",
        "điểm rẽ ngang gd1"
    ]
    n17["is_poi"] = False
    n17["orientation_anchor"] = None
    n17["arrival_cue"] = None
    n17["status"] = "READY"
    n17["metadata"]["landmark_vi"] = (
        "Khe giữa hai đoạn bồn cây trên đường trái Giảng đường 1; "
        "từ đây nhánh ngang sang phải dẫn đến cửa Giảng đường 1."
    )
    n17["metadata"]["topological_role"] = (
        "Intermediate waypoint on the LEFT N06-N09 path; start of horizontal branch to N18 (actual GD1 entrance)."
    )
    n17["metadata"]["correction_note"] = (
        f"{OWNER_DATE}: Owner corrected N17 identity. N17 is an intermediate point on the LEFT parallel path "
        f"between N06 and N09, NOT the Lecture Hall 1 entrance. It is recognized by the gap separating two planter sections."
    )

    # --- Create N18 = actual Lecture Hall 1 entrance (or update if script is rerun) ---
    n18 = nodes.get("N18")
    if n18 is None:
        n18 = {
        "id": "N18",
        "name_vi": "Lối vào Giảng đường 1",
        "aliases": [
            "lối vào giảng đường 1",
            "cửa giảng đường 1",
            "gd1"
        ],
        "zone": "Khu vực Giảng đường 1",
        "is_poi": True,
        "orientation_anchor": (
            "Bạn đang đứng tại lối vào Giảng đường 1, quay mặt vào cửa chính của giảng đường."
        ),
        "arrival_cue": "Cửa chính Giảng đường 1 phía trước, tiếp cận thẳng từ lối rẽ ngang.",
        "surveyed_at": SURVEY_DATE,
        "status": "PREVIEW_ONLY",
        "metadata": {
            "excel_row": None,
            "category": "lối_vào",
            "landmark_vi": "Cửa chính Giảng đường 1, lối vào thẳng từ nhánh ngang N17",
            "photo_ref_excel": "8a.cạnh",
            "photo_file_disk": None,
            "status": "OWNER_CONFIRMED",
            "notes": (
                "Owner-confirmed actual Lecture Hall 1 entrance, reached from N17 horizontal branch. "
                "Not independently field-surveyed."
            ),
            "provenance": "project_owner_connectivity_confirmation_2026_11_26"
        }
    }
    if n18 not in data["nodes"]:
        data["nodes"].append(n18)
    nodes["N18"] = n18

    # --- Edge updates ---

    # E18 becomes left path first half (N06 -> N17)
    e18 = edges["E18"]
    e18["action"] = "go_straight"
    e18["way_type"] = "open_yard"
    e18["landmarks"] = [
        {
            "type": "structural",
            "text_vi": "Đi thẳng trên đường trái Giảng đường 1, bồn cây bên phải, đến khe giữa hai đoạn bồn cây (N17)"
        }
    ]
    e18["accessibility_note"] = "Đường sân ngoài bằng phẳng, bồn cây ở bên phải."
    e18["routing_status"] = "NEEDS_SURVEY"
    e18["unit_cost"] = None
    e18["metadata"]["photos_corroborating"] = ["Cạnh/7. Đường đi phải.HEIC"]
    e18["metadata"]["photo_keys_excel"] = ["7.cạnh"]
    e18["metadata"]["branch_assignment"] = "B04-left (N06 -> N17 on left GD1 path)"
    e18["metadata"]["correction_note"] = (
        f"{OWNER_DATE}: Reinterpreted as the first half of the LEFT N06-N09 path. "
        "Owner confirmed N17 lies on the left path, recognized by the gap between two planter sections."
    )

    # E07 becomes left path second half (N17 -> N09)
    e07 = edges["E07"]
    e07["from_id"] = "N17"
    e07["to_id"] = "N09"
    e07["action"] = "go_straight"
    e07["way_type"] = "open_yard"
    e07["landmarks"] = [
        {
            "type": "structural",
            "text_vi": "Tiếp tục đường trái Giảng đường 1 từ khe bồn cây, bồn cây bên phải, đến góc bồn cây bên tay phải (N09)"
        }
    ]
    e07["accessibility_note"] = "Đường sân ngoài bằng phẳng, bồn cây ở bên phải."
    e07["routing_status"] = "NEEDS_SURVEY"
    e07["unit_cost"] = None
    e07["metadata"]["photos_corroborating"] = ["Cạnh/7. Đường đi phải.HEIC"]
    e07["metadata"]["photo_keys_excel"] = ["7.cạnh"]
    e07["metadata"]["branch_assignment"] = "B04-left (N17 -> N09 on left GD1 path)"
    e07["metadata"]["correction_note"] = (
        f"{OWNER_DATE}: Reassigned from direct N06->N09 to the second half of the LEFT path (N17->N09). "
        "Left path must pass through N17 per owner correction."
    )

    # E08 remains right path direct (N06 -> N09) — preserve original READY status
    e08 = edges["E08"]
    e08["way_type"] = "sidewalk_curb"
    e08["landmarks"] = [
        {
            "type": "structural",
            "text_vi": "Đường phải Giảng đường 1, sát tường Giảng đường 1 bên phải, bồn cây bên trái"
        }
    ]
    e08["accessibility_note"] = "Vỉa hè nâng cao 15-20cm sát tường GD1, không có lối dốc hạ thấp."
    e08["routing_status"] = "READY"
    e08["unit_cost"] = 1.0
    e08["metadata"]["photos_corroborating"] = []
    e08["metadata"]["photo_keys_excel"] = ["8.cạnh"]
    e08["metadata"]["branch_assignment"] = "B04-right (N06 -> N09 direct on right GD1 sidewalk)"
    e08["metadata"]["correction_note"] = (
        f"{OWNER_DATE}: Confirmed as the direct RIGHT path N06->N09. Owner says 8.cạnh = RIGHT path. "
        "Original routing_status preserved as READY."
    )

    # E25 new: N17 -> N18 horizontal branch
    if "E25" not in edges:
        e25 = {
            "id": "E25",
            "from_id": "N17",
            "to_id": "N18",
            "length_m": None,
            "action": "go_straight",
            "way_type": "open_yard",
            "landmarks": [
                {
                    "type": "structural",
                    "text_vi": "Nhánh ngang từ khe bồn cây sang phải, không có bồn cây, đi thẳng đến cửa Giảng đường 1"
                }
            ],
            "accessibility_note": "Lối đi ngang phẳng, không có bồn cây, tiếp cận thẳng cửa Giảng đường 1.",
            "surveyed_at": SURVEY_DATE,
            "routing_status": "NEEDS_SURVEY",
            "unit_cost": None,
            "metadata": {
                "branch_assignment": "B04-branch (N17 -> N18 horizontal branch to GD1 entrance)",
                "photos_corroborating": [],
                "photo_keys_excel": ["8a.cạnh"],
                "evidence_provenance": "project_owner_connectivity_confirmation_2026_11_26",
                "notes": (
                    "Owner-confirmed horizontal branch from N17 (left path) toward the right path and the actual "
                    "Lecture Hall 1 entrance (N18). Not independently field-surveyed."
                )
            }
        }
        data["edges"].append(e25)
        edges["E25"] = e25

    # E10: bollard approach
    e10 = edges["E10"]
    e10["landmarks"] = [
        {
            "type": "structural",
            "text_vi": "Từ N09 rẽ phải về hàng cột chắn inox, đi thẳng đến cột chắn, sau đó rẽ phải giữ cột chắn bên phải để đến lối vào hành lang Tòa A"
        }
    ]
    e10["metadata"]["correction_note"] = (
        f"{OWNER_DATE}: Owner confirmed bollard-row approach to N13: right turn from N09 toward bollards, "
        "then right turn keeping bollards on the right."
    )

    # E11 / E12: N10 -> N14 alternatives
    e11 = edges["E11"]
    e11["landmarks"] = [
        {
            "type": "structural",
            "text_vi": "Đi thẳng qua hành lang Tòa B, tường bên trái và cột tròn"
        }
    ]
    e11["accessibility_note"] = (
        "Đi thẳng trong hành lang Tòa B. Chú ý bậc tam cấp cao ~15cm tại khúc rẽ ATM."
    )
    e11["metadata"]["correction_note"] = f"{OWNER_DATE}: Owner confirmed alternative A — direct passage through Building B hallway."

    e12 = edges["E12"]
    e12["action"] = "bear_left"
    e12["landmarks"] = [
        {
            "type": "structural",
            "text_vi": "Đi đường ngoài dọc hành lang Tòa B, gần Tòa B thì rẽ trái vào hành lang để đến N14"
        }
    ]
    e12["accessibility_note"] = (
        "Đường nhựa phẳng ngoài trờI chạy dọc Tòa B, sau đó rẽ trái vào hành lang để tránh bậc thềm trong nhà."
    )
    e12["metadata"]["correction_note"] = (
        f"{OWNER_DATE}: Owner confirmed alternative B — outside road alongside Hallway B, then turn LEFT into the hallway. "
        "Changed action from bear_right to bear_left."
    )

    # E13: turn right at N08
    e13 = edges["E13"]
    e13["landmarks"] = [
        {
            "type": "structural",
            "text_vi": "Tại N08 rẽ phải theo vỉa hè Tòa I, ghế đá bên trái, đi đến cửa Tòa I (N11)"
        }
    ]
    e13["metadata"]["correction_note"] = f"{OWNER_DATE}: Owner confirmed turn right at N08 to reach N11."

    # E09: minor update
    edges["E09"]["metadata"]["correction_note"] = (
        f"{OWNER_DATE}: Kept as NEEDS_SURVEY connector N08->N10 pending field verification."
    )

    # E17/E19/E20: ensure unchanged status
    edges["E17"]["routing_status"] = "REJECTED"
    edges["E17"]["unit_cost"] = None
    edges["E17"]["metadata"]["status_guard_note"] = (
        f"{OWNER_DATE}: Kept REJECTED. Owner noted two very high steps at N15, conflicting with earlier nine-step record; "
        "no authorization to enable routing for blind pedestrians."
    )
    edges["E19"]["routing_status"] = "REJECTED"
    edges["E19"]["unit_cost"] = None
    edges["E20"]["routing_status"] = "REJECTED"
    edges["E20"]["unit_cost"] = None

    # E21-E24: ensure NEEDS_SURVEY
    for eid in ["E21", "E22", "E23", "E24"]:
        edges[eid]["routing_status"] = "NEEDS_SURVEY"
        edges[eid]["unit_cost"] = None

    # --- Metadata updates ---
    corrections = data.setdefault("metadata", {}).setdefault("user_confirmed_corrections", [])
    n17_correction = (
        f"{OWNER_DATE}: Owner corrected N17 identity — it is an intermediate waypoint on the LEFT N06-N09 path, "
        "not the Lecture Hall 1 entrance. Added N18 as the actual Lecture Hall 1 entrance node (owner-confirmed, PREVIEW_ONLY). "
        "Split left path into E18 (N06->N17) and E07 (N17->N09); E08 remains the direct right path N06->N09; "
        "added E25 (N17->N18) horizontal branch. Promoted N10, N14, N16 to POIs."
    )
    if n17_correction not in corrections:
        corrections.append(n17_correction)

    branch_summary = data.setdefault("metadata", {}).setdefault("branch_summary", {})
    branch_summary["PREVIEW_ONLY_locations"] = [
        "N07 (Cột cờ)",
        "N18 (Lối vào Giảng đường 1 — owner-confirmed, not independently field-surveyed)"
    ]
    # Update branch names where N17 meaning changed
    needs = branch_summary.get("NEEDS_SURVEY_branches", [])
    needs = [s for s in needs if "GD1" not in s.lower() or "N18" in s]
    if "B04 (GD1: N06->N17->N09 left path, N06->N09 right path, N17->N18 branch to GD1 entrance, all NEEDS_SURVEY)" not in needs:
        needs.append("B04 (GD1: N06->N17->N09 left path, N06->N09 right path, N17->N18 branch to GD1 entrance, all NEEDS_SURVEY)")
    branch_summary["NEEDS_SURVEY_branches"] = needs

    return data


def update_draft(data: dict) -> dict:
    # Reuse the same node/edge transformations, then update draft-specific summary counts.
    data = update_active(data)

    summary = data.setdefault("metadata", {}).setdefault("summary_counts", {})
    summary["total_nodes"] = len(data["nodes"])
    summary["total_pois"] = sum(1 for n in data["nodes"] if n["is_poi"])
    summary["total_edges"] = len(data["edges"])
    summary["edges_with_distance"] = 0
    summary["edges_with_missing_distance"] = len(data["edges"])
    summary["bidirectional_pairs"] = 2  # N07<->N10 and N07<->N13
    summary["unidirectional_edges"] = len(data["edges"]) - 4
    sinks, sources = compute_topology_counts(data["nodes"], data["edges"])
    summary["topological_sinks"] = sinks
    summary["topological_sources"] = sources

    return data


def main() -> None:
    for path in ACTIVE_FILES + DRAFT_FILES:
        print(f"Processing {path}")
        data = json.loads(path.read_text(encoding="utf-8"))
        if path in ACTIVE_FILES:
            data = update_active(data)
        else:
            data = update_draft(data)
        path.write_text(
            json.dumps(data, ensure_ascii=False, indent=2) + "\n",
            encoding="utf-8",
        )
        print(f"  Wrote {len(data['nodes'])} nodes, {len(data['edges'])} edges, {sum(1 for n in data['nodes'] if n['is_poi'])} POIs.")


if __name__ == "__main__":
    main()
