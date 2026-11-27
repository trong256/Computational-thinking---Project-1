# VoiceNavigator — Post-Reconstruction Data Integrity & Routing Readiness Audit

**Date:** 2026-11-26
**Repository:** `D:\Trong\2. My project\android-ui-ux`
**Primary report reviewed:** `docs/MAP_CONNECTIVITY_RECONSTRUCTION_REPORT.md`
**Audit mode:** Read-only data/source review. No map connections were added.

## Executive finding

The Python routing graph is structurally valid as a **directed, topological rehearsal graph**, and its router does not traverse an edge backwards or use an edge whose `routing_status` is not `READY`. However, the current evidence does not justify calling all records independently verified or all currently READY routes field-verified.

Key findings:

1. The active surveyed files are byte-identical: **18 node records, 20 edge records, 6 POIs**. Their edges comprise 11 `READY`, 8 `NEEDS_SURVEY`, and 1 `REJECTED`.
2. These are records, not 18 confirmed unique locations and 20 confirmed safe paths. N18 is an Excel row renumbered after a duplicate N09; it has no edges and points to the same photo file associated with N13. Its unique identity is unresolved.
3. Five active node records have `metadata.status = NEEDS_FIELD_VERIFICATION`; four of these (`N04`, `N05`, `N06`, `N12`) are top-level `READY`.
4. Four currently routed `READY` edges (`E02`, `E04`, `E06`, `E08`) have `metadata.status = NEEDS_FIELD_VERIFICATION` in `data/campus.draft.json`. The active dataset does not preserve an edge-level review record explaining the promotion. This is the principal readiness blocker.
5. The router correctly treats edges as directed and does not synthesize reverse travel. The workbook records ordered endpoints but lacks populated per-edge direction/reverse-review fields; some photo associations are ambiguous or contradictory.
6. Only **4 of 30 ordered, distinct POI pairs** are routable using the current READY edges. They form two separate one-way regions.

**Conclusion:** The graph is structurally loadable and the implemented routing policy behaves as specified, but an unqualified “verified campus graph” or whole-campus routing claim is not supported. A controlled rehearsal demo should be limited to the four listed directed routes and retain the existing no-live-position / no-safety-certification notice. Resolve the READY-vs-source-review conflicts before describing those edges as fully verified.

---

## 1. Files and evidence reviewed

### Data and routing source
- `data/campus.surveyed.json`
- `data/surveyed/campus.surveyed.json`
- `data/campus.draft.json`
- `data/synthetic/campus.draft.json`
- `data/synthetic/campus.navigation.synthetic.json`
- `data/routing_config.surveyed.json`
- `data/surveyed/routing_config.surveyed.json`
- `data/synthetic/routing_config.synthetic.json`
- `data/validate_map_data.py`
- `src/campus_nav/models.py`
- `src/campus_nav/loader.py`
- `src/campus_nav/validator.py`
- `src/campus_nav/routing.py`
- `src/campus_nav/errors.py`
- `android/app/src/main/python/campus_nav_android_bridge.py`
- `android/app/src/main/java/com/hcmus/campusnav/navigation/PythonNavigationEngine.kt`
- `android/app/src/main/java/com/hcmus/campusnav/data/SurveyedCampusDataSource.kt`
- `android/app/src/main/java/com/hcmus/campusnav/CampusNavApplication.kt`
- `android/app/src/main/java/com/hcmus/campusnav/ui/CampusNavApp.kt`
- `android/app/src/main/java/com/hcmus/campusnav/state/JourneyViewModel.kt`
- `android/app/src/main/java/com/hcmus/campusnav/state/JourneyState.kt`

### Reconciliation/source evidence
- `docs/MAP_CONNECTIVITY_RECONSTRUCTION_REPORT.md`
- `docs/map-data-schema.md`
- `docs/map-data-update-report.md`
- `docs/map-branch-validation-report.md`
- `docs/Sơ đồ mặt bằng các tòa nhà.png`
- `D:\Trong\2. My project\0. Project 1\docs\map-survey\campus-survey.xlsx` (worksheet XML, cell comments, `Nodes`, `Edges`, `Photos`)
- Excel-referenced `Đỉnh\` and `Cạnh_chụp theo hướng di chuyển\` file names and file existence

**Evidence limit:** The `.HEIC` images could not be rendered by the available file reader in this audit. Workbook references, file names, path existence, and the existing recorded hash check were inspected; this report does not claim independent visual verification of HEIC contents. The floor-plan PNG was read. No physical site survey was performed.

---

## 2. Verified dataset facts and corrections to the reconstruction report

### 2.1 Dataset inventory

| File | Nodes | Edges | POIs | Important metadata |
|---|---:|---:|---:|---|
| `data/campus.surveyed.json` | 18 | 20 | 6 | `ACTIVE_SURVEYED_FOUNDATION`, `provenance=surveyed`, `synthetic=false`, `navigation_enabled=true`, topological routing enabled, metric routing disabled |
| `data/surveyed/campus.surveyed.json` | 18 | 20 | 6 | Byte-identical to `data/campus.surveyed.json` |
| `data/campus.draft.json` | 18 | 20 | 6 | `DRAFT`, `provenance=surveyed`, `synthetic=false`, navigation disabled; preserves more Excel/photo/review metadata |
| `data/synthetic/campus.draft.json` | 18 | 20 | 6 | Byte-identical to `data/campus.draft.json`; despite the directory, metadata says surveyed and `synthetic=false` |
| `data/synthetic/campus.navigation.synthetic.json` | 12 | 28 | 10 | The actual synthetic fixture; `synthetic=true`, `DRAFT`, navigation disabled |

Active node statuses: **11 READY, 2 PREVIEW_ONLY, 4 NEEDS_SURVEY, 1 REJECTED**. Active node `metadata.status` values: **12 VISUALLY_OBSERVED, 5 NEEDS_FIELD_VERIFICATION, 1 USER_CONFIRMED**. Edge statuses: **11 READY, 8 NEEDS_SURVEY, 1 REJECTED**. All 20 surveyed edge distances are `null`. There are three parallel endpoint groups and no self-loops, missing endpoints, or duplicate IDs.

All 18 active nodes have `surveyed_at = 2026-11-12`, but this date alone does not establish that each location was independently verified. The source metadata itself records lower-confidence or unresolved states.

### 2.2 Reconstruction-report claims needing qualification

`docs/MAP_CONNECTIVITY_RECONSTRUCTION_REPORT.md` gets record counts and the N13 correction broadly right, but some phrases overstate evidence:

- **§5, N04/N05/N06/N12:** called “Confirmed” even though each has `metadata.status = NEEDS_FIELD_VERIFICATION` and a missing referenced photo. They are recorded nodes, not all fully verified observations.
- **§5, N18:** “Confirmed (Degree-0 Audit Node)” confirms the row/assigned ID, not a distinct real-world location. It is a duplicate-ID row with an ambiguous reused photo and no graph edge.
- **§8 machine-readable summary:** `confirmed_nodes_count: 18` should instead say **18 node records; N18 identity unresolved; several node records need field verification**.
- **§6 and §9:** “confirmed edge” and “routing eligible” are used too interchangeably. Four currently READY edges conflict with their source-review metadata.
- **§6.1, E07/E08:** the N06–N09 photo-to-edge mapping appears swapped. The Photos sheet describes `7.cạnh` as the GĐ1 sidewalk and `8.cạnh` as the outside path, while Edges row 11 (bare ID, `sân_thoáng`) is outside and row 12 (starred ID, `vỉa_hè_gờ_bó`) is sidewalk. `8.cạnh` is also missing from disk.
- **§6.2, UV-04:** `18.cạnh` has a conflicting relationship: Photos row 35 links it to `N16_N14`, but its note describes travel from B-F toward C-F (`N14 -> N16`). This is contradictory metadata, not straightforward confirmation of one direction.

---

## 3. Node status semantics

### 3.1 N18: recorded row, unresolved physical identity

The active N18 record points to Excel row 19, retains `original_excel_id: N09`, and records the assigned replacement ID N18. It is `is_poi=false`, `status=NEEDS_SURVEY`, and degree zero. The row describes “Rìa vỉa hè Giảng đường 1,” but its photo reference is misspelled `8.đinh` and its JSON `photo_file_disk` points to the same `Đỉnh/8...` file used for N13. The floor plan has no N18.

This confirms that **Excel row 19 exists** and that a new ID was assigned to avoid the duplicate N09. It does not confirm that N18 is a distinct physical landmark. The same photo is associated with N13 and N18, and the reconstruction report itself identifies that file as Tòa A evidence. N18 should be called a **recorded, unresolved candidate node**, not a confirmed node. A field revisit should identify the intended GD1-side landmark and take its own attributable photo before it becomes a routing vertex.

### 3.2 Current status fields do not express one consistent concept

- Top-level node `status`: `READY`, `PREVIEW_ONLY`, `NEEDS_SURVEY`, `REJECTED`.
- Node `metadata.status`: `VISUALLY_OBSERVED`, `NEEDS_FIELD_VERIFICATION`, `USER_CONFIRMED`.
- Edge `routing_status`: `READY`, `NEEDS_SURVEY`, `REJECTED`; this is what the routing engine actually checks.

Examples of conflict:
- N04, N05, N06, and N12 are top-level `READY` while `metadata.status` says `NEEDS_FIELD_VERIFICATION`.
- N17 is `PREVIEW_ONLY` but `is_poi=true`.
- N18 is `NEEDS_SURVEY` while its metadata says `VISUALLY_OBSERVED`; that observation references the N13 photo.

The Python core validator does not validate node status vocabulary or enforce node/edge-status consistency. The standalone `data/validate_map_data.py` validates node status vocabulary but does not compare it with source verification metadata or adjacent edge eligibility. The runtime Python model retains node status, but routing only checks edge `routing_status`. The Android POI conversion does not carry status, and bridge `list_pois()` includes every node where `is_poi=true`; thus N17 is selectable even though it is preview-only. Current edge states prevent a READY route to/from N17, but the selection itself does not convey that limitation.

### 3.3 Recommended terminology (no schema changes made)

| Term | Use this meaning |
|---|---|
| **Recorded** | A workbook row or JSON record exists. It is not proof the site or path was inspected. |
| **Field-observed** | An attributable, dated on-site observation exists for this exact node or directed segment. `surveyed_at` alone is insufficient. |
| **Verified** | Identity, endpoints/continuity, direction, and relevant barriers have been reviewed against traceable evidence. A duplicate-photo hash proves duplicate bytes, not route safety. |
| **Routing eligible** | The engine is intentionally permitted to use the edge under the current routing policy. This is algorithmic eligibility, not safety certification. |
| **Needs survey** | A required identity, continuity, direction, hazard, or evidence fact remains unresolved; do not route over it. |
| **Rejected** | The specific edge is intentionally excluded due to the recorded barrier/hazard. This does not mean its endpoint is fictitious. |

Until definitions are approved, treat `status=READY` as the current system label—not as independent proof of verification or walkability.

---

## 4. Edge directionality and route eligibility

### 4.1 Direction handling in code

`src/campus_nav/models.py` defines `Edge` as directed. `CampusGraph` puts each edge only in adjacency for `from_id`, and Dijkstra transitions to `edge.to_id` (`src/campus_nav/routing.py`, adjacency around lines 254–277; expansion around lines 411–430). There are **zero reverse endpoint pairs** among the 20 active edges. The implemented router therefore does not accidentally walk an edge backward.

The workbook’s actual `Edges` columns are `Mã đoạn đường`, `Node đầu`, `Node cuối`, distance, way type, landmark, and note. Ordered endpoints define the recorded arc, and some photos/notes describe direction. However, there is no populated per-row `direction`, reverse-edge ID, direction-review status, or evidence-review result. Cell comments describe a future schema with `forward / reverse / one_way` and review fields, but those are template comments—not values recorded for the current 20 rows.

**Therefore:** absence of a reverse edge means “not separately recorded or approved,” not “physically impossible in reverse.” Do not synthesize reverse edges or invert left/right cues.

### 4.2 Per-edge direction evidence

“Recorded direction” is the current `from_id -> to_id` order. “Reverse evidence” means a distinct reverse traversal observation, not just a view from the far endpoint. There is no reverse edge row for any edge.

| Edge | Recorded direction | Status | Forward/source evidence and caveat | Reverse independently supported? |
|---|---|---|---|---|
| E01 | N01→N03 | READY | Ordered Excel endpoints; Photos rows 5–6 reference the edge and describe the left gate/approach. | No reverse traverse record. |
| E02 | N03→N04 | READY | Ordered row and schematic; only `5.cạnh`, a missing photo key bundled with N04–N08*. Draft metadata says NEEDS_FIELD_VERIFICATION. | No. |
| E03 | N02→N05 | READY | Ordered endpoints; Photos rows 7/10 and right-gate notes support the recorded approach. | No. |
| E04 | N05→N06 | READY | Ordered row and schematic; `12.đỉnh` is a node landmark reference, not a dedicated directed edge photo. Draft metadata says NEEDS_FIELD_VERIFICATION. | No. |
| E05 | N04→N08 | READY | Ordered row; `6.cạnh` references the outside Tòa I alternative but is a side-view record. | No reverse traversal recorded. |
| E06 | N04→N08 | READY | Ordered row; `5.cạnh` is missing and bundled with another endpoint pair. Draft metadata says NEEDS_FIELD_VERIFICATION. | No. |
| E07 | N06→N09 | READY | Ordered row and schematic; photo mapping is contradictory: `7.cạnh` notes the GĐ1 sidewalk while bare ID E07 is `sân_thoáng`; draft calls it visually observed. | No. |
| E08 | N06→N09 | READY | Ordered row; `8.cạnh` notes the outside path but is attached to the starred sidewalk ID, and the photo is missing. Draft metadata says NEEDS_FIELD_VERIFICATION. | No. |
| E09 | N08→N10 | NEEDS_SURVEY | Ordered row and schematic; `10.cạnh` is a ghost reference. Excluded from routing. | No. |
| E10 | N09→N13 | READY | Strong ordered evidence: Excel row and Photos row 30 explicitly describe going from the GĐ1-side landmark to Tòa A; floor plan places N13 in Tòa A. | No reverse edge or return observation. |
| E11 | N10→N14 | NEEDS_SURVEY | Ordered row; `15b/15c` relate to the indoor corridor and a recorded step barrier. Excluded. | No reverse edge. |
| E12 | N10→N14 | NEEDS_SURVEY | Ordered starred alternate; `15a`, `16`, `17a` relate to the outdoor driveway. Excluded. | No reverse edge. |
| E13 | N08→N11 | READY | Ordered row and `11.cạnh` record associated with N08–N11; route note heads toward Tòa I. | No reverse edge. |
| E14 | N11→N12 | READY | Excel description explicitly says from Tòa I toward Tòa C; schematic line. `7.đỉnh` is missing; `7a` is a node photo. | No reverse edge. |
| E15 | N12→N16 | NEEDS_SURVEY | Ordered row, schematic, and `14.cạnh` reference a C–F corridor. Excluded. | No reverse edge. |
| E16 | N16→N14 | NEEDS_SURVEY | Ordered row and `14a/21` references; `18.cạnh` is tagged N16_N14 but its note says B-F→C-F (opposite). Excluded. | Reverse view/path is suggested but contradictory and not a validated reverse edge. |
| E17 | N14→N15 | REJECTED | Ordered row, schematic, and `22/23` describe approach to the 9-step E entrance. Rejected. | No reverse edge; do not infer a safe return route. |
| E18 | N06→N17 | NEEDS_SURVEY | Ordered row and image indicate side-entrance approach; required `8a.cạnh` photo is missing. Excluded. | No reverse record. |
| E19 | N08→N07 | NEEDS_SURVEY | Excel row records this order; associated `9.cạnh` is a `nhìn_ngược_lại` view from the flagpole. It does not establish this approach direction. | Reverse viewpoint is recorded, not a verified N07→N08 traverse. |
| E20 | N09→N07 | NEEDS_SURVEY | Same shared reverse-view reference as E19; no dedicated forward path evidence. | Reverse viewpoint is recorded, not a verified N07→N09 traverse. |

### 4.3 Eligibility enforcement

`TopologicalCostModel.cost()` rejects non-READY edges, and Dijkstra also skips any edge whose `routing_status != READY` (`routing.py` lines 157–162 and 414–417). The host bridge therefore excludes all 8 NEEDS_SURVEY edges and E17 (REJECTED).

Node status is not part of the routing gate. This has no current path-through effect for the non-ready nodes because their incident edges are non-READY, but it is a future risk: promoting a connecting edge alone could make a `NEEDS_SURVEY`, `PREVIEW_ONLY`, or `REJECTED` node routable.

---

## 5. Routing readiness reproduced

### 5.1 Components

On the READY-only subgraph:

- Nontrivial weak component A: `{N01, N03, N04, N08, N11, N12}`.
- Nontrivial weak component B: `{N02, N05, N06, N09, N13}`.
- Isolated vertices: `{N07, N10, N14, N15, N16, N17, N18}`.
- Counting isolated nodes, the READY-induced graph has **9 weak components**: two nontrivial components plus seven singleton components.
- Strongly connected components are all singletons: 18 if all node records are included, or 11 singleton SCCs after removing READY-isolated nodes. No multi-node cycle exists.

The prior reconstruction report’s “two READY components” is accurate only for the two **nontrivial** route regions; it omits the seven isolated vertices in the full induced graph.

### 5.2 All ordered POI pairs

The bridge returned results for all 30 ordered distinct pairs among POIs `N01`, `N02`, `N11`, `N12`, `N13`, `N17`:

- **OK (4):** `N01→N11`, `N01→N12`, `N02→N13`, `N11→N12`.
- **NO_ROUTE (26):** all remaining ordered pairs, including the reverse of each of the above paths and all routes to/from N17.

`NO_ROUTE` means there is no directed path composed of READY edges. It does not establish that no physical path exists. N17 remains in the returned POI list because `list_pois()` filters only on `is_poi`; it currently has no READY route.

### 5.3 Route failure vs data-loading failure

- Python’s ordinary unreachable result is `RouteStatus.NO_ROUTE`, `ok=false`, with the surveyed-data message. This is a route result, not a load exception.
- Kotlin `findRoute()` handles unsuccessful route results as route failures; it clears the route and leaves campus `engineStatus` unchanged.
- `loadCampus()` has a separate state transition that sets `engineStatus` ERROR/UNAVAILABLE when loading fails.
- Caveat: `PythonNavigationEngine.callBridge()` wraps Python exceptions as `EngineDataException` for both `list_pois` and `route`. The caller determines how state is surfaced. Thus a bridge exception during routing remains route-local even if the underlying defect is broader than an ordinary no-route result. No Android runtime fault injection was performed.

### 5.4 Demo implication

Only the four listed directed rehearsals are currently supported by READY flags. The graph does not provide cross-region routing or return directions. A demo must be limited to those pairs and described as a stationary pre-trip rehearsal over this dataset, not complete campus navigation.

---

## 6. UV-01–UV-08 candidate review

No candidate is promoted by this audit.

| Candidate | Evidence classification | Assessment | Additional field evidence needed |
|---|---|---|---|
| **UV-01 N17→N09** | Floor-plan-only apparent arc segment; Excel has N06→N17 and N06→N09 but no N17→N09 row/photo. | Ambiguous; schematic curve does not prove a junction or continuity. | Walk N17 to N09, photograph start/end and continuous landmarks; document surface, hazards, and the reverse direction separately. |
| **UV-02 N17→GĐ1** | Image line plus Excel Node Row 23 describes a side entrance/POI; the specific `8a.cạnh` evidence is missing. | Side-door existence is described by multiple sources, but a separate edge/node model is not. | Identify whether N17 means outside threshold or entrance destination; photograph approach and threshold, confirm access, then decide whether a distinct node/edge is warranted. |
| **UV-03 third N04–N08 path** | Image stroke only; Excel describes two alternatives. | Likely divider/planter stroke; not a confirmed third walkway. | Field inspection showing a distinct continuous third path and endpoints, if it exists. |
| **UV-04 N14→N16** | Excel Photos row 35 plus image line; note says N14→N16 while object ID says N16_N14; other photos/edge row record N16→N14. | Conflicting evidence, not verified. | A dedicated N14→N16 field traverse with direction-labelled start/end photos, cues, continuity, ramp and hazard review; correct source reference conflict. |
| **UV-05 N07→N08/N09** | Excel Photos row 20 and `9.cạnh` reverse-view reference; no edge row from N07. | Reverse viewpoint exists in record; continuous traversability is not established. | Separate N07→N08 and N07→N09 field traverses and assessments. |
| **UV-06 N13→Tòa F** | Building-outline proximity in image; Cạnh/20 concerns Tòa A interior; no Excel edge. | Unsupported connection inference. | On-site identify actual connector, intermediate decision point, access restrictions, and direction-specific path evidence. |
| **UV-07 Cổng chính→graph** | Unconnected image label and quarantined Excel template row only. | No surveyed connection. | Survey the actual gate as a unique node and a continuous path to a graph node, with fresh field evidence and resolved ID assignment. |
| **UV-08 reverse of every edge** | No reverse edge rows. A few reverse-view photos exist, but they are not a uniform reverse traversal survey. | Unsupported as a blanket assumption. | Inspect each desired reverse route, record reverse-specific cues and barriers, then create a separate directed edge only after review. |

---

## 7. Provenance and validation issues

1. **Misleading draft path:** `data/synthetic/campus.draft.json` is surveyed draft data (`provenance=surveyed`, `synthetic=false`), byte-identical to `data/campus.draft.json`. The Android source selects the explicit synthetic filename `campus.navigation.synthetic.json`, so no active source switch was found, but the directory placement is a maintenance hazard.
2. **Runtime traceability is reduced:** The JSON contains metadata such as Excel row/photo refs, but `Node`/`Edge` models do not retain arbitrary metadata. The bridge returns POIs based on `is_poi`; Android `PythonNavigationEngine` parses a limited `PoiSummary` and drops `status`. Source evidence is therefore not available to runtime UI.
3. **Standalone validator scope:** `data/validate_map_data.py` checks IDs/endpoints, status vocabulary, null distances, topology counts, and a specific N13 hash. It does not check consistency between evidence metadata and READY flags, edge direction review, strong connectivity, or full source-photo mapping.
4. **Core validator scope:** `src/campus_nav/validator.py` validates shape/endpoints and can optionally check reverse pairs/orphans. By default, it reports reverse-edge and orphan policies as unresolved. It does not validate node status values or evidence-to-routing consistency.
5. **READY status conflict:** In the draft’s per-edge metadata, E02/E04/E06/E08 are `NEEDS_FIELD_VERIFICATION`; active routing marks them READY. The branch validation report labels the broader branches READY but does not explain those record-level overrides. These edges are used in three of the four currently successful routes.
6. **E07/E08 photo association conflict:** workbook photo references and edge way types appear crossed; the actual images were not visually inspected in this audit, so the mapping must be confirmed rather than corrected by assumption.

---

## 8. Recommended field-survey actions and demo blockers

### Priority 0 — resolve existing READY evidence (high)
1. Reconcile N04/N05/N06/N12 evidence metadata with their READY node statuses.
2. Reconcile E02/E04/E06/E08 source `NEEDS_FIELD_VERIFICATION` with active `routing_status=READY`; record reviewed evidence and rationale or keep them non-routable until reviewed.
3. Verify which N06–N09 path corresponds to E07 vs E08 and correct the source photo mapping only after checking the photos.
4. Determine whether N18 is a distinct GD1-side node. Obtain its own photo and at least one verified edge if it is real; otherwise keep it explicitly as unresolved source data.

### Priority 1 — wanted reverse routes and N17
5. Field-survey any desired reverse path independently; never mirror left/right cues automatically.
6. Resolve the E16/UV-04 reverse note conflict and survey N14→N16 if desired.
7. Verify E18/UV-02 and capture missing `8a.cạnh`; distinguish the exterior turning point from the door threshold/interior.
8. Survey N07→N08 and N07→N09 independently before treating `9.cạnh` reverse-view imagery as a traversable path.

### Priority 2 — expansion
9. Survey Cổng chính as a new real node/connection only after resolving the template ID collision.
10. Inspect UV-01, UV-03, UV-06 physically; do not infer connection from visual adjacency.
11. Correct the N01/N02 gate labels in a future floor-plan revision only after owner confirmation.

### Readiness decision

- **Controlled demo:** possible only for `N01→N11`, `N01→N12`, `N02→N13`, and `N11→N12`, with pre-trip rehearsal and safety limitations clearly stated.
- **Trustworthy graph status claim:** blocked by the READY/source-evidence conflicts and N18 identity ambiguity.
- **Campus-wide or reciprocal route claim:** blocked by the two disjoint READY regions and lack of verified reverse edges.
- **Real-world accessibility/safety claim:** not supported by graph validation; requires field/O&M inspection and device/TalkBack checks.

---

## 9. Validation actually executed

Using `D:\Trong\.venv\Scripts\python.exe` with UTF-8 output and bytecode writes disabled:

1. Ran `data/validate_map_data.py` on `data/campus.surveyed.json`, `data/surveyed/campus.surveyed.json`, `data/campus.draft.json`, and `data/synthetic/campus.draft.json`. Each returned no implemented validator errors and one expected warning: N18 has degree zero. The output “ALL GRAPH CONSISTENCY & INTEGRITY CHECKS PASSED” is limited to this validator’s rules; it does not cover the evidence/status conflicts described here.
2. Ran Python Core `validate_campus_file()` on both surveyed copies, `data/campus.draft.json`, and the actual `data/synthetic/campus.navigation.synthetic.json` with corresponding provenance/configuration. All had zero schema errors under the selected options. With `OrphanPolicy.DEGREE_ZERO`, N18 is reported as the orphan. Default unresolved rules include orphan policy, reverse-edge policy, POI-count policy, and surveyed-date policy.
3. Called host Python `campus_nav_android_bridge.list_pois()` and `route()` across all 30 ordered distinct POI pairs: **4 OK / 26 NO_ROUTE**. Confirmed samples N01→N11 = OK; N11→N01 = NO_ROUTE; N01→N13 = NO_ROUTE.
4. Independently counted duplicates, endpoints, self-loops, reverse endpoint pairs, and READY-only components: no duplicate IDs, missing endpoints, self-loops, or reverse pairs; two nontrivial weak READY regions; all READY SCCs are singletons.
5. Compared dataset bytes: the surveyed pair and draft pair are each byte-identical.

**Not performed:** Android Gradle build, Robolectric tests, APK/emulator run, TalkBack, physical-device, or O&M testing. Host Python bridge execution is not Android runtime verification. No physical accessibility/safety certification is implied.

---

## 10. Correction Addendum — N09 / N18 (2026-11-26)

The project owner provided an authoritative correction after this audit was completed:

- **N09** is the right-hand planter corner (`Góc bồn cây bên tay phải`), corresponding to Excel `Nodes` Row 13.
- The duplicate Excel `Nodes` Row 19 (`Rìa vỉa hè giảng đường 1` / `8.đinh`) is **not an independent node**.
- **Artificial N18 has been removed** from `data/campus.surveyed.json`, `data/surveyed/campus.surveyed.json`, `data/campus.draft.json`, and `data/synthetic/campus.draft.json`.
- The `8.đỉnh` / `8.đinh` photo (on-disk `Đỉnh/8. Mốc nối giữa giảng đường 1 và toà B.HEIC`) is now attached to **edge E10 (`N09 → N13`)** as route evidence, with a correction note documenting its byte-identity to `Cạnh/19` and the user-confirmed Tòa A destination.

### Updated validation results

Re-running the same checks after the correction:

- `data/validate_map_data.py` on `data/campus.surveyed.json` and `data/surveyed/campus.surveyed.json`: **no errors and no warnings** (the previous expected N18 degree-zero warning is gone).
- Python Core `validate_campus_file()` with `OrphanPolicy.DEGREE_ZERO`: **no orphan issues** reported.
- Android bridge routing matrix remains **4 OK / 26 NO_ROUTE** for ordered distinct POI pairs; the four OK routes are unchanged.
- Final counts: **17 nodes, 20 edges, 6 POIs**.

### What this changes for the readiness assessment

- The N18 identity ambiguity blocker is **resolved**: N18 no longer exists.
- The remaining trust blockers are unchanged:
  - Four `READY` edges (`E02`, `E04`, `E06`, `E08`) still conflict with `NEEDS_FIELD_VERIFICATION` source metadata.
  - Only the same four directed POI pairs are routable.
  - No verified reverse edges exist.
  - Real-world accessibility/safety remains un-certified by graph validation alone.

The original Excel workbook and field photographs were not modified.

---

## 11. N07 Connectivity Update (2026-11-26)

The project owner confirmed N07 connectivity after this audit:

- **N07 ↔ N10** and **N07 ↔ N13** are intended bidirectional connections.
- **N07 ↔ N08** and **N07 ↔ N09** are excluded because diagonal crossings between the flagpole and the Tòa I / Giảng đường 1 planter corners lack suitable support points for blind-user navigation.

### Edges added

| Edge ID | Direction | Status in active dataset | Evidence |
| :--- | :--- | :--- | :--- |
| E21 | N07 → N10 | `NEEDS_SURVEY` | Owner confirmation only; no field photo or Excel source claimed |
| E22 | N10 → N07 | `NEEDS_SURVEY` | Owner confirmation only |
| E23 | N07 → N13 | `NEEDS_SURVEY` | Owner confirmation only |
| E24 | N13 → N07 | `NEEDS_SURVEY` | Owner confirmation only |

### Legacy edges reassessed

| Edge ID | Direction | Old status | New status | Reason |
| :--- | :--- | :--- | :--- | :--- |
| E19 | N08 → N07 | `NEEDS_SURVEY` | `REJECTED` | Owner decision: N07 must not connect to N08 |
| E20 | N09 → N07 | `NEEDS_SURVEY` | `REJECTED` | Owner decision: N07 must not connect to N09 |

### Why the new edges are `NEEDS_SURVEY` rather than `READY`

The owner confirmed the intended topology but did not provide independent field safety verification. Under the project's status policy, these edges are therefore recorded as `NEEDS_SURVEY` and excluded from route optimization until physical accessibility, surface conditions, and hazard review are completed.

### Updated topology and reachability

- **Counts:** 17 nodes, 24 edges (11 `READY`, 10 `NEEDS_SURVEY`, 3 `REJECTED`).
- **All-edge weakly connected components:** 1 component (all 17 nodes connected).
- **READY-only weakly connected components:** No change to routable regions; the two active components remain West Quad (`N01, N03, N04, N08, N11, N12`) and East Quad (`N02, N05, N06, N09, N13`), with `N07`, `N10`, `N14`, `N15`, `N16`, `N17` isolated under READY-only edges.
- **POI reachability (READY-only):** Still **4 OK / 26 NO_ROUTE**. The new edges do not change routing output because they are not `READY`.

### What this changes for the readiness assessment

- The full graph is now weakly connected, but this is a topological/mathematical fact, not proof of a safe or traversable route network.
- No additional POI pairs become routable.
- E19/E20 are now explicitly excluded, removing any ambiguity about whether the reverse-view photo `9.cạnh` might imply traversable `N07→N08/N09` paths.
- The remaining blockers (E02/E04/E06/E08 `READY`/source conflicts, no verified reverse edges, no metric distances, no real-world safety certification) are unchanged.

---

## 12. Final Implementation Audit (2026-11-26)

The survey-team decisions were implemented in the active surveyed datasets. This section records the post-implementation integrity state.

### Final counts

- **Nodes:** 18 (`N01`–`N18`)
- **Edges:** 25 (`E01`–`E25`)
- **POIs:** 9 (`N01`, `N02`, `N10`, `N11`, `N12`, `N13`, `N14`, `N16`, `N18`)
- **Edge statuses:** 11 `READY`, 11 `NEEDS_SURVEY`, 3 `REJECTED`

### What changed

| Item | Before | After |
|------|--------|-------|
| `N17` | `PREVIEW_ONLY` POI, Lecture Hall 1 entrance | `READY` non-POI waypoint on left `N06–N09` path |
| `N18` | Absent (artificial duplicate removed) | `PREVIEW_ONLY` POI, actual Lecture Hall 1 entrance |
| `E07` | `N06→N09`, `READY` | `N17→N09`, `NEEDS_SURVEY` (reassigned to second half of left path) |
| `E18` | `N06→N17`, `NEEDS_SURVEY` | `N06→N17`, `NEEDS_SURVEY` (reinterpreted as left-path first half) |
| `E08` | `N06→N09`, `READY` | `N06→N09`, `READY` (landmark corrected; status preserved) |
| `E25` | Absent | `N17→N18`, `NEEDS_SURVEY` (horizontal branch to GD1 entrance) |
| `N10`, `N14`, `N16` | Non-POI | POI |

### Audit results

- Python Core `validate_campus_file()` with `OrphanPolicy.DEGREE_ZERO`: **0 errors, 0 warnings** on both active surveyed files.
- Standalone `data/validate_map_data.py`: **0 errors** on both active surveyed files.
- Byte identity: `data/campus.surveyed.json` ≡ `data/surveyed/campus.surveyed.json`; `data/campus.draft.json` ≡ `data/synthetic/campus.draft.json`.
- No duplicate node IDs; no duplicate edge IDs; all endpoints valid; no self-loops.
- Android bridge routing matrix: **4 OK / 68 NO_ROUTE**.

### Integrity observations

- The number of `READY` edges did not increase; new owner-confirmed segments were correctly recorded as `NEEDS_SURVEY`.
- `E17`, `E19`, `E20` remain `REJECTED`; `E21–E24` remain `NEEDS_SURVEY`.
- `N18` is a genuinely new node with explicit owner-confirmed provenance; it does not reuse the former artificial duplicate-row `N18` interpretation.
- The `E02/E04/E06/E08` `READY`-vs-source-metadata discrepancy remains an open audit/policy issue.

See `docs/FINAL_MAP_DATA_UPDATE_REPORT.md` for the complete implementation report.

---

## 13. Phase 3A Count & Guidance Integrity Addendum (2026-11-26)

1. **Correction to §12 edge-status counts:** In `data/surveyed/campus.surveyed.json` (commit `f227c89`), the 25 edges comprise **`10 READY`, `12 NEEDS_SURVEY`, and `3 REJECTED`** (not `11 READY, 11 NEEDS_SURVEY, 3 REJECTED`), because `E07` (`N17→N09`) was demoted from `READY` to `NEEDS_SURVEY` while `E25` (`N17→N18`) was added as `NEEDS_SURVEY`.
2. **Phase 3A guidance fixes:** `E13.action` was corrected from `turn_left_90` to `turn_right_90` (with explicit outer-branch cane guidance), `E10` (`N09→N13`) now preserves its complete bollard maneuver sequence without exceeding `max_words_per_step = 30`, `N10` and `N14` `orientation_anchor` strings were tightened to ≤30 words, and `RouteInstructionGenerator` now splits overlong multi-clause/multi-sentence guidance instead of silently dropping landmarks or failing with `INSTRUCTION_ERROR`. No edge routing statuses or topology connections were changed. See `docs/PHASE_3A_GUIDANCE_INTEGRITY_REPORT.md`.
