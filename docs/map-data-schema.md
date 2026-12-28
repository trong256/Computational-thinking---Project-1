# VoiceNavigator Campus Map Data Schema Specification

**Document Version:** 1.0.0  
**Date:** November 17, 2026  
**Target Repository:** this repository
**Dataset Reference:** [`data/campus.surveyed.json`](../data/campus.surveyed.json)
**Validator Script:** [`data/validate_map_data.py`](../data/validate_map_data.py)

---

## 1. Architecture & Provenance Separation

VoiceNavigator maintains a strict separation between real surveyed map data and synthetic demonstration data. The application does not cross-contaminate or fall back silently between data modes.

| Dataset Key | File Location | Provenance | Status | Routing Weight Model |
| :--- | :--- | :---: | :---: | :--- |
| **Surveyed Map** | [`data/surveyed/campus.surveyed.json`](../data/surveyed/campus.surveyed.json) | `surveyed` | `ACTIVE_SURVEYED_FOUNDATION` | `topological_unit_step_count` (Unit cost: 1.0) |
| **Surveyed Config** | [`data/surveyed/routing_config.surveyed.json`](../data/surveyed/routing_config.surveyed.json) | `surveyed` | Active | Instruction limits for topological guidance |
| **Synthetic Demo Map** | [`data/synthetic/campus.navigation.synthetic.json`](../data/synthetic/campus.navigation.synthetic.json) | `synthetic` | `DRAFT` (Demo) | `distance_only_zero_coefficient_invariant` |
| **Synthetic Demo Config**| [`data/synthetic/routing_config.synthetic.json`](../data/synthetic/routing_config.synthetic.json) | `synthetic` | Active | Metric instruction limits |

---

## 2. Top-Level Dataset Schema

A valid campus dataset JSON file contains three top-level keys:

```json
{
  "metadata": { ... },
  "nodes": [ ... ],
  "edges": [ ... ]
}
```

### 2.1 Metadata Object

| Field | Type | Required | Description |
| :--- | :---: | :---: | :--- |
| `dataset_status` | string | Yes | `"ACTIVE_SURVEYED_FOUNDATION"`, `"DRAFT"`, or `"ACTIVE"`. |
| `navigation_enabled` | boolean | Yes | `true` if eligible branches may be routed; `false` otherwise. |
| `topological_routing_enabled` | boolean | Yes | `true` when topological unit cost routing is active. |
| `metric_routing_enabled` | boolean | Yes | `false` when physical distances are unmeasured. |
| `synthetic` | boolean | Yes | `false` for surveyed data; `true` for synthetic fixtures. |
| `provenance` | string | Yes | `"surveyed"` or `"synthetic"`. |
| `dataset_identifier` | string | Yes | Stable versioned dataset URI/string. |
| `version` | string | Yes | Semantic version string (e.g., `"1.0.0"`). |
| `updated_at` | string | Yes | ISO 8601 UTC timestamp of last update. |
| `campus_name_vi` | string | Yes | Full Vietnamese university campus name. |
| `campus_address_vi` | string | Yes | Full physical street address. |
| `source_materials` | array[string] | Yes | Provenance file paths (spreadsheets, photos). |
| `routing_weight_model` | object | Yes | Documents weight model name and metric distance availability. |
| `branch_summary` | object | Yes | Lists `READY_branches`, `PREVIEW_ONLY_locations`, `NEEDS_SURVEY_branches`, and `REJECTED_branches`. |

---

## 3. Node Schema

Each element in `nodes` represents an architectural landmark, intersection, or point of interest (POI):

```json
{
  "id": "N01",
  "name_vi": "Cổng phụ trái",
  "zone": "Khu vực cổng phụ",
  "is_poi": true,
  "status": "READY",
  "aliases": ["cổng phụ trái", "cổng số 1", "cổng 1"],
  "arrival_cue": "Đến Cổng phụ trái. Phía trước là vỉa hè đường Nguyễn Văn Cừ.",
  "orientation_anchor": "Đứng tại Cổng phụ trái, quay mặt vào trong sân trường.",
  "metadata": {
    "landmark_type": "gate",
    "photo_file_disk": "Đỉnh/2. Mốc cửa phụ trái.HEIC",
    "photo_ref_excel": "2.đỉnh",
    "verification_status": "VISUALLY_OBSERVED"
  }
}
```

### Node Field Specifications

| Field | Type | Constraints | Description |
| :--- | :---: | :--- | :--- |
| `id` | string | Unique, non-empty, typically `N01`..`N99` | Stable identifier across updates. |
| `name_vi` | string | Non-empty Vietnamese string | Canonical display and spoken name. |
| `zone` | string | Non-empty Vietnamese string | Campus zone (e.g., `"Khu vực Tòa A"`). |
| `is_poi` | boolean | Boolean | `true` if selectable as origin/destination. |
| `status` | string | `"READY"`, `"PREVIEW_ONLY"`, `"NEEDS_SURVEY"`, `"REJECTED"` | Eligibility classification. |
| `aliases` | array[string] | Optional | Phonetic and text match variants for voice input. |
| `arrival_cue` | string or null | Required if `is_poi: true` | Spoken cue upon reaching destination. |
| `orientation_anchor`| string or null | Required if `is_poi: true` | Spoken cue for initial compass/facing orientation. |
| `metadata` | object | Optional | Reference to survey photos and Excel rows. |

---

## 4. Edge Schema

Each element in `edges` represents a verified physical passage connecting two nodes:

```json
{
  "id": "E01",
  "from_id": "N01",
  "to_id": "N03",
  "direction": "one_way",
  "action": "go_straight",
  "length_m": null,
  "routing_status": "READY",
  "unit_cost": 1.0,
  "way_type": "sidewalk_curb",
  "accessibility": {
    "wheelchair": "caution_curb",
    "surface": "paved_curb",
    "curb_height_cm": 15,
    "has_stairs": false,
    "has_ramp": false,
    "tactile_paving": false,
    "notes_vi": "Gờ bó vỉa hè cao 15-20cm, cần chú ý khi bước xuống lòng đường."
  },
  "metadata": {
    "photo_file_disk": "Cạnh_chụp theo hướng di chuyển/2. Đoạn đường đi từ cổng phụ 1 đến cột cờ.HEIC",
    "photo_ref_excel": "2.cạnh",
    "survey_branch": "B01"
  }
}
```

### Edge Field Specifications

| Field | Type | Constraints | Description |
| :--- | :---: | :--- | :--- |
| `id` | string | Unique, non-empty, e.g. `E01`..`E99` | Stable edge identifier. |
| `from_id` | string | Must exist in `nodes` | Origin node. |
| `to_id` | string | Must exist in `nodes` | Target node. |
| `direction` | string | `"one_way"` or `"two_way"` | Only `"one_way"` supported by current survey evidence. |
| `action` | string | `"go_straight"`, `"turn_left"`, `"turn_right"`, etc. | Physical directional action. |
| `length_m` | float or null | Strictly null if unmeasured; never 0.0 | Measured physical distance in meters. |
| `routing_status` | string | `"READY"`, `"NEEDS_SURVEY"`, `"REJECTED"` | Path routing eligibility. |
| `unit_cost` | float or null | `1.0` for `READY` edges in topological mode | Traversal cost for path optimization. |
| `way_type` | string | `"sidewalk_curb"`, `"hallway"`, `"ramp"`, etc. | Physical walkway classification. |
| `accessibility` | object | Detailed accessibility observations | Stairs, curbs, ramps, surfaces, hazards. |
| `metadata` | object | Optional | Reference to survey photos and branch ID. |

---

## 5. Automated Validation & Verification Rules

The dataset validator [`data/validate_map_data.py`](../data/validate_map_data.py) enforces:

1. **Topological Consistency:** All `from_id` and `to_id` exist in `nodes`.
2. **Uniqueness:** All node and edge IDs are strictly unique.
3. **Conservative Flags:** In `ACTIVE_SURVEYED_FOUNDATION`, `navigation_enabled` is `true`, `synthetic` is `false`, and `provenance` is `"surveyed"`.
4. **Distance Integrity:** All unmeasured edges have `length_m: null`. Zero-meter edges raise fatal errors.
5. **Critical User-Confirmed Correction:** Node `N13` must designate **Tòa A**, not Tòa B.
6. **Photo Cryptographic Integrity:** When a survey-photo directory is explicitly supplied, bit-for-bit duplicate photo analysis can compare referenced files (the previously observed duplicate had MD5 `6d4ec5c6b583041a8a2969220a520e82` between `Đỉnh/8` and `Cạnh/19`).
7. **Status Consistency:** Edge `routing_status` is restricted to `READY`, `NEEDS_SURVEY`, or `REJECTED`. Surveyed `READY` edges require a finite positive `unit_cost` for topological routing. Synthetic metric edges use finite positive `length_m` and may omit `unit_cost`. Non-routable edges do not require `unit_cost`. Any supplied non-null `unit_cost` must be finite, numeric, and positive.

The CLI accepts an optional second argument containing the survey-photo root. It does not search paths outside the repository or infer a developer-specific photo directory; without that argument, physical photo checks are skipped.
