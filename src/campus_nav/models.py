"""Domain models for the Voice-First Campus Map Python Core.

The models are intentionally transport-agnostic. They do not import FastAPI,
browser APIs, Android APIs, or any other platform-specific module.

Unresolved PRD/schema decisions are not encoded as defaults here. In
particular, this module does not define a turn model, routing weights, or
coefficient defaults.
"""

from __future__ import annotations

from dataclasses import dataclass
from datetime import date
from enum import Enum
from typing import Any


class Provenance(str, Enum):
    """Where a dataset came from.

    Provenance is kept outside the PRD's node/edge schema until a metadata
    field is approved. It is carried by CampusData and used by the validator
    for synthetic-data safety checks.
    """

    SYNTHETIC = "synthetic"
    SURVEYED = "surveyed"
    UNKNOWN = "unknown"


class LandmarkType(str, Enum):
    TACTILE = "tactile"
    STRUCTURAL = "structural"
    AUDITORY = "auditory"


class EdgeAction(str, Enum):
    """PRD §13 edge action values.

    These values are stored in the source data, but the dynamic turn model is
    not implemented in M1B. Their geometric interpretation remains unresolved.
    """

    FOLLOW_PATH = "follow_path"
    GO_STRAIGHT = "go_straight"
    TURN_LEFT_90 = "turn_left_90"
    TURN_RIGHT_90 = "turn_right_90"
    BEAR_LEFT = "bear_left"
    BEAR_RIGHT = "bear_right"
    ENTER_DOOR = "enter_door"


class WayType(str, Enum):
    """PRD §13 way types and their documented C_way values."""

    CORRIDOR_WALL = "corridor_wall"  # C_way = 0
    SIDEWALK_CURB = "sidewalk_curb"  # C_way = 0.5
    OPEN_YARD = "open_yard"  # C_way = 1


@dataclass(frozen=True)
class Landmark:
    type: LandmarkType
    text_vi: str

    def to_dict(self) -> dict[str, Any]:
        return {"type": self.type.value, "text_vi": self.text_vi}


@dataclass(frozen=True)
class Node:
    """A POI, gate, or turning point.

    orientation_anchor is required for nodes that are selectable as an origin
    (is_poi=True in the current interpretation). arrival_cue is required for
    POIs. Their validation is enforced by validator.py, not by this dataclass.
    """

    id: str
    name_vi: str
    aliases: tuple[str, ...]
    zone: str
    is_poi: bool
    orientation_anchor: str | None
    arrival_cue: str | None
    surveyed_at: date | None
    status: str = "READY"

    def to_dict(self) -> dict[str, Any]:
        return {
            "id": self.id,
            "name_vi": self.name_vi,
            "aliases": list(self.aliases),
            "zone": self.zone,
            "is_poi": self.is_poi,
            "orientation_anchor": self.orientation_anchor,
            "arrival_cue": self.arrival_cue,
            "surveyed_at": self.surveyed_at.isoformat() if self.surveyed_at else None,
            "status": self.status,
        }


@dataclass(frozen=True)
class Edge:
    """A directed edge from from_id to to_id."""

    id: str
    from_id: str
    to_id: str
    length_m: float | None
    action: EdgeAction
    way_type: WayType
    landmarks: tuple[Landmark, ...]
    accessibility_note: str | None
    surveyed_at: date | None
    routing_status: str = "READY"
    unit_cost: float | None = None
    walking_landmark_vi: str = ""
    walking_instruction_vi: str = ""
    entry_check_vi: str = ""
    approach_instructions_vi: tuple[tuple[str, str], ...] = ()
    confirmed_approaches: tuple[str, ...] = ()
    reverse_of: str | None = None
    surveyed_route_only: bool = False
    covered_edge_ids: tuple[str, ...] = ()

    def to_dict(self) -> dict[str, Any]:
        metadata: dict[str, Any] = {}
        if self.reverse_of:
            metadata["reverse_of"] = self.reverse_of
        if self.surveyed_route_only:
            metadata["surveyed_route_only"] = True
        if self.covered_edge_ids:
            metadata["covered_edge_ids"] = list(self.covered_edge_ids)
        if self.walking_instruction_vi:
            metadata.update(
                walking_instruction_vi=self.walking_instruction_vi,
                walking_landmark_vi=self.walking_landmark_vi,
                entry_check_vi=self.entry_check_vi,
                approach_instructions_vi=dict(self.approach_instructions_vi),
                confirmed_approaches=list(self.confirmed_approaches),
            )
        return {
            "id": self.id,
            "from_id": self.from_id,
            "to_id": self.to_id,
            "length_m": self.length_m,
            "action": self.action.value,
            "way_type": self.way_type.value,
            "landmarks": [landmark.to_dict() for landmark in self.landmarks],
            "accessibility_note": self.accessibility_note,
            "surveyed_at": self.surveyed_at.isoformat() if self.surveyed_at else None,
            "routing_status": self.routing_status,
            "unit_cost": self.unit_cost,
            **({"metadata": metadata} if metadata else {}),
        }


@dataclass(frozen=True)
class RoutingConfig:
    """Routing/instruction configuration from the PRD.

    No default coefficient values are supplied by this model. Values must come
    from an explicit configuration source.
    """

    alpha: float
    beta: float
    gamma: float
    max_words_per_step: int
    max_sentences_per_step: int

    def to_dict(self) -> dict[str, Any]:
        return {
            "alpha": self.alpha,
            "beta": self.beta,
            "gamma": self.gamma,
            "max_words_per_step": self.max_words_per_step,
            "max_sentences_per_step": self.max_sentences_per_step,
        }


@dataclass(frozen=True)
class SurveyedLeg:
    edge_id: str
    instructions_vi: tuple[str, ...]


@dataclass(frozen=True)
class SurveyedRoute:
    origin_id: str
    destination_id: str
    orientation_vi: tuple[str, ...]
    legs: tuple[SurveyedLeg, ...]


@dataclass(frozen=True)
class CampusData:
    """Validated campus graph plus out-of-band provenance.

    to_dict() intentionally returns the PRD-shaped document (nodes, edges).
    Provenance is not silently inserted into the JSON schema; callers that
    need metadata should read CampusData.provenance explicitly.
    """

    nodes: tuple[Node, ...]
    edges: tuple[Edge, ...]
    provenance: Provenance = Provenance.UNKNOWN
    surveyed_routes: tuple[SurveyedRoute, ...] = ()

    def to_dict(self) -> dict[str, Any]:
        return {
            "nodes": [node.to_dict() for node in self.nodes],
            "edges": [edge.to_dict() for edge in self.edges],
        }

    def node_by_id(self) -> dict[str, Node]:
        return {node.id: node for node in self.nodes}

    def poi_ids(self) -> tuple[str, ...]:
        return tuple(node.id for node in self.nodes if node.is_poi)
