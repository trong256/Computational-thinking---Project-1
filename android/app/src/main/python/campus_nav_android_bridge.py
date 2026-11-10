"""Android-only bridge for the existing Python Navigation Core.

This module does not reimplement routing. It loads the unchanged campus data,
constructs the existing ``NavigationEngine``, and serializes the existing
``RouteResult`` contract as JSON for Kotlin.

The Android app supplies data/config paths from its private files directory.
The current data source is the existing synthetic fixture.
"""

from __future__ import annotations

import json
from pathlib import Path

from campus_nav import (
    InstructionLimits,
    NavigationEngine,
    load_campus_data,
    load_routing_config,
)
from campus_nav.models import Provenance

_ENGINES: dict[tuple[str, str, str], NavigationEngine] = {}


def _normalise(path: str) -> str:
    return str(Path(path).resolve())


def _engine(data_path: str, config_path: str, provenance: str) -> NavigationEngine:
    data_key = _normalise(data_path)
    config_key = _normalise(config_path)
    key = (data_key, config_key, provenance)

    engine = _ENGINES.get(key)
    if engine is None:
        campus = load_campus_data(
            data_key,
            config_path=config_key,
            provenance=Provenance(provenance),
        )
        config = load_routing_config(config_key)
        engine = NavigationEngine(
            campus,
            instruction_limits=InstructionLimits.from_config(config),
        )
        _ENGINES[key] = engine
    return engine


def list_pois(
    data_path: str,
    config_path: str,
    provenance: str = "synthetic",
) -> str:
    """Return the current POI list and data/cost metadata as JSON."""
    engine = _engine(data_path, config_path, provenance)
    nodes = engine.campus.node_by_id()
    pois = [nodes[node_id].to_dict() for node_id in engine.campus.poi_ids()]
    payload = {
        "provenance": engine.campus.provenance.value,
        "cost_policy": engine.cost_model.name,
        "pois": pois,
    }
    return json.dumps(payload, ensure_ascii=False)


def route(
    data_path: str,
    config_path: str,
    origin_id: str,
    destination_id: str,
    provenance: str = "synthetic",
) -> str:
    """Return the existing RouteResult DTO as JSON."""
    result = _engine(data_path, config_path, provenance).find_route(
        origin_id,
        destination_id,
    )
    return json.dumps(result.to_dict(), ensure_ascii=False)


def clear_cache() -> None:
    """Discard cached engines after a dataset swap or test."""
    _ENGINES.clear()
