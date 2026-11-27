# Post-Push Android Integration & End-to-End Verification Report

**Project:** `D:\Trong\2. My project\android-ui-ux`  
**Date:** 2026-11-26  
**Branch:** `feature/survey-map-scaling-integration`  
**HEAD:** `f227c89` (`feat(map): reconcile survey-confirmed campus topology`)  
**Remote:** `origin` (`https://github.com/trong256/Computational-thinking---Project-1.git`)  
**Scope:** Verify post-push Android integration of the finalized 18-node / 25-edge / 9-POI surveyed map dataset, fix concrete Android consumption/presentation defects, preserve all pre-existing uncommitted/untracked changes, and report runtime/SDK blockers honestly.

---

## 1. Git Baseline & Preserved Pre-Existing Changes

- **Remote verification:** `git branch -r --contains f227c89` confirmed `origin/feature/survey-map-scaling-integration` contains `f227c89`.
- **Staged changes at start:** None (`git diff --cached --stat` empty).
- **Pre-existing working-tree changes preserved intact:**
  - 27 modified tracked files across Android UI/state/tests (`AppContainer.kt`, `CampusNavApplication.kt`, `JourneyViewModel.kt`, `CampusNavApp.kt`, `Components.kt`, `JourneyCompleteScreen.kt`, `LocationPickerScreen.kt`, `RouteConfirmationScreen.kt`, `StepGuidanceScreen.kt`, `VoiceComponents.kt`, `VoiceLocationInputScreen.kt`, `strings.xml`, `build.gradle.kts`, and 6 test files), Python bridge (`campus_nav_android_bridge.py`), Python Core (`__init__.py`, `instructions.py`, `loader.py`, `models.py`, `routing.py`, `validator.py`), and synthetic metadata (`data/synthetic/campus.navigation.synthetic.json`).
  - Pre-existing untracked files preserved intact: `SurveyedCampusDataSource.kt`, `JourneyViewModelRecoveryTest.kt`, `JourneyCompleteScreenTest.kt`, `docs/COMPREHENSIVE_UI_UX_ACCESSIBILITY_AUDIT.md`, `docs/PHASE_1_REMEDIATION_REPORT.md`, `docs/map-data-schema.md`, `docs/talkback-phase-2-independent-review.md`, `docs/ui-ux-design-specification-v1.3.1.md`, `docs/ui-ux-design-specification-v1.3.md`, `docs/archive/`, and `review.patch`.
- **Note on `AGENTS.md`:** No `AGENTS.md` exists in the repository root.
- **Git safety:** No `git reset`, `git clean`, `git stash`, `git add`, `git commit`, or `git push` was executed.

---

## 2. Actual Android Data-Loading Path

Traced across the live entry chain:

`MainActivity` → `CampusNavApplication` → `AppContainer` → `SurveyedCampusDataSource` → `PythonNavigationEngine` → `campus_nav_android_bridge.py` → `src/campus_nav/*`

- **APK Asset & Python Core Bundling (`android/app/build.gradle.kts`):**
  - `sourceSets["main"].assets` bundles `../data/synthetic` and `../data/surveyed`.
  - `syncPythonCore` syncs `../src/campus_nav/**/*.py` into `build/generated/python` for Chaquopy 17.2.0 (`python = "3.13"`).
- **Default Dataset Selection (`CampusNavApplication.kt` & `MainActivity.kt`):**
  - `CampusNavApplication` constructs `SurveyedCampusDataSource` as `container.dataSource` and `surveyedEngine` (`PythonNavigationEngine`) as `container.navigationEngine` (a separate `syntheticNavigationEngine` is stored in `AppContainer` but never used by `MainActivity`).
  - `MainActivity` passes `container.navigationEngine` into `JourneyViewModel.factory(...)` and renders `CampusNavApp(journeyViewModel)`.
- **Data Extraction (`SurveyedCampusDataSource.kt`):**
  - Copies `campus.surveyed.json` and `routing_config.surveyed.json` from APK assets (`data/surveyed/`) to `filesDir/campus/surveyed/` and tags `provenance = "surveyed"`, `label = "Bản đồ khảo sát thực địa ĐH Khoa học Tự nhiên (Cơ sở 1 - Nguyễn Văn Cừ)"`.
  - Byte-identity check confirmed `data/campus.surveyed.json == data/surveyed/campus.surveyed.json` and `data/routing_config.surveyed.json == data/surveyed/routing_config.surveyed.json`.
- **Provenance Propagation:**
  - `SurveyedCampusDataSource` → `PythonNavigationEngine` → `campus_nav_android_bridge.py` (`Provenance("surveyed")`, `TopologicalCostModel()`, `ValidationOptions(enforce_node_count=False, enforce_edge_count=False, allow_null_length=True)`) → `CampusSnapshot` / `RouteResultDto` → `JourneyState` → `RouteConfirmationScreen` & `StepGuidanceScreen` (`ProvenanceInfo` + `SafetyNote`).
- **Stale Documentation Caveat:** Module docstrings/comments in `CampusDataSource.kt` and `campus_nav_android_bridge.py` still mention synthetic-only defaults from M1, though runtime wiring defaults to surveyed data.

---

## 3. POI Integration Result

- **Dynamic loading confirmed:** `campus_nav_android_bridge.list_pois()` returns `provenance = "surveyed"`, `cost_policy = "topological_unit_step_count"`, and **9 POIs** dynamically (`N01, N02, N10, N11, N12, N13, N14, N16, N18`).
- **No hardcoded 6-POI list in Kotlin:** Regex scan across `android/app/src/main/**/*.kt` confirmed zero hardcoded POI/node lists. `JourneyViewModel` populates `JourneyState.pois` directly from `engine.loadCampus()`, which feeds both `VoiceLocationInputScreen` and `LocationPickerScreen`.
- **Concrete Defect Fixed — Voice Matching Collision on `N12` / `N11 → N12` (`VietnameseTextMatcher.kt`, `VoiceRecognition.kt`):**
  - *Observed mismatch:* `N11` (`"Lối vào Tòa I gần Tòa C"`, alias `"sảnh tòa i"`) contains tokens `lối`, `vào`, `tòa`, `c`, `sảnh` across its combined bag of words. Previously, speaking `"Lối vào Tòa C"` or `"sảnh tòa c"` matched both `N11` and `N12`, returning `Ambiguous`, and when `N11` was selected as origin (`excludedPoiId = "N11"`), `VoiceRecognitionMatcher` checked `excludedPoiId` first and falsely returned `ConflictsWithOtherEndpoint(N11)` — blocking one of the only 4 valid routes (`N11 → N12`) by voice.
  - *Fix:* Added `matchesExactNameOrId` and `matchesSingleField` to `VietnameseTextMatcher` and updated `VoiceRecognitionMatcher.match` to prioritize (1) exact canonical `nameVi`/ID match, then (2) single-field match (no cross-field token mixing), falling back to multi-field matching only when no single field matches.
  - *Verified via simulation & unit tests:* All 9 POIs resolve unambiguously by canonical name and ID; `"Lối vào Tòa C"` and `"sanh toa c"` match `N12` even when `excludedPoiId = "N11"`; `"gd1"` matches `N18`; genuinely ambiguous queries (`"cổng phụ"`, `"tòa c"`, `"giao tòa"`) remain `Ambiguous`. (Single alias `"tòa c"` on `N12` still overlaps with `N11` and `N16` and returns `Ambiguous`, which is expected.)
- **Concrete Defect Fixed — Location Picker Label & Selected Semantics (`LocationPickerScreen.kt`):**
  - Added persistent `label` (`R.string.search_poi_label`) to `OutlinedTextField` alongside the existing placeholder.
  - Added `selected = isSelected` to the POI `Surface` semantics block alongside `role = Role.RadioButton`.

---

## 4. `N17` / `N18` Integration Result

- **`N17` (`Khe giữa hai bồn cây Giảng đường 1 (nhánh trái)`):**
  - `is_poi = false`, `status = "READY"`, `orientation_anchor = null`, `arrival_cue = null`.
  - Excluded from `campus_nav_android_bridge.list_pois()` and therefore absent from both `VoiceLocationInputScreen` and `LocationPickerScreen`.
  - Direct bridge routing calls targeting/originating at `N17` (`N02 → N17`, `N06 → N17`, `N17 → N18`) are rejected with `DESTINATION_NOT_POI` / `ORIGIN_NOT_POI`.
- **`N18` (`Lối vào Giảng đường 1`):**
  - `is_poi = true`, `status = "PREVIEW_ONLY"`, `aliases = ["lối vào giảng đường 1", "cửa giảng đường 1", "gd1"]`, `orientation_anchor` and `arrival_cue` populated; former artificial duplicate-row `N18` is absent.
  - Included in `list_pois()` (9th POI) and selectable in both voice and list flows.
  - Connected only via `E25` (`N17 → N18`, `NEEDS_SURVEY`), so all routes to/from `N18` return `NO_ROUTE`.

---

## 5. `READY`-Only Route Behavior & Discrepancies Found

- **Graph counts in finalized `data/surveyed/campus.surveyed.json` (commit `f227c89`):**
  - **18 nodes** (`N01`–`N18`), **25 edges** (`E01`–`E25`), **9 POIs** (`N01, N02, N10, N11, N12, N13, N14, N16, N18`).
  - **Actual edge status counts:** **10 `READY`**, **12 `NEEDS_SURVEY`**, **3 `REJECTED`** (`E17`, `E19`, `E20`).
  - *Why this differs from the `11 READY / 11 NEEDS_SURVEY / 3 REJECTED` reported in `FINAL_MAP_DATA_UPDATE_REPORT.md`:* Splitting the left `N06–N09` path demoted `E07` (`N17 → N09`) from `READY` to `NEEDS_SURVEY` (`11 - 1 = 10 READY`, `10 + 1 = 11 NEEDS_SURVEY`), and adding `E25` (`N17 → N18`, `NEEDS_SURVEY`) brought `NEEDS_SURVEY` to `12` (`10 + 12 + 3 = 25`). The dataset JSON was NOT altered.
  - **Constraint checks:** All 25 surveyed edges have `length_m = null`. `N07` connects bidirectionally to `N10` (`E21`, `E22`) and `N13` (`E23`, `E24`) only (`NEEDS_SURVEY`), with `E19` (`N08 → N07`) and `E20` (`N09 → N07`) `REJECTED`. `E17` (`N14 → N15`) remains `REJECTED`.
- **Routing matrix across all 72 distinct ordered POI pairs (`9 × 8`):**
  - **4 `OK`:**
    1. `N01 → N11` via `E01 → E02 → E05 → E13` (6 steps, cost 4, `distance_m = 0`)
    2. `N01 → N12` via `E01 → E02 → E05 → E13 → E14` (7 steps, cost 5, `distance_m = 0`)
    3. `N02 → N13` via `E03 → E04 → E08 → E10` (6 steps, cost 4, `distance_m = 0`)
    4. `N11 → N12` via `E14` (3 steps, cost 1, `distance_m = 0`)
  - **68 `NO_ROUTE`:** All other ordered pairs, including all routes involving `N10, N14, N16, N18`, cross-quad routes, and reverse directions.
  - **Non-READY exclusion verified:** `NavigationEngine._shortest_path()` checks `edge.routing_status != "READY"` and `TopologicalCostModel.cost()` raises `NonPositiveEdgeCostError` for non-`READY` edges. Every edge in all 4 OK routes is `READY`; `E25` (`NEEDS_SURVEY`) and `E07`/`E18` (`NEEDS_SURVEY`) are excluded.
  - **Parallel paths:** `N04 → N08` has `E05` (`open_yard`) and `E06` (`sidewalk_curb`); deterministic `CampusGraph` sorting selects `E05`. `N06 → N09` has `E08` (`READY`, right sidewalk path) and split left path `E18 + E07` (`NEEDS_SURVEY`), so `N02 → N13` uses `E08`.
- **Concrete App Defect Fixed — Incorrect Turn Arrow on Straight Surveyed Steps (`VoiceComponents.kt`):**
  - *Observed mismatch:* `DirectionSymbolView` previously matched `"phải"` / `"trái"` anywhere in `instructionVi`, causing `go_straight` and `orientation` steps with left/right landmark text (e.g., `"Đi thẳng, dọc theo Dọc bồn cây và vỉa hè bên trái."` on `E01`, or `"Đường phải Giảng đường 1, sát tường Giảng đường 1 bên phải, bồn cây bên trái."` on `E08`) to show left/right turn arrows.
  - *Fix:* Extracted `directionIconRes(action, instructionVi)` so structured `action` (`go_straight`, `orientation`, `enter_door`, `turn_left_90`, `bear_left`, `turn_right_90`, `bear_right`, `arrival`) governs the icon before falling back to directional verb phrases.
- **Data-Level Guidance Defects Observed (Not Altered in JSON):**
  1. **`E13` (`N08 → N11`, `READY`):** `action = "turn_left_90"` causes Python to generate `"Rẽ trái, dọc theo Tại N08 rẽ phải theo vỉa hè Tòa I, ghế đá bên trái, đi đến cửa Tòa I (N11)."` — direct left/right contradiction on active routes `N01 → N11` and `N01 → N12`.
  2. **`E10` (`N09 → N13`, `READY`):** Bollard landmark text is 31 words, exceeding `max_words_per_step = 30` in `routing_config.surveyed.json`; `RouteInstructionGenerator._fit()` falls back to `"Đi thẳng. Mặt đường bằng phẳng, chú ý xe máy đậu trong bãi xe bên phải và cọc tiêu cảnh báo."` with `landmark_texts = []`, dropping the bollard maneuver cue on `N02 → N13`.

---

## 6. `NO_ROUTE` Behavior

- Python returns `status = "NO_ROUTE"`, `ok = false`, `steps = []`, `data_provenance = "surveyed"`, and `message_vi = "Tuyến đường giữa hai địa điểm này chưa được khảo sát thực địa đầy đủ hoặc chưa đủ điều kiện an toàn tiếp cận. Vui lòng chọn tuyến khác."` for all 68 unreachable POI pairs.
- `JourneyViewModel.findRoute()` stores `route = null`, `errorMessage = route.messageVi`, and leaves `engineStatus = EngineStatus.READY`.
- `JourneyState.routeReadiness` evaluates to `RouteReadiness.FAILED`; `canStartGuidance` and `isJourneyCompleted` remain `false`.
- `RouteConfirmationScreen` surfaces `errorMessage` in an assertive live region, keeps `"Bắt đầu hướng dẫn"` disabled, and provides `"Chọn lại lộ trình"` → `restartRouteSelection()`.
- `CampusNavApp` checks `viewModel.canEnterGuidance()` before navigating to `STEP_GUIDANCE`, and `StepGuidanceScreen` renders `GuidanceUnavailableScreen` if ever given empty/invalid steps.

---

## 7. Accessibility Remediation Regression Findings (Phase 1 Review)

| Phase 1 Item | Status in Source / Tests | Notes |
|---|---|---|
| Static guidance pane title | Intact | `StepGuidanceScreen.kt` uses `R.string.guidance_pane_title` (`"Hướng dẫn đến %1$s"`). |
| Single polite live region for step guidance | Intact | Single `LiveRegionMode.Polite` `Text` node owns `stepAnnouncementText`; visual progress/instruction/landmark use `clearAndSetSemantics { }`. |
| Repeat instruction action | Intact | `CustomAccessibilityAction(R.string.guidance_repeat_action)` toggles `repeatAnnouncement` prefix on the live region. |
| Arrival-cue completion gate | Intact | `canCompleteJourney = isLastStep && currentStep.isArrivalCue`; `CampusNavApp` checks `state.isJourneyCompleted`. |
| Missing-arrival-cue explanation | Intact | Static `R.string.guidance_missing_arrival_cue` shown when `isLastStep && !currentStep.isArrivalCue`. |
| Completion screen Back confirmation dialog | Intact | `JourneyCompleteScreen.kt` `BackHandler` opens `AlertDialog` with `reset_route_*` strings. |
| Campus loading retry | Intact | `VoiceLocationInputScreen` & `LocationPickerScreen` hide input/list when empty/error and invoke `viewModel::loadCampus`. |
| Route failure recovery | Intact | `JourneyViewModel.findRoute()` leaves `engineStatus` unchanged on exception/`NO_ROUTE`. |
| Provenance & safety info | Intact | `RouteConfirmationScreen` & `StepGuidanceScreen` render `ProvenanceInfo` and `SafetyNote`. |
| Context-first TalkBack traversal | Intact | Scrollable summary/provenance/safety precede bottom action column in `RouteConfirmationScreen` & `JourneyCompleteScreen`. |
| Location picker label & selection semantics | **Fixed in Phase 2** | Added persistent `R.string.search_poi_label` and `selected = isSelected` in `LocationPickerScreen.kt`; fixed missing `onAllNodesWithText` import in `LocationPickerAccessibilityTest.kt`. |

---

## 8. Tests Actually Run & Outputs

Executed using `D:\Trong\.venv\Scripts\python.exe` (Python 3.13.18):

1. **Standalone map validator (`data/validate_map_data.py`):**
   - `data/campus.surveyed.json`: `exit=0` (`Nodes: 18 | Edges: 25 | POIs: 9`, `Measured: 0`, `[ALL GRAPH CONSISTENCY & INTEGRITY CHECKS PASSED]`).
   - `data/surveyed/campus.surveyed.json`: `exit=0` (same output).
2. **Python Core schema validator (`campus_nav.validate_campus_file`):**
   - `data/campus.surveyed.json` (`Provenance.SURVEYED`, `OrphanPolicy.DEGREE_ZERO`): `errors=0, warnings=0`.
   - `data/surveyed/campus.surveyed.json` (`Provenance.SURVEYED`, `OrphanPolicy.DEGREE_ZERO`): `errors=0, warnings=0`.
   - `data/synthetic/campus.navigation.synthetic.json` (`Provenance.SYNTHETIC`): `errors=0, warnings=0`.
3. **Android bridge contract & matrix (`campus_nav_android_bridge.py`):**
   - `list_pois(..., "surveyed")`: 9 POIs (`['N01', 'N02', 'N10', 'N11', 'N12', 'N13', 'N14', 'N16', 'N18']`), `provenance='surveyed'`, `cost_policy='topological_unit_step_count'`.
   - `route(...)` across all 72 ordered distinct POI pairs: **4 OK / 68 NO_ROUTE**.
   - All OK edges verified `routing_status == "READY"`; all OK routes start with `is_orientation_anchor == True`, end with `is_arrival_cue == True`, `total_distance_m == 0`.
   - `N17` rejected with `DESTINATION_NOT_POI` / `ORIGIN_NOT_POI`.
   - Synthetic mode regression (`list_pois(..., "synthetic")`): 10 POIs, `provenance='synthetic'`.
4. **Static Kotlin verification (custom Python check):**
   - Zero missing `R.string.*` or `R.drawable.*` references across `android/app/src/main` and `android/app/src/test`.
   - Balanced braces/parentheses and required imports verified in all 8 edited/added `.kt` files.

**Not run (blocked by missing Android SDK):** `./gradlew testDebugUnitTest`, `./gradlew :app:lintDebug`, `./gradlew :app:assembleDebug`.

---

## 9. Android SDK / Build / Device Availability

- **Java:** Microsoft OpenJDK `17.0.21.0.2` (present).
- **`ANDROID_HOME` / `ANDROID_SDK_ROOT`:** Unset.
- **Standard Windows SDK locations checked:** `%LOCALAPPDATA%\Android\Sdk`, `C:\Android\Sdk`, `C:\Android`, `C:\Program Files (x86)\Android`, `C:\Program Files\Android`, `D:\Android\Sdk`, `D:\Android`, `android\local.properties` — all `False` (absent).
- **Platform tools:** `adb`, `emulator`, `sdkmanager` — none found on `PATH`.
- **Gradle wrapper:** `gradle-9.4.1-bin.zip`, `compileSdk = 37`, `targetSdk = 36`, `minSdk = 24`, Chaquopy 17.2.0 (`Python 3.13`), ABIs `arm64-v8a`, `x86_64`.
- **Required SDK setup & next commands:** Install Android SDK (with `platforms;android-37` / `build-tools` and NDK compatible with Chaquopy), set `ANDROID_HOME` (or `android/local.properties` `sdk.dir`), then run from `android/`:
  ```powershell
  .\gradlew testDebugUnitTest :app:lintDebug :app:assembleDebug --no-daemon
  ```

---

## 10. Remaining Blockers

1. **Android SDK missing on host:** Blocks Kotlin compilation, Robolectric/Compose unit tests (including the new Phase 2 fixes/tests), Android lint, and APK build.
2. **No Android device / emulator / TalkBack runtime:** Real TalkBack focus order, live-region announcements, speech recognition (`SpeechRecognizer`), haptic feedback, and System Back behavior remain unverified at runtime.
3. **Demo-readiness constraint (4 OK / 68 NO_ROUTE):** Only `N01 → N11`, `N01 → N12`, `N02 → N13`, and `N11 → N12` are routable; `N10`, `N14`, `N16`, `N18`, cross-quad, and reverse routes return `NO_ROUTE` until field survey promotes `NEEDS_SURVEY` edges.
4. **Data-level guidance defects in `f227c89`:**
   - `E13` (`N08 → N11`, `READY`) has `action = "turn_left_90"` conflicting with `"Tại N08 rẽ phải..."` in its landmark.
   - `E10` (`N09 → N13`, `READY`) has a 31-word bollard landmark exceeding `max_words_per_step = 30`, causing the bollard cue to be omitted.
5. **Documentation count drift & audit discrepancy:** Prior docs state `11 READY / 11 NEEDS_SURVEY / 3 REJECTED`, whereas the dataset has `10 READY / 12 NEEDS_SURVEY / 3 REJECTED`; `E02/E04/E06/E08` `READY`-vs-`NEEDS_FIELD_VERIFICATION` draft metadata discrepancy remains open.

---

## 11. Exact Files Changed in Phase 2 & Evidence Classification

### Phase 2 Modified / Added Files (on top of preserved pre-existing working tree)
- **Android main source:**
  - `android/app/src/main/java/com/hcmus/campusnav/ui/VietnameseTextMatcher.kt`
  - `android/app/src/main/java/com/hcmus/campusnav/ui/VoiceRecognition.kt`
  - `android/app/src/main/java/com/hcmus/campusnav/ui/VoiceComponents.kt`
  - `android/app/src/main/java/com/hcmus/campusnav/ui/LocationPickerScreen.kt`
- **Android unit tests:**
  - `android/app/src/test/java/com/hcmus/campusnav/ui/LocationPickerAccessibilityTest.kt`
  - `android/app/src/test/java/com/hcmus/campusnav/ui/VoiceRecognitionTest.kt`
  - `android/app/src/test/java/com/hcmus/campusnav/ui/StepGuidanceAccessibilityTest.kt`
  - `android/app/src/test/java/com/hcmus/campusnav/state/SurveyedDatasetJourneyTest.kt` *(new)*
- **Report:**
  - `docs/POST_PUSH_APP_INTEGRATION_REPORT.md` *(new)*

### Evidence Classification

- **VERIFIED**
  - Git branch `feature/survey-map-scaling-integration` at `f227c89`, pushed to `origin`, pre-existing changes preserved.
  - Surveyed dataset (`data/campus.surveyed.json` ≡ `data/surveyed/campus.surveyed.json`): 18 nodes (`N01`–`N18`), 25 edges (`E01`–`E25`: 10 `READY`, 12 `NEEDS_SURVEY`, 3 `REJECTED`), 9 POIs (`N01, N02, N10, N11, N12, N13, N14, N16, N18`), `length_m = null` on all 25 edges, `N17` non-POI, `N18` GD1 entrance, `N07` connected only to `N10`/`N13` (`E21–E24` `NEEDS_SURVEY`, `E19–E20` `REJECTED`).
  - `data/validate_map_data.py` exit 0 and `campus_nav.validate_campus_file()` 0 errors / 0 warnings on both surveyed files and synthetic fixture.
  - `campus_nav_android_bridge.py` returns 9 POIs (`surveyed`, `topological_unit_step_count`), 4 OK / 68 NO_ROUTE across 72 POI pairs, excludes all non-`READY` edges (including `E25`), and rejects `N17` (`ORIGIN_NOT_POI`/`DESTINATION_NOT_POI`).
  - `E13` left/right landmark contradiction and `E10` 31-word landmark truncation observed directly in bridge JSON output.
  - Static Kotlin checks: zero missing `R.string.*`/`R.drawable.*` refs, balanced syntax, and required test imports present.

- **VERIFIED_BY_STATIC_INSPECTION**
  - Android wiring (`MainActivity → CampusNavApplication → AppContainer → SurveyedCampusDataSource → PythonNavigationEngine → campus_nav_android_bridge.py`).
  - Dynamic POI loading across voice & list flows (no hardcoded 6-POI list in Kotlin).
  - Phase 1 accessibility features (`StepGuidanceScreen`, `RouteConfirmationScreen`, `JourneyCompleteScreen`, `VoiceLocationInputScreen`, `JourneyViewModel`, `CampusNavApp`).
  - Phase 2 Kotlin fixes (`VietnameseTextMatcher`, `VoiceRecognitionMatcher`, `directionIconRes`, `LocationPickerScreen` label & `selected` semantics) and new/updated unit tests.

- **NOT_VERIFIED**
  - In-app Chaquopy execution on Android (`SurveyedCampusDataSource` asset copy + `Python.start(...)` + `PythonNavigationEngine`).
  - Compose UI rendering, Robolectric execution of the Android test suite, and all 12 user-journey steps inside the live Android app.
  - TalkBack spoken output, focus traversal, repeat action cadence, System Back dialogs, and Android `SpeechRecognizer` accuracy on a physical device.

- **BLOCKED**
  - `./gradlew testDebugUnitTest`, `./gradlew :app:lintDebug`, `./gradlew :app:assembleDebug`, and APK/emulator/device testing — blocked by missing Android SDK (`ANDROID_HOME`/`ANDROID_SDK_ROOT` unset; no SDK or `adb`/emulator installed).
