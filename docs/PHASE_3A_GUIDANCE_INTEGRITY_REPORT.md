# VoiceNavigator — Phase 3A: Routing Guidance Integrity & Survey Preparation Report

**Workspace:** `D:\Trong\2. My project\android-ui-ux`  
**Base Map Commit:** `f227c89` (`feat(map): reconcile survey-confirmed campus topology`)  
**Date:** 2026-11-26  
**Scope:** Fix confirmed guidance contradictions (`E13`, `E10`, `N10`, `N14`), harden `RouteInstructionGenerator` against silent landmark drops and overlong step crashes, evaluate parallel route preference policy (`E11` vs `E12`), prepare the Vietnamese edge survey questionnaire (`docs/EDGE_SURVEY_QUESTIONNAIRE.md`), reconcile documentation edge-count drift, and preserve all unrelated working-tree changes without promoting any `NEEDS_SURVEY` edge or fabricating reverse edges/distances.

---

## 1. Confirmed Guidance Contradictions Resolved (Task 1)

### 1.1 `E13` (`N08 → N11` — Building I Walkway)

- **Root cause:** `E13.action` remained `"turn_left_90"` (a leftover guess from the 2D schematic drawing where `N11` was sketched to the left of `N08`), directly contradicting the owner-confirmed landmark added in `f227c89` (`"Tại N08 rẽ phải theo vỉa hè Tòa I..."`) and causing Python to emit `"Rẽ trái, dọc theo Tại N08 rẽ phải..."`.
- **Incoming parallel-edge inspection (`E05` vs `E06`):**
  - `N08` is approached via two parallel `READY` edges from `N04`: `E05` (`open_yard`, flat outer road alongside the planter) and `E06` (`sidewalk_curb`, Tòa I sidewalk raised 15–20 cm). Deterministic tie-breaking (`E05 < E06`) currently selects `E05`.
  - Per the authoritative owner answers (`docs/POST_SURVEY_TOPOLOGY_RECONCILIATION.md` §5.1): approaching `N08` on the left sidewalk branch turns **right** along the Tòa I sidewalk toward `N11`, whereas approaching from the outside road branch requires first using a cane at `N08` to locate the right-hand sidewalk leading toward `N11`. Neither approach turns left.
  - Because `Edge` in `src/campus_nav/models.py` stores a single static `(action, landmarks, accessibility_note)` tuple rather than `(incoming_edge, edge)` turn matrices—and exact physical geometry between `E05→E13` and `E06→E13` awaits field confirmation (`EQ-07` in `docs/EDGE_SURVEY_QUESTIONNAIRE.md`)—assuming identical blind-cane footwork on both branches would be unsafe.
- **Fix applied (`data/surveyed/campus.surveyed.json`, `data/campus.surveyed.json`, `data/campus.draft.json`, `data/synthetic/campus.draft.json`, plus mock alignment in `SurveyedDatasetJourneyTest.kt`):**
  - `E13.action`: `"turn_left_90"` $\rightarrow$ **`"turn_right_90"`**.
  - `E13.landmarks[0].text_vi`: `"vỉa hè Tòa I đến cửa Tòa I, ghế đá bên trái"`.
  - `E13.accessibility_note`: `"Nếu đi nhánh ngoài, tại N08 dùng gậy dò vỉa hè bên phải."`
  - **Emitted step (`29 words, 2 sentences`):** `"Rẽ phải, dọc theo vỉa hè Tòa I đến cửa Tòa I, ghế đá bên trái. Nếu đi nhánh ngoài, tại N08 dùng gậy dò vỉa hè bên phải."`

### 1.2 `E10` (`N09 → N13` — Bollard Approach to Building A)

- **Root cause:** Two defects compounded on `E10`:
  1. `E10.landmarks[0].text_vi` was 31 words; prepending `"Đi thẳng, dọc theo "` produced 35 words (`> max_words_per_step = 30`). `RouteInstructionGenerator._edge_candidates()` then fell back to `selected = ()`, **silently dropping `landmarks` completely** (`landmark_texts = []`) and emitting only `"Đi thẳng. Mặt đường bằng phẳng, chú ý xe máy đậu trong bãi xe bên phải và cọc tiêu cảnh báo."`.
  2. `E10.action` was `"go_straight"`, contradicting the owner-confirmed initial right turn from `N09` toward the stainless-steel bollard row.
- **Fix applied:**
  - `E10.action`: `"go_straight"` $\rightarrow$ **`"turn_right_90"`** (matching the initial maneuver at `N09` and aligning `DirectionSymbolView`).
  - `E10.landmarks[0].text_vi`: `"hướng hàng cột chắn inox, đi thẳng tới cột chắn rồi rẽ phải giữ cột bên phải đến lối vào hành lang Tòa A"` (retaining `accessibility_note` intact in JSON).
  - **Emitted step (`28 words, 1 sentence`):** `"Rẽ phải, dọc theo hướng hàng cột chắn inox, đi thẳng tới cột chắn rồi rẽ phải giữ cột bên phải đến lối vào hành lang Tòa A."` with `landmark_texts` preserved in full, followed immediately by `N13.arrival_cue` (`"Hàng cột chắn inox giữa bãi xe và lối vào hành lang mái vòm kiểu Pháp của Tòa A."`).
  - *(Note: The geometric check on whether the second turn upon touching the bollard row is left or right to keep bollards on the right while facing `N13` is prioritized in `EQ-10` of `docs/EDGE_SURVEY_QUESTIONNAIRE.md` without altering the owner-stated text prematurely.)*

### 1.3 `N10` and `N14` Orientation Anchors

- **Why `INSTRUCTION_ERROR` occurred:** `routing_config.surveyed.json` sets `max_words_per_step = 30` and `max_sentences_per_step = 2`. `N10.orientation_anchor` (32 words) and `N14.orientation_anchor` (35 words) exceeded 30 words. In `RouteInstructionGenerator._orientation_step()`, `_fit()` had only a single unsplit candidate `[(anchor, (), False)]`, raising `InstructionGenerationError`, which `NavigationEngine.find_route()` converted into `RouteStatus.INSTRUCTION_ERROR` (`ok = false`).
- **Dual fix applied (concise data + generator splitting):**
  - **Concise, complete anchors (zero landmark loss, global 30-word limit unchanged):**
    - `N10.orientation_anchor` (**28 words, 2 sentences**): `"Bạn đứng tại bồn cây trước Tòa B, quay mặt vào tường Tòa B. Chậu cây chắn ngay trước mặt, hãy đi vòng qua để vào hành lang."`
    - `N14.orientation_anchor` (**29 words, 2 sentences**): `"Bạn đứng tại điểm giao Tòa B và Tòa F trong hành lang Tòa F. Nơi đây nối thẳng hành lang Tòa B hoặc đường ngoài rẽ trái vào."`
  - **Generator-level sequential splitting (`src/campus_nav/instructions.py`):** Even if future surveyed `orientation_anchor` or `arrival_cue` strings exceed 30 words across sentences/clauses, `RouteInstructionGenerator` now splits them into bounded sequential `RouteStep`s ($\le 30$ words, $\le 2$ sentences each) compatible with Android TalkBack step-by-step delivery.

*(Also fixed stale `metadata.branch_summary` entries in the surveyed datasets so `B03` lists `E08` rather than `E07`, and `B04` accurately notes `E08` remains `READY`.)*

---

## 2. Instruction-Generation Robustness Audit & Fixes (Task 2)

| Scenario | Pre-Phase 3A Behavior | Current Data-Model Expressiveness | Phase 3A Minimal Fix Implemented |
|---|---|---|---|
| **1. `orientation_anchor` (or `arrival_cue`) exceeds word limit** | Raised `InstructionGenerationError` $\rightarrow$ `RouteStatus.INSTRUCTION_ERROR`, failing the whole route. | Stored as a single `str` per POI node (`Node.orientation_anchor`, `Node.arrival_cue`). | `_orientation_steps()` and `_arrival_steps()` split overlong multi-sentence / multi-clause text into sequential `RouteStep`s ($\le 30$ words, $\le 2$ sentences each, tagged `split_for_step_limits`). For split arrival cues, `is_arrival_cue = True` is set **only on the final step** so `StepGuidanceScreen` / `JourneyState.isJourneyCompleted` never unlocks completion early. Truly indivisible unpunctuated clauses still raise `InstructionGenerationError`. |
| **2. A `landmark` (or multiple landmarks) exceeds word limit** | `_edge_candidates()` fell back to `landmarks[:1]` (silently dropping secondary landmarks) and then to `()` (**silently dropping all landmarks**, as happened on `E10`). | `Edge.landmarks` is an ordered `tuple[Landmark, ...]`. | Removed the `()` and `landmarks[:1]` silent-truncation fallbacks when `edge.landmarks` is non-empty. When `action + landmarks` exceeds limits, `_split_edge_with_landmarks()` emits sequential bounded `RouteStep`s (one per landmark or split along `;` / `,` clause boundaries), preserving all landmark cues and putting `distance_m` only on the first sub-step of the edge. |
| **3. Edge contains multiple physical maneuvers (`E10`, `E12`)** | Single `Edge.action` prepended to multi-maneuver landmark text; risked `"Đi thẳng, dọc theo Từ N09 rẽ phải..."` contradiction and >30-word overflow. | **Limited:** `Edge.action` is a single `EdgeAction` enum per directed edge without sub-segment actions. | Align `Edge.action` with the **initial** maneuver at `from_id` (`turn_right_90` on `E10`, `bear_left` on `E12`) and rely on clause-aware sequential step splitting when multi-maneuver text exceeds 30 words, avoiding premature schema expansion or invented waypoint nodes. |
| **4. Landmark mentions left/right while `action` is `go_straight`** | Valid for passive lateral shoreline cues (`E01–E08`: `"vỉa hè bên trái/phải"`); Phase 2 fixed Android `directionIconRes()` to prioritize `action` over `"trái"`/`"phải"` substrings. Contradictory when landmark described an active turn (`E10`, `E25`). | Distinguishable only by author discipline: `action` must encode the movement heading change, while `landmarks` encode lateral shorelines. | Fixed active-turn `E10` (`go_straight` $\rightarrow$ `turn_right_90`). Flagged `NEEDS_SURVEY` `E25` (`N17→N18`, currently `go_straight` with `"sang phải"`) in `EQ-09` for post-survey correction once incoming approaches to `N17` are finalized. |
| **5. Maneuver depends on incoming parallel edge (`E05` vs `E06` $\rightarrow$ `E13`; `E18` vs rev-`E07` $\rightarrow$ `E25`)** | `NavigationEngine` tracks `(node_id, incoming_edge_id)` in Dijkstra, but `Edge` and `RouteInstructionGenerator` had no incoming-edge context. | **Cannot natively represent `(previous_edge, edge)` turn overrides** in the PRD JSON schema without an approved turn-table extension or split junction nodes. | Passed `previous_edge` into `_edge_steps()` as an explicit hook for future approved turn semantics, and updated `E13` text to state both the Tòa I sidewalk turn and the outer-branch (`E05`) cane-detection step within 29 words. Added `EQ-07` and `EQ-09` to gather ground-truth incoming-branch maneuvers. |

---

## 3. Route Preference Policy Inspection: `E11` vs `E12` (Task 3)

### 3.1 How Equal-Cost Tie-Breaking Currently Works

1. **`CampusGraph.adjacency` (`src/campus_nav/routing.py:275-278`):** Outgoing edges from each node are sorted lexicographically by `edge.id` (`tuple(sorted(edges, key=lambda item: item.id))`).
2. **Dijkstra state expansion (`src/campus_nav/routing.py:395-431`):** Uses `(new_cost, next(counter), edge.to_id, edge.id)` in a min-heap with strict `<` relaxation.
3. **Surveyed cost model (`campus_nav_android_bridge.py:58-67`):** When `provenance == "surveyed"`, the bridge unconditionally instantiates `TopologicalCostModel()`, assigning `cost = 1.0` (`unit_cost`) to every `READY` edge and **ignoring `alpha`, `beta`, and `gamma` in `routing_config.surveyed.json`**.
4. **Effect on parallel pairs:**
   - Between `N04 → N08` (`E05` `open_yard` vs `E06` `sidewalk_curb`, both `READY`, cost `1.0`), `NavigationEngine` always picks **`E05`** solely because `"E05" < "E06"`.
   - Between `N10 → N14` (`E11` `corridor_wall` vs `E12` `sidewalk_curb`, both currently `NEEDS_SURVEY`), if both were promoted to `READY` with `unit_cost = 1.0`, `NavigationEngine` would always pick **`E11`** solely because `"E11" < "E12"` (verified by `test_parallel_equal_cost_edges_currently_tie_break_by_edge_id`). Every `RouteResult` explicitly flags `"stable_edge_id_tie_break_provisional"`.

### 3.2 Does Current Configuration or Evidence Support Distinguishing `E11` vs `E12`?

- **Configuration capability:** `WeightedCostModel` in `src/campus_nav/routing.py` implements the PRD formula $W(e) = d \cdot (1 + \alpha C_{\text{turn}} + \beta C_{\text{way}} - \gamma L)$, where `PRD_C_WAY` penalizes `corridor_wall = 0.0`, `sidewalk_curb = 0.5`, `open_yard = 1.0`. However:
  1. `WeightedCostModel` requires measured `length_m > 0` (all 25 surveyed edges have `length_m = null`) and caller-supplied `C_turn` and `L` policies (`UnresolvedRoutingDecision`).
  2. Even if `PRD_C_WAY` were applied topologically, it assigns `0.0` penalty to `E11` (`corridor_wall`) and `0.5` penalty to `E12` (`sidewalk_curb`)—meaning `C_way` alone favors the indoor corridor `E11` **without** accounting for `E11`'s `~15cm` step near the ATM!
- **Sufficiency of field evidence:** **Insufficient today.**
  - `E11` provides continuous indoor wall trailing (`corridor_wall`, shielded from motorbikes) but has an unverified raised threshold from `N10` plus a `~15cm` step at the ATM fork.
  - `E12` avoids the indoor step via an outdoor asphalt road, but shares a vehicular driveway and requires detecting an unverified left-turn opening into the hallway near `N14`.
  - For **blind cane users** (as opposed to wheelchair users), an indoor walled corridor with a single cane-detectable `~15cm` step may be safer than an uncurbed outdoor vehicular lane—or vice versa if `E12` has a continuous curb shoreline. Only on-site O&M verification (`EQ-02`) can settle this.

### 3.3 Recommended Policy & Required Owner Decisions

1. **Keep both `E11` and `E12` as `NEEDS_SURVEY`** until `EQ-02` is answered; do not invent weights, `unit_cost` tweaks, or barrier scores.
2. **Owner Decision Needed #1 (Primary Blind-Pedestrian Route Selection):** After `EQ-02`, decide whether:
   - **(Option A — Single curated `READY` path per parallel pair, recommended for topological mode):** Mark only the O&M-preferred safe alternative (`E11` *or* `E12`; and similarly review `E05` vs `E06`) as `READY`, keeping the secondary alternative non-routable (or reserved for future mobility-profile filtering), eliminating accidental `edge.id` tie-breaks; **or**
   - **(Option B — Explicit topological preference rank):** Approve a deterministic non-metric preference field / tie-break order (e.g., hazard-free continuous shoreline > single-step indoor corridor > shared vehicular road) to replace alphabetical `edge.id` tie-breaking when parallel `READY` edges have equal hop count.
3. **Owner Decision Needed #2 (User Mobility Profile Scope):** Confirm whether VoiceNavigator routes exclusively for **ambulatory blind/low-vision cane users** or must also enforce **step-free wheelchair accessibility** (which affects `E11`, `E15` stairs at `N12`, and `E06`/`E08` 15–20 cm curbs).

---

## 4. Survey-Team Questionnaire Prepared (Task 4)

Created [`docs/EDGE_SURVEY_QUESTIONNAIRE.md`](file:///D:/Trong/2. My project/android-ui-ux/docs/EDGE_SURVEY_QUESTIONNAIRE.md) in Vietnamese:
- **Preserves all locked owner decisions** in Section 1 without re-asking resolved node identity questions.
- **Explicitly separates** *Physical Connectivity Confirmation* (answerable from team familiarity) from *Accessibility & Cane-Navigation Safety Verification* (noting where quick on-site checks are needed).
- **Covers all 25 directed edges (`E01`–`E25`)** via a master traceability table and **10 area-grouped questions (`EQ-01`–`EQ-10`)** ordered by routing-gap impact:
  - **P0 (Highest route-unlock leverage):** `EQ-01` (`E15`, `E16` — unlocks +7 forward routes immediately), `EQ-02` (`E11` vs `E12` parallel Tòa B policy & reverse), `EQ-04` (`E09` `N08↔N10` cross-campus bridge — unlocks up to 28 routes with reverse).
  - **P1 (Active-route audit conflicts & GD1/Flagpole unlocks):** `EQ-05` (`E21–E24` through `N07`; `E19–E20` kept `REJECTED`), `EQ-06` (`E01`, `E02` source conflict & `N01` reverse/compass), `EQ-07` (`E05`, `E06`, `E13`, `E14` parallel approach maneuvers & reverse), `EQ-08` (`E03`, `E04`, `E08` source/photo-sheet conflict & `N02` reverse), `EQ-09` (`E18`, `E07`, `E25` around `N17` and `N18` GD1 entrance), `EQ-10` (`E10` second turn direction at stainless-steel bollards & `N13→N09` reverse).
  - **P2 (Boundary hazard clarification):** `EQ-03` (`E17` 2-step vs 9-step staircase conflict at `N15`).

---

## 5. Validation & Test Execution Results (Task 5)

Executed with `D:\Trong\.venv\Scripts\python.exe -B`:

1. **Python Regression Test Suite (`tests/test_guidance_integrity.py` — 12 tests):**
   - Command: `D:\Trong\.venv\Scripts\python.exe -B -m unittest discover -s tests -v`
   - Result: **12 / 12 PASS (`OK` in 0.305s)**.
   - Verified invariants:
     - Byte identity: `data/surveyed/campus.surveyed.json == data/campus.surveyed.json` and `data/campus.draft.json == data/synthetic/campus.draft.json`.
     - Exact counts: **18 nodes**, **25 edges**, **9 POIs** (`N01, N02, N10, N11, N12, N13, N14, N16, N18`), **`10 READY / 12 NEEDS_SURVEY / 3 REJECTED`**, all 25 `length_m = null`.
     - Production bridge matrix (`campus_nav_android_bridge.py`): **4 `OK` / 68 `NO_ROUTE` / 0 `INSTRUCTION_ERROR`**; exact edge sequences preserved (`N01→N11`: `E01→E02→E05→E13`; `N01→N12`: `E01→E02→E05→E13→E14`; `N02→N13`: `E03→E04→E08→E10`; `N11→N12`: `E14`).
     - `E13` emits `"Rẽ phải, dọc theo vỉa hè Tòa I đến cửa Tòa I, ghế đá bên trái. Nếu đi nhánh ngoài, tại N08 dùng gậy dò vỉa hè bên phải."` (`action = "turn_right_90"`, 29 words, 2 sentences, zero left/right contradiction).
     - `E10` emits `"Rẽ phải, dọc theo hướng hàng cột chắn inox, đi thẳng tới cột chắn rồi rẽ phải giữ cột bên phải đến lối vào hành lang Tòa A."` (`action = "turn_right_90"`, 28 words, 1 sentence, `landmark_texts` non-empty).
     - `N10` (28 words) and `N14` (29 words) `orientation_anchor` strings pass limits and route without `INSTRUCTION_ERROR` when incident edges are enabled in memory.
     - Overlong legacy anchors (35 words), overlong single landmarks (31 words), multi-landmark edges, and overlong arrival cues split cleanly into bounded $\le 30$-word sequential steps without dropping landmarks or prematurely setting `is_arrival_cue`; unpunctuated overlong clauses still raise `InstructionGenerationError`.
2. **Standalone Dataset Validator (`data/validate_map_data.py`):**
   - `data/surveyed/campus.surveyed.json` (`ACTIVE_SURVEYED_FOUNDATION`): **PASS (`exit=0`, 0 errors, 0 warnings)**.
   - `data/campus.draft.json` (`DRAFT`): **PASS (`exit=0`, 0 errors, 0 warnings)**.
3. **Python Core Validator (`campus_nav.validate_campus_file`):**
   - Surveyed files (`Provenance.SURVEYED`, `OrphanPolicy.DEGREE_ZERO`): **0 errors, 0 warnings**.
   - Synthetic fixture (`data/synthetic/campus.navigation.synthetic.json`, `Provenance.SYNTHETIC`): **0 errors, 0 warnings**.
4. **Android Unit Tests (`./gradlew testDebugUnitTest`):**
   - **Skipped (SDK unavailable on host):** `ANDROID_HOME` and `ANDROID_SDK_ROOT` remain unset and no local Android SDK installation is present (same environment blocker documented in `docs/POST_PUSH_APP_INTEGRATION_REPORT.md` §9). Updated mock step 5 in `SurveyedDatasetJourneyTest.kt` to match the corrected `E13` output for CI parity.

---

## 6. Documentation Count Corrections, Remaining Blockers & Git Safety (Task 6)

### 6.1 Files Created or Updated in Phase 3A

- **Modified (Python Core & Surveyed Datasets):**
  - `src/campus_nav/instructions.py` — Landmark preservation + sequential sentence/clause step splitting.
  - `data/surveyed/campus.surveyed.json` & `data/campus.surveyed.json` — `E13`, `E10`, `N10`, `N14`, and `metadata.branch_summary` (`B03`, `B04`) fixes.
  - `data/campus.draft.json` & `data/synthetic/campus.draft.json` — Matching `E13`, `E10`, `N10`, `N14`, and `B04` fixes.
  - `android/app/src/test/java/com/hcmus/campusnav/state/SurveyedDatasetJourneyTest.kt` — Mock `E13` step aligned with `turn_right_90`.
- **Modified (Non-Destructive Documentation Addenda):**
  - `docs/FINAL_MAP_DATA_UPDATE_REPORT.md` (§8 addendum correcting `10 READY / 12 NEEDS_SURVEY / 3 REJECTED` and naming `N11 → N12` as the 4th `OK` pair).
  - `docs/MAP_DATA_INTEGRITY_AUDIT.md` (§13 addendum correcting `11 READY / 11 NEEDS_SURVEY` to `10 READY / 12 NEEDS_SURVEY`).
  - `docs/MAP_CONNECTIVITY_RECONSTRUCTION_REPORT.md` (§14 addendum recording exact 25-edge status breakdown).
- **Created:**
  - `tests/test_guidance_integrity.py`
  - `docs/EDGE_SURVEY_QUESTIONNAIRE.md`
  - `docs/PHASE_3A_GUIDANCE_INTEGRITY_REPORT.md`

### 6.2 Remaining Blockers & Owner Decisions

1. **Field survey responses pending (`docs/EDGE_SURVEY_QUESTIONNAIRE.md`, `EQ-01`–`EQ-10`):** Required before promoting any of the 12 `NEEDS_SURVEY` edges, adding reverse edges, resolving `E02/E04/E06/E08` source-metadata conflicts, or confirming the second bollard turn on `E10`.
2. **Parallel route preference policy (`E11` vs `E12`, `E05` vs `E06`):** Requires owner decision between curating a single `READY` edge per parallel pair vs introducing an explicit non-metric preference rank.
3. **Host Android SDK missing:** Blocks local Gradle/Robolectric execution (`./gradlew :app:testDebugUnitTest :app:assembleDebug`).

### 6.3 Git & Safety Compliance

- Zero reverse edges invented; zero `NEEDS_SURVEY` or `REJECTED` statuses promoted; zero coordinates or distances fabricated.
- No `git add`, `git commit`, `git push`, `git checkout`, or `git reset` was executed; all pre-existing working-tree modifications and untracked files remain intact.
