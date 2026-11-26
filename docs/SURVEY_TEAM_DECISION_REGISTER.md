# Survey Team Decision Register — Campus Node Identity & Connectivity

**Project:** `D:\Trong\2. My project\android-ui-ux`
**Date:** 2026-11-26
**Authoritative source:** Project owner answers to `docs/NODE_REVIEW_QUESTIONNAIRE.xlsx`, Q01–Q12
**Scope:** Documentation-only reconciliation. No JSON, Excel, photo, or code changes were made.

---

## 1. Executive Summary

The project owner clarified 12 outstanding node-identity and campus-layout questions. Most answers **confirm** the current graph topology while requiring **textual/landmark updates** in JSON and documentation. One answer **materially corrects** the previous interpretation of `N17`. No new nodes or edges are proposed here; all topology changes are deferred to a future implementation pass.

### Most important correction

**`N17` is not the Lecture Hall 1 entrance.** It is an intermediate point on the **left** path between `N06` and `N09`. A horizontal branch from `N17` leads to the **right** path and, from there, toward the actual Giảng đường 1 entrance. This supersedes every previous description that treated `N17` as *"Lối vào Giảng đường 1 (cửa hông)"*.

---

## 2. Disposition Table — Q01 to Q12

| Q | Topic | Disposition | Affected Nodes | Affected Edges | Excel Rows / Photo Keys | JSON / Doc Fields to Update | Notes |
|---|-------|-------------|----------------|----------------|-------------------------|-----------------------------|-------|
| **Q01** | `N01`/`N02` gate identity and left/right convention | **CONFIRMED_WITH_DATA_UPDATE_REQUIRED** | `N01`, `N02` | `E01` (`N01→N03`), `E03` (`N02→N05`) | `Nodes` Rows 6–7; `Edges` Rows 5, 7; `Photos` Rows 5–10; floor-plan label swap at bottom edge | `nodes[].orientation_anchor` (compass claim *"hướng nam"* was **not** confirmed and should be reworded or removed); `docs/MAP_CONNECTIVITY_RECONSTRUCTION_REPORT.md` §4.1 | Owner confirms: `N01` = left auxiliary gate → `N03` (Tòa I side); `N02` = right auxiliary gate → `N05` (GD1 side). Floor-plan labels are a drawing discrepancy. Compass direction remains unverified. |
| **Q02** | Main Gate scope and template rows | **CONFIRMED** | None | None | `Nodes` Rows 3–5; `Edges` Rows 2–4; `Photos` Rows 2–4 | Add a clarifying note to `docs/MAP_CONNECTIVITY_RECONSTRUCTION_REPORT.md` §2.1 and `docs/MAP_DATA_INTEGRITY_AUDIT.md` §2.1 | Main Gate stays outside the current graph. First 3 rows of every Excel worksheet are confirmed as bold/highlighted template samples (`IMG_0001`–`IMG_0003`) and must continue to be ignored. |
| **Q03** | `N05` vs `N06` distinct locations | **CONFIRMED** | `N05`, `N06` | `E04` (`N05→N06`) | `Nodes` Rows 10–11; `Photos` Row 36 (`12.đỉnh`) | None for topology; optionally add `metadata.notes` explaining the missing `12.đỉnh` photo and the tactile cue at `N05` | Owner confirms two separate physical locations. `N05` = sidewalk near right gate; `N06` = planter. The shared/missing photo `12.đỉnh` is a documentation gap, not evidence of duplication. |
| **Q04 + Q12** | `N17` identity and position | **CONFIRMED_WITH_DATA_UPDATE_REQUIRED** | `N17` | `E07`, `E08`, `E18` (`N06→N17`) | `Nodes` Row 23; photo `8a.cạnh` | `nodes[N17].name_vi`, `aliases`, `orientation_anchor`, `arrival_cue`, `metadata.landmark_vi`, `metadata.topological_role`, `metadata.notes`; `edges[E18].landmarks`, `accessibility_note`, `action`; update `docs/MAP_CONNECTIVITY_RECONSTRUCTION_REPORT.md` and `docs/MAP_DATA_INTEGRITY_AUDIT.md` | **Supersedes old interpretation.** `N17` is on the **left** `N06→N09` path. It is **not** Lecture Hall 1. A horizontal branch from `N17` reaches the right path toward the GD1 entrance. |
| **Q05** | `N13` = single Hallway A entrance; bollards are cues | **CONFIRMED_WITH_DATA_UPDATE_REQUIRED** | `N13` | `E10` (`N09→N13`) | `Nodes` Row 18; `Photos` Row 33 (`8.đỉnh`/`19.cạnh`); unreferenced `Cạnh/20. Hàng lang toà A.HEIC` | `nodes[N13].metadata.landmark_vi`; `edges[E10].landmarks`, `accessibility_note`; add bollard-row cue in voice guidance | Stainless-steel bollards are **not** a node; they are a cane-detectable landmark to the right of `N13`, running straight down toward the `N09` level. No new node or connection to Tòa F is authorized. |
| **Q06** | `N10` physical description (planter in front of Tòa B) | **PARTIALLY_RESOLVED** | `N10` | `E09`, `E11`, `E12` | `Nodes` Row 15; unreferenced `Đỉnh/6a`, `Cạnh/15` | `nodes[N10].metadata.landmark_vi`; `edges[E11].landmarks`/`accessibility_note` (raised hallway, face building); `edges[E12].landmarks` | Physical layout confirmed: planter in front of Tòa B wall, raised sidewalk into Hallway B, corridors on both sides, rooms/stairs ahead. **Unresolved:** whether `N10` should become a selectable POI for "Tòa B". |
| **Q07** | `N15` building identity and stair conflict | **PARTIALLY_RESOLVED** | `N15` | `E17` (`N14→N15`) | `Nodes` Row 21; `Đỉnh/11`; `Cạnh/22`, `Cạnh/23` | `nodes[N15].metadata.notes` documenting the two-step vs nine-step conflict; `docs/MAP_DATA_INTEGRITY_AUDIT.md` §3.1 | Owner says `N15` is still in **Tòa F** area; stairway toward Tòa E is a landmark. Owner described **two very high steps**; previous record says **nine steps**. Side descriptions must not be silently changed. **Do not change `E17` REJECTED status** without separate accessibility review. |
| **Q08** | `N10→N14` two alternatives | **CONFIRMED_WITH_DATA_UPDATE_REQUIRED** | `N14` | `E11` (hallway), `E12` (outside road) | `Nodes` Row 20; `Photos` Rows 31–32; `Đỉnh/10`, `Đỉnh/10a`, `Cạnh/17`, `Cạnh/17a`; reference `10_đỉnh` | `edges[E11].landmarks`/`accessibility_note` (straight through Tòa B hallway); `edges[E12].landmarks`/`accessibility_note` (outside road, turn left into hallway near Building B) | Two routes confirmed: (1) straight through Tòa B hallway, (2) outside road alongside Hallway B, then turn left into the hallway to reach `N14`. **Unresolved:** whether `N14` or `N16` should be a POI for Tòa F. |
| **Q09** | `N11` vs `N12` landmarks | **CONFIRMED_WITH_DATA_UPDATE_REQUIRED** | `N11`, `N12` | `E13` (`N08→N11`), `E14` (`N11→N12`) | `Nodes` Rows 16–17; `Photos` Rows 23, 38; `Đỉnh/7a`; missing `7.đỉnh` | `nodes[N11].arrival_cue`/`metadata.landmark_vi` (Tòa I entrance, benches/corridor, turn right at `N08`); `nodes[N12].arrival_cue`/`metadata.landmark_vi` (Hallway C entrance/stairs); resolve missing `7.đỉnh` vs `7a.đỉnh` | Owner confirms `N11` = Tòa I entrance; `N12` = opposite Hallway C entrance. Opening phrase *"N10→N11"* in the answer is inconsistent with the rest of the explanation (`N04→N08→N11`); **do not invent an `N10→N11` edge**. |
| **Q10** | `N03`/`N04` landmarks and `N03→N04` direction | **CONFIRMED_WITH_DATA_UPDATE_REQUIRED** | `N03`, `N04` | `E02` (`N03→N04`) | `Nodes` Rows 8–9; `Photos` Row 12 (`4_đỉnh`); missing `3.đỉnh`, `5.cạnh` | `nodes[N03].metadata.landmark_vi` (remove temporary conference notice board); `edges[E02].landmarks`/`accessibility_note`; verify `edges[E02].action` remains `go_straight` | Left sidewalk is the cane landmark at `N03`; continue straight toward the large planter at `N04`. Conference notice board must not be treated as a reliable landmark without confirmation. |
| **Q11** | `N06→N09` left/right path photo mapping | **CONFIRMED_WITH_DATA_UPDATE_REQUIRED** | `N06`, `N09` | `E07` (`N06→N09` bare), `E08` (`N06→N09*` starred) | `Edges` Rows 11–12; `Photos` Rows 17–18; `Cạnh/7` (`7.cạnh`), missing `8.cạnh` | `edges[E07].landmarks`, `way_type`, `photo_keys_excel`, `photos_corroborating`; `edges[E08].landmarks`, `way_type`, `photo_keys_excel`; fix the `Edges` vs `Photos` cross-reference in docs | `7.cạnh` = **LEFT** path; `8.cạnh` = **RIGHT** path. The current Excel has these swapped between `Edges` and `Photos`. The safer route for blind users should be chosen after viewing the photos. |
| **Q12** | `N08` name/landmark alignment; `N16` pillar cue | **CONFIRMED_WITH_DATA_UPDATE_REQUIRED** | `N08`, `N16` | `E05` (`N04→N08` bare), `E06` (`N04→N08*` starred), `E16` (`N16→N14`) | `Nodes` Rows 14, 22; `Photos` Rows 24, 37 (`14.cạnh`); missing `14a.cạnh`; `Đỉnh/5` | `nodes[N08].name_vi`, `aliases`, `metadata.landmark_vi`; `edges[E05].landmarks`, `edges[E06].landmarks`; `nodes[N16].metadata.landmark_vi` | `N08` = left-side planter near Tòa I. Drop *"gần cột cờ / nối Tòa B và cột cờ"* from its name/landmark. `N16` = C–F junction confirmed by two concrete pillars when approaching from Tòa C. |

---

## 3. Corrected N17 Interpretation

### Previous (superseded) interpretation

- `N17` was treated as the **entrance to Giảng đường 1** (side door).
- JSON fields:
  - `name_vi`: `"Lối vào Giảng đường 1 (cửa hông)"`
  - `aliases`: `["cửa hông giảng đường 1", "lối vào gd1 cửa hông", "giảng đường 1"]`
  - `orientation_anchor`: `"Bạn đang đứng tại cửa hông Giảng đường 1, bên cạnh bồn cây và lối đi bê tông."`
  - `arrival_cue`: `"Bồn cây bên phải và cửa hông mở vào Giảng đường 1."`
  - `metadata.landmark_vi`: `"Bồn cây bên phải, vỉa hè và lối đi vào cửa hông Giảng đường 1"`
  - `metadata.topological_role`: `"TOPOLOGICAL_SINK (Incoming path from N06; zero outgoing paths surveyed)"`
- Edge `E18` (`N06→N17`) was modeled as a `bear_right` into a side door.

### Authoritative corrected interpretation

- `N17` is a point on the **LEFT** parallel path between `N06` and `N09`.
- `N17` is **NOT** Lecture Hall 1 itself.
- From `N17`, a **horizontal branch** leads toward the **RIGHT** path and continues toward the actual Giảng đường 1 entrance.
- The branch has **no planter** (unlike the left and right main paths).
- Photo reference: `8a.cạnh`.

### Implications for future implementation

| Area | Required change | Not required |
|------|-----------------|--------------|
| **Node identity** | Rename `N17`; rewrite `orientation_anchor`, `arrival_cue`, `aliases`, `metadata.landmark_vi`, `metadata.topological_role`. | Do **not** add a new "GD1 entrance" node; do **not** remove `N17`. |
| **Edge guidance** | Rewrite `E18` (`N06→N17`) landmark text and likely change `action` from `bear_right` to a straight/bear-left movement on the left path. | Do **not** create a new edge from `N17` to the right path without a separate owner decision and field photo. |
| **Topology** | Reconsider whether `E18` should originate from `N06` or from a point on `E08` (left sidewalk). This is **unresolved** and needs one more clarification (see §6). | Do **not** add or remove edges in this documentation pass. |
| **Documentation** | Update `docs/MAP_CONNECTIVITY_RECONSTRUCTION_REPORT.md` and `docs/MAP_DATA_INTEGRITY_AUDIT.md` to remove all language calling `N17` the GD1 entrance. | Do **not** change `N09`, `N18`, or `N07` decisions. |

---

## 4. Node Changes vs. Edge/Topology/Guidance Implications

The owner answers fall into three categories:

### 4.1 Node identity / name / landmark updates (no topology change)

- `N08`: Remove "cột cờ" references; align naming with `N09` (left/right planter corners).
- `N17`: Complete identity rewrite (see §3).
- `N11`, `N12`: Sharpen arrival cues so `N11` = Tòa I entrance and `N12` = Hallway C entrance.
- `N13`: Keep as single Hallway A entrance node; enrich landmark text with bollard cue.
- `N16`: Confirm two-pillar landmark.

### 4.2 Edge guidance / landmark updates (topology unchanged)

- `E02` (`N03→N04`): Remove conference notice board; keep straight action if confirmed.
- `E07`, `E08` (`N06→N09`): Swap photo mapping and way-type/landmark text per `7.cạnh`=LEFT, `8.cạnh`=RIGHT.
- `E10` (`N09→N13`): Add bollard-row landmark and approach-from-bollards guidance.
- `E11`, `E12` (`N10→N14`): Update descriptions for hallway vs. outside-road alternatives.
- `E18` (`N06→N17`): Rewrite to describe the left-path branch point (see §3).

### 4.3 Topology questions that remain unresolved

- Whether `N17` should be modeled as a node on `E08` (left sidewalk) or keep `E18` as a separate edge from `N06`.
- Whether a new edge from `N17` toward the right path / GD1 entrance is needed.
- Whether `N10` should become a POI for Tòa B.
- Whether `N14` or `N16` should become a POI for Tòa F.
- Whether `E17` (`N14→N15`) should remain `REJECTED` or be allowed with a stair warning.

---

## 5. Contradictions in Previous Records

| Topic | Previous record | Owner clarification | Action |
|-------|-----------------|---------------------|--------|
| **`N17` identity** | `N17` = Lecture Hall 1 side entrance (`Lối vào Giảng đường 1 (cửa hông)`). | `N17` = point on the **left** `N06→N09` path; branch toward GD1 entrance. | Supersede old interpretation; update JSON/docs. |
| **`N06→N09` path mapping** | `Edges` Row 11: `N06_N09` = `sân_thoáng` (outside); Row 12: `N06_N09*` = `vỉa_hè_gờ_bó` (sidewalk). `Photos` Row 17: `7.cạnh` on `N06_N09` = sidewalk; Row 18: `8.cạnh` on `N06_N09*` = outside. | `7.cạnh` = **LEFT** path; `8.cạnh` = **RIGHT** path. | Resolve `Edges`/`Photos` cross-mapping in a future data pass. |
| **`N15` stairs** | JSON/metadata: "9 red terrazzo steps". | Owner describes **two very high steps**. | Flag conflict; do not change `E17` status without separate verification. |
| **`N03` conference board** | JSON landmark includes "bảng thông báo hội nghị". | Owner treats it as temporary/unreliable without further confirmation. | Remove from voice guidance. |
| **`Q09` opening phrase** | — | Answer begins with "N10→N11" but subsequent details describe `N04→N08→N11`. | Do **not** invent an `N10→N11` edge; record the inconsistency. |
| **Floor-plan labels** | `Sơ đồ mặt bằng` labels bottom-left circle as `N02`, bottom-right as `N01`. | Excel/JSON correct: `N01` = Tòa I side, `N02` = GD1 side. | Treat schematic as a drawing discrepancy. |

---

## 6. Unresolved Decisions Requiring One More Clarification

1. **`N17` exact topology on the left path**
   - Is `N17` located *on* edge `E08` (the left sidewalk between `N06` and `N09`), or is it reached by a separate short branch from `N06` as currently modeled by `E18`?
   - Does the horizontal branch from `N17` to the right path require a new edge, or is it the same as the existing `E18` concept reinterpreted?

2. **POI status of `N10` (Tòa B)**
   - Owner confirmed the physical layout but did not explicitly decide whether `N10` should become a selectable POI for "Tòa B".

3. **POI status of `N14` or `N16` (Tòa F)**
   - Owner confirmed the two arrival alternatives to `N14` but did not decide whether `N14` or `N16` should become a POI for Tòa F.

4. **Routing status of `E17` (`N14→N15`)**
   - Owner confirmed `N15` is in the Tòa F area and noted the stair conflict, but did not authorize changing `E17` from `REJECTED` to `READY`.
   - A separate accessibility review is needed because the user target group is blind/low-vision pedestrians, not wheelchair users.

5. **Compass direction at `N01`/`N02`**
   - Owner confirmed the gate identities but did not verify the current JSON claim that entering the campus faces South.

6. **Missing photo files**
   - `3.đỉnh`, `5.cạnh`, `7.đỉnh`, `8.cạnh`, `8a.cạnh`, `10.cạnh`, `12.đỉnh`, `14a.cạnh` are referenced in Excel but missing on disk.
   - Owner did not state whether these files exist elsewhere or should be considered permanently missing.

---

## 7. Files Inspected

- `data/campus.surveyed.json`
- `data/surveyed/campus.surveyed.json`
- `data/campus.draft.json`
- `data/synthetic/campus.draft.json`
- `docs/NODE_REVIEW_QUESTIONNAIRE.xlsx` (sheets `Cau_hoi_node` and `Danh_muc_node`)
- `docs/MAP_CONNECTIVITY_RECONSTRUCTION_REPORT.md`
- `docs/MAP_DATA_INTEGRITY_AUDIT.md`
- `docs/Sơ đồ mặt bằng các tòa nhà.png`
- `D:\Trong\2. My project\0. Project 1\docs\map-survey\campus-survey.xlsx` (worksheet XML, `Nodes`, `Edges`, `Photos`)
- Field-photo directory listings for `Đỉnh\` and `Cạnh_chụp theo hướng di chuyển\`

---

## 8. Output File

- **Exact path:** `D:\Trong\2. My project\android-ui-ux\docs\SURVEY_TEAM_DECISION_REGISTER.md`

---

## 9. Implementation Note

On 2026-11-26 these decisions were implemented in the active surveyed datasets:

- `N17` was rewritten as an intermediate waypoint on the left `N06–N09` path (no longer a POI or the GD1 entrance).
- `N18` was added as the actual Lecture Hall 1 entrance POI (distinct from the former artificial duplicate-row `N18`).
- The left `N06–N09` path was split: `E18` (`N06→N17`) + `E07` (`N17→N09`), both `NEEDS_SURVEY`.
- `E08` remains the direct right `N06→N09` path (`READY`).
- `E25` (`N17→N18`) was added as the horizontal branch, `NEEDS_SURVEY`.
- `N10`, `N14`, and `N16` were promoted to POIs.
- Landmark and guidance text was updated for `N03`, `N05`, `N08`, `N10`, `N11`, `N12`, `N13`, `N16`, and edges `E10`, `E11`, `E12`, `E13`.
- `E17`, `E19`, `E20` remain `REJECTED`; `E21–E24` remain `NEEDS_SURVEY`.

See `docs/FINAL_MAP_DATA_UPDATE_REPORT.md` for full before/after details and validation results.

---

## 10. Constraint Compliance (Original Task)

- ✅ Created only documentation (`docs/SURVEY_TEAM_DECISION_REGISTER.md`) in the original task.
- ✅ Subsequent implementation preserved all working-tree changes and did not mutate unrelated files.
- ✅ All previously confirmed decisions (`N01`–`N17` scope, `N09`, artificial `N18` removal, `N07` connectivity, `E19`/`E20` rejection) were preserved.
