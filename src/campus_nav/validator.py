"""PRD §13 data validation for the Python Core.

The validator is intentionally independent of routing, FastAPI, browsers, and
Android. It validates the source JSON shape and the rules explicitly stated in
the PRD. Rules whose definitions are unresolved are either opt-in or reported
in ValidationResult.unresolved_rules; they are not silently guessed.
"""

from __future__ import annotations

import math
from dataclasses import dataclass
from datetime import date
from enum import Enum
from typing import Any, Mapping

from .errors import Severity, ValidationIssue, ValidationResult
from .models import EdgeAction, LandmarkType, Provenance, WayType

NODE_MIN = 10
NODE_MAX = 15
EDGE_MIN = 25
EDGE_MAX = 35
POI_MIN = 10
POI_MAX = 15
MAX_WORDS_PER_STEP = 30
MAX_SENTENCES_PER_STEP = 2


class OrphanPolicy(str, Enum):
    """How to interpret the PRD's unresolved "no orphan node" rule."""

    SKIP = "skip"
    DEGREE_ZERO = "degree_zero"


@dataclass(frozen=True)
class ValidationOptions:
    """Validation switches for rules that need an explicit interpretation.

    Defaults preserve PRD rules that are unambiguous. Rules with unresolved
    definitions are skipped by default and reported as unresolved, except for
    synthetic provenance, which is enforced because it prevents synthetic data
    from being presented as surveyed data.
    """

    min_nodes: int = NODE_MIN
    max_nodes: int = NODE_MAX
    min_edges: int = EDGE_MIN
    max_edges: int = EDGE_MAX
    enforce_node_count: bool = True
    enforce_edge_count: bool = True
    enforce_poi_count: bool = False
    orphan_policy: OrphanPolicy = OrphanPolicy.SKIP
    require_reverse_edges: bool = False
    allow_null_length: bool = False


def _add(
    result: ValidationResult,
    code: str,
    path: str,
    message: str,
    severity: Severity = Severity.ERROR,
) -> None:
    result.issues.append(ValidationIssue(code, path, message, severity))


def _required_string(
    item: Mapping[str, Any],
    field: str,
    path: str,
    result: ValidationResult,
) -> str | None:
    if field not in item:
        _add(result, "MISSING_FIELD", f"{path}.{field}", f"Thiếu trường bắt buộc '{field}'.")
        return None
    value = item[field]
    if not isinstance(value, str):
        _add(result, "FIELD_TYPE", f"{path}.{field}", f"'{field}' phải là chuỗi.")
        return None
    if not value.strip():
        _add(result, "EMPTY_STRING", f"{path}.{field}", f"'{field}' không được để trống.")
        return None
    return value


def _optional_string(
    item: Mapping[str, Any],
    field: str,
    path: str,
    result: ValidationResult,
) -> str | None:
    if field not in item or item[field] is None:
        return None
    value = item[field]
    if not isinstance(value, str):
        _add(result, "FIELD_TYPE", f"{path}.{field}", f"'{field}' phải là chuỗi hoặc null.")
        return None
    if not value.strip():
        _add(result, "EMPTY_STRING", f"{path}.{field}", f"'{field}' không được là chuỗi rỗng.")
        return None
    return value


def _required_bool(
    item: Mapping[str, Any],
    field: str,
    path: str,
    result: ValidationResult,
) -> bool | None:
    if field not in item:
        _add(result, "MISSING_FIELD", f"{path}.{field}", f"Thiếu trường bắt buộc '{field}'.")
        return None
    value = item[field]
    if not isinstance(value, bool):
        _add(result, "FIELD_TYPE", f"{path}.{field}", f"'{field}' phải là boolean.")
        return None
    return value


def _parse_date(
    item: Mapping[str, Any],
    field: str,
    path: str,
    result: ValidationResult,
    provenance: Provenance,
) -> date | None:
    if field not in item:
        _add(result, "MISSING_FIELD", f"{path}.{field}", f"Thiếu trường bắt buộc '{field}'.")
        return None
    value = item[field]
    if value is None:
        return None
    if not isinstance(value, str):
        _add(result, "FIELD_TYPE", f"{path}.{field}", f"'{field}' phải là chuỗi ISO hoặc null.")
        return None
    try:
        parsed = date.fromisoformat(value)
    except ValueError:
        _add(
            result,
            "INVALID_DATE",
            f"{path}.{field}",
            f"'{field}' phải có dạng YYYY-MM-DD.",
        )
        return None
    if provenance is Provenance.SYNTHETIC:
        _add(
            result,
            "SYNTHETIC_SURVEYED_AT",
            f"{path}.{field}",
            "Dữ liệu synthetic không được ghi ngày khảo sát như dữ liệu thật.",
        )
    return parsed


def _parse_aliases(
    item: Mapping[str, Any],
    path: str,
    result: ValidationResult,
) -> tuple[str, ...]:
    if "aliases" not in item:
        _add(result, "MISSING_FIELD", f"{path}.aliases", "Thiếu trường bắt buộc 'aliases'.")
        return ()
    value = item["aliases"]
    if not isinstance(value, list):
        _add(result, "FIELD_TYPE", f"{path}.aliases", "'aliases' phải là danh sách chuỗi.")
        return ()
    aliases: list[str] = []
    for index, alias in enumerate(value):
        alias_path = f"{path}.aliases[{index}]"
        if not isinstance(alias, str):
            _add(result, "FIELD_TYPE", alias_path, "Alias phải là chuỗi.")
        elif not alias.strip():
            _add(result, "EMPTY_STRING", alias_path, "Alias không được để trống.")
        else:
            aliases.append(alias)
    return tuple(aliases)


def _parse_landmarks(
    item: Mapping[str, Any],
    path: str,
    result: ValidationResult,
) -> tuple[dict[str, Any], ...]:
    if "landmarks" not in item:
        _add(result, "MISSING_FIELD", f"{path}.landmarks", "Thiếu trường bắt buộc 'landmarks'.")
        return ()
    value = item["landmarks"]
    if not isinstance(value, list):
        _add(result, "FIELD_TYPE", f"{path}.landmarks", "'landmarks' phải là danh sách.")
        return ()
    landmarks: list[dict[str, Any]] = []
    for index, landmark in enumerate(value):
        landmark_path = f"{path}.landmarks[{index}]"
        if not isinstance(landmark, Mapping):
            _add(result, "LANDMARK_NOT_OBJECT", landmark_path, "Landmark phải là object.")
            continue
        if "type" not in landmark:
            _add(result, "MISSING_FIELD", f"{landmark_path}.type", "Thiếu 'type' của landmark.")
        elif landmark["type"] not in {member.value for member in LandmarkType}:
            _add(
                result,
                "INVALID_LANDMARK_TYPE",
                f"{landmark_path}.type",
                "Landmark type phải là tactile, structural hoặc auditory.",
            )
        if "text_vi" not in landmark:
            _add(result, "MISSING_FIELD", f"{landmark_path}.text_vi", "Thiếu 'text_vi' của landmark.")
        elif not isinstance(landmark["text_vi"], str):
            _add(result, "FIELD_TYPE", f"{landmark_path}.text_vi", "'text_vi' phải là chuỗi.")
        elif not landmark["text_vi"].strip():
            _add(result, "EMPTY_STRING", f"{landmark_path}.text_vi", "'text_vi' không được để trống.")
        else:
            landmarks.append(dict(landmark))
    return tuple(landmarks)


def _parse_number(
    item: Mapping[str, Any],
    field: str,
    path: str,
    result: ValidationResult,
) -> float | None:
    if field not in item:
        _add(result, "MISSING_FIELD", f"{path}.{field}", f"Thiếu trường bắt buộc '{field}'.")
        return None
    value = item[field]
    if isinstance(value, bool) or not isinstance(value, (int, float)):
        _add(result, "FIELD_TYPE", f"{path}.{field}", f"'{field}' phải là số.")
        return None
    number = float(value)
    if not math.isfinite(number):
        _add(result, "INVALID_NUMBER", f"{path}.{field}", f"'{field}' phải là số hữu hạn.")
        return None
    return number


def _required_enum(
    item: Mapping[str, Any],
    field: str,
    allowed: tuple[str, ...],
    path: str,
    result: ValidationResult,
) -> str | None:
    value = _required_string(item, field, path, result)
    if value is None:
        return None
    if value not in allowed:
        _add(
            result,
            f"INVALID_{field.upper()}",
            f"{path}.{field}",
            f"'{field}' phải là một trong: {', '.join(allowed)}.",
        )
        return None
    return value


def validate_routing_config(raw: Any) -> list[ValidationIssue]:
    """Validate the external routing configuration without supplying defaults."""

    result = ValidationResult()
    if not isinstance(raw, Mapping):
        return [
            ValidationIssue(
                "CONFIG_NOT_OBJECT",
                "config",
                "Cấu hình định tuyến phải là một object JSON.",
            )
        ]

    for field in ("alpha", "beta", "gamma"):
        if field not in raw:
            _add(result, "CONFIG_MISSING_FIELD", f"config.{field}", f"Thiếu '{field}'.")
            continue
        value = raw[field]
        if isinstance(value, bool) or not isinstance(value, (int, float)):
            _add(result, "CONFIG_TYPE", f"config.{field}", f"'{field}' phải là số.")
            continue
        number = float(value)
        if not math.isfinite(number):
            _add(result, "CONFIG_INVALID_NUMBER", f"config.{field}", f"'{field}' phải hữu hạn.")
            continue
        if field == "gamma" and not number < 1:
            _add(
                result,
                "CONFIG_GAMMA_RANGE",
                "config.gamma",
                "PRD yêu cầu gamma < 1 và 1 - gamma > 0.",
            )

    for field, upper_bound, code in (
        ("max_words_per_step", MAX_WORDS_PER_STEP, "CONFIG_MAX_WORDS"),
        ("max_sentences_per_step", MAX_SENTENCES_PER_STEP, "CONFIG_MAX_SENTENCES"),
    ):
        if field not in raw:
            _add(result, "CONFIG_MISSING_FIELD", f"config.{field}", f"Thiếu '{field}'.")
            continue
        value = raw[field]
        if isinstance(value, bool) or not isinstance(value, int):
            _add(result, "CONFIG_TYPE", f"config.{field}", f"'{field}' phải là số nguyên.")
            continue
        if value < 1:
            _add(result, "CONFIG_INVALID_NUMBER", f"config.{field}", f"'{field}' phải lớn hơn 0.")
        elif value > upper_bound:
            _add(
                result,
                code,
                f"config.{field}",
                f"'{field}' không được vượt quá giới hạn PRD ({upper_bound}).",
            )

    return result.issues


def validate_campus_data(
    raw: Any,
    *,
    config_raw: Any = None,
    provenance: Provenance = Provenance.UNKNOWN,
    options: ValidationOptions | None = None,
) -> ValidationResult:
    """Validate a PRD-shaped campus document.

    This checks data shape and the unambiguous PRD §13 rules. It does not
    compute routes, turns, weights, instructions, or playback state.
    """

    options = options or ValidationOptions()
    result = ValidationResult(provenance=provenance)
    if not isinstance(raw, Mapping):
        _add(result, "ROOT_NOT_OBJECT", "root", "Tài liệu campus phải là object JSON.")
        return result

    nodes_raw = raw.get("nodes")
    edges_raw = raw.get("edges")

    if not isinstance(nodes_raw, list):
        _add(result, "ROOT_NODES_TYPE", "nodes", "'nodes' phải là danh sách.")
        nodes_raw = []
    if not isinstance(edges_raw, list):
        _add(result, "ROOT_EDGES_TYPE", "edges", "'edges' phải là danh sách.")
        edges_raw = []

    result.node_count = len(nodes_raw)
    result.edge_count = len(edges_raw)

    should_enforce_node_count = options.enforce_node_count and (provenance is not Provenance.SURVEYED)
    if should_enforce_node_count and not (options.min_nodes <= result.node_count <= options.max_nodes):
        _add(
            result,
            "NODE_COUNT",
            "nodes",
            f"Số nút phải nằm trong khoảng {options.min_nodes}-{options.max_nodes}; hiện có {result.node_count}.",
        )
    should_enforce_edge_count = options.enforce_edge_count and (provenance is not Provenance.SURVEYED)
    if should_enforce_edge_count and not (options.min_edges <= result.edge_count <= options.max_edges):
        _add(
            result,
            "EDGE_COUNT",
            "edges",
            f"Số cạnh phải nằm trong khoảng {options.min_edges}-{options.max_edges}; hiện có {result.edge_count}.",
        )

    node_ids: set[str] = set()
    for index, node in enumerate(nodes_raw):
        path = f"nodes[{index}]"
        if not isinstance(node, Mapping):
            _add(result, "NODE_NOT_OBJECT", path, "Node phải là object.")
            continue

        node_id = _required_string(node, "id", path, result)
        if node_id is not None:
            if node_id in node_ids:
                _add(result, "DUPLICATE_NODE_ID", f"{path}.id", f"Node id bị trùng: {node_id}.")
            else:
                node_ids.add(node_id)

        _required_string(node, "name_vi", path, result)
        _parse_aliases(node, path, result)
        _required_string(node, "zone", path, result)
        is_poi = _required_bool(node, "is_poi", path, result)

        orientation_anchor = _optional_string(node, "orientation_anchor", path, result)
        arrival_cue = _optional_string(node, "arrival_cue", path, result)
        if is_poi is True:
            result.poi_count += 1
            if orientation_anchor is None:
                _add(
                    result,
                    "POI_MISSING_ORIENTATION_ANCHOR",
                    f"{path}.orientation_anchor",
                    "POI dùng được làm điểm đi nên cần orientation_anchor.",
                )
            if arrival_cue is None:
                _add(
                    result,
                    "POI_MISSING_ARRIVAL_CUE",
                    f"{path}.arrival_cue",
                    "POI cần arrival_cue cho bước cuối.",
                )

        _parse_date(node, "surveyed_at", path, result, provenance)

    edge_ids: set[str] = set()
    reverse_pairs: set[tuple[str, str]] = set()
    connected_node_ids: set[str] = set()

    for index, edge in enumerate(edges_raw):
        path = f"edges[{index}]"
        if not isinstance(edge, Mapping):
            _add(result, "EDGE_NOT_OBJECT", path, "Edge phải là object.")
            continue

        edge_id = _required_string(edge, "id", path, result)
        if edge_id is not None:
            if edge_id in edge_ids:
                _add(result, "DUPLICATE_EDGE_ID", f"{path}.id", f"Edge id bị trùng: {edge_id}.")
            else:
                edge_ids.add(edge_id)

        from_id = _required_string(edge, "from_id", path, result)
        to_id = _required_string(edge, "to_id", path, result)
        if from_id is not None and from_id not in node_ids:
            _add(result, "EDGE_UNKNOWN_FROM", f"{path}.from_id", f"from_id không tồn tại: {from_id}.")
        if to_id is not None and to_id not in node_ids:
            _add(result, "EDGE_UNKNOWN_TO", f"{path}.to_id", f"to_id không tồn tại: {to_id}.")
        if from_id is not None and to_id is not None:
            if from_id == to_id:
                _add(result, "EDGE_SELF_LOOP", path, "Edge không được nối một nút với chính nó.")
            reverse_pairs.add((from_id, to_id))
            connected_node_ids.update((from_id, to_id))

        if "length_m" not in edge:
            _add(result, "MISSING_FIELD", f"{path}.length_m", "Thiếu trường bắt buộc 'length_m'.")
        elif edge["length_m"] is None:
            if provenance is not Provenance.SURVEYED and (
                not options.allow_null_length or edge.get("routing_status") == "READY"
            ):
                _add(result, "FIELD_TYPE", f"{path}.length_m", "'length_m' phải là số.")
        else:
            length_m = _parse_number(edge, "length_m", path, result)
            if length_m is not None:
                if length_m <= 0:
                    _add(result, "INVALID_LENGTH", f"{path}.length_m", "length_m phải lớn hơn 0.")
                elif not math.isclose(length_m % 5, 0.0, abs_tol=1e-9):
                    _add(
                        result,
                        "INVALID_LENGTH_STEP",
                        f"{path}.length_m",
                        "length_m phải là bội số của 5 m.",
                    )

        routing_status: str | None = None
        if "routing_status" not in edge:
            if provenance is Provenance.SURVEYED:
                _add(
                    result,
                    "MISSING_FIELD",
                    f"{path}.routing_status",
                    "Cạnh khảo sát cần khai báo routing_status rõ ràng.",
                )
        else:
            routing_status = _required_enum(
                edge,
                "routing_status",
                ("READY", "NEEDS_SURVEY", "REJECTED"),
                path,
                result,
            )

        # The shipped surveyed graph uses topological costs. Metric routing
        # uses length_m, even when a synthetic edge explicitly declares READY.
        requires_unit_cost = provenance is Provenance.SURVEYED and routing_status == "READY"
        if "unit_cost" not in edge:
            if requires_unit_cost:
                _add(
                    result,
                    "MISSING_FIELD",
                    f"{path}.unit_cost",
                    "Cạnh READY cần unit_cost hữu hạn và lớn hơn 0.",
                )
        elif edge["unit_cost"] is None:
            if requires_unit_cost:
                _add(
                    result,
                    "INVALID_UNIT_COST",
                    f"{path}.unit_cost",
                    "Cạnh READY không được để unit_cost là null.",
                )
        else:
            unit_cost = _parse_number(edge, "unit_cost", path, result)
            if unit_cost is not None and unit_cost <= 0:
                _add(
                    result,
                    "INVALID_UNIT_COST",
                    f"{path}.unit_cost",
                    "unit_cost phải lớn hơn 0.",
                )

        _required_enum(edge, "action", tuple(member.value for member in EdgeAction), path, result)
        _required_enum(edge, "way_type", tuple(member.value for member in WayType), path, result)
        _parse_landmarks(edge, path, result)
        _optional_string(edge, "accessibility_note", path, result)
        _parse_date(edge, "surveyed_at", path, result, provenance)

    if options.enforce_poi_count and not (POI_MIN <= result.poi_count <= POI_MAX):
        _add(
            result,
            "POI_COUNT",
            "nodes",
            f"Số POI phải nằm trong khoảng {POI_MIN}-{POI_MAX}; hiện có {result.poi_count}.",
        )

    if options.orphan_policy is OrphanPolicy.DEGREE_ZERO:
        for index, node in enumerate(nodes_raw):
            if not isinstance(node, Mapping):
                continue
            node_id = node.get("id")
            if isinstance(node_id, str) and node_id not in connected_node_ids:
                _add(
                    result,
                    "ORPHAN_NODE",
                    f"nodes[{index}]",
                    f"Node không có cạnh nối: {node_id}.",
                )

    if options.require_reverse_edges:
        for (from_id, to_id) in sorted(reverse_pairs):
            if (to_id, from_id) not in reverse_pairs:
                _add(
                    result,
                    "MISSING_REVERSE_EDGE",
                    "edges",
                    f"Thiếu cạnh ngược cho {from_id} -> {to_id}.",
                )

    if config_raw is not None:
        result.issues.extend(validate_routing_config(config_raw))

    unresolved: list[str] = []
    if options.orphan_policy is OrphanPolicy.SKIP:
        unresolved.append("orphan_policy")
    if not options.require_reverse_edges:
        unresolved.append("two_way_reverse_edge_policy")
    if not options.enforce_poi_count:
        unresolved.append("poi_count_policy")
    unresolved.append("surveyed_at_null_policy")
    result.unresolved_rules = tuple(sorted(unresolved))
    return result
