"""Navigation engine for the Voice-First Campus Map Python Core.

The engine is deliberately explicit about the unresolved PRD mathematics:

- The default ``DistanceCostModel`` uses only ``length_m``. This is the
  confirmed PRD invariant for ``alpha = beta = gamma = 0``: the route cost
  reduces to distance ``d``.
- ``WeightedCostModel`` implements the documented formula shape but requires
  caller-supplied ``C_turn`` and ``L`` policies. It raises
  ``UnresolvedRoutingDecision`` instead of inventing either semantics.
- The PRD-confirmed ``C_way`` mapping is used unchanged.
- Dijkstra uses the expanded state ``(node, incoming_edge)`` so a future
  approved turn model can be added without changing the search state.
- The stable edge-ID tie-break is an implementation default, not an approved
  academic rule. It is reported in every route result as provisional.

No GPS, BLE, IMU, camera, backend, or real-time positioning is used.
"""

from __future__ import annotations

import heapq
import itertools
import math
from dataclasses import dataclass
from enum import Enum
from typing import Any, Callable, Protocol

from .errors import (
    GraphIntegrityError,
    InstructionGenerationError,
    NavigationError,
    NonPositiveEdgeCostError,
    UnresolvedRoutingDecision,
)
from .instructions import (
    InstructionLimits,
    RouteInstructionGenerator,
    RouteStep,
)
from .models import CampusData, Edge, Node, Provenance, SurveyedRoute, WayType


class RouteStatus(str, Enum):
    OK = "OK"
    SAME_ENDPOINT = "SAME_ENDPOINT"
    ORIGIN_NOT_FOUND = "ORIGIN_NOT_FOUND"
    DESTINATION_NOT_FOUND = "DESTINATION_NOT_FOUND"
    ORIGIN_NOT_POI = "ORIGIN_NOT_POI"
    DESTINATION_NOT_POI = "DESTINATION_NOT_POI"
    NO_ROUTE = "NO_ROUTE"
    INSTRUCTION_ERROR = "INSTRUCTION_ERROR"


STATUS_MESSAGES_VI: dict[RouteStatus, str] = {
    RouteStatus.OK: "Tìm thấy tuyến ưu tiên.",
    RouteStatus.SAME_ENDPOINT: "Điểm đi và điểm đến phải khác nhau. Vui lòng chọn lại.",
    RouteStatus.ORIGIN_NOT_FOUND: "Không tìm thấy điểm đi đã chọn.",
    RouteStatus.DESTINATION_NOT_FOUND: "Không tìm thấy điểm đến đã chọn.",
    RouteStatus.ORIGIN_NOT_POI: "Điểm đi đã chọn không phải địa điểm có thể chọn.",
    RouteStatus.DESTINATION_NOT_POI: "Điểm đến đã chọn không phải địa điểm có thể chọn.",
    RouteStatus.NO_ROUTE: "Không có tuyến nối hai điểm đã chọn. Vui lòng chọn lại.",
    RouteStatus.INSTRUCTION_ERROR: "Không thể tạo chỉ dẫn cho tuyến này. Vui lòng kiểm tra dữ liệu.",
}


def _json_number(value: float) -> int | float:
    return int(value) if float(value).is_integer() else value


@dataclass(frozen=True)
class RouteResult:
    """Structured route result for adapters and UIs."""

    status: RouteStatus
    origin_id: str
    destination_id: str
    message_vi: str
    node_ids: tuple[str, ...] = ()
    edge_ids: tuple[str, ...] = ()
    total_distance_m: float = 0.0
    total_cost: float = 0.0
    cost_policy: str = "distance_only_zero_coefficient_invariant"
    steps: tuple[RouteStep, ...] = ()
    provisional: tuple[str, ...] = ()
    data_provenance: Provenance = Provenance.UNKNOWN

    @property
    def ok(self) -> bool:
        return self.status is RouteStatus.OK

    def to_dict(self) -> dict[str, Any]:
        return {
            "status": self.status.value,
            "ok": self.ok,
            "origin_id": self.origin_id,
            "destination_id": self.destination_id,
            "message_vi": self.message_vi,
            "node_ids": list(self.node_ids),
            "edge_ids": list(self.edge_ids),
            "total_distance_m": _json_number(self.total_distance_m),
            "total_cost": _json_number(self.total_cost),
            "cost_policy": self.cost_policy,
            "steps": [step.to_dict() for step in self.steps],
            "provisional": list(self.provisional),
            "data_provenance": self.data_provenance.value,
        }


class EdgeCostModel(Protocol):
    name: str
    provisional_notes: tuple[str, ...]

    def cost(self, edge: Edge, previous_edge: Edge | None) -> float:
        """Return a strictly positive finite cost for traversing ``edge``."""


@dataclass(frozen=True)
class DistanceCostModel:
    """Approved default for the PRD zero-coefficient invariant.

    With ``alpha = beta = gamma = 0``, ``W(e) = d``. The model therefore uses
    ``length_m`` only and does not decide `L`, `C_turn`, or coefficient values.
    """

    name: str = "distance_only_zero_coefficient_invariant"
    provisional_notes: tuple[str, ...] = (
        "route_cost_uses_distance_only_for_zero_coefficient_invariant",
    )

    def cost(self, edge: Edge, previous_edge: Edge | None) -> float:
        if edge.routing_status in ("NEEDS_SURVEY", "REJECTED"):
            raise NonPositiveEdgeCostError(
                f"edge {edge.id!r} is not eligible for navigation (status={edge.routing_status})"
            )
        if edge.length_m is None or edge.length_m <= 0:
            raise NonPositiveEdgeCostError(
                f"edge {edge.id!r} has no measured distance for distance-based routing"
            )
        return edge.length_m


@dataclass(frozen=True)
class TopologicalCostModel:
    """Documented unit edge cost model for topological demo routing.

    Used when physical distances are unmeasured in surveyed materials.
    Excludes edges with routing_status != 'READY'.
    """

    name: str = "topological_unit_step_count"
    provisional_notes: tuple[str, ...] = (
        "topological_routing_unit_edge_cost",
        "physical_distances_unmeasured_topological_route_only",
    )

    def cost(self, edge: Edge, previous_edge: Edge | None) -> float:
        if edge.routing_status != "READY":
            raise NonPositiveEdgeCostError(
                f"edge {edge.id!r} is not eligible for navigation (status={edge.routing_status})"
            )
        if (
            isinstance(edge.unit_cost, bool)
            or not isinstance(edge.unit_cost, (int, float))
            or not math.isfinite(float(edge.unit_cost))
            or edge.unit_cost <= 0
        ):
            raise NonPositiveEdgeCostError(
                f"edge {edge.id!r} has non-positive or non-finite unit cost "
                f"{edge.unit_cost!r}"
            )
        return float(edge.unit_cost)


PRD_C_WAY: dict[WayType, float] = {
    WayType.CORRIDOR_WALL: 0.0,
    WayType.SIDEWALK_CURB: 0.5,
    WayType.OPEN_YARD: 1.0,
}


class WeightedCostModel:
    """PRD formula shape with explicit unresolved-semantics injection.

    This model is intentionally unusable without explicit ``turn_cost`` and
    ``landmark_score`` callables. It does not provide defaults for `C_turn`,
    `L`, `alpha`, `beta`, or `gamma`.
    """

    name: str = "weighted_explicit_policies"
    provisional_notes: tuple[str, ...] = (
        "weighted_cost_requires_caller_supplied_L_and_C_turn_semantics",
        "coefficient_values_are_caller_supplied",
        "weighted_cost_positivity_is_checked_per_edge",
    )

    def __init__(
        self,
        *,
        alpha: float,
        beta: float,
        gamma: float,
        turn_cost: Callable[[Edge | None, Edge], float] | None,
        landmark_score: Callable[[Edge], float] | None,
        c_way: dict[WayType, float] | None = None,
    ) -> None:
        if turn_cost is None:
            raise UnresolvedRoutingDecision(
                "weighted routing requires an explicit C_turn policy; "
                "the PRD does not specify a turn-cost mapping"
            )
        if landmark_score is None:
            raise UnresolvedRoutingDecision(
                "weighted routing requires an explicit L policy; "
                "the PRD does not define L"
            )
        for name, value in (("alpha", alpha), ("beta", beta), ("gamma", gamma)):
            if not math.isfinite(value):
                raise ValueError(f"{name} must be finite")
        if gamma >= 1:
            raise ValueError("gamma must satisfy gamma < 1")
        self.alpha = alpha
        self.beta = beta
        self.gamma = gamma
        self._turn_cost = turn_cost
        self._landmark_score = landmark_score
        self.c_way = dict(PRD_C_WAY if c_way is None else c_way)

    def cost(self, edge: Edge, previous_edge: Edge | None) -> float:
        c_turn = self._turn_cost(previous_edge, edge)
        c_way = self.c_way[edge.way_type]
        landmark_score = self._landmark_score(edge)
        for name, value in (
            ("C_turn", c_turn),
            ("C_way", c_way),
            ("L", landmark_score),
        ):
            if not math.isfinite(float(value)):
                raise NonPositiveEdgeCostError(f"{name} must be finite for edge {edge.id!r}")
        weight = edge.length_m * (
            1.0
            + self.alpha * float(c_turn)
            + self.beta * float(c_way)
            - self.gamma * float(landmark_score)
        )
        if not math.isfinite(weight) or weight <= 0:
            raise NonPositiveEdgeCostError(
                f"edge {edge.id!r} has non-positive or non-finite cost {weight!r}"
            )
        return weight


class CampusGraph:
    """Validated, read-only adjacency view of a ``CampusData`` document."""

    def __init__(self, campus: CampusData) -> None:
        self.campus = campus
        self.nodes: dict[str, Node] = {}
        for node in campus.nodes:
            if node.id in self.nodes:
                raise GraphIntegrityError(f"duplicate node id {node.id!r}")
            self.nodes[node.id] = node

        self.edges: dict[str, Edge] = {}
        adjacency: dict[str, list[Edge]] = {node_id: [] for node_id in self.nodes}
        for edge in campus.edges:
            if edge.id in self.edges:
                raise GraphIntegrityError(f"duplicate edge id {edge.id!r}")
            if edge.from_id not in self.nodes:
                raise GraphIntegrityError(
                    f"edge {edge.id!r} references unknown from_id {edge.from_id!r}"
                )
            if edge.to_id not in self.nodes:
                raise GraphIntegrityError(
                    f"edge {edge.id!r} references unknown to_id {edge.to_id!r}"
                )
            if edge.from_id == edge.to_id:
                raise GraphIntegrityError(f"edge {edge.id!r} is a self-loop")
            if edge.length_m is not None:
                if not math.isfinite(edge.length_m) or edge.length_m <= 0:
                    raise GraphIntegrityError(f"edge {edge.id!r} has a non-positive length")
            self.edges[edge.id] = edge
            if not edge.surveyed_route_only:
                adjacency[edge.from_id].append(edge)

        self.adjacency: dict[str, tuple[Edge, ...]] = {
            node_id: tuple(sorted(edges, key=lambda item: item.id))
            for node_id, edges in adjacency.items()
        }


class NavigationEngine:
    """Dijkstra navigation over ``(node, incoming_edge)`` states."""

    def __init__(
        self,
        campus: CampusData,
        *,
        cost_model: EdgeCostModel | None = None,
        instructions: RouteInstructionGenerator | None = None,
        instruction_limits: InstructionLimits | None = None,
        require_poi_endpoints: bool = True,
    ) -> None:
        self.campus = campus
        self.graph = CampusGraph(campus)
        self.cost_model = cost_model or DistanceCostModel()
        self.instructions = instructions or RouteInstructionGenerator(instruction_limits)
        self.require_poi_endpoints = require_poi_endpoints
        self.surveyed_routes: dict[tuple[str, str], SurveyedRoute] = {}
        if isinstance(self.cost_model, TopologicalCostModel):
            for route in campus.surveyed_routes:
                key = (route.origin_id, route.destination_id)
                at = route.origin_id
                if key in self.surveyed_routes or not route.orientation_vi or not route.legs:
                    raise GraphIntegrityError(f"invalid or duplicate surveyed route {key!r}")
                for leg in route.legs:
                    edge = self.graph.edges.get(leg.edge_id)
                    if edge is None or edge.from_id != at or edge.routing_status != "READY":
                        raise GraphIntegrityError(f"invalid surveyed edge {leg.edge_id!r} in {key!r}")
                    if not leg.instructions_vi:
                        raise GraphIntegrityError(f"missing surveyed instructions for {leg.edge_id!r}")
                    at = edge.to_id
                if at != route.destination_id or route.origin_id == route.destination_id:
                    raise GraphIntegrityError(f"invalid surveyed destination for {key!r}")
                self.surveyed_routes[key] = route

    def find_route(self, origin_id: str, destination_id: str) -> RouteResult:
        origin = self.graph.nodes.get(origin_id)
        if origin is None:
            return self._failure(
                RouteStatus.ORIGIN_NOT_FOUND, origin_id, destination_id
            )
        destination = self.graph.nodes.get(destination_id)
        if destination is None:
            return self._failure(
                RouteStatus.DESTINATION_NOT_FOUND, origin_id, destination_id
            )
        if self.require_poi_endpoints and not origin.is_poi:
            return self._failure(RouteStatus.ORIGIN_NOT_POI, origin_id, destination_id)
        if self.require_poi_endpoints and not destination.is_poi:
            return self._failure(
                RouteStatus.DESTINATION_NOT_POI, origin_id, destination_id
            )
        if origin_id == destination_id:
            return self._failure(RouteStatus.SAME_ENDPOINT, origin_id, destination_id)

        return self._route_from_join(origin_id, destination_id, (), frozenset(), use_surveyed_route=True)

    def reroute(
        self, join_id: str, destination_id: str, completed_ids: list[str], blocked_ids: list[str]
    ) -> RouteResult:
        """Keep the walked prefix and search only from its last confirmed node."""
        if join_id not in self.graph.nodes:
            return self._failure(RouteStatus.ORIGIN_NOT_FOUND, join_id, destination_id)
        destination = self.graph.nodes.get(destination_id)
        if destination is None:
            return self._failure(RouteStatus.DESTINATION_NOT_FOUND, join_id, destination_id)
        if self.require_poi_endpoints and not destination.is_poi:
            return self._failure(RouteStatus.DESTINATION_NOT_POI, join_id, destination_id)
        prefix = tuple(self.graph.edges[e] for e in completed_ids)
        if any(a.to_id != b.from_id for a, b in zip(prefix, prefix[1:])) or (
            prefix and prefix[-1].to_id != join_id
        ):
            raise GraphIntegrityError("completed path does not end at the reported junction")
        blocked = set(blocked_ids)
        for edge_id in blocked_ids:
            if edge := self.graph.edges.get(edge_id):
                blocked.update(edge.covered_edge_ids)
        for edge in self.graph.edges.values():
            reverse = self.graph.edges.get(edge.reverse_of)
            if reverse and (reverse.from_id, reverse.to_id) == (edge.to_id, edge.from_id):
                if edge.id in blocked or reverse.id in blocked:
                    blocked.update((edge.id, reverse.id))
        return self._route_from_join(join_id, destination_id, prefix, frozenset(blocked))

    def _route_from_join(
        self,
        join_id: str,
        destination_id: str,
        prefix: tuple[Edge, ...],
        blocked: frozenset[str],
        *,
        use_surveyed_route: bool = False,
    ) -> RouteResult:
        origin_id = prefix[0].from_id if prefix else join_id
        surveyed_route = self.surveyed_routes.get((origin_id, destination_id))
        surveyed_leg_count = 0
        if use_surveyed_route and surveyed_route is not None:
            edges = tuple(self.graph.edges[leg.edge_id] for leg in surveyed_route.legs)
            node_ids = (origin_id, *(edge.to_id for edge in edges))
            total_cost = sum(self.cost_model.cost(edge, None) for edge in edges)
            surveyed_leg_count = len(edges)
        else:
            path = self._shortest_path(join_id, destination_id, blocked, prefix[-1].id if prefix else None)
            if path is None:
                return self._failure(RouteStatus.NO_ROUTE, origin_id, destination_id)

            node_ids, edges, total_cost = path
            if prefix:
                node_ids = (*[edge.from_id for edge in prefix], *node_ids)
                edges = prefix + edges
                total_cost += sum(self.cost_model.cost(edge, prefix[i-1] if i else None)
                                  for i, edge in enumerate(prefix))
            if surveyed_route is not None:
                for edge, leg in zip(prefix, surveyed_route.legs):
                    if edge.id != leg.edge_id:
                        break
                    surveyed_leg_count += 1
        try:
            if surveyed_leg_count:
                steps = self.instructions.generate(
                    self.campus, node_ids, edges,
                    surveyed_route=surveyed_route, surveyed_leg_count=surveyed_leg_count,
                )
            else:
                steps = self.instructions.generate(self.campus, node_ids, edges)
        except InstructionGenerationError:
            return self._failure(
                RouteStatus.INSTRUCTION_ERROR, origin_id, destination_id
            )
        total_distance = sum(edge.length_m for edge in edges if edge.length_m is not None)
        message_vi = (
            "Tìm thấy tuyến khảo sát (định tuyến topo)."
            if self.campus.provenance is Provenance.SURVEYED
            else STATUS_MESSAGES_VI[RouteStatus.OK]
        )
        provisional = tuple(
            dict.fromkeys(
                (
                    *self.cost_model.provisional_notes,
                    "edge_action_instruction_semantics_provisional",
                    "stable_edge_id_tie_break_provisional",
                    "reverse_landmark_text_is_data_author_responsibility",
                )
            )
        )
        return RouteResult(
            status=RouteStatus.OK,
            origin_id=origin_id,
            destination_id=destination_id,
            message_vi=message_vi,
            node_ids=node_ids,
            edge_ids=tuple(edge.id for edge in edges),
            total_distance_m=total_distance,
            total_cost=total_cost,
            cost_policy=self.cost_model.name,
            steps=steps,
            provisional=provisional,
            data_provenance=self.campus.provenance,
        )

    def find_route_or_raise(self, origin_id: str, destination_id: str) -> RouteResult:
        result = self.find_route(origin_id, destination_id)
        if not result.ok:
            raise NavigationError(result.message_vi)
        return result

    # ---------------------------------------------------------------- internal
    def _failure(
        self, status: RouteStatus, origin_id: str, destination_id: str
    ) -> RouteResult:
        if self.campus.provenance is Provenance.SURVEYED and status is RouteStatus.NO_ROUTE:
            message_vi = "Chưa có tuyến đã xác minh. Vui lòng chọn điểm đến khác."
        else:
            message_vi = STATUS_MESSAGES_VI[status]
        return RouteResult(
            status=status,
            origin_id=origin_id,
            destination_id=destination_id,
            message_vi=message_vi,
            cost_policy=self.cost_model.name,
            provisional=self.cost_model.provisional_notes,
            data_provenance=self.campus.provenance,
        )

    def _shortest_path(
        self, origin_id: str, destination_id: str, blocked: frozenset[str], incoming_id: str | None
    ) -> tuple[tuple[str, ...], tuple[Edge, ...], float] | None:
        start_state = (origin_id, incoming_id)
        distances: dict[tuple[str, str | None], float] = {start_state: 0.0}
        previous: dict[tuple[str, str | None], tuple[str, str | None]] = {}
        incoming: dict[tuple[str, str | None], Edge] = {}
        counter = itertools.count()
        heap: list[tuple[float, int, str, str | None]] = [
            (0.0, next(counter), origin_id, incoming_id)
        ]

        while heap:
            cost, _, node_id, incoming_edge_id = heapq.heappop(heap)
            state = (node_id, incoming_edge_id)
            if cost > distances.get(state, math.inf):
                continue
            if node_id == destination_id:
                node_ids, edges = self._reconstruct(
                    start_state, state, origin_id, previous, incoming
                )
                return node_ids, edges, cost

            previous_edge = (
                self.graph.edges[incoming_edge_id] if incoming_edge_id else None
            )
            for edge in self.graph.adjacency[node_id]:
                if edge.routing_status != "READY" or edge.id in blocked:
                    continue
                step_cost = self.cost_model.cost(edge, previous_edge)
                if not math.isfinite(step_cost) or step_cost <= 0:
                    raise NonPositiveEdgeCostError(
                        f"edge {edge.id!r} produced non-positive cost {step_cost!r}"
                    )
                new_cost = cost + step_cost
                new_state = (edge.to_id, edge.id)
                if new_cost < distances.get(new_state, math.inf):
                    distances[new_state] = new_cost
                    previous[new_state] = state
                    incoming[new_state] = edge
                    heapq.heappush(
                        heap,
                        (new_cost, next(counter), edge.to_id, edge.id),
                    )
        return None

    @staticmethod
    def _reconstruct(
        start_state: tuple[str, str | None],
        goal_state: tuple[str, str | None],
        origin_id: str,
        previous: dict[tuple[str, str | None], tuple[str, str | None]],
        incoming: dict[tuple[str, str | None], Edge],
    ) -> tuple[tuple[str, ...], tuple[Edge, ...]]:
        edge_path: list[Edge] = []
        state = goal_state
        while state != start_state:
            edge_path.append(incoming[state])
            state = previous[state]
        edge_path.reverse()
        edges = tuple(edge_path)
        node_ids = (origin_id, *[edge.to_id for edge in edges])
        return node_ids, edges


__all__ = [
    "CampusGraph",
    "DistanceCostModel",
    "EdgeCostModel",
    "NavigationEngine",
    "PRD_C_WAY",
    "RouteResult",
    "RouteStatus",
    "STATUS_MESSAGES_VI",
    "TopologicalCostModel",
    "WeightedCostModel",
]
