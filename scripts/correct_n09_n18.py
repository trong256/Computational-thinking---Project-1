"""Correct N09 identity, remove artificial N18, and attach the field-route photo.

This script updates the active surveyed JSON datasets after the project owner
clarified that:
- N09 is the right-hand planter corner (Góc bồn cây bên tay phải).
- The duplicate Excel Nodes row 19 carrying ID N09 (Rìa vỉa hè giảng đường 1)
  is NOT a separate graph node.
- Its referenced photo (8.đỉnh / 8.đinh) documents the N09 -> N13 transition
  toward Hành lang A and should be attached to edge E10 as evidence.

The original Excel workbook and field photos are NOT modified.
"""

from __future__ import annotations

import json
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[1]

# Relative paths from repository root.
ACTIVE_DATASETS = [
    "data/campus.surveyed.json",
    "data/surveyed/campus.surveyed.json",
]
DRAFT_DATASETS = [
    "data/campus.draft.json",
    "data/synthetic/campus.draft.json",
]

PHOTO_PATH = "Đỉnh/8. Mốc nối giữa giảng đường 1 và toà B.HEIC"
PHOTO_KEY = "8.đỉnh"
PHOTO_DUPLICATE_NOTE = (
    "Byte-identical to Cạnh/19.Đường đi đến toà A khi xuất phát từ giảng đường 1.HEIC "
    "(MD5 6d4ec5c6b583041a8a2969220a520e82). Filename says 'toà B' but destination "
    "is user-confirmed as Tòa A."
)


def update_active(data: dict) -> dict:
    """Update ACTIVE_SURVEYED_FOUNDATION datasets."""
    nodes = data["nodes"]
    edges = data["edges"]

    # 1. Remove artificial N18.
    before = len(nodes)
    nodes = [n for n in nodes if n["id"] != "N18"]
    removed = before - len(nodes)
    if removed != 1:
        raise RuntimeError(f"Expected to remove exactly one N18 node, removed {removed}")
    data["nodes"] = nodes

    # 2. Update N09 identity.
    n09 = next(n for n in nodes if n["id"] == "N09")
    n09["name_vi"] = "Góc bồn cây bên tay phải"
    aliases = set(n09["aliases"])
    aliases.update({
        "bồn cây gd1 gần cột cờ",
        "ngã ba gd1 cột cờ",
        "góc bồn cây bên tay phải",
    })
    n09["aliases"] = sorted(aliases)

    # Replace collision_resolved note with correction note.
    meta = n09.setdefault("metadata", {})
    meta.pop("collision_resolved", None)
    meta["correction_note"] = (
        "Excel Nodes Row 13 N09 is the right-hand planter corner of Giảng đường 1. "
        "The duplicate Row 19 N09 (Rìa vỉa hè giảng đường 1 / 8.đinh) is not a "
        "separate node; its photo evidence is attached to edge E10 (N09->N13)."
    )

    # 3. Attach the route photo to edge E10.
    e10 = next(e for e in edges if e["id"] == "E10")
    e10_meta = e10.setdefault("metadata", {})
    e10_meta["photos_corroborating"] = [
        "Cạnh/19.Đường đi đến toà A khi xuất phát từ giảng đường 1.HEIC",
        PHOTO_PATH,
    ]
    e10_meta["photo_keys_excel"] = ["19.cạnh", PHOTO_KEY]
    e10_meta["correction_note"] = (
        "Duplicate Nodes Row 19 (N09 / Rìa vỉa hè giảng đường 1 / 8.đinh) was "
        "misinterpreted as a separate node N18. It actually documents the "
        "N09 -> N13 transition toward Hành lang A; the 8.đỉnh photo is attached "
        "here as additional edge evidence. " + PHOTO_DUPLICATE_NOTE
    )

    # 4. Record the correction at dataset level.
    corrections = data.setdefault("metadata", {}).setdefault("user_confirmed_corrections", [])
    correction_text = (
        "2026-11-26: N09 is confirmed as the right-hand planter corner "
        "(Góc bồn cây bên tay phải). The duplicate Excel Nodes Row 19 N09 "
        "(Rìa vỉa hè giảng đường 1) is not a separate node; artificial N18 is "
        "removed. Its photo (8.đỉnh / 8.đinh) is attached to edge E10 (N09_N13) "
        "as route evidence toward Hành lang A."
    )
    if correction_text not in corrections:
        corrections.append(correction_text)

    return data


def update_draft(data: dict) -> dict:
    """Update DRAFT surveyed datasets."""
    nodes = data["nodes"]
    edges = data["edges"]
    metadata = data["metadata"]

    # 1. Remove artificial N18.
    before = len(nodes)
    nodes = [n for n in nodes if n["id"] != "N18"]
    removed = before - len(nodes)
    if removed != 1:
        raise RuntimeError(f"Expected to remove exactly one N18 node, removed {removed}")
    data["nodes"] = nodes

    # 2. Update N09 identity.
    n09 = next(n for n in nodes if n["id"] == "N09")
    n09["name_vi"] = "Góc bồn cây bên tay phải"
    aliases = set(n09["aliases"])
    aliases.update({
        "bồn cây gd1 gần cột cờ",
        "ngã ba gd1 cột cờ",
        "góc bồn cây bên tay phải",
    })
    n09["aliases"] = sorted(aliases)

    meta = n09.setdefault("metadata", {})
    meta.pop("collision_resolved", None)
    meta["correction_note"] = (
        "Excel Nodes Row 13 N09 is the right-hand planter corner of Giảng đường 1. "
        "The duplicate Row 19 N09 (Rìa vỉa hè giảng đường 1 / 8.đinh) is not a "
        "separate node; its photo evidence is attached to edge E10 (N09->N13)."
    )

    # 3. Attach the route photo to edge E10.
    e10 = next(e for e in edges if e["id"] == "E10")
    e10_meta = e10.setdefault("metadata", {})
    photo_refs = set(e10_meta.get("photo_refs", []))
    photo_refs.add(PHOTO_PATH)
    # Keep a deterministic order: known refs first, then the new one.
    ordered = []
    for ref in [
        "Cạnh/19.Đường đi đến toà A khi xuất phát từ giảng đường 1.HEIC",
        "Cạnh/20. Hàng lang toà A.HEIC",
        PHOTO_PATH,
    ]:
        if ref in photo_refs:
            ordered.append(ref)
            photo_refs.discard(ref)
    ordered.extend(sorted(photo_refs))
    e10_meta["photo_refs"] = ordered
    e10_meta["correction_note"] = (
        "Duplicate Nodes Row 19 (N09 / Rìa vỉa hè giảng đường 1 / 8.đinh) was "
        "misinterpreted as a separate node N18. It documents the N09 -> N13 "
        "transition toward Hành lang A; the 8.đỉnh photo is attached here as "
        "additional edge evidence. " + PHOTO_DUPLICATE_NOTE
    )

    # 4. Update summary counts.
    summary = metadata.get("summary_counts", {})
    if summary.get("total_nodes") == 18:
        summary["total_nodes"] = 17

    # 5. Record the correction at dataset level.
    corrections = metadata.setdefault("user_confirmed_corrections", [])
    correction_text = (
        "2026-11-26: N09 is confirmed as the right-hand planter corner "
        "(Góc bồn cây bên tay phải). The duplicate Excel Nodes Row 19 N09 "
        "(Rìa vỉa hè giảng đường 1) is not a separate node; artificial N18 is "
        "removed. Its photo (8.đỉnh / 8.đinh) is attached to edge E10 (N09_N13) "
        "as route evidence toward Hành lang A."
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
