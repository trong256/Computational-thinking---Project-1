# VoiceNavigator — Campus Map Connectivity Reconstruction & Reconciliation Report

**Date:** 2026-11-26
**Workspace:** `D:\Trong\2. My project\android-ui-ux`
**Floor-Plan Image:** `docs\Sơ đồ mặt bằng các tòa nhà.png`
**Discovered Excel Workbook:** `D:\Trong\2. My project\0. Project 1\docs\map-survey\campus-survey.xlsx`
**Active Surveyed Datasets:** `data/campus.surveyed.json`, `data/surveyed/campus.surveyed.json`
**Draft Surveyed Dataset:** `data/campus.draft.json`

---

## 1. Discovered Excel File Path and Selection Rationale

### 1.1 Discovery Scope
A recursive search for `.xlsx`, `.xls`, and `.csv` files was conducted across:
- `D:\Trong\2. My project\`
- `D:\Trong\`
- `C:\Users\HoangTruong\Downloads\`
- `C:\Users\HoangTruong\Documents\`
- `C:\Users\HoangTruong\Desktop\`
- `C:\Users\HoangTruong\`

### 1.2 Selected Workbook
Only one Excel workbook exists across the searched directories:
- **Exact Path:** `D:\Trong\2. My project\0. Project 1\docs\map-survey\campus-survey.xlsx`
- **Size:** 118,387 bytes
- **Last Modified:** `2026-11-11 09:17:46`

### 1.3 Why It Was Selected
1. **Direct Provenance Match:** `data/campus.surveyed.json` explicitly cites `D:/Trong/2. My project/0. Project 1/docs/map-survey/campus-survey.xlsx` in `metadata.source_materials`.
2. **Schema & ID Match:** The workbook contains the exact sheets (`Nodes`, `Edges`, `Photos`), node IDs (`N01`–`N17`), edge pairs (`N01_N03` through `N09_N07`), and photo keys (`1.đỉnh`–`12.đỉnh`, `1_cạnh`–`23.cạnh`) used by the HCMUS Campus 1 (227 Nguyễn Văn Cừ, Quận 5) survey.
3. **Co-located Field Evidence:** It resides in the same folder as the two field-photo directories:
   - `D:\Trong\2. My project\0. Project 1\docs\map-survey\Đỉnh\` (12 `.HEIC` node photos + 3 `.png` framing samples)
   - `D:\Trong\2. My project\0. Project 1\docs\map-survey\Cạnh_chụp theo hướng di chuyển\` (23 `.HEIC` edge photos + 3 `.png` framing samples)

---

## 2. Workbook Structure and Relevant Sheets

The workbook `campus-survey.xlsx` contains three worksheets (`Nodes`, `Edges`, `Photos`), plus cell comments (`xl/comments1.xml`, `xl/comments2.xml`) documenting the original data-collection template.

### 2.1 Sheet 1: `Nodes` (`xl/worksheets/sheet1.xml`, 23 rows total)
- **Row 1:** Title banner (`DANH SÁCH CÁC ĐIỂM NÚT (NODES)`).
- **Row 2 (Column Headers):**
  - `A`: `Mã node (ID)`
  - `B`: `Tên node`
  - `C`: `Loại node` (`lối_vào`, `giao_lộ`, `tòa_nhà`)
  - `D`: `Là POI?` (`Có` / `Không`)
  - `E`: `Mô tả chi tiết`
  - `F`: `Điểm mốc (Landmark)`
  - `G`: `Ảnh đại diện`
  - `H`: `Ghi chú`
- **Rows 3–5 (3 Template Sample Rows — Quarantined):**
  - Row 3: `N01` (`Cổng chính`, `IMG_0001`), Row 4: `N02` (`Ngã ba Nhà điều hành`, `IMG_0002`), Row 5: `N03` (`Sảnh Tòa A1`, `IMG_0003`). These are pre-filled template example rows that collide with actual survey IDs `N01`–`N03`.
- **Rows 6–23 (18 Real Surveyed Node Rows):**
  - Define nodes `N01` through `N17`, with a duplicate ID `N09` on Row 13 (`Bồn cây giảng đường 1 gần cột cờ`, `5.đỉnh`) and Row 19 (`Rìa vỉa hè giảng đường 1`, `8.đinh`). In the JSON dataset, Row 19 is renumbered to `N18`.

### 2.2 Sheet 2: `Edges` (`xl/worksheets/sheet2.xml`, 24 rows total)
- **Row 1 (Column Headers):**
  - `A`: `Mã đoạn đường (ID)`
  - `B`: `Node đầu` (`from_id`)
  - `C`: `Node cuối` (`to_id`)
  - `D`: `Khoảng cách (m)` (`length_m`)
  - `E`: `Loại đường đi` (`vỉa_hè_gờ_bó`, `sân_thoáng`, `hành_lang_tường`)
  - `F`: `Điểm mốc (Landmark)`
  - `G`: `Ghi chú`
- **Rows 2–4 (3 Template Sample Rows — Quarantined):**
  - `N01_N02` (45.5 m), `N02_N01` (45.5 m), `N02_N03` (30.0 m) referencing the template mock nodes.
- **Rows 5–24 (20 Real Surveyed Edge Rows):**
  - Define 20 directed edges (`N01_N03` through `N09_N07`), mapped to `E01`–`E20`.
  - Column `D` (`Khoảng cách (m)`) is blank (`null`) for all 20 surveyed edges; no physical distances were measured during the field survey.
  - Parallel path alternatives are denoted with an asterisk suffix in Column `A`: `N04-N08*` (Row 10), `N06_N09*` (Row 12), and `N10_N14*` (Row 16).

### 2.3 Sheet 3: `Photos` (`xl/worksheets/sheet3.xml`, 38 rows total)
- **Row 1 (Column Headers):**
  - `A`: `Mã ảnh (ID)`
  - `B`: `Đối tượng liên quan (Node/Edge)`
  - `C`: `Loại đối tượng` (`Node` / `Edge`)
  - `D`: `Loại ảnh` (`toàn_cảnh`, `nhìn_phía_trước`, `nhìn_bên_trái`, `nhìn_bên_phải`, `nhìn_ngược_lại`, `chi_tiết_mốc`)
  - `E`: `Đường dẫn ảnh`
  - `F`: `Ghi chú quan sát (observation_notes)`
  - `G`: `Ghi chú`
- **Rows 2–4:** Template sample rows (`IMG_0001`–`IMG_0003`).
- **Rows 5–38:** 34 field observation rows linking photo keys (`1_cạnh`..`22.cạnh`, `1_đỉnh`..`12.đỉnh`) to nodes and edges.

---

## 3. Existing Graph Schema and Data-Loading Pipeline

### 3.1 Node Schema (`src/campus_nav/models.py`, `src/campus_nav/validator.py`)
Each item in `nodes` must be a JSON object with:
- `id` (`str`, required, unique, non-empty): e.g., `"N01"`..`"N18"`.
- `name_vi` (`str`, required, non-empty): Vietnamese display and spoken name.
- `aliases` (`list[str]`, required, non-empty strings): voice recognition aliases.
- `zone` (`str`, required, non-empty): campus zone grouping for UI picker.
- `is_poi` (`bool`, required): whether the node is selectable as an origin/destination POI.
- `orientation_anchor` (`str | null`, required when `is_poi == true`): initial orientation instruction for step 1.
- `arrival_cue` (`str | null`, required when `is_poi == true`): terminal arrival cue for the final step (`is_arrival_cue = true`).
- `surveyed_at` (`str | null`, required key, ISO date `YYYY-MM-DD` or `null`; must be `null` when `provenance == "synthetic"`).
- `status` (`str`, optional, default `"READY"`): `"READY"`, `"PREVIEW_ONLY"`, `"NEEDS_SURVEY"`, or `"REJECTED"`.
- `metadata` (`dict`, optional): audit traceability (`excel_row`, `photo_ref_excel`, `photo_file_disk`, etc.).

### 3.2 Edge Schema (`src/campus_nav/models.py`, `src/campus_nav/validator.py`)
Each item in `edges` is a **directed** edge (`from_id -> to_id`) with:
- `id` (`str`, required, unique, non-empty): e.g., `"E01"`..`"E20"`.
- `from_id` (`str`, required, must exist in `nodes`).
- `to_id` (`str`, required, must exist in `nodes`, `from_id != to_id`).
- `length_m` (`float | null`, required key): physical distance in meters. For surveyed data (`Provenance.SURVEYED` / `allow_null_length=True`), unmeasured edges use `null` (never `0`). For synthetic data, must be a positive multiple of 5 m.
- `action` (`str`, required enum `EdgeAction`): `"go_straight"`, `"turn_left_90"`, `"turn_right_90"`, `"bear_left"`, `"bear_right"`, or `"enter_door"`.
- `way_type` (`str`, required enum `WayType`): `"corridor_wall"` (maps from `hành_lang_tường`), `"sidewalk_curb"` (`vỉa_hè_gờ_bó`), or `"open_yard"` (`sân_thoáng`).
- `landmarks` (`list[dict]`, required): each element has `type` (`"tactile"`, `"structural"`, `"auditory"`) and `text_vi` (`str`).
- `accessibility_note` (`str | null`, optional): curb, stair, ramp, or traffic note appended to step instructions when word/sentence limits allow.
- `surveyed_at` (`str | null`, required key, ISO date or `null`).
- `routing_status` (`str`, optional, default `"READY"`): `"READY"`, `"NEEDS_SURVEY"`, or `"REJECTED"`.
- `unit_cost` (`float | null`, optional): `1.0` for `READY` edges in topological mode; `null` for non-routable edges.

### 3.3 Python Routing Engine & Android Bridge Pipeline
1. **Android Asset Extraction (`SurveyedCampusDataSource.kt`):** Copies `campus.surveyed.json` and `routing_config.surveyed.json` from APK assets (`data/surveyed/`) into app-private storage (`filesDir/campus/surveyed/`) and tags provenance as `"surveyed"`.
2. **Chaquopy Bridge (`campus_nav_android_bridge.py`):**
   - When `provenance == "surveyed"`, configures `ValidationOptions(enforce_node_count=False, enforce_edge_count=False, allow_null_length=True)` and `TopologicalCostModel()` (`cost_policy = "topological_unit_step_count"`).
   - `TopologicalCostModel` assigns cost `1.0` (or `edge.unit_cost`) to edges with `routing_status == "READY"` and raises `NonPositiveEdgeCostError` for `"NEEDS_SURVEY"` or `"REJECTED"` edges, which Dijkstra skips.
3. **Kotlin Snapshot (`PythonNavigationEngine.kt` -> `JourneyViewModel.kt`):**
   - `list_pois()` returns `provenance`, `cost_policy`, and all nodes where `is_poi == true`.
   - `route(origin_id, destination_id)` returns `RouteResult` with step 1 (`is_orientation_anchor=True`), intermediate edge steps (omitting distance phrasing when `length_m is None`), and final step (`is_arrival_cue=True`).

---

## 4. Floor-Plan Image Interpretation (`docs\Sơ đồ mặt bằng các tòa nhà.png`)

The floor-plan image is a hand-drawn / digital blue-ink topological schematic of the ground-floor campus layout at HCMUS Campus 1.

### 4.1 Buildings, Wings, and Entrances Identified Visually
1. **Bottom Entrance Line (Street Boundary):**
   - Center rectangular box labeled **`Cổng chính`** (no node ID circle, no incident edges).
   - Left gate circle labeled **`N02`** in the drawing (positioned on the `Tòa I` / left side).
   - Right gate circle labeled **`N01`** in the drawing (positioned on the `GĐ1` / right side).
2. **West / Left Quad (`Tòa I`):**
   - Large double-rectangle courtyard building labeled **`Tòa I`** on the mid-left.
   - To the right of `Tòa I`: approach node **`N03`** leading up to **`N04`** and **`N08`**, connected by an oval with a center vertical line (3 strokes between `N04` and `N08` representing the paths along/around the `Bồn cây Tòa I` planter divider).
   - Above `Tòa I`: circle **`N11`** between `Tòa I` and `Tòa C`, connected horizontally to `N08` and vertically to `N12`.
3. **East / Right Quad (`GĐ1` — Giảng đường 1):**
   - Vertical rectangular building on the mid-right containing a circle labeled **`GĐ1`**.
   - To the left of `GĐ1`: approach node **`N05`** leading up to **`N06`** and **`N09`**, connected by an oval (2 curved strokes representing the outer yard path and inner sidewalk around `Bồn cây Giảng đường 1`).
   - Circle **`N17`** is placed on the left arc of the `N06`–`N09` oval, with a horizontal line going right into the **`GĐ1`** circle inside the building box.
4. **Central Courtyard (`N07`):**
   - Circle **`N07`** (Cột cờ trung tâm) is drawn in the center between the left and right axes, with **no connecting lines** in the diagram.
5. **North / Upper Building Complex (`Tòa C`, `Tòa B`, `Tòa A`, `Tòa F`):**
   - A continuous horizontal building block across the top labeled **`Tòa F`**, containing three nodes from left to right: **`N16`**, **`N14`**, and **`N15`**, joined by a straight horizontal line `N16 — N14 — N15`.
   - Four vertical wings extending downward from the horizontal `Tòa F` block (left to right):
     1. **`Tòa C`** (far left): contains **`N12`** near its south entrance, with a vertical line up to **`N16`**.
     2. **`Tòa B`** (second from left): contains **`N10`** near its south entrance, connected down-right to **`N08`** and straight up through `Tòa B` to **`N14`**.
     3. **`Tòa A`** (third from left): contains **`N13`** near its south entrance, connected down-left to **`N09`**. Its building outline connects to the `Tòa F` horizontal block via a narrow architectural neck, but **no graph edge line** extends upward from `N13`.
     4. **`Tòa F`** (far right vertical wing below `N15`): labeled `Tòa F` (corresponding to the `Tòa F` / `Tòa E` wing in the survey).

### 4.2 Visual Connectivity Classification
| Visual Connection in Diagram | Diagram Representation | Excel Support | Spatial / Physical Interpretation |
| :--- | :--- | :--- | :--- |
| `(Left Gate) — N03` | Single vertical line (bottom-left circle labeled `N02` to `N03`) | Supported as **`N01 -> N03`** (`E01`) | Left gate sidewalk along planter (`N01`/`N02` labels swapped in drawing) |
| `N03 — N04` | Single vertical line | Supported as **`N03 -> N04`** (`E02`) | Open yard transition to `Bồn cây Tòa I` |
| `(Right Gate) — N05` | Single vertical line (bottom-right circle labeled `N01` to `N05`) | Supported as **`N02 -> N05`** (`E03`) | Right gate sidewalk (`N01`/`N02` labels swapped in drawing) |
| `N05 — N06` | Single vertical line | Supported as **`N05 -> N06`** (`E04`) | Open yard transition to `Bồn cây Giảng đường 1` |
| `N04 — N08` | Oval (left arc + right arc) + center straight line (3 strokes) | 2 parallel edges supported: **`N04 -> N08`** (`E05` yard, `E06` sidewalk) | Parallel walkways flanking the planter box along `Tòa I`; 3rd stroke is schematic divider |
| `N06 — N09` (right arc) | Right curved arc of `N06`–`N09` oval | Supported as **`N06 -> N09`** (`E08` sidewalk curb) | Sidewalk path along `GĐ1` wall |
| `N06 — N17 — N09` (left arc) | Left curved arc passing through `N17` | `N06 -> N09` (`E07`) and `N06 -> N17` (`E18`) in Excel; **`N17 -> N09` not in Excel** | Outer path along `GĐ1` planter; continuation `N17 -> N09` is **UNVERIFIED** |
| `N17 — GĐ1` | Horizontal line from `N17` on left arc into `GĐ1` circle | Folded into **`N06 -> N17`** (`E18`, ghost photo `8a.cạnh`) in Excel | Side entrance turn into `Giảng đường 1`; separate `N17 -> GĐ1` edge is **UNVERIFIED** |
| `N08 — N11` | Horizontal line left from `N08` to `N11` | Supported as **`N08 -> N11`** (`E13`) | Walkway with stone benches along `Tòa I` toward `Tòa C` |
| `N11 — N12` | Vertical line up from `N11` into `Tòa C` (`N12`) | Supported as **`N11 -> N12`** (`E14`) | Flat transition from `Tòa I` entrance to `Tòa C` granite steps |
| `N08 — N10` | Slanted line up-left from `N08` into `Tòa B` (`N10`) | Supported as **`N08 -> N10`** (`E09`, `NEEDS_SURVEY`) | Yard crossing from `Tòa I` planter to `Tòa B` planter |
| `N09 — N13` | Slanted line up-right from `N09` into `Tòa A` (`N13`) | Supported as **`N09 -> N13`** (`E10`, `READY`) | Walkway past stainless-steel parking bollards into `Tòa A` |
| `N12 — N16` | Vertical line through `Tòa C` to `N16` in `Tòa F` | Supported as **`N12 -> N16`** (`E15`, `NEEDS_SURVEY`) | Indoor tiled corridor through `Tòa C` to `C-F` junction |
| `N10 — N14` | Single vertical line through `Tòa B` to `N14` in `Tòa F` | Supported as 2 parallel edges: **`E11`** (corridor) & **`E12`** (outdoor bypass) | Diagram collapses indoor corridor and outdoor bypass into one schematic line |
| `N16 — N14` | Horizontal line in `Tòa F` between `N16` and `N14` | Supported as **`N16 -> N14`** (`E16`, `NEEDS_SURVEY`) | `Tòa F` corridor with red non-slip ramp |
| `N14 — N15` | Horizontal line in `Tòa F` between `N14` and `N15` | Supported as **`N14 -> N15`** (`E17`, `REJECTED`) | `Tòa F` corridor terminating at 9 red terrazzo stairs to `Tòa E` |

---

## 5. Node Reconciliation Table

| Node ID | Canonical Name (`name_vi`) | Excel Sheet / Row | In Floor-Plan Image? | Image Location & Visual Notes | Dataset Status (`campus.surveyed.json`) | POI? | Reconciliation Decision & Evidence |
| :---: | :--- | :--- | :---: | :--- | :---: | :---: | :--- |
| **N01** | Cổng phụ trái | `Nodes` Row 7 (`N01`) | Yes *(labeled `N02` on left)* | Bottom-left circle under `N03` (labeled `N02` in drawing; see §7.1) | `READY` | Yes | **Confirmed.** Field photo `Đỉnh/2` (`2.đỉnh`) and edges `2_cạnh`, `3.cạnh` confirm `N01` is Cổng phụ trái connected to `N03`. |
| **N02** | Cổng phụ phải | `Nodes` Row 6 (`N02`) | Yes *(labeled `N01` on right)* | Bottom-right circle under `N05` (labeled `N01` in drawing; see §7.1) | `READY` | Yes | **Confirmed.** Field photo `Đỉnh/1` (`1.đỉnh`) and edges `1_cạnh`, `4.cạnh` confirm `N02` is Cổng phụ phải connected to `N05`. |
| **N03** | Gốc vỉa hè cổng phụ trái | `Nodes` Row 9 (`N03`) | Yes | Left approach axis between bottom-left gate and `N04` | `READY` | No | **Confirmed.** Matches both image and `Đỉnh/4` (`PAIR_1` MD5 match with `Cạnh/3`). |
| **N04** | Bồn cây Tòa I | `Nodes` Row 8 (`N04`) | Yes | Bottom of the left oval beside `Tòa I` | `READY` | No | **Confirmed.** Matches both image and Excel Row 8 (`3.đỉnh` ghost photo, corroborated by `Cạnh/6`). |
| **N05** | Vỉa hè cổng phụ phải | `Nodes` Row 11 (`N05`) | Yes | Right approach axis between bottom-right gate and `N06` | `READY` | No | **Confirmed.** Matches both image and Excel Row 11 (`12.đỉnh` ghost photo, corroborated by `Cạnh/1`, `Cạnh/4`). |
| **N06** | Bồn cây Giảng đường 1 | `Nodes` Row 10 (`N06`) | Yes | Bottom of the right oval beside `GĐ1` | `READY` | No | **Confirmed.** Matches both image and Excel Row 10 (`12.đỉnh` ghost photo, corroborated by `Cạnh/7`). |
| **N07** | Cột cờ trung tâm | `Nodes` Row 12 (`N07`) | Yes *(isolated)* | Center of quad between `Tòa B` and `Tòa A`; no lines in drawing | `PREVIEW_ONLY` | No | **Confirmed (`PREVIEW_ONLY`).** Corroborated by `Đỉnh/5` and `Cạnh/9`. Topological sink. |
| **N08** | Bồn cây Tòa I gần cột cờ | `Nodes` Row 14 (`N08`) | Yes | Top of the left oval beside `Tòa I`, branching to `N11` and `N10` | `READY` | No | **Confirmed.** Matches both image and `Đỉnh/5`. |
| **N09** | Bồn cây Giảng đường 1 gần cột cờ | `Nodes` Row 13 (`N09`) | Yes | Top of the right oval beside `GĐ1`, connecting to `N13` (`Tòa A`) | `READY` | No | **Confirmed.** Matches both image and `Đỉnh/5`. |
| **N10** | Bồn cây trước Tòa B | `Nodes` Row 15 (`N10`) | Yes | Inside south end of `Tòa B` box, between `N08` and `N14` | `NEEDS_SURVEY` | No | **Confirmed (`NEEDS_SURVEY`).** Matches image and `Đỉnh/6`. |
| **N11** | Lối vào Tòa I gần Tòa C | `Nodes` Row 16 (`N11`) | Yes | Between `Tòa I` and `Tòa C`, linking `N08` and `N12` | `READY` | Yes | **Confirmed.** Matches image and `Đỉnh/7a`. |
| **N12** | Lối vào Tòa C | `Nodes` Row 17 (`N12`) | Yes | Inside south end of `Tòa C` box, between `N11` and `N16` | `READY` | Yes | **Confirmed.** Matches image, Excel Row 17, and `Cạnh/11`. |
| **N13** | Lối vào hành lang Tòa A | `Nodes` Row 18 (`N13`) | Yes | Inside south end of **`Tòa A`** box, connected to `N09` | `READY` | Yes | **Confirmed.** Visually depicted inside `Tòa A` in the floor plan and proven by `PAIR_2` MD5 (`6d4ec5c6b583041a8a2969220a520e82`) + `Cạnh/20`. |
| **N14** | Giao Tòa B và Tòa F | `Nodes` Row 20 (`N14`) | Yes | Inside `Tòa F` top bar above `Tòa B`, linking `N16`, `N10`, `N15` | `NEEDS_SURVEY` | No | **Confirmed (`NEEDS_SURVEY`).** Matches image and `Đỉnh/10` (`PAIR_3` MD5 match with `Cạnh/21`). |
| **N15** | Giao Tòa F và Tòa E | `Nodes` Row 21 (`N15`) | Yes | Top-right inside `Tòa F` bar, connected to `N14` | `REJECTED` | No | **Confirmed (`REJECTED`).** Matches image and `Đỉnh/11` (`PAIR_4` MD5 match with `Cạnh/23`); 9 red terrazzo steps. |
| **N16** | Giao Tòa C và Tòa F | `Nodes` Row 22 (`N16`) | Yes | Top-left inside `Tòa F` bar above `Tòa C`, linking `N12` and `N14` | `NEEDS_SURVEY` | No | **Confirmed (`NEEDS_SURVEY`).** Matches image and `Cạnh/14`. |
| **N17** | Lối vào Giảng đường 1 (cửa hông) | `Nodes` Row 23 (`N17`) | Yes | On left arc of `N06`–`N09` oval with horizontal line to `GĐ1` | `PREVIEW_ONLY` | Yes | **Confirmed (`PREVIEW_ONLY`).** Ghost photo `8a.cạnh` missing on disk; incoming edge `E18` is `NEEDS_SURVEY`. |
| **N18** | Rìa vỉa hè Giảng đường 1 | `Nodes` Row 19 (dup `N09`) | No | Omitted in diagram (diagram shows a single `N09` -> `N13`) | `NEEDS_SURVEY` | No | **Confirmed (Degree-0 Audit Node).** Retained as `N18` to preserve Excel Row 19 without ID collision. |
| *(Mock)* | Cổng chính / Ngã ba NDH / Sảnh A1 | `Nodes` Rows 3–5 (`N01`–`N03`) | Only `Cổng chính` box (unconnected) | `Cổng chính` drawn as unconnected reference box at bottom center | Excluded | — | **Quarantined Template Mock.** Not part of surveyed graph; real `Cổng chính` connection is `UNVERIFIED`. |
| *(Visual)* | `GĐ1` (Building Circle) | Merged into Row 23 (`N17`) | Yes (`GĐ1` circle) | Circle inside `GĐ1` rectangle connected horizontally to `N17` | Represented by `N17` | — | **UNVERIFIED as separate node.** Excel models `N17` itself as the `GĐ1` side-entrance POI (`N06 -> N17`). |

---

## 6. Edge Reconciliation Table (Confirmed & Proposed / Unverified)

### 6.1 Existing Surveyed Edges (`E01`–`E20` in `campus-survey.xlsx` and `data/campus.surveyed.json`)

| Edge ID | Excel ID (Row) | Source ID & Name | Destination ID & Name | Evidence Source | Confidence | Existing or Proposed | Routing Status | Decision & Reason |
| :---: | :--- | :--- | :--- | :--- | :---: | :---: | :---: | :--- |
| **E01** | `N01_N03` (Row 5) | `N01` (Cổng phụ trái) | `N03` (Gốc vỉa hè cổng phụ trái) | Excel + Photos (`Cạnh/2`, `Cạnh/3`, `Đỉnh/2`, `Đỉnh/4`) + Image *(left axis)* | **High** | Existing | `READY` | **Confirmed.** Image shows left gate connected to `N03` (gate label swapped in sketch; Excel/photo evidence is authoritative). |
| **E02** | `N03_N04` (Row 6) | `N03` (Gốc vỉa hè cổng phụ trái) | `N04` (Bồn cây Tòa I) | Excel + Image (`N03 — N04`) + Photo context (`Đỉnh/4`, `Cạnh/6`) | **High** | Existing | `READY` | **Confirmed.** Explicitly shown in both floor plan and Excel. |
| **E03** | `N02_N05` (Row 7) | `N02` (Cổng phụ phải) | `N05` (Vỉa hè cổng phụ phải) | Excel + Photos (`Cạnh/1`, `Cạnh/4`, `Đỉnh/1`) + Image *(right axis)* | **High** | Existing | `READY` | **Confirmed.** Image shows right gate connected to `N05` (gate label swapped in sketch; Excel/photo evidence is authoritative). |
| **E04** | `N05_N06` (Row 8) | `N05` (Vỉa hè cổng phụ phải) | `N06` (Bồn cây Giảng đường 1) | Excel + Image (`N05 — N06`) + Photo context (`Cạnh/4`, `Cạnh/7`) | **High** | Existing | `READY` | **Confirmed.** Explicitly shown in both floor plan and Excel. |
| **E05** | `N04_N08` (Row 9) | `N04` (Bồn cây Tòa I) | `N08` (Bồn cây Tòa I gần cột cờ) | Excel + Photo (`Cạnh/6`) + Image (`N04`–`N08` outer arc) | **High** | Existing | `READY` | **Confirmed.** Level open-yard path along `Tòa I` planter (`B01`, `B02`). |
| **E06** | `N04-N08*` (Row 10) | `N04` (Bồn cây Tòa I) | `N08` (Bồn cây Tòa I gần cột cờ) | Excel + Image (`N04`–`N08` inner arc) | **High** | Existing | `READY` | **Confirmed.** Parallel sidewalk-curb path along `Tòa I`. |
| **E07** | `N06_N09` (Row 11) | `N06` (Bồn cây Giảng đường 1) | `N09` (Bồn cây GD1 gần cột cờ) | Excel + Photo (`Cạnh/7`) + Image (`N06`–`N09` left arc) | **High** | Existing | `READY` | **Confirmed.** Level open-yard path along `GĐ1` planter (`B03`). |
| **E08** | `N06_N09*` (Row 12) | `N06` (Bồn cây Giảng đường 1) | `N09` (Bồn cây GD1 gần cột cờ) | Excel + Image (`N06`–`N09` right arc) | **High** | Existing | `READY` | **Confirmed.** Parallel sidewalk-curb path along `GĐ1`. |
| **E09** | `N08_N10` (Row 13) | `N08` (Bồn cây Tòa I gần cột cờ) | `N10` (Bồn cây trước Tòa B) | Excel + Image (`N08 — N10`) + Photo (`Đỉnh/6`) | **Medium** | Existing | `NEEDS_SURVEY` | **Confirmed (`NEEDS_SURVEY`).** Shown in image and Excel; leads only to `NEEDS_SURVEY` Building B branches (`10.cạnh` missing on disk). |
| **E10** | `N09_N13` (Row 14) | `N09` (Bồn cây GD1 gần cột cờ) | `N13` (Lối vào hành lang Tòa A) | Excel + Image (`N09 — N13` in `Tòa A`) + Photos (`Cạnh/19`, `Cạnh/20`, `Đỉnh/8`) | **High** | Existing | `READY` | **Confirmed.** Floor plan directly corroborates `N09 -> N13` entering `Tòa A` (`B03`). |
| **E11** | `N10_N14` (Row 15) | `N10` (Bồn cây trước Tòa B) | `N14` (Giao Tòa B và Tòa F) | Excel + Image (`N10 — N14`) + Photos (`Cạnh/15`, `15b`, `15c`, `17`) | **High** | Existing | `NEEDS_SURVEY` | **Confirmed (`NEEDS_SURVEY`).** Indoor `Tòa B` corridor has an unmeasured ~15 cm step near ATM (`B06`). |
| **E12** | `N10_N14*` (Row 16) | `N10` (Bồn cây trước Tòa B) | `N14` (Giao Tòa B và Tòa F) | Excel + Photos (`Cạnh/15a`, `16`, `16a`, `17a`) + Image (`N10 — N14`) | **High** | Existing | `NEEDS_SURVEY` | **Confirmed (`NEEDS_SURVEY`).** Outdoor asphalt bypass shares vehicular driveway without pedestrian barrier (`B07`). |
| **E13** | `N08_N11` (Row 17) | `N08` (Bồn cây Tòa I gần cột cờ) | `N11` (Lối vào Tòa I gần Tòa C) | Excel + Image (`N08 — N11`) + Photos (`Cạnh/11`, `Đỉnh/7a`) | **High** | Existing | `READY` | **Confirmed.** Primary entrance path to `Tòa I` (`B01`, `B02`). |
| **E14** | `N11_N12` (Row 18) | `N11` (Lối vào Tòa I gần Tòa C) | `N12` (Lối vào Tòa C) | Excel + Image (`N11 — N12`) + Photo (`Đỉnh/7a`) | **High** | Existing | `READY` | **Confirmed.** Connects `Tòa I` entrance to `Tòa C` entrance (`B02`, `B05`). |
| **E15** | `N12_N16` (Row 19) | `N12` (Lối vào Tòa C) | `N16` (Giao Tòa C và Tòa F) | Excel + Image (`N12 — N16`) + Photo (`Cạnh/14`) | **Medium** | Existing | `NEEDS_SURVEY` | **Confirmed (`NEEDS_SURVEY`).** Shown in image and Excel; leads into internal `C-F-B` hallway (`B08`) without a verified accessible exit POI. |
| **E16** | `N16_N14` (Row 20) | `N16` (Giao Tòa C và Tòa F) | `N14` (Giao Tòa B và Tòa F) | Excel + Image (`N16 — N14`) + Photos (`Cạnh/18`, `Cạnh/21`, `Đỉnh/10`) | **Medium** | Existing | `NEEDS_SURVEY` | **Confirmed (`NEEDS_SURVEY`).** Ramp exists (`B08`), but downstream `N14` connects only to `NEEDS_SURVEY` or `REJECTED` edges. |
| **E17** | `N14_N15` (Row 21) | `N14` (Giao Tòa B và Tòa F) | `N15` (Giao Tòa F và Tòa E) | Excel + Image (`N14 — N15`) + Photos (`Cạnh/22`, `Cạnh/23`, `Đỉnh/11`) | **High** | Existing | `REJECTED` | **Confirmed (`REJECTED`).** Terminates at 9 steep red terrazzo stairs to `Tòa E` with no ramp (`B09`). |
| **E18** | `N06_N17` (Row 22) | `N06` (Bồn cây Giảng đường 1) | `N17` (Lối vào GD1 cửa hông) | Excel + Image (`N06 — N17 — GĐ1`) | **Low** | Existing | `NEEDS_SURVEY` | **Confirmed (`NEEDS_SURVEY`).** Referenced photo `8a.cạnh` is missing on disk (`B04`). |
| **E19** | `N08_N07` (Row 23) | `N08` (Bồn cây Tòa I gần cột cờ) | `N07` (Cột cờ trung tâm) | Excel + Photos (`Đỉnh/5`, `Cạnh/9`) *(Omitted in image)* | **Medium** | Existing | `NEEDS_SURVEY` | **Confirmed (`NEEDS_SURVEY`).** Recorded in Excel and photos (`B10`), though omitted from the schematic drawing. |
| **E20** | `N09_N07` (Row 24) | `N09` (Bồn cây GD1 gần cột cờ) | `N07` (Cột cờ trung tâm) | Excel + Photos (`Đỉnh/5`, `Cạnh/9`) *(Omitted in image)* | **Medium** | Existing | `NEEDS_SURVEY` | **Confirmed (`NEEDS_SURVEY`).** Recorded in Excel and photos (`B10`), though omitted from the schematic drawing. |

### 6.2 Candidate / Conflicting Connections Kept `UNVERIFIED` (Not Added to Production Graph)

| Candidate ID | Source ID & Name | Destination ID & Name | Evidence Source | Confidence | Existing or Proposed | Status | Reason for Decision |
| :---: | :--- | :--- | :--- | :---: | :---: | :---: | :--- |
| **UV-01** | `N17` (Lối vào GD1 cửa hông) | `N09` (Bồn cây GD1 gần cột cờ) | Floor-plan image only (upper half of left arc on `N06`–`N09` oval) | **Low** | Proposed (Unverified) | `UNVERIFIED` | In the drawing, `N17` lies on the left arc between `N06` and `N09`. However, Excel defines `N06 -> N09` directly (`E07`) and has no `N17_N09` row or photo. |
| **UV-02** | `N17` (Mốc rẽ ngoài GD1) | `GĐ1` (Cửa hông Giảng đường 1) | Floor-plan image only (`N17 — GĐ1` horizontal line) | **Low** | Proposed (Unverified) | `UNVERIFIED` | The drawing separates the turning node `N17` on the oval from the `GĐ1` circle inside the building. Excel merges them into a single POI `N17` via `E18` (`N06_N17`), and photo `8a.cạnh` is missing. |
| **UV-03** | `N04` (Bồn cây Tòa I) | `N08` (Bồn cây Tòa I gần cột cờ) | Floor-plan image only (3rd stroke / center line in `N04`–`N08` oval) | **Low** | Proposed (Unverified) | `UNVERIFIED` | Excel explicitly states `N04` splits into **2** lanes (`E05` outer road and `E06` sidewalk). The 3rd stroke in the drawing represents the central planter divider, not a 3rd walkway. |
| **UV-04** | `N14` (Giao Tòa B và Tòa F) | `N16` (Giao Tòa C và Tòa F) | `Photos` Row 35 (`18.cạnh`) + Image undirected line `N14 — N16` | **Medium** | Proposed (Unverified) | `UNVERIFIED` | Photo `18.cạnh` (`Cạnh/18. Đường đi đến toà C khi xuất phát từ 17B hoặc 17.HEIC`) looks from `N14` toward `N16`, but no `N14_N16` edge row, turn action, or landmark was entered in the Excel `Edges` sheet. |
| **UV-05** | `N07` (Cột cờ trung tâm) | `N08` / `N09` (Bồn cây Tòa I / GD1) | `Photos` Row 20 (`9.cạnh`, `nhìn_ngược_lại`) | **Low** | Proposed (Unverified) | `UNVERIFIED` | Photo `9.cạnh` is a reverse-view context photo from the flagpole looking toward the two side gates; no outgoing edges from `N07` exist in the Excel `Edges` sheet. |
| **UV-06** | `N13` (Lối vào hành lang Tòa A) | `Tòa F` (Hành lang Tòa F) | Image building outline stem between `Tòa A` and `Tòa F` + Photo `Cạnh/20. Hàng lang toà A.HEIC` | **Low** | Proposed (Unverified) | `UNVERIFIED` | Although the building box of `Tòa A` touches `Tòa F` in the diagram and `Cạnh/20` shows the interior corridor of `Tòa A`, no graph line connects `N13` to `Tòa F` in the diagram and no node/edge exists in Excel. |
| **UV-07** | `Cổng chính` (Main Gate) | Any campus node | Image `Cổng chính` box + Excel Row 3 template mock | **Low** | Proposed (Unverified) | `UNVERIFIED` | `Cổng chính` has no connecting lines in the floor-plan drawing, and Excel Row 3 (`IMG_0001`) is a template sample row. |
| **UV-08** | All reverse edges (`to_id -> from_id`) | Reverse of `E01`–`E20` | Undirected lines in floor-plan image | **Low** | Proposed (Unverified) | `UNVERIFIED` | All 20 surveyed edges in Excel are unidirectional (`Cạnh_chụp theo hướng di chuyển`). Left/right landmark descriptions cannot be inverted automatically without field verification. |

---

## 7. Missing and Conflicting Connections Analysis

### 7.1 Conflict 1: Swapped Gate Labels `N01` and `N02` at the Bottom of the Floor-Plan Image
- **Observation:** In `docs\Sơ đồ mặt bằng các tòa nhà.png`, the bottom-left circle (below `N03`, on the `Tòa I` side) is labeled **`N02`**, and the bottom-right circle (below `N05`, on the `GĐ1` side) is labeled **`N01`**.
- **Cross-Reference with Excel & Photos:**
  - Excel `Nodes` Row 7 defines `N01` as `"Cổng phụ trái"` with photo `2.đỉnh` (`Đỉnh/2. Mốc cửa phụ trái.HEIC`).
  - Excel `Edges` Row 5 defines `N01_N03` (`from_id = N01`, `to_id = N03`, `"Dọc bồn cây và vìa hè trái"`), backed by photos `2_cạnh` (`Cạnh/2. Cổng phụ bên trái.HEIC`) and `3.cạnh` (`Cạnh/3. Đường đi cổng phụ bên trái.HEIC`, which is bit-for-bit identical to `Đỉnh/4. Mốc nối giữa toà I và cửa phụ trái.HEIC`, MD5 `c552abc544926d1a984e2cd265c78487`).
  - Excel `Nodes` Row 6 defines `N02` as `"Cổng phụ phải"` with photo `1.đỉnh` (`Đỉnh/1. Mốc cửa phụ phải.HEIC`).
  - Excel `Edges` Row 7 defines `N02_N05` (`from_id = N02`, `to_id = N05`, `"Dọc vỉa hè phải"`), backed by photos `1_cạnh` (`Cạnh/1. Cổng phụ bên phải.HEIC`) and `4.cạnh` (`Cạnh/4. Đường đi cổng phụ bên phải.HEIC`).
- **Conclusion:** The sketch author accidentally swapped the text labels `N01` and `N02` at the bottom of the drawing (likely due to the perspective reversal noted in Excel Rows 6–7: *"Đường đi cổng phụ phải/trái nằm phía ngược lại"*). The topology in `data/campus.surveyed.json` (`E01: N01 -> N03` on the left, `E03: N02 -> N05` on the right) is physically and forensically correct.

### 7.2 Conflict 2: Confirmation of `N13` Inside `Tòa A` (Resolving the `Đỉnh/8` Filename Typo)
- **Observation:** The raw photo file `Đỉnh/8. Mốc nối giữa giảng đường 1 và toà B.HEIC` mentioned `"toà B"` in its filename, whereas Excel `Nodes` Row 18 defines `N13` as `"Lối vào hành làng A"` (`8.đỉnh`) and `Edges` Row 14 connects `N09` (at `Giảng đường 1`) to `N13`.
- **Floor-Plan & Cryptographic Resolution:**
  1. In `docs\Sơ đồ mặt bằng các tòa nhà.png`, node **`N13` is drawn directly inside the `Tòa A` building box**, connected to **`N09`** (above `GĐ1`), while `Tòa B` is a separate wing containing `N10` connected to `N08`.
  2. Cryptographic MD5 hashing confirms `Đỉnh/8. Mốc nối giữa giảng đường 1 và toà B.HEIC` and `Cạnh_chụp theo hướng di chuyển/19.Đường đi đến toà A khi xuất phát từ giảng đường 1.HEIC` are byte-for-byte identical (`6d4ec5c6b583041a8a2969220a520e82`).
- **Conclusion:** Both the floor-plan diagram and the MD5 duplicate audit independently confirm that `N13` is **Tòa A**.

### 7.3 Conflict 3: Isolated `N07` in the Floor-Plan Image vs `E19`/`E20` in Excel
- **Observation:** `N07` is drawn as an unconnected circle in the center of the floor-plan image, whereas Excel Rows 23–24 define `N08_N07` (`E19`) and `N09_N07` (`E20`).
- **Conclusion:** `E19` and `E20` are preserved in the dataset with `routing_status: "NEEDS_SURVEY"` and `N07` with `status: "PREVIEW_ONLY"`, `is_poi: false`, preventing users from being routed into a dead-end sink while retaining the surveyed edges.

### 7.4 Ghost Photos Referenced in Excel but Missing on Disk
Five photo keys referenced in `campus-survey.xlsx` do not have corresponding `.HEIC` files on disk:
1. `3.đỉnh` / `3_đỉnh` (referenced by `N04`, Row 8)
2. `7.đỉnh` (referenced by `N12`, Row 17; corroborated by `Đỉnh/7a` and `Cạnh/11`)
3. `12.đỉnh` (referenced by `N05`, `N06`, Rows 10–11)
4. `5.cạnh` (referenced by `N04-N08*` and `N03_N04` in `Photos` Row 13)
5. `8.cạnh`, `8a.cạnh`, `10.cạnh` (referenced in `Photos` Rows 18, 19, 21)

---

## 8. Unverified Assumptions and Machine-Readable Intermediate Summary

### 8.1 Unverified Assumptions
1. **No Metric Distances:** None of the 20 surveyed edges has a measured metric distance in `campus-survey.xlsx`, and `docs\Sơ đồ mặt bằng các tòa nhà.png` is an unscaled topological schematic. Consequently, all surveyed edge lengths must remain `length_m: null`.
2. **No Reverse Traversal Assumptions:** Although pedestrian walkways on campus are often physically walk-backable, tactile/structural cues in `campus-survey.xlsx` (e.g., *"bên trái có các ghế đá"*, *"cột phân chia bãi xe bên phải"*) are authored exclusively for the forward survey direction.
3. **No Indoor Multi-Floor Connectivity:** Neither the floor-plan diagram nor the Excel workbook models upper floors, elevators, or room-to-room indoor graphs inside `Tòa I`, `Tòa C`, `Tòa B`, `Tòa A`, `Tòa F`, or `GĐ1`.

### 8.2 Machine-Readable Reconciliation Summary (Delta & Unverified Items Only)
```json
{
  "reconciliation_metadata": {
    "excel_source": "D:/Trong/2. My project/0. Project 1/docs/map-survey/campus-survey.xlsx",
    "floor_plan_image": "docs/Sơ đồ mặt bằng các tòa nhà.png",
    "production_dataset": "data/campus.surveyed.json",
    "confirmed_nodes_count": 18,
    "quarantined_template_nodes_count": 3,
    "confirmed_edges_count": 20,
    "quarantined_template_edges_count": 3,
    "ready_edges_count": 11,
    "needs_survey_edges_count": 8,
    "rejected_edges_count": 1,
    "unverified_candidate_connections_count": 8
  },
  "diagram_vs_excel_discrepancies": [
    {
      "id": "DISC-01",
      "type": "LABEL_SWAP_IN_DIAGRAM",
      "nodes_affected": ["N01", "N02"],
      "diagram_depiction": "Bottom-left circle under N03 labeled N02; bottom-right circle under N05 labeled N01.",
      "excel_and_photo_evidence": "N01 (Cổng phụ trái, 2.đỉnh) connects to N03 via N01_N03 (E01); N02 (Cổng phụ phải, 1.đỉnh) connects to N05 via N02_N05 (E03).",
      "resolution": "KEEP_EXCEL_AND_PHOTO_ASSIGNMENT"
    },
    {
      "id": "DISC-02",
      "type": "ISOLATED_NODE_IN_DIAGRAM",
      "nodes_affected": ["N07"],
      "diagram_depiction": "N07 drawn in center of quad with no incident lines.",
      "excel_and_photo_evidence": "Edges N08_N07 (E19) and N09_N07 (E20) exist in Excel Rows 23-24 with photos 5.đỉnh and 9.cạnh.",
      "resolution": "KEEP_E19_E20_AS_NEEDS_SURVEY"
    },
    {
      "id": "DISC-03",
      "type": "ARC_SUBDIVISION_AND_BUILDING_CIRCLE",
      "nodes_affected": ["N06", "N17", "N09"],
      "diagram_depiction": "N17 placed on left arc between N06 and N09, with horizontal line to GĐ1 circle.",
      "excel_and_photo_evidence": "Excel defines N06_N09 (E07) and N06_N17 (E18, ghost photo 8a.cạnh), with no N17_N09 edge or separate GĐ1 node ID.",
      "resolution": "KEEP_N17_N09_AND_GD1_SEPARATE_NODE_UNVERIFIED"
    },
    {
      "id": "DISC-04",
      "type": "DUPLICATE_EXCEL_NODE_OMITTED_IN_DIAGRAM",
      "nodes_affected": ["N09", "N18"],
      "diagram_depiction": "Single node N09 at top of GĐ1 oval connected to N13.",
      "excel_and_photo_evidence": "Excel Row 19 had a duplicate ID N09 ('Rìa vỉa hè giảng đường 1', unreferenced in Edges), renumbered to N18 in JSON.",
      "resolution": "KEEP_N18_AS_DEGREE_ZERO_NEEDS_SURVEY"
    }
  ],
  "unverified_candidates": [
    {"id": "UV-01", "from_id": "N17", "to_id": "N09", "status": "UNVERIFIED", "source": "floor_plan_image_only"},
    {"id": "UV-02", "from_id": "N17", "to_id": "GD1", "status": "UNVERIFIED", "source": "floor_plan_image_only"},
    {"id": "UV-03", "from_id": "N04", "to_id": "N08", "status": "UNVERIFIED", "source": "floor_plan_image_3rd_stroke"},
    {"id": "UV-04", "from_id": "N14", "to_id": "N16", "status": "UNVERIFIED", "source": "photo_18_canh_and_image_line"},
    {"id": "UV-05", "from_id": "N07", "to_id": "N08_N09", "status": "UNVERIFIED", "source": "photo_9_canh_reverse_view"},
    {"id": "UV-06", "from_id": "N13", "to_id": "TOA_F", "status": "UNVERIFIED", "source": "image_building_outline_and_photo_20_canh"},
    {"id": "UV-07", "from_id": "CONG_CHINH", "to_id": "ANY", "status": "UNVERIFIED", "source": "image_unconnected_box_and_template_mock"},
    {"id": "UV-08", "from_id": "ALL_TO", "to_id": "ALL_FROM", "status": "UNVERIFIED", "source": "undirected_diagram_lines_without_reverse_survey"}
  ]
}
```

---

## 9. Recommended Integration Strategy

1. **Preserve Existing Validated Production Files Without Destructive Overwrites:**
   - `data/campus.surveyed.json` and `data/surveyed/campus.surveyed.json` already contain the complete, reconciled set of **18 confirmed surveyed nodes (`N01`–`N18`)** and **20 confirmed surveyed edges (`E01`–`E20`)** from `campus-survey.xlsx`, including the user-confirmed and floor-plan-corroborated correction that **`N13` is Tòa A**.
   - All 8 candidate connections (`UV-01` through `UV-08`) require on-site physical verification or human confirmation before they can be promoted into `data/campus.surveyed.json`. Adding them now would violate the project rules against fabricating node IDs, reverse landmarks, or unverified edges.
2. **Maintain Strict Separation of Provenance and Routing Eligibility:**
   - Keep `provenance: "surveyed"`, `synthetic: false`, `topological_routing_enabled: true`, and `metric_routing_enabled: false`.
   - Keep the 11 verified edges (`E01`–`E08`, `E10`, `E13`, `E14`) as `routing_status: "READY"`, the 8 incomplete edges (`E09`, `E11`, `E12`, `E15`, `E16`, `E18`, `E19`, `E20`) as `routing_status: "NEEDS_SURVEY"`, and the 9-stair barrier edge (`E17`) as `routing_status: "REJECTED"`.
3. **Human Decisions Required Before Expanding the Routable Graph:**
   - Confirm on-site whether `N14 -> N16` (`UV-04`, photo `18.cạnh`) and `N12 <-> N16 <-> N14` have safe, step-free transitions and reverse landmarks to unlock branch `B08`.
   - Confirm whether `N17` (`UV-01`, `UV-02`) connects onward to `N09` along the outer planter walkway and capture the missing photo `8a.cạnh` to unlock branch `B04`.
   - Confirm whether the bottom gate labels `N01` and `N02` in `docs\Sơ đồ mặt bằng các tòa nhà.png` should be corrected in a future redraw of the floor-plan PNG to match `campus-survey.xlsx` (`N01` on the left below `N03`, `N02` on the right below `N05`).

---

## 10. Validation Plan and Executed Verification Results

### 10.1 Validation Checks Executed
Using the workspace Python environment (`D:\Trong\.venv\Scripts\python.exe`), the following validation suites were executed against `data/campus.surveyed.json`, `data/surveyed/campus.surveyed.json`, `data/campus.draft.json`, and `data/synthetic/campus.navigation.synthetic.json`:

| Check Category | Tool / Module Executed | Result | Details |
| :--- | :--- | :---: | :--- |
| **Duplicate Node IDs** | `data/validate_map_data.py` & `campus_nav.validator` | **PASS** | 18 unique node IDs (`N01`–`N18`); Excel Row 19 duplicate `N09` resolved as `N18`. |
| **Duplicate / Parallel Edges** | `data/validate_map_data.py` & `campus_nav.validator` | **PASS** | 20 unique edge IDs (`E01`–`E20`). 3 intentional parallel pairs (`N04->N08`: `E05`/`E06`; `N06->N09`: `E07`/`E08`; `N10->N14`: `E11`/`E12`). |
| **Missing Edge Endpoints** | `data/validate_map_data.py` & `CampusGraph` | **PASS** | All `from_id` and `to_id` exist in `nodes`. |
| **Self-Loops** | `campus_nav.validator` & `CampusGraph` | **PASS** | 0 self-loops (`from_id != to_id` for all 20 edges). |
| **Invalid / Negative Weights & Distances** | `data/validate_map_data.py` & `TopologicalCostModel` | **PASS** | All 20 surveyed edges have `length_m: null` (0 fabricated distances); all 11 `READY` edges have `unit_cost: 1.0`. |
| **Directionality Consistency** | `data/validate_map_data.py` | **PASS** | 20 unidirectional directed edges; 0 fabricated reverse edges. |
| **Isolated Nodes (Orphan Check)** | `campus_nav.validator` (`OrphanPolicy.DEGREE_ZERO`) | **PASS (1 Expected Warn)** | Only `N18` (renumbered duplicate Row 19 `N09`, `NEEDS_SURVEY`, `is_poi: false`) has degree 0. All 17 nodes `N01`–`N17` are connected. |
| **Connected Components** | Graph BFS analysis script | **PASS** | Full surveyed graph has 1 main weakly connected component of 17 nodes (`N01`–`N17`) + 1 isolated node (`N18`). The `READY`-only subgraph has 2 active routable components: West Quad (`N01, N03, N04, N08, N11, N12`) and East Quad (`N02, N05, N06, N09, N13`). |
| **Cryptographic Photo Integrity** | `data/validate_map_data.py` (MD5 audit) | **PASS** | All 4 duplicate photo pairs verified on disk, including `PAIR_2` (`6d4ec5c6b583041a8a2969220a520e82`) proving `N13` is Tòa A. |
| **Python Loader & Routing Engine** | `campus_nav.loader.load_campus_data` & `NavigationEngine` | **PASS** | Loads without error; generates valid bounded Vietnamese instructions for all 4 `READY` POI pairs (`N01->N11`, `N01->N12`, `N02->N13`, `N11->N12`) and returns safe Vietnamese `NO_ROUTE` explanation for the 26 unverified/cross-quad POI pairs. |
| **Android Bridge Compatibility** | `campus_nav_android_bridge.py` (`list_pois`, `route`) | **PASS** | `list_pois` returns 6 POIs with `provenance: "surveyed"` and `cost_policy: "topological_unit_step_count"`. Synthetic mode (`provenance: "synthetic"`) also passes without regression (12 nodes, 28 edges, 10 POIs). |

### 10.2 Safety Disclaimer
Passing graph validation and topological routing checks confirms mathematical and schema consistency with `campus-survey.xlsx` and `docs\Sơ đồ mặt bằng các tòa nhà.png`. It does **not** certify physical real-world walking safety; all routes remain pre-trip stationary rehearsals subject to on-device TalkBack and field orientation & mobility (O&M) verification.

---

## 11. Correction Addendum — N09 Identity and Removal of Artificial N18 (2026-11-26)

After this report was written, the project owner clarified the interpretation of the duplicate Excel `Nodes` Row 19:

- **N09 is the right-hand planter corner** (`Góc bồn cây bên tay phải`). This corresponds to Excel `Nodes` Row 13 (`B13: Bồn cây giảng đường 1 gần cột cờ`), which is the endpoint of the right-hand (`N06_N09*`) sidewalk path along Giảng đường 1.
- The second Excel row carrying ID `N09` (Row 19, `Rìa vỉa hè giảng đường 1`, photo `8.đinh`) **is not a separate graph node**. It documents the transition from the GD1 sidewalk area toward Hành lang A.
- **Artificial node N18 has been removed** from all active surveyed datasets. It was created solely to resolve the duplicate ID collision and had no incident edges.
- The referenced photo (`8.đỉnh` / `8.đinh`, on-disk file `Đỉnh/8. Mốc nối giữa giảng đường 1 và toà B.HEIC`) is now attached to **edge E10 (`N09 → N13`)** as additional route evidence. The photo is byte-identical to `Cạnh/19.Đường đi đến toà A khi xuất phát từ giảng đường 1.HEIC` (MD5 `6d4ec5c6b583041a8a2969220a520e82`), confirming the destination is Tòa A despite the "toà B" filename typo.

### Revised counts and statements

- Active surveyed datasets now contain **17 nodes** (`N01`–`N17`) and **20 edges** (`E01`–`E20`), not 18 nodes.
- Claims in this report that described **18 confirmed nodes** or treated N18 as a confirmed/degree-zero audit node are superseded by this correction. N18 was an artifact of duplicate-ID handling, not a confirmed physical location.
- The `READY`-only weak components and routable POI pairs are unchanged: `N01→N11`, `N01→N12`, `N02→N13`, and `N11→N12`.
- The field photo previously assigned to N18 is now explicitly represented as evidence for the `N09→N13` transition. No new node, edge, reverse arc, or distance was invented.

The original Excel workbook and field photographs were not modified. The correction was applied only to the derived JSON datasets and this report.

---

## 12. N07 Connectivity Update (2026-11-26)

The project owner confirmed the intended connectivity for **N07 (Cột cờ)**:

- N07 connects bidirectionally to **N10** and **N13** only.
- N07 must **NOT** connect to N08 or N09, because walking diagonally between the flagpole and the Tòa I / Giảng đường 1 planter corners lacks a suitable support point for blind-user navigation.

### New directed edges added

| Edge ID | Direction | Routing status | Evidence provenance |
| :--- | :--- | :--- | :--- |
| **E21** | N07 → N10 | `NEEDS_SURVEY` | Project-owner connectivity confirmation (2026-11-26) |
| **E22** | N10 → N07 | `NEEDS_SURVEY` | Project-owner connectivity confirmation (2026-11-26) |
| **E23** | N07 → N13 | `NEEDS_SURVEY` | Project-owner connectivity confirmation (2026-11-26) |
| **E24** | N13 → N07 | `NEEDS_SURVEY` | Project-owner connectivity confirmation (2026-11-26) |

All four edges have `length_m: null`, use `way_type: "open_yard"`, and carry explicit `evidence_provenance: project_owner_connectivity_confirmation_2026_11_26`. No Excel row or field photograph is falsely attributed to them.

### Legacy edges reassessed

| Edge ID | Direction | Old status | New status | Reason |
| :--- | :--- | :--- | :--- | :--- |
| **E19** | N08 → N07 | `NEEDS_SURVEY` | `REJECTED` | Owner decision: N07 must not connect to N08. |
| **E20** | N09 → N07 | `NEEDS_SURVEY` | `REJECTED` | Owner decision: N07 must not connect to N09. |

### Excluded connections

The following candidates are explicitly **not** added:

- **N07 ↔ N08** — diagonal open-yard crossing from the flagpole to the Tòa I planter; no suitable support point for blind-user navigation.
- **N07 ↔ N09** — diagonal open-yard crossing from the flagpole to the Giảng đường 1 planter; no suitable support point for blind-user navigation.

These replace the previous **UV-05** candidate (reverse-view photo `9.cạnh` from N07 toward N08/N09). The photo remains a context view, not evidence of a traversable edge.

### Revised graph counts and topology

- **Nodes:** 17 (`N01`–`N17`).
- **Edges:** 24 (`E01`–`E24`), comprising:
  - 11 `READY`
  - 10 `NEEDS_SURVEY` (8 previous + 4 new N07 connections)
  - 3 `REJECTED` (1 previous E17 + E19 + E20)
- **All-edge weakly connected components:** 1 component containing all 17 nodes. N07 now bridges the west-quad and east-quad subgraphs through N10 and N13.
- **READY-only weakly connected components:** Unchanged routable topology because the new N07 edges are `NEEDS_SURVEY`. The two active routable regions remain West Quad (`N01, N03, N04, N08, N11, N12`) and East Quad (`N02, N05, N06, N09, N13`); `N07`, `N10`, `N14`, `N15`, `N16`, `N17` remain isolated in the READY-only subgraph.
- **POI reachability (READY edges only):** Unchanged at **4 OK / 26 NO_ROUTE**. The owner-confirmed connections are recorded in the graph but are not yet routing-eligible.

### Impact on prior statements

- The machine-readable summary in §8.2 and the validation table in §10.1 reflect the pre-N07-update state. The authoritative current counts are those listed in this section.
- `UV-05` is superseded by this owner decision and is not promoted to a confirmed edge.

The original Excel workbook and field photographs were not modified.

---

## 13. Final Survey-Confirmed Topology Implementation (2026-11-26)

After the survey-team questionnaire was completed, the owner decisions were implemented in the active surveyed datasets.

### Final node/edge/POI counts

- **Nodes:** 18 (`N01`–`N18`)
- **Edges:** 25 (`E01`–`E25`)
- **POIs:** 9 (`N01`, `N02`, `N10`, `N11`, `N12`, `N13`, `N14`, `N16`, `N18`)

### Key topology changes

| Change | Before | After |
|--------|--------|-------|
| `N17` identity | Lecture Hall 1 side entrance (`Lối vào Giảng đường 1 (cửa hông)`) | Intermediate waypoint on the LEFT `N06–N09` path (`Khe giữa hai bồn cây Giảng đường 1 (nhánh trái)`) |
| `N18` | Removed (artificial duplicate-row node) | New node: actual Lecture Hall 1 entrance (`Lối vào Giảng đường 1`) |
| Left `N06–N09` path | Direct `E07` (`N06→N09`, `READY`) | Split into `E18` (`N06→N17`) + `E07` (`N17→N09`), both `NEEDS_SURVEY` |
| Right `N06–N09` path | `E08` (`N06→N09`, `READY`) | `E08` (`N06→N09`, `READY`) with corrected landmark text |
| Horizontal branch to GD1 | Not modeled | New `E25` (`N17→N18`, `NEEDS_SURVEY`) |
| POIs | 6 | 9 (`N10`, `N14`, `N16` added; `N17` removed) |

### Routing status preservation

- `E17`, `E19`, `E20` remain `REJECTED`.
- `E21–E24` remain `NEEDS_SURVEY`.
- `E25` is `NEEDS_SURVEY` (owner-confirmed topology, not independently field-safety-verified).
- `E08` remains `READY`.

### Validation

- Python Core `validate_campus_file()`: **0 errors, 0 warnings** on active surveyed datasets.
- Standalone `data/validate_map_data.py`: **0 errors** on active surveyed datasets.
- Android bridge routing matrix: **4 OK / 68 NO_ROUTE**.

### Remaining unresolved items

- `N15` step-count conflict (2 vs 9 steps).
- Missing photo files on disk (`3.đỉnh`, `5.cạnh`, `7.đỉnh`, `8.cạnh`, `8a.cạnh`, `10.cạnh`, `12.đỉnh`, `14a.cạnh`).
- `E02/E04/E06/E08` `READY`-vs-`NEEDS_FIELD_VERIFICATION` source metadata discrepancy.

See `docs/FINAL_MAP_DATA_UPDATE_REPORT.md` for the complete before/after summary.

---

## 14. Phase 3A Addendum — Exact Status Breakdown & Guidance Integrity (2026-11-26)

- **Exact edge status counts across the 25 edges (`E01`–`E25`):** **`10 READY`** (`E01–E06, E08, E10, E13, E14`), **`12 NEEDS_SURVEY`** (`E07, E09, E11, E12, E15, E16, E18, E21–E25`), and **`3 REJECTED`** (`E17, E19, E20`), superseding the earlier 24-edge (`11 READY / 10 NEEDS_SURVEY / 3 REJECTED`) counts in §12.
- **Phase 3A guidance updates:** Fixed `E13` turn-direction contradiction (`turn_right_90`), preserved `E10` bollard cues within the 30-word limit, tightened `N10`/`N14` orientation anchors to ≤30 words, and prepared `docs/EDGE_SURVEY_QUESTIONNAIRE.md` for field verification. See `docs/PHASE_3A_GUIDANCE_INTEGRITY_REPORT.md`.
