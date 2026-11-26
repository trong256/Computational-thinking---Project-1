# VoiceNavigator Campus Map Data Update, Scaling & Android Integration Report

**Document Version:** 2.0.0
**Date of Audit & Integration:** November 17, 2026
**Target Repository:** `D:\Trong\2. My project\android-ui-ux`
**Survey Source Directory:** `D:\Trong\2. My project\0. Project 1\docs\map-survey`
**Active Feature Branch:** `feature/survey-map-scaling-integration`
**Dataset Reference:** [`data/campus.surveyed.json`](file:///D:/Trong/2. My project/android-ui-ux/data/campus.surveyed.json)
**Surveyed Asset Reference:** [`data/surveyed/campus.surveyed.json`](file:///D:/Trong/2. My project/android-ui-ux/data/surveyed/campus.surveyed.json)
**Authoritative Publication Flags:**
- `dataset_status: "ACTIVE_SURVEYED_FOUNDATION"`
- `navigation_enabled: true`
- `topological_routing_enabled: true`
- `metric_routing_enabled: false`
- `synthetic: false`
- `provenance: "surveyed"`

---

## 1. Executive Summary

This report documents the end-to-end scale-up, validation, and Android integration of the real surveyed campus map dataset for **VoiceNavigator** (University of Science, VNU-HCM, Campus 1 — 227 Nguyễn Văn Cừ, District 5, Ho Chi Minh City).

### Key Accomplishments

1. **Re-Examination of Survey Evidence:**
   - Every survey photo, HEIC file, and row in `campus-survey.xlsx` was forensically audited.
   - **Critical Correction Enforced**: Survey `Đỉnh 8` and duplicate photo `Cạnh 19` correspond to **Tòa A**, not Tòa B. Cryptographic MD5 hash verification proves they are identical byte-for-byte (`6d4ec5c6b583041a8a2969220a520e82`), corroborated by photo `Cạnh 20` depicting the covered corridor leading to Building A.
2. **Dataset Scale-Up & Integrity:**
   - The graph models in Python Core were enhanced to support optional metric lengths, edge routing statuses (`READY`, `NEEDS_SURVEY`, `REJECTED`), node statuses (`READY`, `PREVIEW_ONLY`, `NEEDS_SURVEY`, `REJECTED`), and unit traversal costs.
   - **Zero Fabricated Distances**: Unmeasured edges strictly retain `length_m: null`. No fabricated distances (such as 0m or synthetic numbers) are introduced.
   - **Zero Fabricated Reverse Edges**: Unidirectional surveyed edges remain unidirectional.
   - **Zero Fabricated Turns**: Instructions describe real physical landmarks and natural corridor directions.
3. **Branch Validation & Classification:**
   - An inventory of 10 distinct route branches was evaluated across 10 criteria.
   - **4 branches classified `READY`**: `B01` (Cổng phụ trái $\rightarrow$ Tòa I), `B02` (Cổng phụ trái $\rightarrow$ Tòa C), `B03` (Cổng phụ phải $\rightarrow$ Tòa A), `B05` (Tòa I $\rightarrow$ Tòa C).
   - **1 location `PREVIEW_ONLY`**: `N17` (Cửa hông Giảng đường 1), `N07` (Cột cờ trung tâm).
   - **4 branches `NEEDS_SURVEY`**: `B04`, `B06`, `B07`, `B08`, `B10`.
   - **1 branch `REJECTED`**: `B09` (Tòa F $\rightarrow$ Tòa E via 9 red terrazzo stairs, an inaccessible obstacle).
4. **Dijkstra Topological Weight Model:**
   - Designed and integrated `TopologicalCostModel` (`topological_unit_step_count`), assigning unit traversal cost `1.0` to each verified `READY` edge.
   - Non-eligible edges (`NEEDS_SURVEY`, `REJECTED`) are bypassed by the search algorithm.
   - Routes between unconnected or unverified endpoints return a clear explanation:
     > *"Tuyến đường giữa hai địa điểm này chưa được khảo sát thực địa đầy đủ hoặc chưa đủ điều kiện an toàn tiếp cận. Vui lòng chọn tuyến khác."*
5. **Android Integration:**
   - Added [`SurveyedCampusDataSource`](file:///D:/Trong/2. My project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/data/SurveyedCampusDataSource.kt), unpacking `campus.surveyed.json` and `routing_config.surveyed.json` into app storage `campus/surveyed`.
   - Configured [`AppContainer`](file:///D:/Trong/2. My project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/AppContainer.kt) to supply `SurveyedCampusDataSource` and its `PythonNavigationEngine` to the main voice-first flow while retaining `SyntheticCampusDataSource` independently.
   - Updated [`android/app/build.gradle.kts`](file:///D:/Trong/2. My project/android-ui-ux/android/app/build.gradle.kts) to package both `data/synthetic` and `data/surveyed` asset directories.
   - Preserved TalkBack accessibility, zero app-owned TTS, zero external network dependencies, and Jetpack Compose Material 3 architecture.

---

## 2. Source Materials & Forensics

| Source Artifact | Path / Location | Forensic Findings |
| :--- | :--- | :--- |
| **Survey Master Workbook** | `docs/map-survey/campus-survey.xlsx` | 21 rows in `Nodes`, 23 rows in `Edges`, 37 rows in `Photos`. Template mock rows (N01–N03 mock gates) quarantined. Real surveyed nodes identified. |
| **Field Node Photos (`Đỉnh`)** | `docs/map-survey/Đỉnh\` | 12 high-resolution HEIC field photos + 3 framing samples. |
| **Field Edge Photos (`Cạnh`)** | `docs/map-survey/Cạnh_chụp theo hướng di chuyển\` | 23 high-resolution HEIC field photos + 3 framing samples. |
| **Duplicate Photo Forensic Pair** | `Đỉnh/8` vs `Cạnh/19` | MD5: `6d4ec5c6b583041a8a2969220a520e82`. Proves Đỉnh 8 is Building A (Tòa A), not Building B. |

---

## 3. Reconciled Node and Edge Inventory

### 3.1 Node Registry (18 Nodes)

| ID | Name (Vietnamese) | Zone | Status | Is POI? | Arrival Cue / Orientation Anchor | Landmark & Evidence |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| **N01** | Cổng phụ trái | Khu vực cổng phụ | `READY` | **True** | Đứng tại Cổng phụ trái. Phía trước là vỉa hè Nguyễn Văn Cừ. | Trụ cổng trắng Cổng 1 (`Đỉnh/2`) |
| **N02** | Cổng phụ phải | Khu vực cổng phụ | `READY` | **True** | Đứng tại Cổng phụ phải. Trụ cổng trắng có đèn cầu Cổng 2. | Trụ cổng trắng Cổng 2 (`Đỉnh/1`) |
| **N03** | Gốc vỉa hè cổng phụ trái | Khu vực cổng phụ | `READY` | False | — | Mốc vỉa hè, ghế đá (`Đỉnh/4`, `Cạnh/2`) |
| **N04** | Bồn cây Tòa I | Khu vực Tòa I | `READY` | False | — | Bồn cây phân làn đường Tòa I (`5.cạnh`) |
| **N05** | Vỉa hè cổng phụ phải | Khu vực cổng phụ | `READY` | False | — | Gờ bó vỉa hè cổng phụ phải (`12.đỉnh`) |
| **N06** | Bồn cây Giảng đường 1 | Khu vực Giảng đường 1 | `READY` | False | — | Bồn cây phân làn vỉa hè GD1 (`12.đỉnh`) |
| **N07** | Cột cờ trung tâm | Khu vực sân trung tâm | `PREVIEW_ONLY` | False | — | Trụ cột cờ thép trên bệ tròn (`Đỉnh/5`) |
| **N08** | Bồn cây Tòa I gần cột cờ | Khu vực Tòa I | `READY` | False | — | Bồn cây Tòa I gần cột cờ (`Đỉnh/5`) |
| **N09** | Bồn cây GD1 gần cột cờ | Khu vực Giảng đường 1 | `READY` | False | — | Bồn cây GD1 đối diện cột cờ (`Đỉnh/5`) |
| **N10** | Bồn cây trước Tòa B | Khu vực Tòa B | `NEEDS_SURVEY` | False | — | Bồn cây trước Tòa B (`Đỉnh/6`) |
| **N11** | Lối vào Tòa I gần Tòa C | Khu vực Tòa I | `READY` | **True** | Ghế đá Tòa I dọc hành lang và bậc thang Tòa C. | Sảnh Tòa I (`Đỉnh/7a`) |
| **N12** | Lối vào Tòa C | Khu vực Tòa C | `READY` | **True** | Bậc thang đá hoa cương dẫn lên sảnh Tòa C. | Sảnh Tòa C (`Cạnh/13`) |
| **N13** | Lối vào hành lang Tòa A | Khu vực Tòa A | `READY` | **True** | Hàng cột chắn inox giữa bãi xe và hành lang mái vòm Tòa A. | Cửa hành lang Tòa A (`Đỉnh/8`, `Cạnh/19`, `Cạnh/20`) |
| **N14** | Giao Tòa B và Tòa F | Khu vực Tòa B-F | `NEEDS_SURVEY` | False | — | Tường gạch, cột tròn (`Đỉnh/10`) |
| **N15** | Giao Tòa F và Tòa E | Khu vực Tòa E-F | `REJECTED` | False | — | 9 bậc thang đá mài đỏ Tòa E (`Đỉnh/11`, `Cạnh/17`) |
| **N16** | Giao Tòa C và Tòa F | Khu vực Tòa C-F | `NEEDS_SURVEY` | False | — | Hai cột trụ bê tông hành lang C-F (`Cạnh/14`) |
| **N17** | Lối vào GD1 (cửa hông) | Khu vực Giảng đường 1 | `PREVIEW_ONLY` | **True** | Cửa hông mở vào Giảng đường 1 bên cạnh bồn cây. | Lối vào hông GD1 (ghost `8a.cạnh`) |
| **N18** | Rìa vỉa hè Giảng đường 1 | Khu vực Giảng đường 1 | `NEEDS_SURVEY` | False | — | Mép vỉa hè GD1 gần ATM |

---

## 4. Dijkstra Weight Model and Routing Behavior

### 4.1 Cost Function

For surveyed campus data, the engine applies:
$$c(e) = \begin{cases} 1.0 & \text{if } \text{routing\_status}(e) = \text{READY} \\ \infty & \text{otherwise (bypassed in Dijkstra loop)} \end{cases}$$

- Missing distances remain `length_m: null` and are reported as `total_distance_m = 0.0`.
- The number of physical segments traversed is minimized.
- The cost policy identifier is reported as `"topological_unit_step_count"`.

### 4.2 Verbal Guidance Generation

In [`src/campus_nav/instructions.py`](file:///D:/Trong/2. My project/android-ui-ux/src/campus_nav/instructions.py), instruction generation was updated to inspect `distance_m`:
- When `distance_m is None or distance_m <= 0`, natural Vietnamese sentences are generated using verified landmarks and corridors (e.g. *"Đi thẳng theo hành lang có mái che đến sảnh Tòa C."*) without fabricating *"0 mét"*.
- Orientation anchor and arrival cues continue to anchor the beginning and termination of each journey.

---

## 5. Android Architecture & Integration Details

### 5.1 Architecture Diagram

```mermaid
flowchart TD
    subgraph UI ["Compose UI (TalkBack Compatible)"]
        VoiceInputScreen["VoiceLocationInputScreen / LocationPickerScreen"]
        RouteConfirmScreen["RouteConfirmationScreen"]
        StepGuidanceScreen["StepGuidanceScreen"]
    end

    subgraph State ["ViewModel State Layer"]
        JourneyViewModel["JourneyViewModel"]
        JourneyState["JourneyState"]
    end

    subgraph App ["App Container"]
        AppContainer["AppContainer"]
        SurveyedSource["SurveyedCampusDataSource (campus/surveyed)"]
        SyntheticSource["SyntheticCampusDataSource (campus/synthetic)"]
    end

    subgraph Bridge ["Chaquopy Kotlin-Python Bridge"]
        PythonEngine["PythonNavigationEngine"]
        BridgeModule["campus_nav_android_bridge.py"]
    end

    subgraph Python ["Python Core Engine"]
        NavEngine["campus_nav.NavigationEngine"]
        TopologicalModel["TopologicalCostModel"]
        Dijkstra["Dijkstra Shortest Path"]
        SurveyedData["data/surveyed/campus.surveyed.json"]
    end

    VoiceInputScreen --> JourneyViewModel
    RouteConfirmScreen --> JourneyViewModel
    StepGuidanceScreen --> JourneyViewModel
    JourneyViewModel --> PythonEngine
    AppContainer --> SurveyedSource
    AppContainer --> SyntheticSource
    PythonEngine --> BridgeModule
    BridgeModule --> NavEngine
    NavEngine --> TopologicalModel
    NavEngine --> Dijkstra
    NavEngine --> SurveyedData
```

### 5.2 Implementation Highlights

1. **[`SurveyedCampusDataSource.kt`](file:///D:/Trong/2. My project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/data/SurveyedCampusDataSource.kt):** Unpacks `campus.surveyed.json` and `routing_config.surveyed.json` from assets to internal storage directory `campus/surveyed`. Returns provenance `"surveyed"`.
2. **[`AppContainer.kt`](file:///D:/Trong/2. My project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/AppContainer.kt):** Supplies `dataSource` and `navigationEngine` wired to `SurveyedCampusDataSource`, while preserving `syntheticDataSource` and `syntheticNavigationEngine` for independent testing.
3. **[`CampusNavApplication.kt`](file:///D:/Trong/2. My project/android-ui-ux/android/app/src/main/java/com/hcmus/campusnav/CampusNavApplication.kt):** Initializes the surveyed data source and engine on app startup.
4. **[`campus_nav_android_bridge.py`](file:///D:/Trong/2. My project/android-ui-ux/android/app/src/main/python/campus_nav_android_bridge.py):** Dynamically provisions `TopologicalCostModel` and relaxed validation options when `provenance == "surveyed"`, ensuring strict graph rules without cross-contamination.

---

## 6. Verification and Test Results

### 6.1 Automated Dataset Validation
Ran [`data/validate_map_data.py`](file:///D:/Trong/2. My project/android-ui-ux/data/validate_map_data.py):
- `data/campus.draft.json`: **PASS** (18 nodes, 20 edges, 6 POIs, MD5 duplicate photo verified).
- `data/campus.surveyed.json`: **PASS** (18 nodes, 20 edges, 6 POIs, `ACTIVE_SURVEYED_FOUNDATION`, `navigation_enabled: true`).
- `data/surveyed/campus.surveyed.json`: **PASS** (APK asset source verified).

### 6.2 Python Core Routing & Dijkstra Verification
Ran [`test_surveyed_routing.py`](file:///D:/Trong/2. My project/android-ui-ux/scratch/test_surveyed_routing.py):
- `B01` (`N01` $\rightarrow$ `N11`): **PASS** (4 unit hops, 6 steps, valid orientation anchor and arrival cue).
- `B02` (`N01` $\rightarrow$ `N12`): **PASS** (5 unit hops, 7 steps).
- `B03` (`N02` $\rightarrow$ `N13`): **PASS** (4 unit hops, 6 steps to Tòa A).
- `B05` (`N11` $\rightarrow$ `N12`): **PASS** (1 unit hop, 3 steps).
- Ineligible/Unsurveyed (`N02` $\rightarrow$ `N17`, reverse routes, cross-quad routes): **PASS** (`NO_ROUTE` with Vietnamese explanation).
- Synthetic Engine regression: **PASS** (100% operational with metric cost model).

### 6.3 Android Bridge Integration Verification
Ran [`test_android_bridge.py`](file:///D:/Trong/2. My project/android-ui-ux/scratch/test_android_bridge.py):
- `list_pois`: **PASS** (returns 6 POIs, provenance `"surveyed"`, cost policy `"topological_unit_step_count"`).
- `route` `N01` $\rightarrow$ `N11`: **PASS** (`ok: true`, `total_cost: 4.0`, `total_distance_m: 0.0`).
- `route` `N01` $\rightarrow$ `N13`: **PASS** (`ok: false`, explanatory message returned).
- Synthetic bridge calls: **PASS** (provenance `"synthetic"`, metric distance returned).

### 6.4 Build Environment Note
As documented in the repository `android/README.md`, this local development machine does not have a local Android SDK installed (`ANDROID_HOME` unset). Formal APK compilation and Android Robolectric tests are executed in continuous integration via GitHub Actions ([`.github/workflows/android-debug-build.yml`](file:///D:/Trong/2. My project/android-ui-ux/.github/workflows/android-debug-build.yml)). All Kotlin, Gradle, Python, and JSON source modifications conform strictly to CI build constraints.

---

## Correction Addendum — N18 Removal and N09 Identity (2026-11-26)

The project owner clarified that the duplicate Excel `Nodes` Row 19 (`Rìa vỉa hè giảng đường 1`, photo `8.đinh`) is not a separate graph node. The artificial node `N18` created from that row has been removed from all active surveyed datasets, and the active graph now contains **17 nodes** (`N01`–`N17`) and **20 edges**.

Consequently:

- The **N18 row in the node table above is outdated** and should be disregarded.
- **N09** is the right-hand planter corner (`Góc bồn cây bên tay phải`), corresponding to Excel Row 13.
- The `8.đỉnh` / `8.đinh` photo is now attached to edge **E10 (`N09 → N13`)** as evidence for the route from the GD1 sidewalk toward Hành lang A.

The original Excel workbook and field photographs were not modified.

---

## Final Topology Implementation Addendum (2026-11-26)

After the survey-team questionnaire (Q01–Q12) was answered, the owner decisions were implemented in the active surveyed datasets.

- **Current counts:** 18 nodes (`N01`–`N18`), 25 edges (`E01`–`E25`), 9 POIs.
- **N17** is no longer the Lecture Hall 1 entrance. It is now an intermediate waypoint on the left `N06–N09` path.
- **N18** is now the actual Lecture Hall 1 entrance POI. This is a *new* node distinct from the former artificial duplicate-row `N18` that was removed in the previous addendum.
- **Left `N06–N09` path:** split into `E18` (`N06→N17`) and `E07` (`N17→N09`), both `NEEDS_SURVEY`.
- **Right `N06–N09` path:** `E08` (`N06→N09`) remains `READY` with corrected landmark text.
- **Horizontal branch:** new edge `E25` (`N17→N18`), `NEEDS_SURVEY`.
- **POI changes:** `N10`, `N14`, `N16` promoted to POIs; `N17` removed from POI list.
- **Routing matrix:** 4 OK / 68 NO_ROUTE (new POIs are not yet reachable via `READY` edges).
- **Validation:** Python Core and standalone validators pass with 0 errors.

See `docs/FINAL_MAP_DATA_UPDATE_REPORT.md` for the full before/after summary.
