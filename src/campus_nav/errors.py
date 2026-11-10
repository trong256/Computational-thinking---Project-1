"""Validation result and error types for the Python Core."""

from __future__ import annotations

from dataclasses import dataclass, field
from enum import Enum

from .models import Provenance


class Severity(str, Enum):
    ERROR = "error"
    WARNING = "warning"


@dataclass(frozen=True)
class ValidationIssue:
    """A single, addressable validation finding."""

    code: str
    path: str
    message: str
    severity: Severity = Severity.ERROR

    def format(self) -> str:
        return f"{self.severity.value.upper()} {self.path}: {self.message} [{self.code}]"


@dataclass
class ValidationResult:
    """Aggregated validation output.

    unresolved_rules records PRD/schema rules that M1B cannot enforce without
    an approved decision. It is deliberately visible to callers instead of
    being silently guessed.
    """

    issues: list[ValidationIssue] = field(default_factory=list)
    node_count: int = 0
    edge_count: int = 0
    poi_count: int = 0
    provenance: Provenance = Provenance.UNKNOWN
    unresolved_rules: tuple[str, ...] = ()

    @property
    def errors(self) -> list[ValidationIssue]:
        return [issue for issue in self.issues if issue.severity is Severity.ERROR]

    @property
    def warnings(self) -> list[ValidationIssue]:
        return [issue for issue in self.issues if issue.severity is Severity.WARNING]

    @property
    def is_valid(self) -> bool:
        return not self.errors

    def raise_for_errors(self) -> None:
        if not self.is_valid:
            raise DataValidationError(self)

    def format(self) -> str:
        lines = [
            (
                f"nodes={self.node_count} edges={self.edge_count} "
                f"pois={self.poi_count} provenance={self.provenance.value}"
            )
        ]
        lines.extend(issue.format() for issue in self.issues)
        if self.unresolved_rules:
            lines.append("UNRESOLVED " + ", ".join(self.unresolved_rules))
        return "\n".join(lines)


class DataValidationError(ValueError):
    """Raised when a caller requires valid data but validation found errors."""

    def __init__(self, result: ValidationResult) -> None:
        self.result = result
        super().__init__(result.format())


class DataLoadError(ValueError):
    """Raised when a file cannot be read or parsed as JSON."""


class NavigationError(ValueError):
    """Base class for navigation and route-instruction failures."""


class GraphIntegrityError(NavigationError):
    """Raised when a campus graph is internally inconsistent."""


class UnresolvedRoutingDecision(NavigationError):
    """Raised when weighted routing is requested without explicit semantics."""


class NonPositiveEdgeCostError(NavigationError):
    """Raised when a configured edge cost is non-positive or non-finite."""


class InstructionGenerationError(NavigationError):
    """Raised when a route step cannot be generated within approved limits."""
