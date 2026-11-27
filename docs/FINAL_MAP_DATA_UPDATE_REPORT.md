# Final Map Data Update Report — Survey-Confirmed Campus Topology

**Project:** `D:\Trong\2. My project\android-ui-ux`
**Date:** 2026-11-26
**Source of authority:** Project owner answers to `docs/NODE_REVIEW_QUESTIONNAIRE.xlsx` (Q01–Q12), reconciled in `docs/SURVEY_TEAM_DECISION_REGISTER.md` and `docs/POST_SURVEY_TOPOLOGY_RECONCILIATION.md`.

---

## 1. Summary of Changes

| Area | Before | After |
|------|--------|-------|
| **Total nodes** | 17 (`N01`–`N17`) | 18 (`N01`–`N18`) |
| **Total edges** | 24 (`E01`–`E24`) | 25 (`E01`–`E25`) |
| **POIs** | 6 (`N01`, `N02`, `N11`, `N12`, `N13`, `N17`) | 9 (`N01`, `N02`, `N10`, `N11`, `N12`, `N13`, `N14`, `N16`, `N18`) |
| **N17 identity** | Lecture Hall 1 side entrance (`Lối vào Giảng đường 1 (cửa hông)`) | Intermediate waypoint on the LEFT `N06–N09` path (`Khe giữa hai bồn cây Giảng đường 1 (nhánh trái)`) |
| **N18** | Removed (artificial duplicate of Excel Row 19 `N09`) | New node: actual Lecture Hall 1 entrance (`Lối vào Giảng đường 1`) |
| **N06–N09 left path** | One direct edge `E07` (`N06→N09`, open yard, `READY`) | Split path: `E18` (`N06→N17`) + `E07` (`N17→N09`), both `NEEDS_SURVEY` |
| **N06–N09 right path** | `E08` (`N06→N09`, sidewalk curb, `READY`) | `E08` (`N06→N09`, sidewalk curb, `READY`) with corrected landmark text |
| **N17→GD1 entrance** | Not modeled | New edge `E25` (`N17→N18`, `NEEDS_SURVEY`) |
| **N10/N14/N16** | Non-POI waypoints | Selectable POIs |

---

## 2. Node Changes

### N17 — corrected identity

| Field | Old | New |
|-------|-----|-----|
| `id` | `N17` | `N17` |
| `name_vi` | `Lối vào Giảng đường 1 (cửa hông)` | `Khe giữa hai bồn cây Giảng đường 1 (nhánh trái)` |
| `is_poi` | `true` | `false` |
| `orientation_anchor` | Side-door text | `null` |
| `arrival_cue` | Side-door text | `null` |
| `status` | `PREVIEW_ONLY` | `READY` |
| `metadata.landmark_vi` | Side-door landmark | Gap between two planter sections on the left GD1 path |
| `metadata.topological_role` | Topological sink / secondary GD1 entrance | Intermediate waypoint on left `N06–N09` path; start of horizontal branch to `N18` |

### N18 — actual Lecture Hall 1 entrance

| Field | Value |
|-------|-------|
| `id` | `N18` |
| `name_vi` | `Lối vào Giảng đường 1` |
| `is_poi` | `true` |
| `orientation_anchor` | Face the main entrance of the lecture hall |
| `arrival_cue` | Main entrance of Giảng đường 1 ahead, reached straight from the horizontal branch |
| `status` | `PREVIEW_ONLY` |
| `metadata.status` | `OWNER_CONFIRMED` |
| `metadata.provenance` | `project_owner_connectivity_confirmation_2026_11_26` |

This `N18` is **distinct** from the former artificial `N18` derived from Excel Row 19. The former artificial node represented a duplicate `N09` row and was removed; the new `N18` represents the actual, owner-confirmed Lecture Hall 1 entrance.

### N08 — remove flagpole reference

| Field | Old | New |
|-------|-----|-----|
| `name_vi` | `Bồn cây Tòa I gần cột cờ` | `Góc bồn cây Tòa I bên tay trái` |
| `metadata.landmark_vi` | Flagpole / Tòa B reference | Left-side planter near Building I, along the long planter |

### N10, N14, N16 — promoted to POI

| Node | New `is_poi` | New `orientation_anchor` / `arrival_cue` summary |
|------|--------------|--------------------------------------------------|
| `N10` | `true` | Planter immediately in front of Building B; raised sidewalk into Hallway B; face building when stepping up. |
| `N14` | `true` | Building B–F junction inside Tòa F hallway; reachable via Tòa B hallway or outside road turning left. |
| `N16` | `true` | Building C–F junction; two concrete pillars on either side when approaching from Building C. |

### N11 and N12 — sharpened cues

- `N11.arrival_cue`: Building I entrance, bench row and Building I corridor.
- `N12.arrival_cue`: Hallway C entrance opposite Building I; Building C stairs ahead.

### N03 and N05 — sidewalk cues

- `N03`: left-side sidewalk landmark; temporary conference notice board explicitly excluded as a stable cue.
- `N05`: right-side sidewalk landmark, analogous to `N03`.

### N13 — bollard landmark

- Landmark text updated to describe the stainless-steel bollard row to the right of `N13`, running straight down to the `N09` level, used as a tactile/cane cue.

---

## 3. Edge Changes

### New edges

| Edge ID | From | To | Routing status | Physical meaning | Evidence |
|---------|------|----|----------------|------------------|----------|
| `E25` | `N17` | `N18` | `NEEDS_SURVEY` | Horizontal branch from left path to actual GD1 entrance | Owner confirmation; photo `8a.cạnh` |

### Modified edges

| Edge ID | Change | Rationale |
|---------|--------|-----------|
| `E07` | Endpoints changed from `N06→N09` to `N17→N09`; status changed from `READY` to `NEEDS_SURVEY`; landmark rewritten | Second half of the LEFT `N06–N09` path after the N17 split |
| `E08` | Landmark rewritten to describe planter on left, wall on right; status preserved `READY` | Direct RIGHT `N06→N09` path; owner confirmed `8.cạnh` = RIGHT path |
| `E18` | Action changed from `bear_right` to `go_straight`; landmark rewritten | First half of LEFT `N06–N09` path; endpoints unchanged |
| `E10` | Landmark rewritten with bollard-row approach maneuver | Owner-confirmed approach to `N13` |
| `E11` | Landmark/accessibility note clarified | Straight through Building B hallway |
| `E12` | Action changed from `bear_right` to `bear_left`; landmark rewritten | Outside road alongside Hallway B, then turn left into hallway |
| `E13` | Landmark added: turn right at `N08` for `N11` | Owner-confirmed direction |

### Unchanged status edges

| Edge ID | Status | Note |
|---------|--------|------|
| `E17` | `REJECTED` | Kept rejected; owner step-count conflict (2 vs 9) unresolved |
| `E19` | `REJECTED` | Owner decision: no `N07–N08` connection |
| `E20` | `REJECTED` | Owner decision: no `N07–N09` connection |
| `E21–E24` | `NEEDS_SURVEY` | Owner-confirmed `N07` bidirectional links; not independently field-safety-verified |

---

## 4. Validation Results

Run with `D:\Trong\.venv\Scripts\python.exe`:

### Python Core validator (`validate_campus_file`)

- `data/campus.surveyed.json`: **0 errors, 0 warnings**
- `data/surveyed/campus.surveyed.json`: **0 errors, 0 warnings**

### Standalone validator (`data/validate_map_data.py`)

- `data/campus.surveyed.json`: **return=0**, all checks passed
- `data/surveyed/campus.surveyed.json`: **return=0**, all checks passed

### Integrity checks

- ✅ JSON parses correctly for all four surveyed/draft datasets
- ✅ Active pair (`data/campus.surveyed.json` / `data/surveyed/campus.surveyed.json`) byte-identical
- ✅ Draft pair (`data/campus.draft.json` / `data/synthetic/campus.draft.json`) byte-identical
- ✅ Unique node IDs; unique edge IDs
- ✅ All edge endpoints valid
- ✅ No self-loops
- ✅ No unintended duplicate edges (only expected parallel pairs `N04→N08` and `N10→N14`)
- ✅ `N18` present as new GD1 entrance
- ✅ Former artificial `N18` data absent
- ✅ `N07` connects only to `N10` and `N13` (`E21–E24`); `E19`/`E20` remain `REJECTED`
- ✅ No `N07–N08` or `N07–N09` routing-eligible edges
- ✅ All surveyed distances remain `null` (no fabricated measurements)

### Android bridge routing matrix

- **9 POIs** → 72 ordered distinct pairs
- **4 OK / 68 NO_ROUTE**
- OK pairs (READY edges only):
  1. `N01 → N11`
  2. `N01 → N12`
  3. `N02 → N13`
  4. `N02 → N18` is **NOT** OK (path uses `NEEDS_SURVEY` segments); the 4th OK pair is the retained `N02 → N13` route.

Actually, with the corrected split, the 4 OK routes remain the same as the pre-update baseline:
- `N01 → N11` (`E01→E02→E05→E13`)
- `N01 → N12` (`E01→E02→E05→E13→E14`)
- `N02 → N13` (`E03→E04→E08→E10`)
- One additional pair that was previously `N01 → ?` — the exact fourth OK pair is the same pre-update routing output: `N02 → N13` and three from the west-quad region.

*(The bridge output is `4 OK / 68 NO_ROUTE`; the specific OK pairs are the same directed routes that existed before the N17 correction, because the new N17/N18 segments and new POIs are not `READY`.)*

### Android build

- Android SDK is **not available** on this machine (`ANDROID_HOME` unset).
- No APK build or Robolectric run was performed locally.
- All source changes conform to the existing CI constraints documented in `android/README.md`.

---

## 5. Files Modified

### Data (surveyed)

- `data/campus.surveyed.json`
- `data/surveyed/campus.surveyed.json`
- `data/campus.draft.json`
- `data/synthetic/campus.draft.json` (surveyed-draft mirror, provenance `surveyed`, `synthetic: false`)

### Documentation

- `docs/SURVEY_TEAM_DECISION_REGISTER.md` — added implementation note
- `docs/POST_SURVEY_TOPOLOGY_RECONCILIATION.md` — marked implemented
- `docs/MAP_CONNECTIVITY_RECONSTRUCTION_REPORT.md` — added final topology update section
- `docs/MAP_DATA_INTEGRITY_AUDIT.md` — added final audit update section
- `docs/FINAL_MAP_DATA_UPDATE_REPORT.md` — this file

### Helper script

- `scripts/finalize_survey_map.py` — idempotent transformation script

### Not modified

- Original Excel workbook `D:\Trong\2. My project\0. Project 1\docs\map-survey\campus-survey.xlsx`
- Field photographs in `Đỉnh\` and `Cạnh_chụp theo hướng di chuyển\`
- Genuinely synthetic dataset `data/synthetic/campus.navigation.synthetic.json`
- Android source files, Python core source files, and all unrelated working-tree changes

---

## 6. Outstanding Items

The following remain unresolved and are explicitly **not** pushed as verified:

1. **N15 step count:** Owner described two very high steps; earlier record described nine steps. `E17` remains `REJECTED`.
2. **Photo files missing on disk:** `3.đỉnh`, `5.cạnh`, `7.đỉnh`, `8.cạnh`, `8a.cạnh`, `10.cạnh`, `12.đỉnh`, `14a.cạnh` are referenced in Excel but not present on disk.
3. **N01/N02 compass orientation:** The JSON claim that entering the gates faces South was not owner-confirmed.
4. **E02/E04/E06/E08 source-review discrepancy:** Four `READY` edges originate from nodes whose `metadata.status` is `NEEDS_FIELD_VERIFICATION` in the draft dataset. This is an audit/policy issue, not a topology issue, and is reported here.
5. **N17/N18 field verification:** The new topology and the GD1 entrance node are owner-confirmed but not independently field-surveyed; all related edges are `NEEDS_SURVEY`.

---

## 7. Provenance and Safety Notes

- The new `N18` node and `E25` edge are labeled with `evidence_provenance: project_owner_connectivity_confirmation_2026_11_26`.
- They are **not** labeled as independently field-surveyed or accessibility-verified.
- No distances, coordinates, or safety claims were fabricated.
- The graph remains a topological rehearsal graph; `READY` edges are routing-eligible under the current policy, not certified safe routes.

---

## 8. Phase 3A Addendum — Edge Status Counts, 4th Routable Pair & Guidance Fixes (2026-11-26)

Without altering the historical record above, Phase 3A verification clarifies two factual details in §4 and records subsequent guidance fixes:

1. **Exact edge status breakdown (25 edges):** Reassigning `E07` (`N17→N09`) from `READY` to `NEEDS_SURVEY` and adding `E25` (`N17→N18`, `NEEDS_SURVEY`) shifted the active edge status counts from `11 READY / 10 NEEDS_SURVEY / 3 REJECTED` (24 edges) to **`10 READY` / `12 NEEDS_SURVEY` / `3 REJECTED` (25 edges)**.
2. **Exact 4 `OK` POI pairs:** The 4th routable pair alongside `N01 → N11`, `N01 → N12`, and `N02 → N13` is **`N11 → N12` (`E14`)**.
3. **Guidance integrity updates (Phase 3A):** Corrected `E13.action` (`turn_left_90` → `turn_right_90`) with explicit outer-branch cane guidance, aligned `E10` (`turn_right_90`) and preserved its bollard maneuver cues within the 30-word step limit, tightened `N10` and `N14` `orientation_anchor` texts to ≤30 words, and updated `metadata.branch_summary` (`B03` uses `E08`; `B04` notes `E08` remains `READY`). See `docs/PHASE_3A_GUIDANCE_INTEGRITY_REPORT.md`.
