# VoiceNavigator Campus Map — Branch Validation & Classification Report

**Document Version:** 1.0.0
**Date of Audit & Validation:** November 17, 2026
**Target Repository:** `D:\Trong\2. My project\android-ui-ux`
**Survey Source Directory:** `D:\Trong\2. My project\0. Project 1\docs\map-survey`
**Dataset Reference:** [`data/campus.surveyed.json`](file:///D:/Trong/2. My project/android-ui-ux/data/campus.surveyed.json)
**Routing Config Reference:** [`data/routing_config.surveyed.json`](file:///D:/Trong/2. My project/android-ui-ux/data/routing_config.surveyed.json)

---

## 1. Executive Summary

This report delivers the comprehensive branch validation and classification for the surveyed campus graph of the University of Science, VNU-HCM (HCMUS, Campus 1 — 227 Nguyễn Văn Cừ, District 5, Ho Chi Minh City).

A **route branch** is defined as a continuous sequence of directed edges between meaningful origin and destination landmarks. Every identifiable branch in the surveyed graph has been evaluated independently across 10 engineering and accessibility criteria.

### Branch Inventory Summary

| Branch ID | Name / Description | Node Sequence | Edge Sequence | Classification | App Navigation Eligibility |
| :---: | :--- | :--- | :--- | :---: | :--- |
| **B01** | Cổng phụ trái $\rightarrow$ Sảnh Tòa I | `N01` $\rightarrow$ `N03` $\rightarrow$ `N04` $\rightarrow$ `N08` $\rightarrow$ `N11` | `E01`, `E02`, `E05`, `E13` | **`READY`** | **Active real-map routing** |
| **B02** | Cổng phụ trái $\rightarrow$ Sảnh Tòa C | `N01` $\rightarrow$ `N03` $\rightarrow$ `N04` $\rightarrow$ `N08` $\rightarrow$ `N11` $\rightarrow$ `N12` | `E01`, `E02`, `E05`, `E13`, `E14` | **`READY`** | **Active real-map routing** |
| **B03** | Cổng phụ phải $\rightarrow$ Lối vào Tòa A | `N02` $\rightarrow$ `N05` $\rightarrow$ `N06` $\rightarrow$ `N09` $\rightarrow$ `N13` | `E03`, `E04`, `E07`, `E10` | **`READY`** | **Active real-map routing** |
| **B04** | Cổng phụ phải $\rightarrow$ Cửa hông GD1 | `N02` $\rightarrow$ `N05` $\rightarrow$ `N06` $\rightarrow$ `N17` | `E03`, `E04`, `E18` | **`NEEDS_SURVEY`** | In dataset; route unavailable |
| **B05** | Sảnh Tòa I $\rightarrow$ Sảnh Tòa C | `N11` $\rightarrow$ `N12` | `E14` | **`READY`** | **Active real-map routing** |
| **B06** | Hành lang Tòa B (qua ATM) $\rightarrow$ Giao B-F | `N10` $\rightarrow$ `N14` (hành lang trong) | `E11` | **`NEEDS_SURVEY`** | In dataset; raised step barrier |
| **B07** | Đường vòng ngoài Tòa B $\rightarrow$ Giao B-F | `N10` $\rightarrow$ `N14` (đường nhựa ngoài) | `E12` | **`NEEDS_SURVEY`** | In dataset; vehicular bypass |
| **B08** | Giao Tòa C-F $\rightarrow$ Giao B-F | `N16` $\rightarrow$ `N14` | `E15`, `E16` | **`NEEDS_SURVEY`** | In dataset; incomplete origin |
| **B09** | Giao Tòa B-F $\rightarrow$ Lối vào Tòa E | `N14` $\rightarrow$ `N15` | `E17` | **`REJECTED`** | **Inaccessible barrier (9 stairs)** |
| **B10** | Tiếp cận Cột cờ trung tâm | `N08`/`N09` $\rightarrow$ `N07` | `E19`, `E20` | **`NEEDS_SURVEY`** | In dataset; landmark sink only |

---

## 2. Evaluation Methodology & 10 Evaluation Criteria

Each branch was independently evaluated against 10 strict criteria:

1. **Endpoint Confidence:** Both endpoints must be unambiguously identified with concrete physical structures and confirmed Vietnamese names.
2. **Continuity:** The intermediate route segments must physically connect without unobserved gaps or missing terrain transitions.
3. **Directionality:** Travel direction must be verified from survey photos taken along the direction of travel (`Cạnh_chụp theo hướng di chuyển`). Reverse traversal must not be assumed.
4. **Connectivity:** All intermediate nodes and edges must match the topological graph without dangling pointers or ID mismatches.
5. **Evidence Coverage:** High-resolution field photos must corroborate both node landmarks and edge paths.
6. **Distance / Weight:** Non-negative routing weights must exist without fabricating metric distances.
7. **Accessibility Information:** Stairs, ramps, curbs, pavement transitions, and vehicular hazards must be documented.
8. **Destination Behavior:** Terminal nodes must be legitimate architectural destinations (e.g., building entrances), not unexplained dead ends.
9. **Navigation Usefulness:** Vietnamese step-by-step guidance can be articulated naturally through TalkBack without fabricating meters or arbitrary turns.
10. **Testability:** The branch can be verified independently via automated tests and bridge calls.

---

## 3. Branch Classification Definitions

- **`READY`**: Structural continuity, orientation anchors, arrival cues, and safety evidence are fully verified. Eligible for active real-map routing in the Android application.
- **`PREVIEW_ONLY`**: Landmark identity and arrival cues are verified for user exploration, but incoming or outgoing route branches are not yet certified for turn-by-turn guidance.
- **`NEEDS_SURVEY`**: Missing survey photos, unmeasured physical gaps, or incomplete connectivity prevent safe guidance. Retained in graph data; routing returns a clear explanatory message.
- **`REJECTED`**: Severe physical barriers (such as steep unramped stairs) or safety hazards make the branch unsuitable for blind or mobility-impaired users. Permanently excluded from route calculation.

---

## 4. Branch-by-Branch Detailed Audit

### Branch B01: Cổng phụ trái $\rightarrow$ Lối vào Tòa I (`READY`)
- **Node Sequence:** `N01` (Cổng phụ trái) $\rightarrow$ `N03` (Gốc vỉa hè) $\rightarrow$ `N04` (Bồn cây Tòa I) $\rightarrow$ `N08` (Bồn cây Tòa I gần cột cờ) $\rightarrow$ `N11` (Lối vào Tòa I).
- **Edge Sequence:** `E01`, `E02`, `E05`, `E13`.
- **Photo Evidence:** `Đỉnh/2` (Cổng phụ trái), `Cạnh/2` (Vỉa hè), `Cạnh/3`, `Đỉnh/5` (Sân trung tâm), `Đỉnh/7a` (Sảnh Tòa I).
- **Accessibility:** Curbs along `E01` (15–20 cm) with level asphalt transition onto `E02`. Pavement is flat interlocking pavers along Building I corridor.
- **Termination:** `N11` is the verified ground-floor entrance of Building I with stone benches and wide double doors.
- **Guidance Quality:** Clear orientation anchor at `N01`, progressive hallway cues along Building I, explicit arrival cue at `N11`.
- **Weight:** 4 topological unit steps.

### Branch B02: Cổng phụ trái $\rightarrow$ Sảnh Tòa C (`READY`)
- **Node Sequence:** `N01` $\rightarrow$ `N03` $\rightarrow$ `N04` $\rightarrow$ `N08` $\rightarrow$ `N11` $\rightarrow$ `N12` (Sảnh Tòa C).
- **Edge Sequence:** `E01`, `E02`, `E05`, `E13`, `E14`.
- **Photo Evidence:** Corroborated through B01, extending through `Cạnh/13` (Hành lang Tòa I sang Tòa C).
- **Accessibility:** Flat paved walkway connecting Building I corridor directly to the raised granite entrance of Building C (`N12`).
- **Termination:** Legitimate destination (Building C main entrance).
- **Weight:** 5 topological unit steps.

### Branch B03: Cổng phụ phải $\rightarrow$ Cửa vào sảnh chính Tòa A (`READY`)
- **Node Sequence:** `N02` (Cổng phụ phải) $\rightarrow$ `N05` (Vỉa hè cổng phụ phải) $\rightarrow$ `N06` (Bồn cây GD1) $\rightarrow$ `N09` (Bồn cây GD1 gần cột cờ) $\rightarrow$ `N13` (Cửa vào sảnh chính Tòa A).
- **Edge Sequence:** `E03`, `E04`, `E07`, `E10`.
- **Critical Correction:** `Đỉnh 8` and `Cạnh 19` confirmed as **Tòa A**, not Tòa B. MD5 hash `6d4ec5c6b583041a8a2969220a520e82` matches bit-for-bit. Corroborated by `Cạnh 20` showing the arched covered corridor leading into Building A.
- **Accessibility:** Concrete walkway with stainless steel bollards separating pedestrian corridor from motorbike parking lot.
- **Termination:** `N13` is the main entrance of Building A (verified destination, not an accidental dead end).
- **Weight:** 4 topological unit steps.

### Branch B04: Cổng phụ phải $\rightarrow$ Cửa hông Giảng đường 1 (`NEEDS_SURVEY`)
- **Node Sequence:** `N02` $\rightarrow$ `N05` $\rightarrow$ `N06` $\rightarrow$ `N17` (Cửa hông GD1).
- **Edge Sequence:** `E03`, `E04`, `E18`.
- **Evaluation:** Edge `E18` references photo `8a.cạnh`, which was omitted from the field survey package on disk. Node `N17` is retained as `PREVIEW_ONLY`.
- **Classification:** **`NEEDS_SURVEY`**. Excluded from routing until `8a.cạnh` is surveyed and ground transitions are photographed.

### Branch B05: Lối vào Tòa I $\rightarrow$ Sảnh Tòa C (`READY`)
- **Node Sequence:** `N11` $\rightarrow$ `N12`.
- **Edge Sequence:** `E14`.
- **Photo Evidence:** `Cạnh/13` (Hành lang Tòa I sang Tòa C).
- **Accessibility:** Wide, covered walkway with tactile-identifiable granite pillar boundaries.
- **Weight:** 1 topological unit step.

### Branch B06: Hành lang Tòa B qua trạm ATM (`NEEDS_SURVEY`)
- **Node Sequence:** `N10` (Bồn cây Tòa B) $\rightarrow$ `N14` (Giao Tòa B và Tòa F) via `E11`.
- **Evaluation:** Survey photo `Cạnh/9` indicates a raised concrete step (~15 cm) immediately adjacent to the Agribank ATM kiosk (`N18`). Lack of a documented tactile ramp makes this risky for unassisted blind users.
- **Classification:** **`NEEDS_SURVEY`** pending tactile curb-ramp measurements.

### Branch B07: Đường vòng ngoài Tòa B (`NEEDS_SURVEY`)
- **Node Sequence:** `N10` $\rightarrow$ `N14` via `E12`.
- **Evaluation:** Outdoor asphalt vehicular bypass without pedestrian sidewalk separation (`Cạnh/10`).
- **Classification:** **`NEEDS_SURVEY`** due to shared vehicular traffic hazard.

### Branch B08: Ngã ba Tòa C-F sang B-F (`NEEDS_SURVEY`)
- **Node Sequence:** `N16` (Giao Tòa C và Tòa F) $\rightarrow$ `N14` (Giao Tòa B và Tòa F) via `E15` and `E16`.
- **Evaluation:** While `E16` has a visible red textured ramp, the origin `N16` lacks an incoming surveyed path from Cổng chính or Cổng phụ.
- **Classification:** **`NEEDS_SURVEY`**.

### Branch B09: Giao Tòa B-F $\rightarrow$ Lối vào Tòa E (`REJECTED`)
- **Node Sequence:** `N14` $\rightarrow$ `N15` via `E17`.
- **Accessibility Violation:** Survey photo `Đỉnh/11` and `Cạnh/17` reveal **9 steep red terrazzo stairs** without an accompanying ramp or wheelchair lift.
- **Classification:** **`REJECTED`**. Unnavigable for wheelchair users and unsafe for blind users without handrail survey. Permanently excluded from routing.

### Branch B10: Tiếp cận Cột cờ trung tâm (`NEEDS_SURVEY`)
- **Node Sequence:** `N08` $\rightarrow$ `N07` (`E19`), `N09` $\rightarrow$ `N07` (`E20`).
- **Evaluation:** Node `N07` is an open circular yard landmark with no forward path (topological sink).
- **Classification:** **`NEEDS_SURVEY`** for routing; `N07` is available as a `PREVIEW_ONLY` orientation reference.

---

## 5. Dijkstra Weight Model Specification

### 5.1 The Principle of Zero Metric Fabrication

Field survey `campus-survey.xlsx` contains no measured metric distances for edges `E01`–`E20`. The project strictly enforces:
- `length_m` remains `null` in the dataset.
- `length_m` is **never** coerced to `0`, `1.0`, or synthetic averages.
- Edge costs are calculated according to the selected routing model.

### 5.2 Topological Cost Model (`topological_unit_step_count`)

For surveyed data routing, VoiceNavigator employs `TopologicalCostModel`:
- Every edge with `routing_status == "READY"` is assigned traversal cost $c(e) = 1.0$ (or its explicit `unit_cost`).
- Edges with `routing_status == "NEEDS_SURVEY"` or `routing_status == "REJECTED"` are excluded from graph exploration.
- Dijkstra's algorithm minimizes the number of verified physical route segments:
  $$\min \sum_{e \in P} c(e), \quad c(e) = 1.0$$
- In the route result DTO:
  - `total_cost` reflects the unit hop count.
  - `total_distance_m` is explicitly `0.0` (flagging topological mode).
  - `cost_policy` is reported as `"topological_unit_step_count"`.
  - Vietnamese step instructions do not pronounce synthetic meters.

---

## Correction Addendum — N18 Reference in Branch B06 (2026-11-26)

Subsequent review determined that the `N18` node referenced in the **Branch B06** evaluation above was an artifact, not a verified location. The artificial `N18` node (created from a duplicate Excel `Nodes` Row 19) has been removed from all active surveyed datasets.

- The raised-concrete-step / ATM concern in Branch B06 remains a valid observation for the **E11 (`N10 → N14`)** indoor Tòa B corridor, but it is **not associated with node N18** in the current graph.
- The active graph now contains **17 nodes** (`N01`–`N17`) and **20 edges**.
- No new node ID has been assigned to the ATM location; any future association requires separate field verification.

The original Excel workbook and field photographs were not modified.

---

## Final Implementation Addendum — New N18 and Updated Counts (2026-11-26)

After the survey-team questionnaire, a *genuinely new* `N18` node was added to represent the actual Lecture Hall 1 entrance. This supersedes the previous statement that "no new node ID has been assigned."

- **Updated counts:** 18 nodes (`N01`–`N18`), 25 edges (`E01`–`E25`), 9 POIs.
- **New `N18`:** `Lối vào Giảng đường 1`, reached via new edge `E25` (`N17→N18`).
- **`N17`:** Reinterpreted as an intermediate waypoint on the left `N06–N09` path, not the Lecture Hall 1 entrance.
- **Branch B04 (GD1 area):** Now comprises `E18` (`N06→N17`), `E07` (`N17→N09`), `E08` (`N06→N09`), and `E25` (`N17→N18`). All are `NEEDS_SURVEY` except `E08` which remains `READY`.
- **`N10`, `N14`, `N16`:** Promoted to POIs.

The earlier B06 ATM observation for `E11` remains valid and is unrelated to the new `N18`.
