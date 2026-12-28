# VoiceNavigator POI Reachability Diagnostic Report

**Repository:** `D:\Trong\2. My project\android-ui-ux`  
**Inspected Commit:** `f227c89` (`feat(map): reconcile survey-confirmed campus topology`)  
**Dataset Audited:** `data/surveyed/campus.surveyed.json` (byte-identical to `data/campus.surveyed.json`, SHA-256 `5B985AAE03A6BE0CEF16FC26A833FDEE63128A8C8808DDAC5CCA7CA41B32660B`)  
**Config Audited:** `data/surveyed/routing_config.surveyed.json` (byte-identical to `data/routing_config.surveyed.json`)  
**Reference Metadata Source:** `data/campus.draft.json`  
**Analysis Mode:** Read-only diagnostic. No JSON, Python, Kotlin, Excel, existing reports, or Git state were modified.

---

## Executive Summary

Reproducing all $9 \times 8 = 72$ ordered distinct POI pairs directly through the production Android Python bridge (`android/app/src/main/python/campus_nav_android_bridge.py`) with `provenance="surveyed"` confirms:

- **Routing matrix:** **4 `OK` / 68 `NO_ROUTE`** (0 `INSTRUCTION_ERROR`, 0 other status codes).
- **Nodes & POIs:** **18 nodes**, **9 POIs** (`N01`, `N02`, `N10`, `N11`, `N12`, `N13`, `N14`, `N16`, `N18`).
- **Actual edge status count discrepancy:** While earlier reports (and the expected baseline) listed `11 READY / 11 NEEDS_SURVEY / 3 REJECTED`, direct inspection of `data/surveyed/campus.surveyed.json` at commit `f227c89` shows **25 directed edges comprising 10 `READY`, 12 `NEEDS_SURVEY`, and 3 `REJECTED`**. This occurred because `scripts/finalize_survey_map.py` reassigned `E07` (`N06→N09`, previously `READY`) to `N17→N09` (`NEEDS_SURVEY`) and added `E25` (`N17→N18`, `NEEDS_SURVEY`), shifting counts from `11 READY / 10 NEEDS_SURVEY / 3 REJECTED` (24 edges) to `10 READY / 12 NEEDS_SURVEY / 3 REJECTED` (25 edges).

Only 4 of 72 ordered POI pairs succeed because of **three compounding structural causes** plus **one latent instruction-generation defect**:

1. **Fragmented `READY` subgraph (9 Weakly Connected Components, 18 singleton Strongly Connected Components):** Only 10 edges are `READY`. They form two disconnected one-way chains (`WCC 1`: `N01→N03→N04⇒N08→N11→N12`, `WCC 2`: `N02→N05→N06→N09→N13`) plus **7 isolated singleton nodes**, including 4 isolated POIs (`N10`, `N14`, `N16`, `N18`).
2. **100% unidirectional `READY` corridors (zero cycles):** Every `READY` edge is one-way; the only bidirectional pair in the dataset (`N07↔N10`, `N07↔N13`) is entirely `NEEDS_SURVEY`. Consequently, even within `WCC 1` and `WCC 2`, reverse POI pairs (`N11→N01`, `N12→N01`, `N12→N11`, `N13→N02`) fail.
3. **12 `NEEDS_SURVEY` bridge/branch edges gate 16 reachable pairs:** Promoting all 12 existing `NEEDS_SURVEY` edges (without adding any reverse edges) still caps reachability at **18 `OK`** (or **20 `OK`** if `N10.orientation_anchor` is shortened), because the underlying surveyed graph lacks reverse return paths (`N01`/`N02` have 0 incoming edges across all 25 edges; `N14`/`N18` have 0 non-rejected outgoing edges).
4. **Latent `INSTRUCTION_ERROR` constraint on `N10` and `N14`:** `routing_config.surveyed.json` enforces `max_words_per_step = 30`. However, `N10.orientation_anchor` is **32 words** and `N14.orientation_anchor` is **35 words**. Today this is masked by `NO_ROUTE`, but as soon as any outgoing edge from `N10` (`E11`, `E12`, `E22`) or a future outgoing edge from `N14` is promoted to `READY`, `NavigationEngine.find_route()` fails with `RouteStatus.INSTRUCTION_ERROR`.

---

## 1. Production Bridge Reproduction & Graph Inventory

### 1.1 Production Bridge Verification

Executed using `D:\Trong\.venv\Scripts\python.exe` against `campus_nav_android_bridge.list_pois()` and `campus_nav_android_bridge.route(..., provenance="surveyed")`, which constructs `NavigationEngine` with `TopologicalCostModel()` (`routing_status == "READY"` required, unit cost `1.0`) and `InstructionLimits(max_words=30, max_sentences=2)`:

- `provenance`: `"surveyed"`
- `cost_policy`: `"topological_unit_step_count"`
- `pois` (9): `N01`, `N02`, `N10`, `N11`, `N12`, `N13`, `N14`, `N16`, `N18`
- Total ordered distinct POI pairs $(u, v)$ with $u \neq v$: **72**
- Results: **4 `OK`**, **68 `NO_ROUTE`**

### 1.2 Complete Edge Status Inventory (25 Directed Edges)

| Edge | From → To | `routing_status` | `unit_cost` | `action` | `way_type` | `draft` `metadata.status` | Branch / Role |
|---|---|---|---|---|---|---|---|
| `E01` | `N01 → N03` | `READY` | `1.0` | `go_straight` | `sidewalk_curb` | `VISUALLY_OBSERVED` | `B01, B02` |
| `E02` | `N03 → N04` | `READY` | `1.0` | `go_straight` | `open_yard` | `NEEDS_FIELD_VERIFICATION` | `B01, B02` |
| `E03` | `N02 → N05` | `READY` | `1.0` | `go_straight` | `sidewalk_curb` | `VISUALLY_OBSERVED` | `B03` |
| `E04` | `N05 → N06` | `READY` | `1.0` | `go_straight` | `open_yard` | `NEEDS_FIELD_VERIFICATION` | `B03` |
| `E05` | `N04 → N08` | `READY` | `1.0` | `go_straight` | `open_yard` | `VISUALLY_OBSERVED` | `B01, B02` (parallel to `E06`) |
| `E06` | `N04 → N08` | `READY` | `1.0` | `go_straight` | `sidewalk_curb` | `NEEDS_FIELD_VERIFICATION` | `B01, B02` (parallel to `E05`) |
| `E07` | `N17 → N09` | `NEEDS_SURVEY` | `null` | `go_straight` | `open_yard` | `VISUALLY_OBSERVED` | `B04-left` (2nd half) |
| `E08` | `N06 → N09` | `READY` | `1.0` | `go_straight` | `sidewalk_curb` | `NEEDS_FIELD_VERIFICATION` | `B04-right` |
| `E09` | `N08 → N10` | `NEEDS_SURVEY` | `null` | `go_straight` | `open_yard` | `NEEDS_FIELD_VERIFICATION` | `B06, B07` connector |
| `E10` | `N09 → N13` | `READY` | `1.0` | `go_straight` | `sidewalk_curb` | `USER_CONFIRMED` | `B03` (Tòa A approach) |
| `E11` | `N10 → N14` | `NEEDS_SURVEY` | `null` | `enter_door` | `corridor_wall` | `VISUALLY_OBSERVED` | `B06` (Tòa B hallway, ~15cm step) |
| `E12` | `N10 → N14` | `NEEDS_SURVEY` | `null` | `bear_left` | `sidewalk_curb` | `VISUALLY_OBSERVED` | `B07` (outdoor bypass, parallel to `E11`) |
| `E13` | `N08 → N11` | `READY` | `1.0` | `turn_left_90` | `sidewalk_curb` | `VISUALLY_OBSERVED` | `B01, B02` (Tòa I walkway) |
| `E14` | `N11 → N12` | `READY` | `1.0` | `go_straight` | `open_yard` | `VISUALLY_OBSERVED` | `B02, B05` (Tòa I → Tòa C) |
| `E15` | `N12 → N16` | `NEEDS_SURVEY` | `null` | `enter_door` | `corridor_wall` | `VISUALLY_OBSERVED` | `B08` (Tòa C → C-F) |
| `E16` | `N16 → N14` | `NEEDS_SURVEY` | `null` | `go_straight` | `corridor_wall` | `VISUALLY_OBSERVED` | `B08` (Biology ramp) |
| `E17` | `N14 → N15` | `REJECTED` | `null` | `go_straight` | `corridor_wall` | `VISUALLY_OBSERVED` | `B09` (Tòa E stairs) |
| `E18` | `N06 → N17` | `NEEDS_SURVEY` | `null` | `go_straight` | `open_yard` | `NEEDS_FIELD_VERIFICATION` | `B04-left` (1st half) |
| `E19` | `N08 → N07` | `REJECTED` | `null` | `go_straight` | `open_yard` | `REJECTED` | `B10-legacy` (diagonal rejected) |
| `E20` | `N09 → N07` | `REJECTED` | `null` | `go_straight` | `open_yard` | `REJECTED` | `B10-legacy` (diagonal rejected) |
| `E21` | `N07 → N10` | `NEEDS_SURVEY` | `null` | `go_straight` | `open_yard` | `OWNER_CONFIRMED` | `B10` (Flagpole → Tòa B) |
| `E22` | `N10 → N07` | `NEEDS_SURVEY` | `null` | `go_straight` | `open_yard` | `OWNER_CONFIRMED` | `B10` (Tòa B → Flagpole) |
| `E23` | `N07 → N13` | `NEEDS_SURVEY` | `null` | `go_straight` | `open_yard` | `OWNER_CONFIRMED` | `B10` (Flagpole → Tòa A) |
| `E24` | `N13 → N07` | `NEEDS_SURVEY` | `null` | `go_straight` | `open_yard` | `OWNER_CONFIRMED` | `B10` (Tòa A → Flagpole) |
| `E25` | `N17 → N18` | `NEEDS_SURVEY` | `null` | `go_straight` | `open_yard` | `—` (new in `f227c89`) | `B04-branch` (GD1 entrance) |

**Exact Edge Counts:** `10 READY` (`E01, E02, E03, E04, E05, E06, E08, E10, E13, E14`), `12 NEEDS_SURVEY` (`E07, E09, E11, E12, E15, E16, E18, E21, E22, E23, E24, E25`), `3 REJECTED` (`E17, E19, E20`). Total = **25**.

---

## 2. Exact Four Successful Ordered Pairs

| # | Ordered Pair | Complete Node Sequence | Complete Edge Sequence | Topological Cost | Notes |
|---|---|---|---|---:|---|
| 1 | `N01 → N11` | `N01 → N03 → N04 → N08 → N11` | `E01 → E02 → E05 → E13` | `4` | `E05` beats parallel `E06` (`N04→N08`, both cost `1.0`) via stable ascending edge-ID tie-break in `CampusGraph.adjacency` (`src/campus_nav/routing.py:276`). |
| 2 | `N01 → N12` | `N01 → N03 → N04 → N08 → N11 → N12` | `E01 → E02 → E05 → E13 → E14` | `5` | Extends `N01 → N11` across `E14`. |
| 3 | `N02 → N13` | `N02 → N05 → N06 → N09 → N13` | `E03 → E04 → E08 → E10` | `4` | Only `READY` route in East Quad (`WCC 2`). |
| 4 | `N11 → N12` | `N11 → N12` | `E14` | `1` | Single-edge yard crossing from Tòa I to Tòa C. |

*(Data note: `docs/FINAL_MAP_DATA_UPDATE_REPORT.md` §4 tentatively misdescribed the 4th pair as another `N01 → ?` route; production bridge reproduction confirms the 4th pair is `N11 → N12`. Also note an unrelated instruction-text mismatch on `E13`: `action = "turn_left_90"` emits `"Rẽ trái..."` while its updated landmark text says `"Tại N08 rẽ phải..."`.)*

---

## 3. Root-Cause Breakdown of the 68 `NO_ROUTE` Pairs

Every failed pair in the current graph returns `RouteStatus.NO_ROUTE` (`_shortest_path()` returns `None` before `RouteInstructionGenerator.generate()` is reached). Grouping the 68 failures into mutually exclusive primary causes (while recording secondary endpoint and instruction constraints in the full table in Section 12):

| Primary Failure Category | Pair Count | Exact Pairs / Description |
|---|---:|---|
| **1. Intermediate edge is `NEEDS_SURVEY`** | **14** | A non-`REJECTED` directed path exists in the 25-edge graph, but at least one required edge is `NEEDS_SURVEY`: `N01→N10`, `N01→N13`, `N01→N14`, `N01→N16`, `N02→N10`, `N02→N14`, `N02→N18`, `N11→N14`, `N11→N16`, `N12→N14`, `N12→N16`, `N13→N10`, `N13→N14`, `N16→N14`. |
| **2. Intermediate edge is `NEEDS_SURVEY` + latent `INSTRUCTION_ERROR`** | **2** | `N10→N13` (`E22→E23`) and `N10→N14` (`E11` or `E12`). Even if those `NEEDS_SURVEY` edges were promoted to `READY`, `NavigationEngine.find_route()` would still fail with `RouteStatus.INSTRUCTION_ERROR` because `N10.orientation_anchor` is 32 words (`> 30` limit). |
| **3. Wrong edge direction (same `READY` WCC)** | **4** | Origin and destination are in the same `READY` WCC, and a reverse `READY` path exists, but all edges are unidirectional: `N11→N01`, `N12→N01`, `N12→N11` (all `WCC 1`), and `N13→N02` (`WCC 2`). (`N01`/`N02` also have 0 incoming edges; `N12`/`N13` have 0 `READY` outgoing edges.) |
| **4. Wrong edge direction + disconnected `READY` components** | **14** | Origin and destination lie in different `READY` WCCs; a non-`REJECTED` directed path exists in the **reverse** direction (`dest → orig`), while no forward path exists across all 25 edges: `N10→N01`, `N10→N02`, `N13→N01`, `N14→N01`, `N14→N02`, `N14→N10`, `N14→N11`, `N14→N12`, `N14→N13`, `N14→N16`, `N16→N01`, `N16→N11`, `N16→N12`, `N18→N02`. (Additionally `N14.orientation_anchor` is 35 words `> 30`.) |
| **5. No connection between `READY` components (no directed path in either direction)** | **34** | Different `READY` WCCs, and **no directed path exists in either direction** even across all 25 edges (combining missing cross-quad links, zero-indegree sources `N01`/`N02`, zero-outdegree sinks `N14`/`N18`, and unidirectional corridors). |
| **6. Intermediate edge is `REJECTED` (sole blocker)** | **0** | No POI-to-POI pair fails *solely* due to a `REJECTED` edge. `E17` (`N14→N15`) terminates at non-POI sink `N15`; `E19` (`N08→N07`) and `E20` (`N09→N07`) are rejected diagonal alternatives for paths that already have non-rejected `NEEDS_SURVEY` routes (`N08→N10` via `E09`, `N09→N13→N07` via `E10→E24`). |
| **Total `NO_ROUTE`** | **68** | Plus **4 `OK`** = **72 ordered distinct POI pairs**. |

### Other Concrete Routing Constraints Observed

- **`N10` and `N14` exceed `max_words_per_step = 30`:**
  - `N10.orientation_anchor`: **32 words, 2 sentences** — fails `RouteInstructionGenerator._orientation_step()` with `InstructionGenerationError`.
  - `N14.orientation_anchor`: **35 words, 2 sentences** — fails `RouteInstructionGenerator._orientation_step()` with `InstructionGenerationError`.
  - All other 7 POIs (`N01`, `N02`, `N11`, `N12`, `N13`, `N16`, `N18`) and all 9 POIs' `arrival_cue` fields, as well as all 25 edges, pass `InstructionLimits(30, 2)`.
- **Runtime ignores node `status` and metadata:** `NavigationEngine._shortest_path()` checks only `edge.routing_status == "READY"` (`src/campus_nav/routing.py:415`). `list_pois()` returns all nodes with `is_poi == true`, including `NEEDS_SURVEY` POIs (`N10`, `N14`, `N16`) and `PREVIEW_ONLY` POI `N18`.

---

## 4. `READY`-Only Indegree & Outdegree for Every POI (and Non-POI Nodes)

### 4.1 All 9 POIs (`READY`-only vs Non-`REJECTED` vs All-25-Edge)

| POI | `status` | `READY` Indegree (Edges) | `READY` Outdegree (Edges) | `READY` Endpoint Role | Non-`REJECTED` (In, Out) | All-25-Edge (In, Out) |
|---|---|---|---|---|---|---|
| `N01` | `READY` | **0** (`[]`) | **1** (`[E01]`) | **Zero `READY` incoming** (pure source) | `(0, 1)` | `(0, 1)` |
| `N02` | `READY` | **0** (`[]`) | **1** (`[E03]`) | **Zero `READY` incoming** (pure source) | `(0, 1)` | `(0, 1)` |
| `N10` | `NEEDS_SURVEY` | **0** (`[]`) | **0** (`[]`) | **Zero `READY` incoming & outgoing** (isolated) | `(2, 3)` | `(2, 3)` |
| `N11` | `READY` | **1** (`[E13]`) | **1** (`[E14]`) | Transit + destination/origin | `(1, 1)` | `(1, 1)` |
| `N12` | `READY` | **1** (`[E14]`) | **0** (`[]`) | **Zero `READY` outgoing** (`READY` sink) | `(1, 1)` | `(1, 1)` |
| `N13` | `READY` | **1** (`[E10]`) | **0** (`[]`) | **Zero `READY` outgoing** (`READY` sink) | `(2, 1)` | `(2, 1)` |
| `N14` | `NEEDS_SURVEY` | **0** (`[]`) | **0** (`[]`) | **Zero `READY` incoming & outgoing** (isolated) | `(3, 0)` | `(3, 1)` (`E17` `REJECTED`) |
| `N16` | `NEEDS_SURVEY` | **0** (`[]`) | **0** (`[]`) | **Zero `READY` incoming & outgoing** (isolated) | `(1, 1)` | `(1, 1)` |
| `N18` | `PREVIEW_ONLY` | **0** (`[]`) | **0** (`[]`) | **Zero `READY` incoming & outgoing** (isolated) | `(1, 0)` | `(1, 0)` |

### 4.2 Summary of Zero-Degree POIs (`READY`-only)

- **Zero `READY` incoming edges only:** `N01`, `N02` (2 POIs — cannot be destinations in any `READY` route).
- **Zero `READY` outgoing edges only:** `N12`, `N13` (2 POIs — cannot be origins in any `READY` route).
- **Both zero `READY` incoming AND zero `READY` outgoing edges (isolated):** `N10`, `N14`, `N16`, `N18` (4 POIs — cannot participate in any `READY` route).
- **Only 1 POI (`N11`)** has both `READY` indegree $\ge 1$ and `READY` outdegree $\ge 1$.

*(Non-POI `READY`-only degrees for completeness: `N03` `(1,1)`, `N04` `(1,2)`, `N05` `(1,1)`, `N06` `(1,1)`, `N07` `(0,0)`, `N08` `(2,1)`, `N09` `(1,1)`, `N15` `(0,0)`, `N17` `(0,0)`.)*

---

## 5. `READY`-Only Weakly and Strongly Connected Components

### 5.1 `READY`-Only Weakly Connected Components (9 Total)

| Component | Size | Nodes | POIs in Component | `READY` Edges |
|---|---:|---|---|---|
| **WCC 1 (West Quad)** | 6 | `N01, N03, N04, N08, N11, N12` | `N01, N11, N12` | `E01, E02, E05, E06, E13, E14` |
| **WCC 2 (East Quad)** | 5 | `N02, N05, N06, N09, N13` | `N02, N13` | `E03, E04, E08, E10` |
| **WCC 3** | 1 | `N07` *(non-POI, `PREVIEW_ONLY`)* | — | — |
| **WCC 4** | 1 | `N10` | `N10` | — |
| **WCC 5** | 1 | `N14` | `N14` | — |
| **WCC 6** | 1 | `N15` *(non-POI, `REJECTED`)* | — | — |
| **WCC 7** | 1 | `N16` | `N16` | — |
| **WCC 8** | 1 | `N17` *(non-POI, `READY`)* | — | — |
| **WCC 9** | 1 | `N18` | `N18` | — |

*(Comparison: Over **all 25 edges**, the graph forms **1 WCC** of all 18 nodes. Over **non-`REJECTED` edges** (22 edges), it forms **2 WCCs**: `{N01..N14, N16, N17, N18}` (17 nodes) and singleton `{N15}`.)*

### 5.2 `READY`-Only Strongly Connected Components (18 Singletons)

- **18 singleton SCCs:** `['N01']`, `['N02']`, `['N03']`, `['N04']`, `['N05']`, `['N06']`, `['N07']`, `['N08']`, `['N09']`, `['N10']`, `['N11']`, `['N12']`, `['N13']`, `['N14']`, `['N15']`, `['N16']`, `['N17']`, `['N18']`.
- **0 non-trivial SCCs** (size $> 1$): the `READY` subgraph is a strict DAG with zero cycles. Therefore no mutual/round-trip POI pair `(A→B and B→A)` is routable.

---

## 6. Individual Reachability Traces: `N10`, `N14`, `N16`, and `N18`

### 6.1 `N10` (Bồn cây trước Tòa B — `status: NEEDS_SURVEY`, `is_poi: true`)

- **Incident edges:**
  - Incoming: `E09` (`N08→N10`, `NEEDS_SURVEY`), `E21` (`N07→N10`, `NEEDS_SURVEY`).
  - Outgoing: `E11` (`N10→N14`, `NEEDS_SURVEY`), `E12` (`N10→N14`, `NEEDS_SURVEY`), `E22` (`N10→N07`, `NEEDS_SURVEY`).
- **`READY`-only reachability:** **0/8 incoming, 0/8 outgoing** (isolated `WCC 4`).
- **Full non-`REJECTED` reachability:**
  - Reachable **into** `N10` from: `N01` (via `E09`), `N02` (via `E08→E10→E24→E21`), `N13` (via `E24→E21`). Cannot be reached from `N11`, `N12`, `N14`, `N16`, `N18` (no path back to `N08` or `N07`/`N13`).
  - Reachable **out of** `N10` to: `N13` (`E22→E23`), `N14` (`E11` or `E12`). Cannot reach `N01, N02, N11, N12, N16, N18` (no `N10→N08`, no `N14→N16`, no `N07/N13→N09`).
- **Latent blocker:** `N10.orientation_anchor` is **32 words** (`> 30` limit), so even with `E11`/`E12`/`E22` promoted, `N10 → N13` and `N10 → N14` raise `INSTRUCTION_ERROR`.

### 6.2 `N14` (Giao Tòa B và Tòa F — `status: NEEDS_SURVEY`, `is_poi: true`)

- **Incident edges:**
  - Incoming: `E11` (`N10→N14`, `NEEDS_SURVEY`), `E12` (`N10→N14`, `NEEDS_SURVEY`), `E16` (`N16→N14`, `NEEDS_SURVEY`).
  - Outgoing: `E17` (`N14→N15`, `REJECTED` — stairs to non-POI `N15`). **Zero non-`REJECTED` outgoing edges.**
- **`READY`-only reachability:** **0/8 incoming, 0/8 outgoing** (isolated `WCC 5`).
- **Full non-`REJECTED` reachability:**
  - Reachable **into** `N14` from 6 POIs: `N01` (via `E09→E11/E12` or `E13→E14→E15→E16`), `N02` (via `E10→E24→E21→E11/E12`), `N10` (`E11`/`E12`), `N11` (`E14→E15→E16`), `N12` (`E15→E16`), `N13` (`E24→E21→E11/E12`), `N16` (`E16`) — actually **7 POIs** (`N01, N02, N10, N11, N12, N13, N16`); only `N18` cannot reach `N14`.
  - Reachable **out of** `N14`: **0/8 POIs** (topological sink in the non-`REJECTED` graph).
- **Latent blocker:** `N14.orientation_anchor` is **35 words** (`> 30` limit).

### 6.3 `N16` (Giao Tòa C và Tòa F — `status: NEEDS_SURVEY`, `is_poi: true`)

- **Incident edges:**
  - Incoming: `E15` (`N12→N16`, `NEEDS_SURVEY`).
  - Outgoing: `E16` (`N16→N14`, `NEEDS_SURVEY`).
- **`READY`-only reachability:** **0/8 incoming, 0/8 outgoing** (isolated `WCC 7`).
- **Full non-`REJECTED` reachability:**
  - Reachable **into** `N16` from 3 POIs: `N01`, `N11`, `N12` (all funnel through `N12 → E15 → N16`).
  - Reachable **out of** `N16` to 1 POI: `N14` (`E16`). Because `N14` has no non-`REJECTED` outgoing edges, `N16` cannot reach any other POI (`N01, N02, N10, N11, N12, N13, N18`).
- **Note on `N16` anchors:** `N16.orientation_anchor` is 29 words / 2 sentences (`<= 30`), so `N16 → N14` succeeds cleanly once `E16` is promoted.

### 6.4 `N18` (Lối vào Giảng đường 1 — `status: PREVIEW_ONLY`, `is_poi: true`)

- **Incident edges:**
  - Incoming: `E25` (`N17→N18`, `NEEDS_SURVEY`) — **sole incoming edge**.
  - Outgoing: **None (0 edges)** — strict topological sink.
- **`READY`-only reachability:** **0/8 incoming, 0/8 outgoing** (isolated `WCC 9`).
- **Full non-`REJECTED` reachability:**
  - Reachable **into** `N18` from **1 POI only**: `N02` (`N02 → E03 → N05 → E04 → N06 → E18(NEEDS_SURVEY) → N17 → E25(NEEDS_SURVEY) → N18`). No other POI can reach `N06`.
  - Reachable **out of** `N18`: **0/8 POIs** (no outgoing edge exists).

---

## 7. Trace of `N17 → N18` and Exact Impact of `E25`

- **Node `N17`** (`Khe giữa hai bồn cây Giảng đường 1 (nhánh trái)`, `status: READY`, `is_poi: false`):
  - Incoming: `E18` (`N06→N17`, `NEEDS_SURVEY`).
  - Outgoing: `E07` (`N17→N09`, `NEEDS_SURVEY`) and `E25` (`N17→N18`, `NEEDS_SURVEY`).
  - Currently `READY` indegree = 0 and `READY` outdegree = 0 (`WCC 8`), so `N17` is unreachable from `WCC 2` (`N02→N05→N06`) even though `N06` is `READY`-reachable from `N02`.
- **Exact effect of `E25` (`N17→N18`, `NEEDS_SURVEY`) recalculated via production bridge:**
  - **Current state (`E18=NEEDS_SURVEY`, `E25=NEEDS_SURVEY`):** `N18` is completely unreachable (**4 `OK` / 68 `NO_ROUTE`**).
  - **Hypothetical `E25` alone promoted to `READY` (`E18` still `NEEDS_SURVEY`):** **4 `OK` / 68 `NO_ROUTE`** (+0 new pairs), because `N17` has 0 `READY` incoming edges.
  - **Hypothetical `E18 + E25` both promoted to `READY`:** **5 `OK` / 67 `NO_ROUTE`** (**+1 new pair**: `N02 → N18` via `E03 → E04 → E18 → E25`, cost `4`).
  - **Hypothetical `E18 + E07 + E25` promoted:** Still **5 `OK` / 67 `NO_ROUTE`** (`E07` adds an alternative `N06→N17→N09` path, but `E08` already connects `N06→N09` as `READY` with lower cost `1` vs `2`).
  - **Hypothetical all 12 `NEEDS_SURVEY` promoted except `E25` vs including `E25`:** `17 OK` without `E25` vs `18 OK` with `E25` — `E25`'s maximum marginal contribution across the entire existing graph is **strictly 1 destination pair (`N02 → N18`)**, because `N02` is the only POI that can reach `N06→N17` and `N18` has 0 outgoing edges.

---

## 8. `N10–N14` Alternatives (`E11` vs `E12`) Assessment

Owner confirmation (`docs/SURVEY_TEAM_DECISION_REGISTER.md` Q08, `docs/POST_SURVEY_TOPOLOGY_RECONCILIATION.md` §6) defines two routes from `N10` to `N14`:
- **Alternative A (`E11`, `N10→N14`):** Straight through Building B hallway.
- **Alternative B (`E12`, `N10→N14`):** Outside road alongside Building B hallway, then turn **left** into the hallway to reach `N14`.

Inspection of `data/surveyed/campus.surveyed.json` at `f227c89`:

1. **Direction (`from_id` → `to_id`):** Both `E11` and `E12` are directed `N10 → N14`, matching the owner-confirmed forward direction. Neither has a reverse `N14 → N10` edge.
2. **Action & Landmark Match:**
   - `E11`: `action = "enter_door"`, `way_type = "corridor_wall"`, landmark `"Đi thẳng qua hành lang Tòa B, tường bên trái và cột tròn"`, accessibility note warns of the `~15cm` step at the ATM fork. **Consistent** with Alternative A.
   - `E12`: `action` was corrected from `"bear_right"` to `"bear_left"` in `f227c89`; landmark `"Đi đường ngoài dọc hành lang Tòa B, gần Tòa B thì rẽ trái vào hành lang để đến N14"`, accessibility note explains the flat outdoor asphalt bypass avoiding indoor stairs (minor capitalization typo `"ngoài trờI"`). **Directionally consistent** with Alternative B, though `way_type = "sidewalk_curb"` aggregates both the outdoor road segment and the final hallway entry into one edge.
3. **Three practical routing issues on `E11`/`E12`:**
   - Both are `NEEDS_SURVEY`, so neither is active.
   - If either is promoted without shortening `N10.orientation_anchor` (32 words `> 30`), `N10 → N14` returns **`INSTRUCTION_ERROR`**, not `OK`.
   - Under `TopologicalCostModel`, both have `unit_cost = 1.0`. If both `E11` and `E12` were `READY`, `CampusGraph.adjacency` sorts edges by `id`, so `E11` (the corridor with the `~15cm` ATM step) would **always** win the tie-break over `E12` (the step-free bypass) for any route traversing `N10 → N14`.

---

## 9. `E02`, `E04`, `E06`, `E08` Source-Metadata Conflict Recheck

Rechecking `data/surveyed/campus.surveyed.json` against `data/campus.draft.json`:

| Edge | From → To | Active `routing_status` | Draft `edge.metadata.status` | Draft `photo_refs` | Endpoint Node `status` vs `metadata.status` | Active Routes Using Edge |
|---|---|---|---|---|---|---|
| `E02` | `N03 → N04` | `READY` | `NEEDS_FIELD_VERIFICATION` | `["5.cạnh (ghost)"]` | `N03`: `READY` / `VISUALLY_OBSERVED`; `N04`: `READY` / `NEEDS_FIELD_VERIFICATION` (`3.đỉnh` missing) | `N01→N11`, `N01→N12` |
| `E04` | `N05 → N06` | `READY` | `NEEDS_FIELD_VERIFICATION` | `["12.đỉnh (ghost)"]` | `N05`: `READY` / `NEEDS_FIELD_VERIFICATION` (`12.đỉnh` missing); `N06`: `READY` / `NEEDS_FIELD_VERIFICATION` (`12.đỉnh` missing) | `N02→N13` |
| `E06` | `N04 → N08` | `READY` | `NEEDS_FIELD_VERIFICATION` | `["5.cạnh (ghost)"]` | `N04`: `READY` / `NEEDS_FIELD_VERIFICATION` (`3.đỉnh` missing); `N08`: `READY` / `VISUALLY_OBSERVED` | None today (`E05 < E06` tie-break picks `E05`) |
| `E08` | `N06 → N09` | `READY` | `NEEDS_FIELD_VERIFICATION` | `["8.cạnh (ghost)"]` | `N06`: `READY` / `NEEDS_FIELD_VERIFICATION` (`12.đỉnh` missing); `N09`: `READY` / `VISUALLY_OBSERVED` | `N02→N13` |

**Findings:**
- **3 of the 4 currently successful routes (`N01→N11`, `N01→N12`, `N02→N13`) traverse conflicted edges (`E02`, `E04`, `E08`)** whose draft source metadata is `NEEDS_FIELD_VERIFICATION` with missing ("ghost") photo references (`5.cạnh`, `12.đỉnh`, `8.cạnh`), and whose active `metadata` omits `metadata.status` entirely.
- Only `N11 → N12` (`E14`) avoids conflicted edges, though its destination `N12` also has `status = "READY"` vs `N12.metadata.status = "NEEDS_FIELD_VERIFICATION"` (`7.đỉnh` missing on disk, corroborated by `7a.đỉnh` and `Cạnh/11`).
- Note also for `E08`: after `E07` (`N17→N09`) was downgraded to `NEEDS_SURVEY` in `f227c89`, `E08` became the **sole `READY` bridge** from `N06` to `N09 → N13`, despite `8.cạnh` being missing on disk.

---

## 10. Genuine Missing Connectivity vs Data-Status Restrictions

| Barrier Type | Exact Scope in Dataset | Impact on 68 `NO_ROUTE` Pairs |
|---|---|---|
| **A. Data-status restrictions (`NEEDS_SURVEY` edges)** | 12 existing directed edges (`E07, E09, E11, E12, E15, E16, E18, E21, E22, E23, E24, E25`) already exist in `campus.surveyed.json` with defined endpoints, actions, and landmarks, but are excluded by `routing_status = "NEEDS_SURVEY"`. | Directly blocks **16 POI pairs** (14 pure `NEEDS_SURVEY`, plus 2 `N10→N13`, `N10→N14` that also hit the `N10` 32-word limit). |
| **B. Genuine missing surveyed connectivity (unidirectional graph / missing reverse or cross-campus edges)** | **21 of 25 edges are strictly unidirectional** (only `N07↔N10` and `N07↔N13` are bidirectional). There are **no surveyed reverse edges** for `E01–E18` or `E25`; `N01`/`N02` have 0 incoming edges; `N14`/`N18` have 0 non-rejected outgoing edges; and there is no surveyed non-rejected path from `N13`/`N07` back to `N09`/`N06` or from `N14`/`N10` back to `N08`/`N11`/`N12`. | Blocks the remaining **52 POI pairs** (**18** reverse-direction failures + **34** no-path-in-either-direction failures). Even promoting all 12 `NEEDS_SURVEY` edges leaves **52 `NO_ROUTE`** pairs. |
| **C. Intentional safety exclusions (`REJECTED` edges)** | `E17` (`N14→N15`, stairs to Tòa E), `E19` (`N08→N07`, unguided diagonal), `E20` (`N09→N07`, unguided diagonal). | Blocks **0** POI-to-POI pairs uniquely (all 3 are safety/topology exclusions, not pending data gaps). |
| **D. Instruction-length configuration defect** | `N10.orientation_anchor` (32 words) and `N14.orientation_anchor` (35 words) exceed `max_words_per_step = 30`. | Latent `INSTRUCTION_ERROR` affecting `N10 → *` (2 existing paths) and any future `N14 → *` reverse routes. |

---

## 11. Minimal Survey Tasks & Recalculated Hypothetical Improvements

All counts below are **hypothetical** and were **recalculated using the actual production `campus_nav_android_bridge.route()`** on temporary in-memory copies (no repository files were edited).

### 11.1 Part A — Hypothetical Promotion of Existing `NEEDS_SURVEY` Edges Only (No New Edges Added)

| Survey Task / Hypothetical `READY` Promotion Set | Edges Surveyed | Resulting Matrix (72 pairs) | Net Gain | Newly Unlocked POI Pairs |
|---|---:|---|---:|---|
| **Baseline (actual `f227c89`)** | 0 | **4 `OK` / 68 `NO_ROUTE`** | — | — |
| **Task 1 (Best 1-edge):** `E15` (`N12→N16`) | 1 | **7 `OK` / 65 `NO_ROUTE`** | **+3** | `N01→N16`, `N11→N16`, `N12→N16` |
| **Task 2 (Best 2-edge, Branch B08):** `E15 + E16` (`N12→N16→N14`) | 2 | **11 `OK` / 61 `NO_ROUTE`** | **+7** | Adds `N01→N14`, `N11→N14`, `N12→N14`, `N16→N14` |
| **Task 3 (Best 3-edge):** `E09 + E15 + E16` | 3 | **12 `OK` / 60 `NO_ROUTE`** | **+8** | Adds `N01→N10` |
| **Task 4 (Best 4-edge):** `E15 + E16 + E21 + E24` | 4 | **13 `OK` / 59 `NO_ROUTE`** | **+9** | Adds `N02→N10`, `N13→N10` |
| **Task 5 (Best 5-edge):** `E11` *(or `E12`)* `+ E15 + E16 + E21 + E24` | 5 | **15 `OK` / 56 `NO_ROUTE` / 1 `INSTRUCTION_ERROR`** *(or **16 `OK`** if `N10` anchor trimmed $\le 30$ words)* | **+11** *(+12 w/ anchor fix)* | Adds `N02→N14`, `N13→N14` *(+ `N10→N14` w/ anchor fix)* |
| **Task 6 (Best 6-edge):** `E09 + E11` *(or `E12`)* `+ E15 + E16 + E21 + E24` | 6 | **16 `OK` / 55 `NO_ROUTE` / 1 `INSTRUCTION_ERROR`** *(or **17 `OK`** w/ `N10` anchor fix)* | **+12** *(+13 w/ anchor fix)* | Adds `N01→N10` *(+ `N10→N14` w/ anchor fix)* |
| **Task 7 (GD1 Branch):** `E18 + E25` (`N06→N17→N18`) | 2 | **5 `OK` / 67 `NO_ROUTE`** | **+1** | `N02→N18` |
| **Ceiling (All 12 `NEEDS_SURVEY` → `READY`)** | 12 | **18 `OK` / 52 `NO_ROUTE` / 2 `INSTRUCTION_ERROR`** *(or **20 `OK` / 52 `NO_ROUTE`** w/ `N10` anchor fix)* | **+14** *(+16 w/ anchor fix)* | Adds `N01→N13`, `N02→N18` *(+ `N10→N13`, `N10→N14` w/ anchor fix)* |

**Key takeaway for existing edges:** Surveying **Branch B08 (`E15`, `E16`: Tòa C → C-F → B-F)** is by far the smallest high-yield survey task — **2 edges unlock +7 routes** (nearly tripling usable routes from 4 to 11), and requires no anchor-length changes (`N16.orientation_anchor` is already 29 words).

### 11.2 Part B — Required Non-Survey Text Fix (Precondition for `N10` and `N14` Origins)

- Trim `N10.orientation_anchor` (32 words $\rightarrow \le 30$ words) and `N14.orientation_anchor` (35 words $\rightarrow \le 30$ words) in `data/surveyed/campus.surveyed.json` (and draft sync) so `RouteInstructionGenerator` does not raise `INSTRUCTION_ERROR` when routing starts at `N10` or `N14`.

### 11.3 Part C — Hypothetical New Reverse-Edge Field Surveys (Not Currently in Dataset)

Because all non-`N07` corridors are unidirectional, breaking past the **20 `OK`** ceiling requires **new field surveys of reverse directions** (with independent reverse-specific tactile cues, never mirrored automatically):

- **Smallest high-leverage reverse survey (`N10 → N08`, reverse of `E09`):** If `E09, E15, E16, E21–E24` are promoted AND a newly surveyed reverse edge `N10 → N08` is added (plus `N10` anchor fix), routing jumps to **28 `OK` / 44 `NO_ROUTE`** (**+24** over baseline; without `N10` anchor fix: `23 OK / 44 NO_ROUTE / 5 INSTRUCTION_ERROR`), because East/Central POIs (`N02`, `N13`, `N10`) can now enter the West/North corridor (`N08→N11→N12→N16→N14`).
- **Adding reverse of North Corridor (`N14→N16`, `N16→N12`, plus `E11`)** on top of the above yields **31 `OK` / 41 `NO_ROUTE`**.
- **Full non-`REJECTED` bidirectional campus network** (all 12 `NEEDS_SURVEY` edges verified + reverse edges surveyed for every non-`REJECTED` corridor + `N10`/`N14` anchor fix) yields **72 `OK` / 0 `NO_ROUTE`**.

---

## 12. Complete 72-Ordered-Pair Routing Matrix

Exact output from `campus_nav_android_bridge.route()` for all 72 ordered distinct POI pairs (`4 OK` / `68 NO_ROUTE`):

| # | Origin | Destination | Bridge Result | Primary Cause | Detailed Graph & Constraint Evidence |
|---:|---|---|---|---|---|
| 1 | `N01` | `N02` | `NO_ROUTE` | No connection between `READY` components | WCC 1 vs WCC 2; no directed path in either direction across all 25 edges. `N02` READY indeg=0 (0 incoming edges). |
| 2 | `N01` | `N10` | `NO_ROUTE` | Intermediate edge is `NEEDS_SURVEY` | Directed path exists (`E01(READY) -> E02(READY) -> E05(READY) -> E09(NEEDS_SURVEY)`), blocked by `NEEDS_SURVEY` edge `E09`. |
| 3 | `N01` | `N11` | **OK** (cost 4) | — | `E01 -> E02 -> E05 -> E13` (`N01 -> N03 -> N04 -> N08 -> N11`) |
| 4 | `N01` | `N12` | **OK** (cost 5) | — | `E01 -> E02 -> E05 -> E13 -> E14` (`N01 -> N03 -> N04 -> N08 -> N11 -> N12`) |
| 5 | `N01` | `N13` | `NO_ROUTE` | Intermediate edge is `NEEDS_SURVEY` | Directed path exists (`E01(READY) -> E02(READY) -> E05(READY) -> E09(NEEDS_SURVEY) -> E22(NEEDS_SURVEY) -> E23(NEEDS_SURVEY)`), blocked by `E09, E22, E23`. |
| 6 | `N01` | `N14` | `NO_ROUTE` | Intermediate edge is `NEEDS_SURVEY` | Directed paths exist (`... -> E05 -> E09(NS) -> E11(NS)` or `... -> E13 -> E14 -> E15(NS) -> E16(NS)`), blocked by `NEEDS_SURVEY` edges. |
| 7 | `N01` | `N16` | `NO_ROUTE` | Intermediate edge is `NEEDS_SURVEY` | Directed path exists (`E01(READY) -> E02(READY) -> E05(READY) -> E13(READY) -> E14(READY) -> E15(NEEDS_SURVEY)`), blocked by `E15`. |
| 8 | `N01` | `N18` | `NO_ROUTE` | No connection between `READY` components | WCC 1 vs WCC 9; no directed path in either direction across all 25 edges. `N18` READY indeg=0. |
| 9 | `N02` | `N01` | `NO_ROUTE` | No connection between `READY` components | WCC 2 vs WCC 1; no directed path in either direction across all 25 edges. `N01` READY indeg=0 (0 incoming edges). |
| 10 | `N02` | `N10` | `NO_ROUTE` | Intermediate edge is `NEEDS_SURVEY` | Directed path exists (`E03(READY) -> E04(READY) -> E08(READY) -> E10(READY) -> E24(NEEDS_SURVEY) -> E21(NEEDS_SURVEY)`), blocked by `E24, E21`. |
| 11 | `N02` | `N11` | `NO_ROUTE` | No connection between `READY` components | WCC 2 vs WCC 1; no directed path in either direction across all 25 edges. |
| 12 | `N02` | `N12` | `NO_ROUTE` | No connection between `READY` components | WCC 2 vs WCC 1; no directed path in either direction across all 25 edges. |
| 13 | `N02` | `N13` | **OK** (cost 4) | — | `E03 -> E04 -> E08 -> E10` (`N02 -> N05 -> N06 -> N09 -> N13`) |
| 14 | `N02` | `N14` | `NO_ROUTE` | Intermediate edge is `NEEDS_SURVEY` | Directed path exists (`E03(READY) -> E04(READY) -> E08(READY) -> E10(READY) -> E24(NEEDS_SURVEY) -> E21(NEEDS_SURVEY) -> E11(NEEDS_SURVEY)`), blocked by `E24, E21, E11` (or `E12`). |
| 15 | `N02` | `N16` | `NO_ROUTE` | No connection between `READY` components | WCC 2 vs WCC 7; no directed path in either direction across all 25 edges. `N16` READY indeg=0. |
| 16 | `N02` | `N18` | `NO_ROUTE` | Intermediate edge is `NEEDS_SURVEY` | Directed path exists (`E03(READY) -> E04(READY) -> E18(NEEDS_SURVEY) -> E25(NEEDS_SURVEY)`), blocked by `E18, E25`. |
| 17 | `N10` | `N01` | `NO_ROUTE` | Wrong edge direction + disconnected `READY` components | WCC 4 vs WCC 1; reverse non-REJECTED path `N01->N10` exists (`E01 -> E02 -> E05 -> E09(NS)`), no forward path. `N10` READY outdeg=0; `N01` indeg=0. |
| 18 | `N10` | `N02` | `NO_ROUTE` | Wrong edge direction + disconnected `READY` components | WCC 4 vs WCC 2; reverse non-REJECTED path `N02->N10` exists (`E03 -> E04 -> E08 -> E10 -> E24(NS) -> E21(NS)`), no forward path. `N10` READY outdeg=0; `N02` indeg=0. |
| 19 | `N10` | `N11` | `NO_ROUTE` | No connection between `READY` components | WCC 4 vs WCC 1; no directed path in either direction across all 25 edges. `N10` READY outdeg=0. |
| 20 | `N10` | `N12` | `NO_ROUTE` | No connection between `READY` components | WCC 4 vs WCC 1; no directed path in either direction across all 25 edges. `N10` READY outdeg=0. |
| 21 | `N10` | `N13` | `NO_ROUTE` | Intermediate edge is `NEEDS_SURVEY` (+ latent `INSTRUCTION_ERROR`) | Directed path `E22(NEEDS_SURVEY) -> E23(NEEDS_SURVEY)` blocked by `E22, E23`; additionally `N10.orientation_anchor` is 32 words (`>30` limit). |
| 22 | `N10` | `N14` | `NO_ROUTE` | Intermediate edge is `NEEDS_SURVEY` (+ latent `INSTRUCTION_ERROR`) | Directed paths `E11(NEEDS_SURVEY)` and `E12(NEEDS_SURVEY)` blocked; additionally `N10.orientation_anchor` is 32 words (`>30` limit). |
| 23 | `N10` | `N16` | `NO_ROUTE` | No connection between `READY` components | WCC 4 vs WCC 7; no directed path in either direction across all 25 edges. `N10` READY outdeg=0; `N16` READY indeg=0. |
| 24 | `N10` | `N18` | `NO_ROUTE` | No connection between `READY` components | WCC 4 vs WCC 9; no directed path in either direction across all 25 edges. `N10` READY outdeg=0; `N18` READY indeg=0. |
| 25 | `N11` | `N01` | `NO_ROUTE` | Wrong edge direction (same `READY` WCC) | Both in WCC 1; only reverse `READY` path `N01->N11` exists (`E01 -> E02 -> E05 -> E13`). `N01` indeg=0. |
| 26 | `N11` | `N02` | `NO_ROUTE` | No connection between `READY` components | WCC 1 vs WCC 2; no directed path in either direction across all 25 edges. `N02` READY indeg=0 (0 incoming edges). |
| 27 | `N11` | `N10` | `NO_ROUTE` | No connection between `READY` components | WCC 1 vs WCC 4; no directed path in either direction across all 25 edges. `N10` READY indeg=0. |
| 28 | `N11` | `N12` | **OK** (cost 1) | — | `E14` (`N11 -> N12`) |
| 29 | `N11` | `N13` | `NO_ROUTE` | No connection between `READY` components | WCC 1 vs WCC 2; no directed path in either direction across all 25 edges. |
| 30 | `N11` | `N14` | `NO_ROUTE` | Intermediate edge is `NEEDS_SURVEY` | Directed path exists (`E14(READY) -> E15(NEEDS_SURVEY) -> E16(NEEDS_SURVEY)`), blocked by `E15, E16`. |
| 31 | `N11` | `N16` | `NO_ROUTE` | Intermediate edge is `NEEDS_SURVEY` | Directed path exists (`E14(READY) -> E15(NEEDS_SURVEY)`), blocked by `E15`. |
| 32 | `N11` | `N18` | `NO_ROUTE` | No connection between `READY` components | WCC 1 vs WCC 9; no directed path in either direction across all 25 edges. `N18` READY indeg=0. |
| 33 | `N12` | `N01` | `NO_ROUTE` | Wrong edge direction (same `READY` WCC) | Both in WCC 1; only reverse `READY` path `N01->N12` exists (`E01 -> E02 -> E05 -> E13 -> E14`). `N12` READY outdeg=0; `N01` indeg=0. |
| 34 | `N12` | `N02` | `NO_ROUTE` | No connection between `READY` components | WCC 1 vs WCC 2; no directed path in either direction across all 25 edges. `N12` READY outdeg=0; `N02` indeg=0. |
| 35 | `N12` | `N10` | `NO_ROUTE` | No connection between `READY` components | WCC 1 vs WCC 4; no directed path in either direction across all 25 edges. `N12` READY outdeg=0; `N10` READY indeg=0. |
| 36 | `N12` | `N11` | `NO_ROUTE` | Wrong edge direction (same `READY` WCC) | Both in WCC 1; only reverse `READY` path `N11->N12` exists (`E14`). `N12` READY outdeg=0. |
| 37 | `N12` | `N13` | `NO_ROUTE` | No connection between `READY` components | WCC 1 vs WCC 2; no directed path in either direction across all 25 edges. `N12` READY outdeg=0. |
| 38 | `N12` | `N14` | `NO_ROUTE` | Intermediate edge is `NEEDS_SURVEY` | Directed path exists (`E15(NEEDS_SURVEY) -> E16(NEEDS_SURVEY)`), blocked by `E15, E16`. |
| 39 | `N12` | `N16` | `NO_ROUTE` | Intermediate edge is `NEEDS_SURVEY` | Directed path exists (`E15(NEEDS_SURVEY)`), blocked by `E15`. |
| 40 | `N12` | `N18` | `NO_ROUTE` | No connection between `READY` components | WCC 1 vs WCC 9; no directed path in either direction across all 25 edges. `N12` READY outdeg=0; `N18` READY indeg=0. |
| 41 | `N13` | `N01` | `NO_ROUTE` | Wrong edge direction + disconnected `READY` components | WCC 2 vs WCC 1; reverse non-REJECTED path `N01->N13` exists (`E01 -> E02 -> E05 -> E09(NS) -> E22(NS) -> E23(NS)`), no forward path. `N13` READY outdeg=0; `N01` indeg=0. |
| 42 | `N13` | `N02` | `NO_ROUTE` | Wrong edge direction (same `READY` WCC) | Both in WCC 2; only reverse `READY` path `N02->N13` exists (`E03 -> E04 -> E08 -> E10`). `N13` READY outdeg=0; `N02` indeg=0. |
| 43 | `N13` | `N10` | `NO_ROUTE` | Intermediate edge is `NEEDS_SURVEY` | Directed path exists (`E24(NEEDS_SURVEY) -> E21(NEEDS_SURVEY)`), blocked by `E24, E21`. |
| 44 | `N13` | `N11` | `NO_ROUTE` | No connection between `READY` components | WCC 2 vs WCC 1; no directed path in either direction across all 25 edges. `N13` READY outdeg=0. |
| 45 | `N13` | `N12` | `NO_ROUTE` | No connection between `READY` components | WCC 2 vs WCC 1; no directed path in either direction across all 25 edges. `N13` READY outdeg=0. |
| 46 | `N13` | `N14` | `NO_ROUTE` | Intermediate edge is `NEEDS_SURVEY` | Directed path exists (`E24(NEEDS_SURVEY) -> E21(NEEDS_SURVEY) -> E11(NEEDS_SURVEY)`), blocked by `E24, E21, E11` (or `E12`). |
| 47 | `N13` | `N16` | `NO_ROUTE` | No connection between `READY` components | WCC 2 vs WCC 7; no directed path in either direction across all 25 edges. `N13` READY outdeg=0; `N16` READY indeg=0. |
| 48 | `N13` | `N18` | `NO_ROUTE` | No connection between `READY` components | WCC 2 vs WCC 9; no directed path in either direction across all 25 edges. `N13` READY outdeg=0; `N18` READY indeg=0. |
| 49 | `N14` | `N01` | `NO_ROUTE` | Wrong edge direction + disconnected `READY` components | WCC 5 vs WCC 1; reverse non-REJECTED path `N01->N14` exists, no forward path. `N14` has 0 non-REJECTED outgoing edges (`E17` `REJECTED` to `N15`); `N01` indeg=0; `N14.orientation_anchor` is 35 words (`>30`). |
| 50 | `N14` | `N02` | `NO_ROUTE` | Wrong edge direction + disconnected `READY` components | WCC 5 vs WCC 2; reverse non-REJECTED path `N02->N14` exists, no forward path. `N14` has 0 non-REJECTED outgoing edges; `N02` indeg=0; `N14.orientation_anchor` is 35 words (`>30`). |
| 51 | `N14` | `N10` | `NO_ROUTE` | Wrong edge direction + disconnected `READY` components | WCC 5 vs WCC 4; reverse non-REJECTED path `N10->N14` exists (`E11(NS)`/`E12(NS)`), no forward path. `N14` has 0 non-REJECTED outgoing edges; `N14.orientation_anchor` is 35 words (`>30`). |
| 52 | `N14` | `N11` | `NO_ROUTE` | Wrong edge direction + disconnected `READY` components | WCC 5 vs WCC 1; reverse non-REJECTED path `N11->N14` exists (`E14 -> E15(NS) -> E16(NS)`), no forward path. `N14` has 0 non-REJECTED outgoing edges; `N14.orientation_anchor` is 35 words (`>30`). |
| 53 | `N14` | `N12` | `NO_ROUTE` | Wrong edge direction + disconnected `READY` components | WCC 5 vs WCC 1; reverse non-REJECTED path `N12->N14` exists (`E15(NS) -> E16(NS)`), no forward path. `N14` has 0 non-REJECTED outgoing edges; `N14.orientation_anchor` is 35 words (`>30`). |
| 54 | `N14` | `N13` | `NO_ROUTE` | Wrong edge direction + disconnected `READY` components | WCC 5 vs WCC 2; reverse non-REJECTED path `N13->N14` exists (`E24(NS) -> E21(NS) -> E11(NS)`), no forward path. `N14` has 0 non-REJECTED outgoing edges; `N14.orientation_anchor` is 35 words (`>30`). |
| 55 | `N14` | `N16` | `NO_ROUTE` | Wrong edge direction + disconnected `READY` components | WCC 5 vs WCC 7; reverse non-REJECTED path `N16->N14` exists (`E16(NS)`), no forward path. `N14` has 0 non-REJECTED outgoing edges; `N14.orientation_anchor` is 35 words (`>30`). |
| 56 | `N14` | `N18` | `NO_ROUTE` | No connection between `READY` components | WCC 5 vs WCC 9; no directed path in either direction across all 25 edges. `N14` has 0 non-REJECTED outgoing edges; `N18` READY indeg=0. |
| 57 | `N16` | `N01` | `NO_ROUTE` | Wrong edge direction + disconnected `READY` components | WCC 7 vs WCC 1; reverse non-REJECTED path `N01->N16` exists (`E01 -> E02 -> E05 -> E13 -> E14 -> E15(NS)`), no forward path. `N16` READY outdeg=0; `N01` indeg=0. |
| 58 | `N16` | `N02` | `NO_ROUTE` | No connection between `READY` components | WCC 7 vs WCC 2; no directed path in either direction across all 25 edges. `N16` READY outdeg=0; `N02` indeg=0. |
| 59 | `N16` | `N10` | `NO_ROUTE` | No connection between `READY` components | WCC 7 vs WCC 4; no directed path in either direction across all 25 edges. `N16` READY outdeg=0; `N10` READY indeg=0. |
| 60 | `N16` | `N11` | `NO_ROUTE` | Wrong edge direction + disconnected `READY` components | WCC 7 vs WCC 1; reverse non-REJECTED path `N11->N16` exists (`E14 -> E15(NS)`), no forward path. `N16` READY outdeg=0. |
| 61 | `N16` | `N12` | `NO_ROUTE` | Wrong edge direction + disconnected `READY` components | WCC 7 vs WCC 1; reverse non-REJECTED path `N12->N16` exists (`E15(NS)`), no forward path. `N16` READY outdeg=0. |
| 62 | `N16` | `N13` | `NO_ROUTE` | No connection between `READY` components | WCC 7 vs WCC 2; no directed path in either direction across all 25 edges. `N16` READY outdeg=0. |
| 63 | `N16` | `N14` | `NO_ROUTE` | Intermediate edge is `NEEDS_SURVEY` | Directed path exists (`E16(NEEDS_SURVEY)`), blocked by `NEEDS_SURVEY` edge `E16`. |
| 64 | `N16` | `N18` | `NO_ROUTE` | No connection between `READY` components | WCC 7 vs WCC 9; no directed path in either direction across all 25 edges. `N16` READY outdeg=0; `N18` READY indeg=0. |
| 65 | `N18` | `N01` | `NO_ROUTE` | No connection between `READY` components | WCC 9 vs WCC 1; no directed path in either direction across all 25 edges. `N18` has 0 outgoing edges; `N01` indeg=0. |
| 66 | `N18` | `N02` | `NO_ROUTE` | Wrong edge direction + disconnected `READY` components | WCC 9 vs WCC 2; reverse non-REJECTED path `N02->N18` exists (`E03 -> E04 -> E18(NS) -> E25(NS)`), no forward path. `N18` has 0 outgoing edges; `N02` indeg=0. |
| 67 | `N18` | `N10` | `NO_ROUTE` | No connection between `READY` components | WCC 9 vs WCC 4; no directed path in either direction across all 25 edges. `N18` has 0 outgoing edges; `N10` READY indeg=0. |
| 68 | `N18` | `N11` | `NO_ROUTE` | No connection between `READY` components | WCC 9 vs WCC 1; no directed path in either direction across all 25 edges. `N18` has 0 outgoing edges. |
| 69 | `N18` | `N12` | `NO_ROUTE` | No connection between `READY` components | WCC 9 vs WCC 1; no directed path in either direction across all 25 edges. `N18` has 0 outgoing edges. |
| 70 | `N18` | `N13` | `NO_ROUTE` | No connection between `READY` components | WCC 9 vs WCC 2; no directed path in either direction across all 25 edges. `N18` has 0 outgoing edges. |
| 71 | `N18` | `N14` | `NO_ROUTE` | No connection between `READY` components | WCC 9 vs WCC 5; no directed path in either direction across all 25 edges. `N18` has 0 outgoing edges; `N14` READY indeg=0. |
| 72 | `N18` | `N16` | `NO_ROUTE` | No connection between `READY` components | WCC 9 vs WCC 7; no directed path in either direction across all 25 edges. `N18` has 0 outgoing edges; `N16` READY indeg=0. |
