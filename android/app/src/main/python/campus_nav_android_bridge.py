"""Android-only bridge for the existing Python Navigation Core.

This module does not reimplement routing. It loads the unchanged campus data,
constructs the existing ``NavigationEngine``, and serializes the existing
``RouteResult`` contract as JSON for Kotlin.

The Android app supplies data/config paths from its private files directory.
Both surveyed and synthetic datasets are supported and kept isolated by path,
provenance, and content checksum.
"""

from __future__ import annotations

import hashlib
import json
from pathlib import Path

from campus_nav import (
    DistanceCostModel,
    InstructionLimits,
    NavigationEngine,
    TopologicalCostModel,
    ValidationOptions,
    load_campus_data,
    load_routing_config,
)
from campus_nav.models import Provenance

_ENGINES: dict[tuple[str, str, str, str, str], NavigationEngine] = {}


def _normalise(path: str) -> str:
    return str(Path(path).resolve())


def _file_sha256(path: str) -> str:
    digest = hashlib.sha256()
    with Path(path).open("rb") as handle:
        for chunk in iter(lambda: handle.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest()


def _engine_with_hashes(
    data_path: str,
    config_path: str,
    provenance: str,
) -> tuple[NavigationEngine, str, str]:
    data_key = _normalise(data_path)
    config_key = _normalise(config_path)
    data_sha256 = _file_sha256(data_key)
    config_sha256 = _file_sha256(config_key)
    key = (data_key, config_key, provenance, data_sha256, config_sha256)

    engine = _ENGINES.get(key)
    if engine is None:
        stale_keys = [
            existing_key
            for existing_key in _ENGINES
            if existing_key[:3] == (data_key, config_key, provenance)
        ]
        for stale_key in stale_keys:
            _ENGINES.pop(stale_key, None)

        prov = Provenance(provenance)
        options = (
            ValidationOptions(
                enforce_node_count=False,
                enforce_edge_count=False,
                allow_null_length=True,
            )
            if prov is Provenance.SURVEYED
            else None
        )
        campus = load_campus_data(
            data_key,
            config_path=config_key,
            provenance=prov,
            options=options,
        )
        config = load_routing_config(config_key)
        cost_model = (
            TopologicalCostModel()
            if prov is Provenance.SURVEYED
            else DistanceCostModel()
        )
        engine = NavigationEngine(
            campus,
            cost_model=cost_model,
            instruction_limits=InstructionLimits.from_config(config),
        )
        _ENGINES[key] = engine
    return engine, data_sha256, config_sha256


def _engine(data_path: str, config_path: str, provenance: str) -> NavigationEngine:
    engine, _, _ = _engine_with_hashes(data_path, config_path, provenance)
    return engine


def list_pois(
    data_path: str,
    config_path: str,
    provenance: str = "synthetic",
) -> str:
    """Return the current POI list and data/cost metadata as JSON."""
    engine, data_sha256, config_sha256 = _engine_with_hashes(
        data_path,
        config_path,
        provenance,
    )
    nodes = engine.campus.node_by_id()
    pois = [nodes[node_id].to_dict() for node_id in engine.campus.poi_ids()]
    payload = {
        "provenance": engine.campus.provenance.value,
        "cost_policy": engine.cost_model.name,
        "data_sha256": data_sha256,
        "config_sha256": config_sha256,
        "pois": pois,
        "node_names": {node.id: node.name_vi for node in nodes.values()},
    }
    return json.dumps(payload, ensure_ascii=False)


def reachable_destinations(
    data_path: str,
    config_path: str,
    origin_id: str,
    provenance: str = "synthetic",
) -> str:
    """Compute real reachability from origin_id to every other POI via find_route."""
    engine, data_sha256, _config_sha256 = _engine_with_hashes(
        data_path,
        config_path,
        provenance,
    )
    destinations: list[dict[str, object]] = []
    for dest_id in engine.campus.poi_ids():
        if dest_id == origin_id:
            continue
        result = engine.find_route(origin_id, dest_id)
        destinations.append(
            {
                "id": dest_id,
                "reachable": result.ok,
                "status": result.status.value,
                "step_count": len(result.steps),
            }
        )
    payload = {
        "origin_id": origin_id,
        "data_sha256": data_sha256,
        "destinations": destinations,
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


def reroute(data_path: str, config_path: str, join_id: str, destination_id: str,
            provenance: str, completed_json: str, blocked_json: str) -> str:
    engine = _engine(data_path, config_path, provenance)
    result = engine.reroute(join_id, destination_id, json.loads(completed_json), json.loads(blocked_json))
    return json.dumps(result.to_dict(), ensure_ascii=False)


def clear_cache() -> None:
    """Discard cached engines after a dataset swap or test."""
    _ENGINES.clear()
