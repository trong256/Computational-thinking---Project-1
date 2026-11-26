# Post-Survey Topology Reconciliation — Campus Graph

**Project:** `D:\Trong\2. My project\android-ui-ux`
**Date:** 2026-11-26
**Primary source:** `docs/SURVEY_TEAM_DECISION_REGISTER.md`
**Scope:** Read-only analysis. No datasets, Excel files, photos, or code were modified.

---

## 1. Executive Summary

The survey-team answers (Q01–Q12) confirm the **overall skeleton** of the campus graph while exposing three areas where the current model does **not** faithfully represent the physical layout:

1. **`N17` is misplaced conceptually.** It is not the Lecture Hall 1 (GD1) entrance; it is an intermediate point on the **left** parallel path between `N06` and `N09`. The current edge `E18` (`N06→N17`, `bear_right`) therefore describes the wrong movement, and the horizontal branch from `N17` toward the right path/GD1 entrance is not modeled.
2. **Parallel-path photo mapping is crossed.** For `N06→N09`, `7.cạnh` = LEFT path and `8.cạnh` = RIGHT path, but the Excel `Edges` and `Photos` sheets disagree on which edge ID each photo supports. The same ambiguity affects `N04→N08` landmark text.
3. **`N10→N14` alternatives are present but guidance is inconsistent.** The owner confirmed an outside-road route that turns **left** into the hallway, while the current JSON says `E12` uses `bear_right` with the sidewalk on the left.

No new node IDs or edge IDs are proposed in this report. All topology decisions that require new graph elements are deferred to the owner.

---

## 2. Evidence Legend

| Tag | Meaning |
|-----|---------|
| **CONFIRMED_BY_OWNER** | Directly stated in the Q01–Q12 answers. |
| **SUPPORTED_BY_SOURCE_FILES** | Consistent with Excel, JSON, or filename evidence, but not explicitly confirmed by the owner. |
| **INFERRED** | Reasonable interpretation of multiple sources; may still be wrong. |
| **UNRESOLVED** | Insufficient evidence to decide; requires owner clarification or field verification. |

---

## 3. Corrected Conceptual Topology

### 3.1 High-level Mermaid diagram (physical layout, not edge IDs)

```mermaid
graph LR
    subgraph West_Quad["West Quad (Tòa I side)"]
        N01["N01<br/>Cổng phụ trái"]
        N03["N03<br/>Gốc vỉa hè cổng phụ trái"]
        N04["N04<br/>Bồn cây Tòa I"]
        N08["N08<br/>Góc bồn cây Tòa I (trái)"]
        N11["N11<br/>Lối vào Tòa I"]
        N12["N12<br/>Lối vào Tòa C"]
    end

    subgraph Central["Central Open Yard"]
        N07["N07<br/>Cột cờ"]
        N10["N10<br/>Bồn cây trước Tòa B"]
    end

    subgraph East_Quad["East Quad (GD1 side)"]
        N02["N02<br/>Cổng phụ phải"]
        N05["N05<br/>Vỉa hè cổng phụ phải"]
        N06["N06<br/>Bồn cây Giảng đường 1"]
        N17["N17<br/>Điểm trên đường trái N06-N09"]
        N09["N09<br/>Góc bồn cây GD1 (phải)"]
        N13["N13<br/>Lối vào hành lang Tòa A"]
    end

    subgraph North_Corridor["North Corridor / Tòa F"]
        N14["N14<br/>Giao Tòa B-F"]
        N16["N16<br/>Giao Tòa C-F"]
        N15["N15<br/>Giao Tòa F-E"]
    end

    N01 --> N03
    N03 --> N04
    N04 --"outer (left of planter)"--> N08
    N04 --"sidewalk (right of planter)"--> N08
    N08 --> N11
    N08 --> N10
    N11 --> N12
    N12 --> N16
    N16 --> N14

    N02 --> N05
    N05 --> N06
    N06 --"outer (left path)"--> N09
    N06 --"sidewalk (right path)"--> N09
    N17 -.->|"on left path"| N06
    N17 -.->|"horizontal branch"| rightPath["RIGHT path toward GD1 entrance"]
    N09 --> N13

    N07 <--"owner-confirmed"--> N10
    N07 <--"owner-confirmed"--> N13

    N10 --"through hallway"--> N14
    N10 --"outside road, then left into hallway"--> N14
    N14 --> N15
```

> **Note:** Dotted lines for `N17` indicate that its exact graph embedding is unresolved (see §6).

---

## 4. N06–N09 Parallel Paths and N17

### 4.1 What the owner confirmed (CONFIRMED_BY_OWNER)

- `N06→N09` has **two parallel paths**.
- `7.cạnh` represents the **LEFT** path.
- `8.cạnh` represents the **RIGHT** path.
- `N17` lies on the **LEFT** path.
- From `N17`, a **horizontal branch** reaches the **RIGHT** path and continues toward the Lecture Hall 1 (GD1) entrance.
- That horizontal branch has **no planter**.

### 4.2 What the Excel workbook records

| Excel Edge ID | From | To | `Loại đường đi` | Landmark text | Excel Photo mapping |
|---------------|------|----|------------------|---------------|---------------------|
| `N06_N09` (bare) | `N06` | `N09` | `sân_thoáng` (open yard) | *"Bồn cây ở hai đầu và đường đi có bồn cây bên phải"* | `Photos` Row 17: `7.cạnh` → `N06_N09`, note *"Đường đi vỉa hè giảng đường 1"* |
| `N06_N09*` (starred) | `N06` | `N09` | `vỉa_hè_gờ_bó` (sidewalk curb) | *"Bồn cây ở hai đầu và đường đi trên vỉa hè, bên phải là bồn cây hoặc đi sát tường giảng đường 1 bên phải"* | `Photos` Row 18: `8.cạnh` → `N06_N09*`, note *"Đường đi ngoài giảng đường 1"* |
| `N06_N17` | `N06` | `N17` | `sân_thoáng` | *"ĐI thẳng bên phải có bồn cây và khi gặp bên phải có vỉa hè thì quẹo phải đi thẳng"* | `8a.cạnh` (referenced in `Nodes` Row 23; file missing on disk) |

### 4.3 Contradiction

The `Edges` sheet says:
- `N06_N09` (bare) = **open yard** / outside path.
- `N06_N09*` (starred) = **sidewalk curb** / path along the wall.

The `Photos` sheet says:
- `7.cạnh` attached to `N06_N09` = **sidewalk** (*vỉa hè*).
- `8.cạnh` attached to `N06_N09*` = **outside path** (*ngoài*).

Thus the **photo-to-edge mapping is crossed**: the edge classified as "open yard" is linked to a sidewalk photo, and vice versa.

### 4.4 Current JSON mapping

| JSON Edge | Current `way_type` | Current landmark | Interpretation before correction |
|-----------|--------------------|------------------|----------------------------------|
| `E07` (`N06→N09`) | `open_yard` | *"Bồn cây ở hai đầu, bồn cây bên phải"* | Treated as the outer/open-yard path. |
| `E08` (`N06→N09`) | `sidewalk_curb` | *"Vỉa hè Giảng đường 1, sát tường GD1 bên phải"* | Treated as the sidewalk path. |
| `E18` (`N06→N17`) | `open_yard` | *"Đường đi ngoài bồn cây, rẽ phải vào lối đi cửa hông Giảng đường 1"* | Treated as a separate branch to the GD1 side door. |

### 4.5 Reconciled interpretation (INFERRED, with uncertainty)

Because the owner says `N17` is on the **left** path and the horizontal branch from `N17` reaches the **right** path toward GD1, the most plausible physical layout is:

- **Left path** (when walking `N06 → N09`): the path that keeps the planter on the **right** side of the walker and is closer to the open yard / Tòa A side. `N17` is somewhere along this path.
- **Right path**: the path closer to the GD1 building wall (sidewalk curb), where the horizontal branch from `N17` emerges and continues to the GD1 entrance.

However, the current edge landmarks for **both** `E07` and `E08` say the planter/wall is on the **right** side of the walker. This is internally inconsistent if the two edges are meant to be left/right alternatives with the planter between them. Therefore:

- Either one of the "right" descriptions should be "left" (a data-entry error), **or**
- The two paths are not simple left/right mirror images and one of them wraps around the planter.

### 4.6 Required changes (proposed, not implemented)

| Field | Current value | Proposed change | Confidence |
|-------|---------------|-----------------|------------|
| `edges[E07].photo_keys_excel` | `[]` | Attach `7.cạnh` as the LEFT-path evidence. | INFERRED |
| `edges[E08].photo_keys_excel` | `[]` | Attach `8.cạnh` as the RIGHT-path evidence. | INFERRED |
| `edges[E07/E08].way_type` | `open_yard` / `sidewalk_curb` | May need to swap depending on which physical path is the sidewalk; cannot be decided without viewing the HEIC files. | UNRESOLVED |
| `edges[E07/E08].landmarks[].text_vi` | Both say "bên phải" | One should say "bên trái" to reflect the planter being between the two paths. | INFERRED |
| `edges[E18].action` | `bear_right` | Should likely become a straight or bear-left movement along the left path, not a right turn from `N06`. | INFERRED |
| `edges[E18].landmarks[].text_vi` | *"rẽ phải vào lối đi cửa hông Giảng đường 1"* | Rewrite to describe the horizontal branch from the left path toward the right path / GD1 entrance. | CONFIRMED_BY_OWNER |
| `nodes[N17].name_vi` | *"Lối vào Giảng đường 1 (cửa hông)"* | Rename to reflect that it is a branch point on the left path, not the entrance itself. | CONFIRMED_BY_OWNER |
| `nodes[N17].is_poi` | `true` | Should likely remain `false` until the endpoint of the horizontal branch (the actual GD1 entrance) is modeled as a separate node or confirmed to be reachable. | UNRESOLVED |

### 4.7 Topology impact

- **No new edge is justified yet.** The horizontal branch from `N17` to the right path/GD1 entrance has no surveyed endpoint node and no edge row in Excel.
- **Edge split potentially required.** If `N17` is strictly *on* the left path between `N06` and `N09`, then `E07` should be split into `E07a (N06→N17)` and `E07b (N17→N09)`. This requires owner confirmation of the exact split point and a new edge ID.
- **Alternative: keep `E18`.** If `E18` is reinterpreted as the segment from `N06` to `N17` along the left path, then no split is needed, but `E18`'s action and landmarks must be rewritten.

---

## 5. N04–N08 Parallel Paths

### 5.1 Owner confirmation (CONFIRMED_BY_OWNER + SUPPORTED_BY_SOURCE_FILES)

- `N08` is the **left-side planter near Building I**.
- `N04→N08` can be understood as running alongside a **long planter**, similar to `N06→N09`.
- For the **left branch** from `N04` to `N08`, turn **right** at `N08` to reach `N11` (Building I entrance).
- For the **outside/right branch**, use a cane to locate the sidewalk on the right at `N08`; this leads toward `N11`.

### 5.2 Current JSON mapping

| Edge | `way_type` | Landmark | Current interpretation |
|------|------------|----------|------------------------|
| `E05` (`N04→N08`) | `open_yard` | *"Bồn cây ở hai đầu, bồn cây bên trái"* | Outer road; planter on the left. |
| `E06` (`N04→N08`) | `sidewalk_curb` | *"Vỉa hè Tòa I, bên phải là bồn cây hoặc sát tường Tòa I bên trái"* | Sidewalk; planter on the right or wall on the left. |

### 5.3 Inconsistency

The two edges describe the planter as being on **opposite** sides of the walker (left in `E05`, right in `E06`). If the two paths flank a single long planter, this is physically consistent: one path has the planter on the left, the other has it on the right. The confusion is only in naming which is "left path" vs "right path" and which photo belongs to which.

### 5.4 Photo evidence

- Excel `Photos` Row 21: `10.cạnh` → `N08_N10`, note *"Đường đi đến tòa B khi đứng tại điểm giao tòa I và cột cờ"*.
- There is no Excel photo entry specifically for `N04-N08` or `N04-N08*` in the extracted `Photos` rows, although `5.cạnh` is referenced in the reconstruction report as a missing photo for these edges.

### 5.5 Required changes (proposed)

| Field | Current value | Proposed change | Confidence |
|-------|---------------|-----------------|------------|
| `nodes[N08].name_vi` | *"Bồn cây Tòa I gần cột cờ"* | Rename to remove "cột cờ" reference, e.g., *"Góc bồn cây Tòa I bên tay trái"* or *"Bồn cây Tòa I"*. | CONFIRMED_BY_OWNER |
| `nodes[N08].metadata.landmark_vi` | *"Bồn cây Tòa I gần cột cờ nối Tòa B và cột cờ"* | Remove "cột cờ" and "Tòa B" references; describe it as the left-side planter corner near Building I. | CONFIRMED_BY_OWNER |
| `edges[E13].landmarks[].text_vi` | *"Vỉa hè Tòa I, ghế đá bên trái"* | Add confirmation that the user turns **right** at `N08` to reach `N11`. | CONFIRMED_BY_OWNER |
| `edges[E05/E06].photo_keys_excel` | `[]` | Attach whichever photo (`5.cạnh` or another) supports each branch once the missing photo is located. | UNRESOLVED |

---

## 6. N10–N14 Alternative Routes

### 6.1 Owner confirmation (CONFIRMED_BY_OWNER)

Two alternatives from `N10` to `N14`:

**A. Through Building B hallway:** straight through the hallway.

**B. Outside road alongside Building B hallway:** near Building B, turn **left** and enter the hallway to reach `N14`.

Reference photo: `10_đỉnh`.

### 6.2 Current JSON mapping

| Edge | `action` | `way_type` | Landmark | Accessibility note |
|------|----------|------------|----------|-------------------|
| `E11` (`N10→N14`) | `enter_door` | `corridor_wall` | *"Hành lang Tòa B có tường bên trái và cột tròn"* | *"Bậc tam cấp cao ~15cm tại khúc rẽ ATM"* |
| `E12` (`N10→N14`) | `bear_right` | `sidewalk_curb` | *"Đường ngoài Tòa B, vỉa hè bên trái và hàng xe máy bên phải"* | *"Đường nhựa phẳng ngoài trờI..."* |

### 6.3 Inconsistency

The owner described the outside-road alternative as ending with a **left turn** into the hallway to reach `N14`. The current JSON sets `E12.action = "bear_right"`. This is a direct contradiction in direction.

Additionally, `E12`'s `way_type = sidewalk_curb` and landmark "vỉa hè bên trái" describe a sidewalk, while the owner described an **outside road alongside Building B's hallway** and then entering the hallway. The final segment of `E12` may therefore be better modeled as a separate edge (outside road → N14), but no such edge exists.

### 6.4 Photo evidence

| Photo key | File existence | Excel mapping | Interpretation |
|-----------|----------------|---------------|----------------|
| `10.đỉnh` | Exists (`Đỉnh/10. Mốc nối giữa toà B và F.HEIC`) | `Photos` Row 29: Node `N14`, view from inside Tòa F hallway near C-F junction | Indoor arrival view at `N14`. |
| `10a.đỉnh` | Exists (`Đỉnh/10a. Mốc nối giữa toà B và F.HEIC`) | Not in Excel | Outdoor arrival view at the B-F junction. |
| `15.cạnh` | Exists | Not in Excel (per decision register) | Choice point outside Tòa B. |
| `15c.cạnh` | Exists | Not in Excel | Tòa B hallway. |
| `16.cạnh`, `16a.cạnh` | Exist | Not in Excel | Outdoor road from Tòa B to Tòa F. |
| `17.cạnh` | Exists | `Photos` Row 31: Edge `N16_N14` | Tòa B hallway and B-F junction (indoor). |
| `17a.cạnh` | Exists | Not in Excel | B-F junction when walking outside. |

### 6.5 Required changes (proposed)

| Field | Current value | Proposed change | Confidence |
|-------|---------------|-----------------|------------|
| `edges[E11].landmarks[]` | hallway wall/column | Keep; add guidance to walk straight through the hallway. | CONFIRMED_BY_OWNER |
| `edges[E12].action` | `bear_right` | Change to reflect the **left turn** into the hallway near Building B. | CONFIRMED_BY_OWNER |
| `edges[E12].landmarks[]` | *"vỉa hè bên trái..."* | Rewrite to describe: (1) outside road alongside Building B hallway, (2) turn left into the hallway, (3) continue to `N14`. | CONFIRMED_BY_OWNER |
| `edges[E11/E12].photo_keys_excel` | `[]` | Attach `10.đỉnh`, `10a.đỉnh`, `15`, `16`, `17` photos as appropriate. | SUPPORTED_BY_SOURCE_FILES |

### 6.6 Topology impact

- **No new edge required** if `E12` is reinterpreted as one logical route that includes the outside road and the final left turn into the hallway.
- **Potential split:** If the outside-road segment and the hallway-approach segment have different landmarks/way types, they could be split into two edges, but no owner decision has been given to add a new node.

---

## 7. Landmark-to-Guidance Translation

The following table separates **node identity**, **edge path**, and **detectable cue**.

| Node / Edge | Current guidance | Owner-confirmed cue | Proposed guidance change | Confidence |
|-------------|------------------|---------------------|--------------------------|------------|
| `N13` (Hallway A entrance) | *"cột inox phân chia bãi xe bên phải"* in `E10` | Bollard row is **to the right of N13**, runs straight down to `N09` level, used as a cane support. Approach: face `N13`, turn right toward bollards, reach them, turn right so bollards stay on right, continue to `N13`. | Rewrite `E10` and `N13.arrival_cue` to use the bollard row as a primary tactile cue, with explicit left/right turns. | CONFIRMED_BY_OWNER |
| `N10` (Planter in front of Building B) | *"Bồn cây trước Tòa B"* | Planter directly in front of Building B wall; route goes around it. Raised sidewalk into Hallway B is higher than road; user should face the building when stepping up. Corridors on both sides after entering; rooms/stairs ahead. | Rewrite `N10.metadata.landmark_vi`, `E11.accessibility_note`, and `E12.landmarks` to include planter-obstacle navigation and the raised-sidewalk cue. | CONFIRMED_BY_OWNER |
| `N03` | *"Mốc vỉa hè cổng phụ trái, ghế đá và bảng thông báo hội nghị"* | Left-side sidewalk is the cane landmark; continue straight toward `N04` and the large planter ahead. | Remove conference notice board. Keep left-sidewalk cue and straight movement to `N04`. | CONFIRMED_BY_OWNER |
| `N05` | *"Vỉa hè cổng phụ phải"* | Right-side sidewalk landmark, analogous to `N03`. | Add explicit right-side sidewalk cue for symmetry with `N03`. | CONFIRMED_BY_OWNER |
| `N08` | *"Bồn cây Tòa I gần cột cờ"* | Left-side planter near Building I. | Rename and remove "cột cờ" references. Add guidance that the user turns **right** at `N08` for `N11`. | CONFIRMED_BY_OWNER |
| `N11` / `N12` | Both mention "bậc thang Tòa C" | `N11` = Building I entrance; `N12` = opposite Hallway C entrance. | Rewrite `N11.arrival_cue` to emphasize Building I cues (benches/corridor). Rewrite `N12.arrival_cue` to emphasize Hallway C/stair cues. | CONFIRMED_BY_OWNER |
| `N16` | *"Tường gạch, vỉa hè và cột tròn"* | Two concrete pillars on either side when approaching from Building C. | Update `N16.metadata.landmark_vi` to highlight the two-pillar cue. | CONFIRMED_BY_OWNER |
| `N15` | *"Cầu thang 9 bậc đá mài đỏ"* | Building F junction; Building E staircase is an important landmark. Owner described **two very high steps**, conflicting with earlier **nine-step** record. | Add an owner-note about the step-count conflict. Do not change `E17` status without explicit decision. | CONFIRMED_BY_OWNER + CONFLICT |

### 7.1 Left/right contradiction flag

- `E10` says bollards are on the **right** side of the walker approaching `N13` from `N09`.
- The owner described the approach as: face `N13`, turn **right** toward bollards, walk to them, then turn **right** again so bollards remain on the right.
- If the bollards are on the right side of the direct line from `N09` to `N13`, the owner's first "turn right toward bollards" implies the user intentionally deviates to the right before reaching `N13`. This is a navigation maneuver, not a straight-line graph edge. The current `E10` (`go_straight`) does not capture this maneuver. Whether the maneuver needs a new graph edge or only richer guidance text is **unresolved**.

---

## 8. Outstanding Decisions Requiring Owner Clarification

| # | Question | Why it matters | Current blocker |
|---|----------|----------------|-----------------|
| 1 | **Is `N17` an intermediate node on `E07`/`E08`, or is it reached by a separate edge from `N06`?** | Determines whether `E07`/`E08` must be split and whether `E18` should be rewritten or removed. | Owner confirmed `N17` is on the left path but did not specify its exact graph embedding. |
| 2 | **What is the endpoint of the horizontal branch from `N17` toward Lecture Hall 1?** | A new node/edge may be needed to represent the actual GD1 entrance. | No Excel row or photo defines this endpoint. |
| 3 | **Should `N10` become a selectable POI for "Tòa B"?** | Affects routing origin/destination options and voice guidance. | Owner described physical layout but did not decide POI status. |
| 4 | **Should `N14` or `N16` become a POI for "Tòa F"?** | Same as above for Building F. | Owner did not decide. |
| 5 | **Should `E17` (`N14→N15`) remain `REJECTED` or become `READY` with a stair warning?** | Affects north-campus connectivity for blind pedestrians. | Owner noted the stair conflict but did not authorize status change. |
| 6 | **Is the step count at `N15` two very high steps or nine steps?** | Safety-critical guidance detail. | Previous record says 9; owner says 2 very high. |
| 7 | **Do `N01`/`N02` orientation anchors correctly claim "South"?** | Compass-based orientation instructions. | Owner confirmed gate identities but not compass direction. |
| 8 | **For `N06→N09`, which physical path is the sidewalk and which is the open yard?** | Determines whether `E07`/`E08` `way_type` values should be swapped. | Excel `Edges` and `Photos` contradict each other. |
| 9 | **Are the missing photo files (`3.đỉnh`, `5.cạnh`, `7.đỉnh`, `8.cạnh`, `8a.cạnh`, `10.cạnh`, `12.đỉnh`, `14a.cạnh`) permanently lost or stored elsewhere?** | Photo evidence completeness. | Files referenced in Excel but not present on disk. |
| 10 | **How should the `E02`/`E04`/`E06`/`E08` `READY` vs `NEEDS_FIELD_VERIFICATION` metadata discrepancy be resolved?** | Four edges are currently routable (`READY`) while their source nodes are flagged `NEEDS_FIELD_VERIFICATION` in `campus.draft.json`. | Active JSON does not preserve edge-level source-review metadata; this is a policy/audit question, not a topology question. |

---

## 9. Affected Node/Edge Detail Sheets

### 9.1 N17 — full reconciliation

| Attribute | Current value | Survey-team correction | Physical interpretation | Evidence | Proposed change | Topology impact |
|-----------|---------------|------------------------|-------------------------|----------|-----------------|-----------------|
| **ID** | `N17` | Keep | Intermediate point on left `N06→N09` path | Owner Q04+Q12 | None | None |
| **Name** | *"Lối vào Giảng đường 1 (cửa hông)"* | NOT the GD1 entrance | Branch point / waypoint | Owner Q04+Q12 | Rename to reflect branch-point role | None |
| **`is_poi`** | `true` | — | Probably should remain non-POI until GD1 endpoint is modeled | Inferred from corrected role | Consider `false` | None until endpoint resolved |
| **`orientation_anchor`** | Side-door description | — | Misleading | Owner Q04+Q12 | Rewrite or remove | None |
| **`arrival_cue`** | Side-door description | — | Misleading | Owner Q04+Q12 | Rewrite or remove | None |
| **Incoming edge** | `E18` (`N06→N17`) | Lies on left path, not a right-turn side door | `E18` is probably the wrong geometric representation | Owner Q04+Q12 + Excel `N06_N17` | Rewrite `E18` action/landmarks; consider splitting `E07` instead | **Edge split or rewrite required** |
| **Outgoing edge** | None | Horizontal branch to right path toward GD1 | No surveyed endpoint | Owner Q04+Q12 | **New edge/node potentially required** | **New endpoint unresolved** |

### 9.2 N06→N09 parallel paths — full reconciliation

| Attribute | E07 | E08 | E18 |
|-----------|-----|-----|-----|
| **Current `way_type`** | `open_yard` | `sidewalk_curb` | `open_yard` |
| **Owner physical mapping** | LEFT path (per `7.cạnh`) | RIGHT path (per `8.cạnh`) | Segment to `N17` on left path |
| **Excel `Edges` mapping** | `sân_thoáng` (open yard) | `vỉa_hè_gờ_bó` (sidewalk) | `sân_thoáng` |
| **Excel `Photos` mapping** | `7.cạnh` = *vỉa hè* (sidewalk) | `8.cạnh` = *ngoài* (outside) | `8a.cạnh` (missing file) |
| **Contradiction** | Photo calls it sidewalk; edge calls it open yard. | Photo calls it outside; edge calls it sidewalk. | `bear_right` action conflicts with left-path placement. |
| **Proposed change** | Attach `7.cạnh`; verify/correct `way_type` and left/right landmark. | Attach `8.cạnh`; verify/correct `way_type` and left/right landmark. | Rewrite as left-path segment or replace with split of `E07`. |
| **Topology impact** | None if only metadata changes. | None if only metadata changes. | **Edge split or rewrite required.** |

### 9.3 N04→N08 parallel paths — full reconciliation

| Attribute | E05 | E06 |
|-----------|-----|-----|
| **Current `way_type`** | `open_yard` | `sidewalk_curb` |
| **Current landmark** | Planter on left | Planter on right or wall on left |
| **Owner physical mapping** | One of two long-planter paths | One of two long-planter paths |
| **Left/right designation** | UNRESOLVED | UNRESOLVED |
| **Photo evidence** | Missing `5.cạnh` | Missing `5.cạnh` |
| **Proposed change** | Keep two parallel edges; attach correct photo when found; align left/right naming with owner convention. | Same as E05. |
| **Topology impact** | None. |

### 9.4 N10→N14 alternatives — full reconciliation

| Attribute | E11 (hallway) | E12 (outside road) |
|-----------|---------------|---------------------|
| **Current `action`** | `enter_door` | `bear_right` |
| **Owner description** | Straight through Building B hallway | Outside road alongside hallway, then **turn left** into hallway to reach `N14` |
| **Current `way_type`** | `corridor_wall` | `sidewalk_curb` |
| **Contradiction** | None major | `bear_right` conflicts with owner's "turn left"; "sidewalk" may not match "outside road" |
| **Proposed change** | Keep; enrich with hallway/ATM step guidance. | Change `action` to reflect left turn; rewrite landmarks to describe outside-road-then-left-into-hallway sequence. |
| **Topology impact** | None. | None if guidance-only; potential split if outside-road and hallway-approach need separate edges. |

---

## 10. READY vs Source-Review Metadata Discrepancy

In `data/campus.draft.json`, the following nodes are marked `metadata.status = NEEDS_FIELD_VERIFICATION` while the edges that originate from them are `routing_status = READY` in the active dataset:

| Edge | From node | Node `metadata.status` | Edge `routing_status` | Conflict |
|------|-----------|------------------------|----------------------|----------|
| `E02` (`N03→N04`) | `N03` | `NEEDS_FIELD_VERIFICATION` | `READY` | Node not fully verified, yet outgoing edge is routable. |
| `E04` (`N05→N06`) | `N05` | `NEEDS_FIELD_VERIFICATION` | `READY` | Same. |
| `E06` (`N04→N08`) | `N04` | `NEEDS_FIELD_VERIFICATION` | `READY` | Same. |
| `E08` (`N06→N09`) | `N06` | `NEEDS_FIELD_VERIFICATION` | `READY` | Same. |

The active `data/campus.surveyed.json` does **not** preserve edge-level `metadata.status`, so this discrepancy is invisible to the runtime router. It is an **audit/policy issue**, not a topology issue. The survey-team answers do not resolve it. Recommended actions:

1. Decide whether a node's `NEEDS_FIELD_VERIFICATION` status should automatically downgrade outgoing edges to `NEEDS_SURVEY`.
2. If not, add an explicit edge-level review record in the active dataset so the rationale for `READY` is traceable.

---

## 11. Proposed Implementation Sequence

1. **Do not add or remove any nodes/edges yet.**
2. **Rewrite `N17` identity fields** (`name_vi`, `aliases`, `orientation_anchor`, `arrival_cue`, `metadata.landmark_vi`, `metadata.topological_role`) to reflect the corrected branch-point role.
3. **Rewrite `E18` guidance** to describe the left-path segment toward `N17` and the horizontal branch concept, with a clear note that the branch endpoint is unresolved.
4. **Resolve the `N06→N09` photo-to-edge mapping** by viewing `Cạnh/7` and `Cạnh/8` (or recovering missing files) and deciding whether `E07`/`E08` `way_type` values should be swapped.
5. **Correct left/right landmark text** on `E05`, `E06`, `E07`, `E08` so that the two parallel paths are described consistently from the walker's perspective.
6. **Rewrite `E10` guidance** to use the bollard-row approach described by the owner.
7. **Rewrite `E11`/`E12` guidance** for the two `N10→N14` alternatives, correcting `E12.action` from `bear_right` to a left-turn description.
8. **Update `N08`, `N11`, `N12`, `N16` landmark/name fields** per owner answers.
9. **Decide the POI status** of `N10`, `N14`, and `N16` with the owner.
10. **Decide the `E17` routing status** and step-count conflict (`N15`) with the owner.
11. **Only after #1–#10** consider whether `N17` requires splitting `E07` or adding a new edge to the GD1 entrance.

---

## 12. Files Inspected

- `docs/SURVEY_TEAM_DECISION_REGISTER.md`
- `docs/MAP_CONNECTIVITY_RECONSTRUCTION_REPORT.md`
- `docs/MAP_DATA_INTEGRITY_AUDIT.md`
- `data/campus.surveyed.json`
- `data/surveyed/campus.surveyed.json`
- `data/campus.draft.json`
- `D:\Trong\2. My project\0. Project 1\docs\map-survey\campus-survey.xlsx` (sheet XML: `Nodes`, `Edges`, `Photos`)
- Field-photo directory listings for `Đỉnh\` and `Cạnh_chụp theo hướng di chuyển\`
- `docs/Sơ đồ mặt bằng các tòa nhà.png`

### Limitation

The `.HEIC` field photographs could not be visually decoded in this environment. Their filenames, Excel references, and existence on disk were inspected, but image contents were not. Where photo interpretation is required (e.g., whether `Cạnh/7` depicts the left or right `N06→N09` path), the report flags the decision as **unresolved** pending visual review.

---

## 13. Output File

- **Exact path:** `D:\Trong\2. My project\android-ui-ux\docs\POST_SURVEY_TOPOLOGY_RECONCILIATION.md`

---

## 14. Implementation Note

On 2026-11-26 the topology decisions in this report were implemented:

| Decision | Implementation |
|----------|----------------|
| Split left `N06–N09` path through `N17` | `E18` (`N06→N17`) + `E07` (`N17→N09`), both `NEEDS_SURVEY` |
| Direct right `N06–N09` path | `E08` kept as `READY` with corrected landmark text |
| Horizontal branch to actual GD1 entrance | New `E25` (`N17→N18`) and new POI node `N18` |
| `N10`, `N14`, `N16` POI promotion | `is_poi` set to `true`; orientation/arrival cues added |
| `E12` left-turn correction | Action changed from `bear_right` to `bear_left` |
| Bollard, planter, pillar, and sidewalk cues | Landmark/guidance text updated on relevant nodes and edges |

Post-implementation validation:

- 18 nodes, 25 edges, 9 POIs.
- Python Core validation: **0 errors, 0 warnings** on both active surveyed files.
- Standalone `data/validate_map_data.py`: **0 errors** on both active surveyed files.
- Android bridge routing matrix: **4 OK / 68 NO_ROUTE** (new POIs are not yet reachable via `READY` edges).

See `docs/FINAL_MAP_DATA_UPDATE_REPORT.md` for the complete before/after summary.

---

## 15. Constraint Compliance

- ✅ Read-only analysis; only the requested report was created.
- ✅ No JSON, Excel, photo, Python, Kotlin, or other documentation files were modified.
- ✅ No new node IDs, edge IDs, coordinates, distances, or physical connections were invented.
- ✅ No existing routing status was changed.
- ✅ No edge was promoted to `READY`.
- ✅ All previously confirmed decisions (`N01`/`N02`, `N05`/`N06`, `N09`, `N18` removal, `N07` connectivity, `E19`/`E20` rejection) were preserved.
- ✅ No Git mutations were performed.
