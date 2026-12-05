"""Structured Vietnamese route-instruction generation.

Surveyed instructions describe the directed walk between landmarks. An entry
check can depend on the incoming edge or on the stated origin orientation.
Legacy data retains edge-level action templates. Neither path infers turns by
flipping landmark sides on the reverse route.
"""

from __future__ import annotations

import re
from dataclasses import dataclass, replace
from typing import Any, Iterable, Sequence

from .errors import InstructionGenerationError
from .models import CampusData, Edge, EdgeAction, Node, RoutingConfig, SurveyedRoute

ACTION_PHRASES: dict[EdgeAction, str] = {
    EdgeAction.FOLLOW_PATH: "Tiếp tục",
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


def _capitalize_first(text: str) -> str:
    clean = text.strip()
    if not clean:
        return clean
    return clean[0].upper() + clean[1:]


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
        *,
        surveyed_route: SurveyedRoute | None = None,
        surveyed_leg_count: int = 0,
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

        if surveyed_route is not None:
            raw_steps = self._surveyed_steps(surveyed_route.orientation_vi, origin.id)
        else:
            raw_steps = self._orientation_steps(origin)

        for index, edge in enumerate(edge_path):
            expected_from = node_path[index]
            expected_to = node_path[index + 1]
            if edge.from_id != expected_from or edge.to_id != expected_to:
                raise InstructionGenerationError(
                    f"edge {edge.id!r} does not connect {expected_from!r} to {expected_to!r}"
                )
            if surveyed_route is not None and index < surveyed_leg_count:
                leg = surveyed_route.legs[index]
                raw_steps.extend(self._surveyed_steps(leg.instructions_vi, edge.from_id, edge))
            else:
                previous_edge = edge_path[index - 1] if index > 0 else None
                raw_steps.extend(self._edge_steps(edge, previous_edge=previous_edge))

        if surveyed_route is not None and surveyed_leg_count == len(edge_path) == len(surveyed_route.legs):
            raw_steps.append(RouteStep(
                step_number=0,
                instruction_vi=f"Hành trình đến {destination.name_vi} đã hoàn tất.",
                action="arrival",
                distance_m=0.0,
                edge_id=None,
                from_id=destination.id,
                to_id=destination.id,
                is_arrival_cue=True,
            ))
        else:
            raw_steps.extend(self._arrival_steps(destination))
        return tuple(replace(step, step_number=i) for i, step in enumerate(raw_steps, start=1))

    def _surveyed_steps(
        self, instructions: Sequence[str], from_id: str, edge: Edge | None = None
    ) -> list[RouteStep]:
        steps = []
        for instruction in instructions:
            text = _ensure_terminal_punctuation(_capitalize_first(instruction))
            chunks = self._split_into_bounded_chunks(text)
            if not chunks:
                raise InstructionGenerationError(f"cannot fit surveyed instruction: {text}")
            steps.extend(
                RouteStep(
                    step_number=0,
                    instruction_vi=chunk,
                    action="follow_path" if edge else "orientation",
                    distance_m=0.0,
                    edge_id=edge.id if edge else None,
                    from_id=from_id,
                    to_id=edge.to_id if edge else from_id,
                    is_orientation_anchor=edge is None,
                )
                for chunk in chunks
            )
        return steps

    # ------------------------------------------------------------------ steps
    def _orientation_steps(self, node: Node) -> list[RouteStep]:
        anchor = (node.orientation_anchor or "").strip()
        if not anchor:
            raise InstructionGenerationError(
                f"origin node {node.id!r} has no orientation_anchor"
            )
        normalized = _ensure_terminal_punctuation(anchor)
        if self._within_limits(normalized):
            return [
                RouteStep(
                    step_number=1,
                    instruction_vi=normalized,
                    action="orientation",
                    distance_m=0.0,
                    edge_id=None,
                    from_id=node.id,
                    to_id=node.id,
                    is_orientation_anchor=True,
                )
            ]
        chunks = self._split_into_bounded_chunks(normalized)
        if not chunks:
            self._fit([(anchor, (), False)], context=f"orientation anchor for {node.id}")
        return [
            RouteStep(
                step_number=idx + 1,
                instruction_vi=chunk,
                action="orientation",
                distance_m=0.0,
                edge_id=None,
                from_id=node.id,
                to_id=node.id,
                is_orientation_anchor=True,
                provisional_semantics=("split_for_step_limits",),
            )
            for idx, chunk in enumerate(chunks)
        ]

    def _orientation_step(self, node: Node) -> RouteStep:
        steps = self._orientation_steps(node)
        return steps[0]

    def _edge_steps(
        self, edge: Edge, *, previous_edge: Edge | None = None
    ) -> list[RouteStep]:
        if edge.walking_instruction_vi:
            return self._walking_steps(edge, previous_edge)

        steps = self._legacy_edge_steps(edge)
        note = _ensure_terminal_punctuation(edge.accessibility_note or "")
        if note and not any(note in step.instruction_vi for step in steps):
            chunks = self._split_into_bounded_chunks(note)
            if not chunks:
                raise InstructionGenerationError(f"accessibility note exceeds limits for {edge.id}")
            warnings = [
                RouteStep(
                    step_number=1, instruction_vi=chunk, action="accessibility_note",
                    distance_m=0.0, edge_id=edge.id, from_id=edge.from_id, to_id=edge.to_id,
                )
                for chunk in chunks
            ]
            return warnings + steps
        return steps

    def _legacy_edge_steps(self, edge: Edge) -> list[RouteStep]:
        phrase = ACTION_PHRASES.get(edge.action)
        if phrase is None:
            raise InstructionGenerationError(
                f"edge {edge.id!r} has unsupported action {edge.action!r}"
            )
        landmarks = self._clean_landmarks(edge)
        candidates = self._edge_candidates(edge, phrase, landmarks)
        try:
            text, used_landmarks, _ = self._fit(
                candidates,
                context=f"edge {edge.id}",
            )
            return [
                RouteStep(
                    step_number=1,
                    instruction_vi=text,
                    action=edge.action.value,
                    distance_m=edge.length_m if edge.length_m is not None else 0.0,
                    edge_id=edge.id,
                    from_id=edge.from_id,
                    to_id=edge.to_id,
                    landmark_texts=used_landmarks,
                    provisional_semantics=(
                        "edge_action_is_not_a_validated_dynamic_turn_model",
                    ),
                )
            ]
        except InstructionGenerationError:
            if not landmarks:
                raise
            split_steps = self._split_edge_with_landmarks(edge, phrase, landmarks)
            if not split_steps:
                raise
            return split_steps

    def _walking_steps(self, edge: Edge, previous: Edge | None) -> list[RouteStep]:
        approach = previous.id if previous else "origin"
        specific = dict(edge.approach_instructions_vi).get(approach, "")
        needs_check = bool(edge.entry_check_vi and not specific and approach not in edge.confirmed_approaches)
        # Keep the entry check on its own screen, before any movement command.
        parts = []
        if needs_check:
            if not self._within_limits(edge.entry_check_vi):
                raise InstructionGenerationError(f"entry check exceeds limits for {edge.id}")
            parts.append((edge.entry_check_vi, "confirm_direction", ("entry_needs_survey",)))
        note = _ensure_terminal_punctuation(edge.accessibility_note or "")
        movement = specific or edge.walking_instruction_vi
        combined = f"{note} {movement}".strip()
        chunks = self._split_into_bounded_chunks(combined)
        if not chunks:
            raise InstructionGenerationError(f"walking guidance exceeds limits for {edge.id}")
        for chunk in chunks:
            action = edge.action.value
            if movement not in chunk or edge.action in (EdgeAction.TURN_LEFT_90, EdgeAction.TURN_RIGHT_90):
                action = EdgeAction.FOLLOW_PATH.value
            if specific and "rẽ phải" in chunk.lower():
                action = EdgeAction.TURN_RIGHT_90.value
            elif specific and "rẽ trái" in chunk.lower():
                action = EdgeAction.TURN_LEFT_90.value
            parts.append((chunk, action, ()))

        return [
            RouteStep(
                step_number=index + 1,
                instruction_vi=text,
                action=action,
                distance_m=(edge.length_m or 0.0) if index == len(parts) - 1 else 0.0,
                edge_id=edge.id,
                from_id=edge.from_id,
                to_id=edge.to_id,
                landmark_texts=(edge.walking_landmark_vi,)
                if edge.walking_landmark_vi and edge.walking_landmark_vi in text else (),
                provisional_semantics=flags,
            )
            for index, (text, action, flags) in enumerate(parts)
        ]

    def _edge_step(self, step_number: int, edge: Edge) -> RouteStep:
        steps = self._edge_steps(edge)
        first = steps[0]
        return RouteStep(
            step_number=step_number,
            instruction_vi=first.instruction_vi,
            action=first.action,
            distance_m=first.distance_m,
            edge_id=first.edge_id,
            from_id=first.from_id,
            to_id=first.to_id,
            landmark_texts=first.landmark_texts,
            is_orientation_anchor=first.is_orientation_anchor,
            is_arrival_cue=first.is_arrival_cue,
            provisional_semantics=first.provisional_semantics,
        )

    def _arrival_steps(self, node: Node) -> list[RouteStep]:
        cue = (node.arrival_cue or "").strip()
        if not cue:
            raise InstructionGenerationError(
                f"destination node {node.id!r} has no arrival_cue"
            )
        normalized = _ensure_terminal_punctuation(cue)
        if self._within_limits(normalized):
            return [
                RouteStep(
                    step_number=1,
                    instruction_vi=normalized,
                    action="arrival",
                    distance_m=0.0,
                    edge_id=None,
                    from_id=node.id,
                    to_id=node.id,
                    is_arrival_cue=True,
                )
            ]
        chunks = self._split_into_bounded_chunks(normalized)
        if not chunks:
            self._fit([(cue, (), False)], context=f"arrival cue for {node.id}")
        last_idx = len(chunks) - 1
        return [
            RouteStep(
                step_number=idx + 1,
                instruction_vi=chunk,
                action="arrival",
                distance_m=0.0,
                edge_id=None,
                from_id=node.id,
                to_id=node.id,
                is_arrival_cue=(idx == last_idx),
                provisional_semantics=("split_for_step_limits",),
            )
            for idx, chunk in enumerate(chunks)
        ]

    def _arrival_step(self, step_number: int, node: Node) -> RouteStep:
        steps = self._arrival_steps(node)
        last = steps[-1]
        return RouteStep(
            step_number=step_number,
            instruction_vi=last.instruction_vi,
            action=last.action,
            distance_m=last.distance_m,
            edge_id=last.edge_id,
            from_id=last.from_id,
            to_id=last.to_id,
            landmark_texts=last.landmark_texts,
            is_orientation_anchor=last.is_orientation_anchor,
            is_arrival_cue=last.is_arrival_cue,
            provisional_semantics=last.provisional_semantics,
        )

    # -------------------------------------------------------------- candidates
    @staticmethod
    def _clean_landmarks(edge: Edge) -> tuple[str, ...]:
        return tuple(
            dict.fromkeys(
                landmark.text_vi.strip()
                for landmark in edge.landmarks
                if landmark.text_vi.strip()
            )
        )

    def _edge_candidates(
        self, edge: Edge, phrase: str, landmarks: tuple[str, ...] | None = None
    ) -> list[tuple[str, tuple[str, ...], bool]]:
        if landmarks is None:
            landmarks = self._clean_landmarks(edge)
        # Never drop landmarks when the edge provides them: silent omission
        # strips tactile/orientation cues required by blind pedestrians.
        landmark_sets: list[tuple[str, ...]] = [landmarks] if landmarks else [()]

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

        if not landmarks:
            add(phrase, (), False)
        return candidates

    def _split_edge_with_landmarks(
        self, edge: Edge, phrase: str, landmarks: tuple[str, ...]
    ) -> list[RouteStep] | None:
        base_distance = edge.length_m if edge.length_m is not None else 0.0
        provisional = (
            "edge_action_is_not_a_validated_dynamic_turn_model",
            "split_for_step_limits",
        )
        # If multiple landmarks exist, try emitting one bounded step per landmark
        # (splitting any individual landmark that still exceeds limits).
        if len(landmarks) > 1:
            multi_steps: list[RouteStep] = []
            for lm_idx, lm in enumerate(landmarks):
                sentence = (
                    self._edge_sentence(phrase, edge.action, edge.length_m, (lm,))
                    if lm_idx == 0
                    else _ensure_terminal_punctuation(f"Tiếp tục, dọc theo {lm}")
                )
                chunks = (
                    [sentence]
                    if self._within_limits(sentence)
                    else self._split_into_bounded_chunks(sentence)
                )
                if not chunks:
                    multi_steps = []
                    break
                for c_idx, chunk in enumerate(chunks):
                    multi_steps.append(
                        RouteStep(
                            step_number=len(multi_steps) + 1,
                            instruction_vi=chunk,
                            action=edge.action.value if (lm_idx == 0 and c_idx == 0) else "go_straight",
                            distance_m=base_distance if (lm_idx == 0 and c_idx == 0) else 0.0,
                            edge_id=edge.id,
                            from_id=edge.from_id,
                            to_id=edge.to_id,
                            landmark_texts=(lm,),
                            provisional_semantics=provisional,
                        )
                    )
            if multi_steps:
                return multi_steps

        # Single landmark (or fallback): split the full landmark sentence along
        # sentence/clause boundaries without discarding any landmark cue.
        full_base = self._edge_sentence(phrase, edge.action, edge.length_m, landmarks)
        chunks = self._split_into_bounded_chunks(full_base)
        if not chunks:
            return None
        return [
            RouteStep(
                step_number=idx + 1,
                instruction_vi=chunk,
                action=edge.action.value if idx == 0 else "go_straight",
                distance_m=base_distance if idx == 0 else 0.0,
                edge_id=edge.id,
                from_id=edge.from_id,
                to_id=edge.to_id,
                landmark_texts=landmarks if idx == 0 else (),
                provisional_semantics=provisional,
            )
            for idx, chunk in enumerate(chunks)
        ]

    def _split_into_bounded_chunks(self, text: str) -> list[str] | None:
        raw_sentences = [
            s.strip()
            for s in re.findall(r"[^.!?]+[.!?]+|[^.!?]+$", text.strip())
            if s.strip()
        ]
        if not raw_sentences:
            return None

        sentence_units: list[str] = []
        for sent in raw_sentences:
            norm_sent = _ensure_terminal_punctuation(sent)
            if self._within_limits(norm_sent):
                sentence_units.append(norm_sent)
                continue

            # Split an overlong single sentence along clause delimiters (; or ,)
            # and greedily repack adjacent clauses into valid sentences.
            body = sent.strip().rstrip(_TERMINAL_PUNCTUATION).strip()
            clauses = [c.strip() for c in re.split(r";\s+|,\s+", body) if c.strip()]
            if len(clauses) <= 1:
                return None
            packed_clause = ""
            for clause in clauses:
                candidate_clause = f"{packed_clause}, {clause}" if packed_clause else _capitalize_first(clause)
                candidate_norm = _ensure_terminal_punctuation(candidate_clause)
                if self._within_limits(candidate_norm):
                    packed_clause = candidate_clause
                else:
                    if not packed_clause:
                        return None
                    sentence_units.append(_ensure_terminal_punctuation(packed_clause))
                    fresh = _capitalize_first(clause)
                    if not self._within_limits(_ensure_terminal_punctuation(fresh)):
                        return None
                    packed_clause = fresh
            if packed_clause:
                sentence_units.append(_ensure_terminal_punctuation(packed_clause))

        if len(sentence_units) <= 1 and not self._within_limits(sentence_units[0]):
            return None

        # Greedily pack adjacent bounded sentences into steps respecting both
        # max_words and max_sentences.
        chunks: list[str] = []
        current = ""
        for unit in sentence_units:
            combined = f"{current} {unit}".strip() if current else unit
            if self._within_limits(combined):
                current = combined
            else:
                if current:
                    chunks.append(current)
                if not self._within_limits(unit):
                    return None
                current = unit
        if current:
            chunks.append(current)
        return chunks or None

    @staticmethod
    def _format_landmark_clause(landmarks: tuple[str, ...]) -> str:
        joined = _join_landmarks(landmarks).strip()
        lowered = joined.lower()
        for prefix in ("dọc theo ", "dọc "):
            if lowered.startswith(prefix):
                joined = joined[len(prefix):].strip()
                break
        return joined

    @staticmethod
    def _edge_sentence(
        phrase: str, action: EdgeAction, distance_m: float | None, landmarks: tuple[str, ...]
    ) -> str:
        if distance_m is None or distance_m <= 0:
            sentence = phrase
        elif action is EdgeAction.GO_STRAIGHT:
            sentence = f"{phrase} {_format_distance(distance_m)} mét"
        elif action is EdgeAction.ENTER_DOOR:
            sentence = f"{phrase}, đi tiếp {_format_distance(distance_m)} mét"
        else:
            sentence = f"{phrase}, đi {_format_distance(distance_m)} mét"
        if landmarks:
            landmark_clause = RouteInstructionGenerator._format_landmark_clause(landmarks)
            if landmark_clause:
                sentence += f", dọc theo {landmark_clause}"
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
