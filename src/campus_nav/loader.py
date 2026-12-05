"""JSON loading and typed model construction for the Python Core.

No FastAPI, browser, or Android dependency is imported here. The loader is
deliberately separate from validation so callers can validate without building
models and can build models only after errors have been handled.
"""

from __future__ import annotations

import json
from dataclasses import replace
from datetime import date
from pathlib import Path
from typing import Any, Mapping

from .errors import DataLoadError, DataValidationError, Severity, ValidationResult
from .models import (
    CampusData,
    Edge,
    EdgeAction,
    Landmark,
    LandmarkType,
    Node,
    Provenance,
    RoutingConfig,
    SurveyedLeg,
    SurveyedRoute,
    WayType,
)
from .validator import ValidationOptions, validate_campus_data, validate_routing_config


def read_json(path: str | Path) -> Any:
    """Read UTF-8 JSON or raise a path-specific DataLoadError."""

    source = Path(path)
    try:
        with source.open("r", encoding="utf-8") as handle:
            return json.load(handle)
    except FileNotFoundError as exc:
        raise DataLoadError(f"Không tìm thấy file JSON: {source}") from exc
    except json.JSONDecodeError as exc:
        raise DataLoadError(
            f"JSON không hợp lệ trong {source}: {exc.msg} (dòng {exc.lineno}, cột {exc.colno})"
        ) from exc
    except OSError as exc:
        raise DataLoadError(f"Không đọc được file JSON {source}: {exc}") from exc


def validate_campus_file(
    data_path: str | Path,
    *,
    config_path: str | Path | None = None,
    provenance: Provenance = Provenance.UNKNOWN,
    options: ValidationOptions | None = None,
) -> ValidationResult:
    """Validate a campus JSON file and optional config file."""

    raw = read_json(data_path)
    config_raw = read_json(config_path) if config_path is not None else None
    return validate_campus_data(
        raw,
        config_raw=config_raw,
        provenance=provenance,
        options=options,
    )


def _build_node(raw: Mapping[str, Any]) -> Node:
    surveyed_at = raw.get("surveyed_at")
    return Node(
        id=raw["id"],
        name_vi=raw["name_vi"],
        aliases=tuple(raw["aliases"]),
        zone=raw["zone"],
        is_poi=raw["is_poi"],
        orientation_anchor=raw.get("orientation_anchor"),
        arrival_cue=raw.get("arrival_cue"),
        surveyed_at=date.fromisoformat(surveyed_at) if surveyed_at else None,
        status=raw.get("status", "READY"),
    )


def _build_edge(raw: Mapping[str, Any]) -> Edge:
    surveyed_at = raw.get("surveyed_at")
    raw_len = raw.get("length_m")
    length_m = float(raw_len) if raw_len is not None else None
    metadata = raw.get("metadata") or {}
    raw_cost = raw.get("unit_cost")
    unit_cost = float(raw_cost) if raw_cost is not None else None
    return Edge(
        id=raw["id"],
        from_id=raw["from_id"],
        to_id=raw["to_id"],
        length_m=length_m,
        action=EdgeAction(raw["action"]),
        way_type=WayType(raw["way_type"]),
        landmarks=tuple(
            Landmark(type=LandmarkType(item["type"]), text_vi=item["text_vi"])
            for item in raw["landmarks"]
        ),
        accessibility_note=raw.get("accessibility_note"),
        surveyed_at=date.fromisoformat(surveyed_at) if surveyed_at else None,
        routing_status=raw.get("routing_status", "READY"),
        unit_cost=unit_cost,
        walking_instruction_vi=metadata.get("walking_instruction_vi", ""),
        walking_landmark_vi=metadata.get("walking_landmark_vi", ""),
        entry_check_vi=metadata.get("entry_check_vi", ""),
        approach_instructions_vi=tuple(metadata.get("approach_instructions_vi", {}).items()),
        confirmed_approaches=tuple(metadata.get("confirmed_approaches", ())),
        reverse_of=metadata.get("reverse_of"),
        surveyed_route_only=metadata.get("surveyed_route_only", False),
        covered_edge_ids=tuple(metadata.get("covered_edge_ids", ())),
    )


def load_campus_data(
    data_path: str | Path,
    *,
    config_path: str | Path | None = None,
    provenance: Provenance = Provenance.UNKNOWN,
    options: ValidationOptions | None = None,
) -> CampusData:
    """Validate and build typed campus data.

    Raises DataValidationError when validation has errors. Warnings do not
    prevent construction, but they remain available in the raising path only if
    the caller validates explicitly.
    """

    raw = read_json(data_path)
    config_raw = read_json(config_path) if config_path is not None else None
    result = validate_campus_data(
        raw,
        config_raw=config_raw,
        provenance=provenance,
        options=options,
    )
    result.raise_for_errors()

    nodes_raw = raw["nodes"]
    edges_raw = raw["edges"]
    edges = tuple(_build_edge(edge) for edge in edges_raw)
    if raw.get("metadata", {}).get("dataset_identifier") == "VoiceNavigator-Campus-Surveyed-v1.0.0":
        # These surveyed return directions predate the reverse_of metadata.
        # N08–N10, the two flagpole arms, and the cross-yard N08–N09 walkway
        # are documented two-way paths. Never pair by endpoints alone.
        returns = {"E26": "E09", "E22": "E21", "E24": "E23", "E46": "E45"}
        edges = tuple(
            replace(edge, reverse_of=returns[edge.id])
            if edge.id in returns and not edge.reverse_of else edge
            for edge in edges
        )
    surveyed_routes = tuple(
        SurveyedRoute(
            origin_id=route["origin_id"],
            destination_id=route["destination_id"],
            orientation_vi=tuple(route["orientation_vi"]),
            legs=tuple(
                SurveyedLeg(leg["edge_id"], tuple(leg["instructions_vi"]))
                for leg in route["legs"]
            ),
        )
        for route in raw.get("surveyed_routes", ())
    ) if provenance is Provenance.SURVEYED else ()
    return CampusData(
        nodes=tuple(_build_node(node) for node in nodes_raw),
        edges=edges,
        provenance=provenance,
        surveyed_routes=surveyed_routes,
    )


def load_routing_config(path: str | Path) -> RoutingConfig:
    """Load and validate routing configuration without inventing defaults."""

    raw = read_json(path)
    issues = validate_routing_config(raw)
    if any(issue.severity is Severity.ERROR for issue in issues):
        raise DataValidationError(ValidationResult(issues=issues))
    return RoutingConfig(
        alpha=float(raw["alpha"]),
        beta=float(raw["beta"]),
        gamma=float(raw["gamma"]),
        max_words_per_step=int(raw["max_words_per_step"]),
        max_sentences_per_step=int(raw["max_sentences_per_step"]),
    )
