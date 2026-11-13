"""Structured Vietnamese route-instruction generation.

The generator uses only confirmed data fields:

- the origin node's ``orientation_anchor`` for step 1;
- each directed edge's ``action``, ``length_m``, ``landmarks``, and optional
  ``accessibility_note``;
- the destination node's ``arrival_cue`` for the final step.

The dynamic turn model is unresolved. Edge actions are therefore emitted as a
provisional edge-level instruction, not as a validated turn computed from a
pair of consecutive edges. Reverse traversal landmarks are taken from the
directed edge supplied by the data author; the generator never flips
left/right text automatically.
"""

from __future__ import annotations

import re
from dataclasses import dataclass
from typing import Any, Iterable, Sequence

from .errors import InstructionGenerationError
from .models import CampusData, Edge, EdgeAction, Node, RoutingConfig

ACTION_PHRASES: dict[EdgeAction, str] = {
    EdgeAction.GO_STRAIGHT: "Đi thẳng",
    EdgeAction.TURN_LEFT_90: "Rẽ trái",
    EdgeAction.TURN_RIGHT_90: "Rẽ phải",
    EdgeAction.BEAR_LEFT: "Đi chếch sang trái",
    EdgeAction.BEAR_RIGHT: "Đi chếch sang phải",
    EdgeAction.ENTER_DOOR: "Đi vào cửa",
}

DEFAULT_MAX_WORDS = 30
DEFAULT_MAX_SENTENCES = 2

_TERMINAL_PUNCTUATION = ".!?"
_SENTENCE_PATTERN = re.compile(r"[^.!?]+[.!?]+")


def count_words(text: str) -> int:
    return len([part for part in re.split(r"\s+", text.strip()) if part])


def count_sentences(text: str) -> int:
    clean = text.strip()
    if not clean:
        return 0
    return len(_SENTENCE_PATTERN.findall(clean)) or 1


def _ensure_terminal_punctuation(text: str) -> str:
    clean = text.strip()
    if not clean:
        return clean
    if clean[-1] not in _TERMINAL_PUNCTUATION:
        return clean + "."
    return clean


def _format_distance(distance_m: float) -> str:
    if float(distance_m).is_integer():
        return str(int(distance_m))
    return f"{distance_m:g}"


def _join_landmarks(landmarks: Sequence[str]) -> str:
    if not landmarks:
        return ""
    if len(landmarks) == 1:
        return landmarks[0]
    return ", ".join(landmarks[:-1]) + " và " + landmarks[-1]


def _json_number(value: float) -> int | float:
    return int(value) if float(value).is_integer() else value


@dataclass(frozen=True)
class InstructionLimits:
    max_words: int = DEFAULT_MAX_WORDS
    max_sentences: int = DEFAULT_MAX_SENTENCES

    def __post_init__(self) -> None:
        if self.max_words <= 0 or self.max_sentences <= 0:
            raise ValueError("instruction limits must be positive")

    @classmethod
    def from_config(cls, config: RoutingConfig | None) -> "InstructionLimits":
        if config is None:
            return cls()
        return cls(
            max_words=config.max_words_per_step,
            max_sentences=config.max_sentences_per_step,
        )


@dataclass(frozen=True)
class RouteStep:
    """One structured navigation step returned to an adapter or UI."""

    step_number: int
    instruction_vi: str
    action: str
    distance_m: float
    edge_id: str | None
    from_id: str | None
    to_id: str | None
    landmark_texts: tuple[str, ...] = ()
    is_orientation_anchor: bool = False
    is_arrival_cue: bool = False
    provisional_semantics: tuple[str, ...] = ()

    def to_dict(self) -> dict[str, Any]:
        return {
            "step_number": self.step_number,
            "instruction_vi": self.instruction_vi,
            "action": self.action,
            "distance_m": _json_number(self.distance_m),
            "edge_id": self.edge_id,
            "from_id": self.from_id,
            "to_id": self.to_id,
            "landmark_texts": list(self.landmark_texts),
            "is_orientation_anchor": self.is_orientation_anchor,
            "is_arrival_cue": self.is_arrival_cue,
            "provisional_semantics": list(self.provisional_semantics),
        }


class RouteInstructionGenerator:
    """Generate bounded Vietnamese steps from a validated node/edge path."""

    def __init__(self, limits: InstructionLimits | None = None) -> None:
        self.limits = limits or InstructionLimits()

    def generate(
        self,
        campus: CampusData,
        node_ids: Sequence[str],
        edges: Sequence[Edge],
    ) -> tuple[RouteStep, ...]:
        node_path = tuple(node_ids)
        edge_path = tuple(edges)
        if len(node_path) != len(edge_path) + 1:
            raise InstructionGenerationError(
                "node path must contain exactly one more node than the edge path"
            )
        if not node_path:
            raise InstructionGenerationError("route path is empty")

        nodes = campus.node_by_id()
        try:
            origin = nodes[node_path[0]]
            destination = nodes[node_path[-1]]
        except KeyError as exc:
            raise InstructionGenerationError(f"path references unknown node {exc.args[0]!r}") from exc

        steps: list[RouteStep] = [
            self._orientation_step(origin),
        ]

        for index, edge in enumerate(edge_path):
            expected_from = node_path[index]
            expected_to = node_path[index + 1]
            if edge.from_id != expected_from or edge.to_id != expected_to:
                raise InstructionGenerationError(
                    f"edge {edge.id!r} does not connect {expected_from!r} to {expected_to!r}"
                )
            steps.append(self._edge_step(index + 2, edge))

        steps.append(self._arrival_step(len(edge_path) + 2, destination))
        return tuple(steps)

    # ------------------------------------------------------------------ steps
    def _orientation_step(self, node: Node) -> RouteStep:
        anchor = (node.orientation_anchor or "").strip()
        if not anchor:
            raise InstructionGenerationError(
                f"origin node {node.id!r} has no orientation_anchor"
            )
        text, _, _ = self._fit(
            [(anchor, (), False)],
            context=f"orientation anchor for {node.id}",
        )
        return RouteStep(
            step_number=1,
            instruction_vi=text,
            action="orientation",
            distance_m=0.0,
            edge_id=None,
            from_id=node.id,
            to_id=node.id,
            is_orientation_anchor=True,
        )

    def _edge_step(self, step_number: int, edge: Edge) -> RouteStep:
        phrase = ACTION_PHRASES.get(edge.action)
        if phrase is None:
            raise InstructionGenerationError(
                f"edge {edge.id!r} has unsupported action {edge.action!r}"
            )
        candidates = self._edge_candidates(edge, phrase)
        text, landmarks, _ = self._fit(
            candidates,
            context=f"edge {edge.id}",
        )
        return RouteStep(
            step_number=step_number,
            instruction_vi=text,
            action=edge.action.value,
            distance_m=edge.length_m,
            edge_id=edge.id,
            from_id=edge.from_id,
            to_id=edge.to_id,
            landmark_texts=landmarks,
            provisional_semantics=(
                "edge_action_is_not_a_validated_dynamic_turn_model",
            ),
        )

    def _arrival_step(self, step_number: int, node: Node) -> RouteStep:
        cue = (node.arrival_cue or "").strip()
        if not cue:
            raise InstructionGenerationError(
                f"destination node {node.id!r} has no arrival_cue"
            )
        text, _, _ = self._fit(
            [(cue, (), False)],
            context=f"arrival cue for {node.id}",
        )
        return RouteStep(
            step_number=step_number,
            instruction_vi=text,
            action="arrival",
            distance_m=0.0,
            edge_id=None,
            from_id=node.id,
            to_id=node.id,
            is_arrival_cue=True,
        )

    # -------------------------------------------------------------- candidates
    def _edge_candidates(
        self, edge: Edge, phrase: str
    ) -> list[tuple[str, tuple[str, ...], bool]]:
        landmarks = tuple(
            dict.fromkeys(
                landmark.text_vi.strip()
                for landmark in edge.landmarks
                if landmark.text_vi.strip()
            )
        )
        landmark_sets: list[tuple[str, ...]] = []
        if landmarks:
            landmark_sets.append(landmarks)
            if len(landmarks) > 1:
                landmark_sets.append(landmarks[:1])
        landmark_sets.append(())

        note = (edge.accessibility_note or "").strip()
        note_sentence = _ensure_terminal_punctuation(note) if note else ""

        candidates: list[tuple[str, tuple[str, ...], bool]] = []
        seen: set[str] = set()

        def add(text: str, used_landmarks: tuple[str, ...], includes_note: bool) -> None:
            normalized = _ensure_terminal_punctuation(text)
            if normalized and normalized not in seen:
                seen.add(normalized)
                candidates.append((normalized, used_landmarks, includes_note))

        for selected in landmark_sets:
            base = self._edge_sentence(phrase, edge.action, edge.length_m, selected)
            if note_sentence:
                add(f"{base} {note_sentence}", selected, True)
            add(base, selected, False)

        # Last-resort action-only form; still checked against the limits.
        add(phrase, (), False)
        return candidates

    @staticmethod
    def _edge_sentence(
        phrase: str, action: EdgeAction, distance_m: float, landmarks: tuple[str, ...]
    ) -> str:
        if distance_m <= 0:
            sentence = phrase
        elif action is EdgeAction.GO_STRAIGHT:
            sentence = f"{phrase} {_format_distance(distance_m)} mét"
        elif action is EdgeAction.ENTER_DOOR:
            sentence = f"{phrase}, đi tiếp {_format_distance(distance_m)} mét"
        else:
            sentence = f"{phrase}, đi {_format_distance(distance_m)} mét"
        if landmarks:
            sentence += f", dọc theo {_join_landmarks(landmarks)}"
        return _ensure_terminal_punctuation(sentence)

    # ------------------------------------------------------------------ limits
    def _fit(
        self,
        candidates: Iterable[tuple[str, tuple[str, ...], bool]],
        *,
        context: str,
    ) -> tuple[str, tuple[str, ...], bool]:
        rejected: list[str] = []
        for text, landmarks, includes_note in candidates:
            normalized = _ensure_terminal_punctuation(text)
            if self._within_limits(normalized):
                return normalized, landmarks, includes_note
            rejected.append(
                f"{normalized!r} ({count_words(normalized)} words, "
                f"{count_sentences(normalized)} sentences)"
            )
        detail = "; ".join(rejected[:3]) if rejected else "no candidates"
        raise InstructionGenerationError(
            f"{context} cannot be expressed within "
            f"{self.limits.max_words} words / {self.limits.max_sentences} sentences: {detail}"
        )

    def _within_limits(self, text: str) -> bool:
        return (
            count_words(text) <= self.limits.max_words
            and count_sentences(text) <= self.limits.max_sentences
        )


__all__ = [
    "ACTION_PHRASES",
    "DEFAULT_MAX_SENTENCES",
    "DEFAULT_MAX_WORDS",
    "InstructionLimits",
    "RouteInstructionGenerator",
    "RouteStep",
    "count_sentences",
    "count_words",
]
