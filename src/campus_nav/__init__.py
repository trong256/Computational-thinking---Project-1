"""Python Core for the Voice-First Campus Map.

M1B includes the confirmed data foundation, PRD §13 validation, loading, a CLI,
a deterministic distance-only navigation engine, and structured Vietnamese
instruction generation.

The unresolved weighted-cost semantics (`L`, `C_turn`, coefficient defaults)
and the dynamic turn model are isolated behind explicit interfaces. No default
value or academic decision is invented here.
"""

from .errors import (
    DataLoadError,
    DataValidationError,
    GraphIntegrityError,
    InstructionGenerationError,
    NavigationError,
    NonPositiveEdgeCostError,
    Severity,
    UnresolvedRoutingDecision,
    ValidationIssue,
    ValidationResult,
)
from .instructions import (
    InstructionLimits,
    RouteInstructionGenerator,
    RouteStep,
    count_sentences,
    count_words,
)
from .loader import load_campus_data, load_routing_config, read_json, validate_campus_file
from .models import (
    CampusData,
    Edge,
    EdgeAction,
    Landmark,
    LandmarkType,
    Node,
    Provenance,
    RoutingConfig,
    WayType,
)
from .routing import (
    CampusGraph,
    DistanceCostModel,
    EdgeCostModel,
    NavigationEngine,
    PRD_C_WAY,
    RouteResult,
    RouteStatus,
    TopologicalCostModel,
    WeightedCostModel,
)
from .validator import OrphanPolicy, ValidationOptions, validate_campus_data, validate_routing_config

__all__ = [
    "CampusData",
    "CampusGraph",
    "DataLoadError",
    "DataValidationError",
    "DistanceCostModel",
    "Edge",
    "EdgeAction",
    "EdgeCostModel",
    "GraphIntegrityError",
    "InstructionGenerationError",
    "InstructionLimits",
    "Landmark",
    "LandmarkType",
    "NavigationEngine",
    "NavigationError",
    "Node",
    "NonPositiveEdgeCostError",
    "OrphanPolicy",
    "PRD_C_WAY",
    "Provenance",
    "RouteInstructionGenerator",
    "RouteResult",
    "RouteStatus",
    "RouteStep",
    "RoutingConfig",
    "Severity",
    "TopologicalCostModel",
    "UnresolvedRoutingDecision",
    "ValidationIssue",
    "ValidationOptions",
    "ValidationResult",
    "WayType",
    "WeightedCostModel",
    "count_sentences",
    "count_words",
    "load_campus_data",
    "load_routing_config",
    "read_json",
    "validate_campus_data",
    "validate_campus_file",
    "validate_routing_config",
]
