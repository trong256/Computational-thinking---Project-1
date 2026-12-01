"""Phase 3A regression tests for routing guidance integrity and step splitting."""

from __future__ import annotations

import copy
from datetime import date
import hashlib
import json
from pathlib import Path
import sys
import tempfile
import unittest

REPO_ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(REPO_ROOT / "src"))
sys.path.insert(0, str(REPO_ROOT / "android" / "app" / "src" / "main" / "python"))

import campus_nav_android_bridge as bridge  # noqa: E402
from campus_nav import (  # noqa: E402
    CampusData,
    Edge,
    EdgeAction,
    GraphIntegrityError,
    InstructionGenerationError,
    InstructionLimits,
    Landmark,
    LandmarkType,
    NavigationEngine,
    Node,
    OrphanPolicy,
    Provenance,
    RouteInstructionGenerator,
    RouteStatus,
    TopologicalCostModel,
    ValidationOptions,
    count_sentences,
    count_words,
    load_routing_config,
    validate_campus_file,
)
from campus_nav.loader import _build_edge, _build_node  # noqa: E402

SURVEYED_DATA = REPO_ROOT / "data" / "surveyed" / "campus.surveyed.json"
SURVEYED_DATA_MIRROR = REPO_ROOT / "data" / "campus.surveyed.json"
SURVEYED_CONFIG = REPO_ROOT / "data" / "surveyed" / "routing_config.surveyed.json"
DRAFT_DATA = REPO_ROOT / "data" / "campus.draft.json"
DRAFT_DATA_MIRROR = REPO_ROOT / "data" / "synthetic" / "campus.draft.json"
SYNTHETIC_DATA = REPO_ROOT / "data" / "synthetic" / "campus.navigation.synthetic.json"
SYNTHETIC_CONFIG = REPO_ROOT / "data" / "synthetic" / "routing_config.synthetic.json"


class SurveyedDatasetGuidanceTest(unittest.TestCase):
    def setUp(self) -> None:
        bridge.clear_cache()
        self.raw = json.loads(SURVEYED_DATA.read_text(encoding="utf-8"))
        self.config = load_routing_config(SURVEYED_CONFIG)
        self.limits = InstructionLimits.from_config(self.config)

    def tearDown(self) -> None:
        bridge.clear_cache()

    def test_dataset_mirrors_and_counts_match_phase3a_baseline(self) -> None:
        self.assertEqual(
            hashlib.sha256(SURVEYED_DATA.read_bytes()).hexdigest(),
            hashlib.sha256(SURVEYED_DATA_MIRROR.read_bytes()).hexdigest(),
        )
        self.assertEqual(
            hashlib.sha256(DRAFT_DATA.read_bytes()).hexdigest(),
            hashlib.sha256(DRAFT_DATA_MIRROR.read_bytes()).hexdigest(),
        )

        nodes = self.raw["nodes"]
        edges = self.raw["edges"]
        pois = [n["id"] for n in nodes if n["is_poi"]]
        statuses: dict[str, int] = {}
        for edge in edges:
            st = edge["routing_status"]
            statuses[st] = statuses.get(st, 0) + 1
            self.assertIsNone(edge["length_m"])

        self.assertEqual(len(nodes), 19)
        self.assertEqual(len(edges), 46)
        self.assertEqual(pois, ["N01", "N02", "N10", "N11", "N12", "N13", "N18"])
        self.assertEqual(statuses, {"READY": 39, "NEEDS_SURVEY": 4, "REJECTED": 3})

    def test_validators_pass_surveyed_and_synthetic_datasets(self) -> None:
        surveyed_opts = ValidationOptions(
            enforce_node_count=False,
            enforce_edge_count=False,
            orphan_policy=OrphanPolicy.DEGREE_ZERO,
            allow_null_length=True,
        )
        for path in (SURVEYED_DATA, SURVEYED_DATA_MIRROR):
            res = validate_campus_file(
                path,
                config_path=SURVEYED_CONFIG,
                provenance=Provenance.SURVEYED,
                options=surveyed_opts,
            )
            self.assertEqual(res.errors, [])
            self.assertEqual(res.warnings, [])

        syn_res = validate_campus_file(
            SYNTHETIC_DATA,
            config_path=SYNTHETIC_CONFIG,
            provenance=Provenance.SYNTHETIC,
        )
        self.assertEqual(syn_res.errors, [])

    def test_bridge_routes_all_visible_endpoint_pairs(self) -> None:
        pois_payload = json.loads(
            bridge.list_pois(str(SURVEYED_DATA), str(SURVEYED_CONFIG), "surveyed")
        )
        poi_ids = [p["id"] for p in pois_payload["pois"]]
        self.assertEqual(len(poi_ids), 7)

        ok_routes: dict[tuple[str, str], dict] = {}
        no_route_count = 0
        for u in poi_ids:
            for v in poi_ids:
                if u == v:
                    continue
                res = json.loads(
                    bridge.route(str(SURVEYED_DATA), str(SURVEYED_CONFIG), u, v, "surveyed")
                )
                if res["ok"]:
                    ok_routes[(u, v)] = res
                else:
                    self.assertEqual(res["status"], "NO_ROUTE")
                    no_route_count += 1

        self.assertEqual(len(ok_routes), 42)
        self.assertEqual(no_route_count, 0)
        self.assertEqual(ok_routes[("N01", "N11")]["edge_ids"], ["E01", "E02", "E05", "E13"])
        self.assertEqual(ok_routes[("N01", "N12")]["edge_ids"], ["E01", "E02", "E05", "E13", "E14"])
        self.assertIn(ok_routes[("N02", "N13")]["edge_ids"], (["E03", "E04", "E08", "E40", "E10"], ["E03", "E04", "E18", "E07", "E10"]))
        self.assertEqual(ok_routes[("N02", "N18")]["edge_ids"], ["E03", "E04", "E08", "E42"])
        self.assertFalse(any(e["from_id"] == "N08" and e["to_id"] == "N12" for e in self.raw["edges"]))
        self.assertIn("E45", ok_routes[("N12", "N02")]["edge_ids"])
        self.assertIn("E46", ok_routes[("N02", "N12")]["edge_ids"])
        for (origin, dest), route in ok_routes.items():
            if origin == "N12":
                self.assertEqual(route["edge_ids"][0], "E37" if dest == "N11" else "E44")
            if dest == "N18":
                self.assertEqual(route["edge_ids"][-1], "E42")
            if origin == "N18":
                self.assertEqual(route["edge_ids"][0], "E43")
        self.assertEqual(ok_routes[("N11", "N12")]["edge_ids"], ["E14"])

        for route in ok_routes.values():
            for step in route["steps"]:
                self.assertLessEqual(count_words(step["instruction_vi"]), self.limits.max_words)
                self.assertLessEqual(
                    count_sentences(step["instruction_vi"]), self.limits.max_sentences
                )

    def test_e13_turn_direction_and_outer_branch_cue_have_no_contradiction(self) -> None:
        res = json.loads(
            bridge.route(str(SURVEYED_DATA), str(SURVEYED_CONFIG), "N01", "N11", "surveyed")
        )
        e13_steps = [s for s in res["steps"] if s["edge_id"] == "E13"]
        self.assertFalse(any(s["action"] == "confirm_direction" for s in e13_steps))
        text = " ".join(s["instruction_vi"] for s in e13_steps)
        self.assertNotIn("rẽ", text.lower())
        self.assertIn("ghế đá ở bên trái", text)
        self.assertIn("dùng gậy dò mép vỉa hè", text.lower())
        self.assertNotIn("N08", text)

    def test_all_directed_steps_keep_notes_landmarks_and_entry_checks(self) -> None:
        edges = {edge["id"]: edge for edge in self.raw["edges"]}
        pois = [node["id"] for node in self.raw["nodes"] if node["is_poi"]]
        for start in pois:
            for end in pois:
                if start == end:
                    continue
                route = json.loads(bridge.route(str(SURVEYED_DATA), str(SURVEYED_CONFIG),
                                                start, end, "surveyed"))
                previous = "origin"
                for index, edge_id in enumerate(route["edge_ids"]):
                    edge = edges[edge_id]
                    self.assertEqual([edge["from_id"], edge["to_id"]], route["node_ids"][index:index + 2])
                    steps = [s for s in route["steps"] if s["edge_id"] == edge_id]
                    text = " ".join(s["instruction_vi"] for s in steps)
                    meta = edge["metadata"]
                    self.assertIn(edge["accessibility_note"] or "", text)
                    self.assertIn(meta["walking_landmark_vi"], [lm for s in steps for lm in s["landmark_texts"]])
                    cue = meta.get("approach_instructions_vi", {}).get(previous)
                    self.assertIn(cue or meta["walking_instruction_vi"], text)
                    expected = bool(meta.get("entry_check_vi") and not cue
                                    and previous not in meta.get("confirmed_approaches", []))
                    self.assertEqual(steps[0]["action"] == "confirm_direction", expected)
                    self.assertEqual(edge["routing_status"], "READY")
                    previous = edge_id

    def test_same_crossing_depends_on_entry_heading(self) -> None:
        def crossing(origin):
            result = json.loads(bridge.route(str(SURVEYED_DATA), str(SURVEYED_CONFIG),
                                             origin, "N12", "surveyed"))
            return " ".join(s["instruction_vi"] for s in result["steps"] if s["edge_id"] == "E14")

        self.assertNotIn("quay lưng", crossing("N11"))
        self.assertIn("quay lưng về cửa", crossing("N01"))

    def test_planter_role_on_wall_routes_and_turns_match_heading(self) -> None:
        turns = set()
        for origin in self.raw["nodes"]:
            for dest in self.raw["nodes"]:
                if not origin["is_poi"] or not dest["is_poi"] or origin == dest:
                    continue
                route = json.loads(bridge.route(str(SURVEYED_DATA), str(SURVEYED_CONFIG),
                                                origin["id"], dest["id"], "surveyed"))
                path = route["edge_ids"]
                for index, edge in enumerate(path):
                    steps = [s for s in route["steps"] if s["edge_id"] == edge]
                    spoken = " ".join(s["instruction_vi"] for s in steps).lower()
                    cards = " ".join(lm for s in steps for lm in s["landmark_texts"]).lower()
                    if edge in {"E08", "E14", "E37", "E41", "E42", "E43"}:
                        self.assertNotIn("bồn cây", spoken + cards)
                    if edge in {"E34", "E40"}:
                        self.assertNotIn("bồn cây", cards)
                        self.assertIn("vỉa hè sát tường", spoken)
                        self.assertIn("ngang", spoken)
                    pair = (path[index - 1], edge) if index else None
                    expected = {("E43", "E34"): "trái", ("E43", "E40"): "phải",
                                ("E08", "E42"): "phải", ("E41", "E42"): "trái"}
                    if pair in expected:
                        self.assertIn("rẽ " + expected[pair], spoken)
                        turns.add(pair)
        self.assertEqual(len(turns), 4)

    def test_e10_preserves_bollard_sequence_without_silent_landmark_drop(self) -> None:
        res = json.loads(
            bridge.route(str(SURVEYED_DATA), str(SURVEYED_CONFIG), "N02", "N13", "surveyed")
        )
        e10_steps = [s for s in res["steps"] if s["edge_id"] == "E10"]
        self.assertGreaterEqual(len(e10_steps), 1)
        combined_text = " ".join(s["instruction_vi"] for s in e10_steps)
        all_landmarks = [lm for s in e10_steps for lm in s["landmark_texts"]]

        self.assertIn("Từ vỉa hè, rẽ phải", combined_text)
        self.assertFalse(any(s["action"] == "confirm_direction" for s in e10_steps))
        self.assertIn("xe máy đậu bên phải", combined_text)
        self.assertTrue(all_landmarks, "E10 landmark_texts must not be dropped")
        self.assertIn("cột chắn kim loại", combined_text)
        self.assertIn("rẽ phải giữ cột bên phải", combined_text)
        self.assertIn("hành lang mái vòm", combined_text)

    def test_newbie_friendly_guidance_avoids_unrelated_buildings_and_internal_ids(self) -> None:
        pois_payload = json.loads(
            bridge.list_pois(str(SURVEYED_DATA), str(SURVEYED_CONFIG), "surveyed")
        )
        poi_ids = [p["id"] for p in pois_payload["pois"]]

        # Navigating from Cổng phụ trái to Tòa C must not rely on knowing Tòa I.
        n01_to_n12 = json.loads(
            bridge.route(str(SURVEYED_DATA), str(SURVEYED_CONFIG), "N01", "N12", "surveyed")
        )
        full_n01_n12 = " ".join(s["instruction_vi"] for s in n01_to_n12["steps"])
        self.assertNotIn("Tòa I", full_n01_n12)
        self.assertIn("Tòa C", full_n01_n12)

        # Navigating from Cổng phụ phải to Tòa C must not rely on knowing unrelated buildings.
        n02_to_n12 = json.loads(
            bridge.route(str(SURVEYED_DATA), str(SURVEYED_CONFIG), "N02", "N12", "surveyed")
        )
        full_n02_n12 = " ".join(s["instruction_vi"] for s in n02_to_n12["steps"])
        for unrelated in ("Tòa I", "Tòa A", "Tòa B", "Giảng đường 1"):
            self.assertNotIn(unrelated, full_n02_n12)

        # No route may leak internal node/edge IDs, awkward prefixes, or TTS-hostile loanwords/abbreviations.
        forbidden_tokens = ("N08", "N09", "N17", "E06", "GD1", "dọc theo Dọc", "dọc theo Từ", "inox", "15-20", " cm")
        for u in poi_ids:
            for v in poi_ids:
                if u == v:
                    continue
                route = json.loads(
                    bridge.route(str(SURVEYED_DATA), str(SURVEYED_CONFIG), u, v, "surveyed")
                )
                for step in route["steps"]:
                    for token in forbidden_tokens:
                        self.assertNotIn(
                            token,
                            step["instruction_vi"],
                            f"Route {u}->{v} step {step['step_number']} leaked {token!r}: {step['instruction_vi']!r}",
                        )

    def test_n10_and_n14_anchors_fit_limits_and_route_cleanly_when_enabled_in_memory(self) -> None:
        for node_raw in self.raw["nodes"]:
            if node_raw["is_poi"]:
                self.assertLessEqual(
                    count_words(node_raw["orientation_anchor"]), self.limits.max_words
                )
                self.assertLessEqual(
                    count_sentences(node_raw["orientation_anchor"]), self.limits.max_sentences
                )
                self.assertLessEqual(
                    count_words(node_raw["arrival_cue"]), self.limits.max_words
                )

        mod = copy.deepcopy(self.raw)
        next(n for n in mod["nodes"] if n["id"] == "N14")["is_poi"] = True
        for edge in mod["edges"]:
            if edge["id"] in ("E11", "E22", "E23"):
                edge["routing_status"] = "READY"
                edge["unit_cost"] = 1.0
        campus = CampusData(
            nodes=tuple(_build_node(n) for n in mod["nodes"]),
            edges=tuple(_build_edge(e) for e in mod["edges"]),
            provenance=Provenance.SURVEYED,
        )
        engine = NavigationEngine(
            campus, cost_model=TopologicalCostModel(), instruction_limits=self.limits
        )
        r_n10_n14 = engine.find_route("N10", "N14")
        r_n10_n13 = engine.find_route("N10", "N13")
        self.assertEqual(r_n10_n14.status, RouteStatus.OK)
        self.assertEqual(r_n10_n13.status, RouteStatus.OK)
        self.assertIn("bồn cây trước Tòa B", r_n10_n14.steps[0].instruction_vi)
        self.assertIn("chậu cây", r_n10_n14.steps[0].instruction_vi.lower())
        self.assertNotIn("để vào hành lang", r_n10_n13.steps[0].instruction_vi)


class InstructionRobustnessTest(unittest.TestCase):
    def setUp(self) -> None:
        self.limits = InstructionLimits(max_words=30, max_sentences=2)
        self.generator = RouteInstructionGenerator(self.limits)

    @staticmethod
    def _make_poi(
        node_id: str,
        anchor: str = "Bạn đứng tại điểm xuất phát.",
        arrival: str = "Bạn đã đến điểm đích.",
    ) -> Node:
        return Node(
            id=node_id,
            name_vi=f"Điểm {node_id}",
            aliases=(node_id.lower(),),
            zone="Khu thử nghiệm",
            is_poi=True,
            orientation_anchor=anchor,
            arrival_cue=arrival,
            surveyed_at=date(2026, 11, 12),
        )

    def test_overlong_orientation_anchor_splits_sequentially_without_error(self) -> None:
        legacy_n14_anchor = (
            "Bạn đang đứng tại điểm giao Tòa B và Tòa F, trong hành lang Tòa F. "
            "Có thể đến đây bằng đường hành lang Tòa B thẳng hoặc đường ngoài rẽ trái vào hành lang."
        )
        self.assertEqual(count_words(legacy_n14_anchor), 35)
        n_start = self._make_poi("N14", anchor=legacy_n14_anchor)
        n_end = self._make_poi("N16")
        edge = Edge(
            id="E_TEST",
            from_id="N14",
            to_id="N16",
            length_m=None,
            action=EdgeAction.GO_STRAIGHT,
            way_type=_build_edge(
                {
                    "id": "E_TMP",
                    "from_id": "N14",
                    "to_id": "N16",
                    "length_m": None,
                    "action": "go_straight",
                    "way_type": "corridor_wall",
                    "landmarks": [{"type": "structural", "text_vi": "hành lang Tòa F"}],
                    "surveyed_at": "2026-11-12",
                }
            ).way_type,
            landmarks=(Landmark(LandmarkType.STRUCTURAL, "hành lang Tòa F"),),
            accessibility_note=None,
            surveyed_at=date(2026, 11, 12),
        )
        campus = CampusData(nodes=(n_start, n_end), edges=(edge,), provenance=Provenance.SURVEYED)

        steps = self.generator.generate(campus, ("N14", "N16"), (edge,))
        orientation_steps = [s for s in steps if s.is_orientation_anchor]
        self.assertEqual(len(orientation_steps), 2)
        for step in steps:
            self.assertLessEqual(count_words(step.instruction_vi), 30)
            self.assertLessEqual(count_sentences(step.instruction_vi), 2)
        self.assertEqual([s.step_number for s in steps], list(range(1, len(steps) + 1)))
        self.assertTrue(steps[-1].is_arrival_cue)
        self.assertFalse(any(s.is_arrival_cue for s in steps[:-1]))

    def test_overlong_single_landmark_is_split_never_silently_dropped(self) -> None:
        legacy_e10_landmark = (
            "Từ N09 rẽ phải về hàng cột chắn inox, đi thẳng đến cột chắn, "
            "sau đó rẽ phải giữ cột chắn bên phải để đến lối vào hành lang Tòa A"
        )
        n_start = self._make_poi("N09")
        n_end = self._make_poi("N13")
        edge = _build_edge(
            {
                "id": "E10",
                "from_id": "N09",
                "to_id": "N13",
                "length_m": None,
                "action": "go_straight",
                "way_type": "sidewalk_curb",
                "landmarks": [{"type": "structural", "text_vi": legacy_e10_landmark}],
                "accessibility_note": "Mặt đường bằng phẳng, chú ý xe máy đậu bên phải.",
                "surveyed_at": "2026-11-12",
            }
        )
        campus = CampusData(nodes=(n_start, n_end), edges=(edge,), provenance=Provenance.SURVEYED)

        steps = self.generator.generate(campus, ("N09", "N13"), (edge,))
        edge_steps = [s for s in steps if s.edge_id == "E10"]
        self.assertGreaterEqual(len(edge_steps), 2)
        combined = " ".join(s.instruction_vi for s in edge_steps)
        self.assertIn("cột chắn inox", combined)
        self.assertIn("rẽ phải giữ cột chắn bên phải", combined)
        self.assertIn("lối vào hành lang Tòa A", combined)
        self.assertEqual(edge_steps[0].instruction_vi, edge.accessibility_note)
        self.assertEqual(edge_steps[1].landmark_texts, (legacy_e10_landmark,))
        for step in edge_steps:
            self.assertLessEqual(count_words(step.instruction_vi), 30)

    def test_multiple_long_landmarks_preserve_all_cues_across_steps(self) -> None:
        n_start = self._make_poi("N01")
        n_end = self._make_poi("N02")
        lm1 = "dãy bồn cây bê tông chạy dọc bên tay trái gần khu vực cổng phụ thứ nhất"
        lm2 = "hàng ghế đá sát vách tường hành lang dẫn thẳng tới cửa kính lớn phía trước"
        edge = _build_edge(
            {
                "id": "E_MULTI",
                "from_id": "N01",
                "to_id": "N02",
                "length_m": 25.0,
                "action": "go_straight",
                "way_type": "sidewalk_curb",
                "landmarks": [
                    {"type": "structural", "text_vi": lm1},
                    {"type": "structural", "text_vi": lm2},
                ],
                "surveyed_at": None,
            }
        )
        campus = CampusData(nodes=(n_start, n_end), edges=(edge,), provenance=Provenance.SYNTHETIC)

        steps = self.generator.generate(campus, ("N01", "N02"), (edge,))
        edge_steps = [s for s in steps if s.edge_id == "E_MULTI"]
        self.assertEqual(len(edge_steps), 2)
        self.assertEqual(edge_steps[0].distance_m, 25.0)
        self.assertEqual(edge_steps[1].distance_m, 0.0)
        self.assertEqual(edge_steps[0].landmark_texts, (lm1,))
        self.assertEqual(edge_steps[1].landmark_texts, (lm2,))

    def test_overlong_arrival_cue_marks_only_final_step_as_arrival_cue(self) -> None:
        long_arrival = (
            "Bạn đã tới trước cửa chính của tòa nhà nghiên cứu trung tâm với hai cột đá lớn hai bên. "
            "Bậc thềm thấp nằm ngay phía trước mặt, tay vịn kim loại nằm sát bên phải lối vào."
        )
        n_start = self._make_poi("N01")
        n_end = self._make_poi("N02", arrival=long_arrival)
        edge = _build_edge(
            {
                "id": "E01",
                "from_id": "N01",
                "to_id": "N02",
                "length_m": None,
                "action": "go_straight",
                "way_type": "corridor_wall",
                "landmarks": [{"type": "structural", "text_vi": "tường hành lang bên trái"}],
                "surveyed_at": "2026-11-12",
            }
        )
        campus = CampusData(nodes=(n_start, n_end), edges=(edge,), provenance=Provenance.SURVEYED)

        steps = self.generator.generate(campus, ("N01", "N02"), (edge,))
        arrival_steps = [s for s in steps if s.action == "arrival"]
        self.assertEqual(len(arrival_steps), 2)
        self.assertFalse(arrival_steps[0].is_arrival_cue)
        self.assertTrue(arrival_steps[1].is_arrival_cue)
        self.assertTrue(steps[-1].is_arrival_cue)

    def test_unsplittable_unpunctuated_clause_raises_instruction_error(self) -> None:
        tight_gen = RouteInstructionGenerator(InstructionLimits(max_words=4, max_sentences=1))
        bad_node = self._make_poi(
            "N01",
            anchor="Một câu dài liên tục không có dấu phẩy để tách thành phần nhỏ.",
        )
        end_node = self._make_poi("N02", arrival="Đích đến.")
        edge = _build_edge(
            {
                "id": "E01",
                "from_id": "N01",
                "to_id": "N02",
                "length_m": None,
                "action": "go_straight",
                "way_type": "corridor_wall",
                "landmarks": [{"type": "structural", "text_vi": "tường"}],
                "surveyed_at": "2026-11-12",
            }
        )
        campus = CampusData(nodes=(bad_node, end_node), edges=(edge,), provenance=Provenance.SURVEYED)
        with self.assertRaises(InstructionGenerationError):
            tight_gen.generate(campus, ("N01", "N02"), (edge,))

    def test_parallel_equal_cost_edges_currently_tie_break_by_edge_id(self) -> None:
        raw = json.loads(SURVEYED_DATA.read_text(encoding="utf-8"))
        next(n for n in raw["nodes"] if n["id"] == "N14")["is_poi"] = True
        for edge in raw["edges"]:
            if edge["id"] in ("E11", "E12"):
                edge["routing_status"] = "READY"
                edge["unit_cost"] = 1.0
        campus = CampusData(
            nodes=tuple(_build_node(n) for n in raw["nodes"]),
            edges=tuple(_build_edge(e) for e in raw["edges"]),
            provenance=Provenance.SURVEYED,
        )
        engine = NavigationEngine(
            campus, cost_model=TopologicalCostModel(), instruction_limits=self.limits
        )
        res = engine.find_route("N10", "N14")
        self.assertEqual(res.status, RouteStatus.OK)
        self.assertEqual(res.edge_ids, ("E11",))
        self.assertIn("stable_edge_id_tie_break_provisional", res.provisional)


class RerouteBlockageTest(unittest.TestCase):
    """Blocked-segment rerouting on the surveyed map used by Android.

    Covers the walked prefix, the parallel path, direction pairs, the
    incoming-direction sentence, and the rejoin point after a detour.
    """

    def setUp(self) -> None:
        bridge.clear_cache()
        self.engine = bridge._engine(str(SURVEYED_DATA), str(SURVEYED_CONFIG), "surveyed")

    def tearDown(self) -> None:
        bridge.clear_cache()

    def test_block_e05_at_n04_keeps_prefix_and_uses_parallel_e06(self) -> None:
        result = self.engine.reroute("N04", "N10", ["E01", "E02"], ["E05"])
        self.assertEqual(result.status, RouteStatus.OK)
        self.assertEqual(result.node_ids, ("N01", "N03", "N04", "N08", "N10"))
        self.assertEqual(result.edge_ids, ("E01", "E02", "E06", "E09"))
        # The walked prefix is glued back before the new continuation.
        e06_steps = [s for s in result.steps if s.edge_id == "E06"]
        e06_text = " ".join(s.instruction_vi for s in e06_steps)
        self.assertIn("vỉa hè sát tường", e06_text)
        # The sentence follows the incoming direction from E02.
        self.assertIn("Bồn cây ở bên phải", e06_text)
        # The rejoin point keeps its entry check because E06 is not a
        # confirmed approach for E09.
        e09_steps = [s for s in result.steps if s.edge_id == "E09"]
        self.assertEqual(e09_steps[0].action, "confirm_direction")

    def test_block_e05_also_blocks_its_reverse_e31(self) -> None:
        result = self.engine.reroute("N08", "N01", ["E26"], ["E05"])
        self.assertEqual(result.status, RouteStatus.OK)
        self.assertEqual(result.edge_ids, ("E26", "E32", "E28", "E27"))
        self.assertNotIn("E31", result.edge_ids)

    def test_blocking_both_parallels_returns_no_route(self) -> None:
        result = self.engine.reroute("N04", "N10", ["E01", "E02"], ["E05", "E06"])
        self.assertFalse(result.ok)
        self.assertEqual(result.status, RouteStatus.NO_ROUTE)

    def test_completed_prefix_must_end_at_the_reported_junction(self) -> None:
        with self.assertRaises(GraphIntegrityError):
            self.engine.reroute("N04", "N10", ["E01"], ["E05"])


class AndroidBridgeSyncAndReachabilityTest(unittest.TestCase):
    def setUp(self) -> None:
        bridge.clear_cache()

    def tearDown(self) -> None:
        bridge.clear_cache()

    def test_bridge_cache_reloads_when_same_path_file_changes(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            tmp_dir = Path(tmp)
            data_path = tmp_dir / "campus.surveyed.json"
            config_path = tmp_dir / "routing_config.surveyed.json"
            config_path.write_bytes(SURVEYED_CONFIG.read_bytes())

            # Simulate an older 6-POI cached extraction at the exact same private path.
            legacy_doc = json.loads(SURVEYED_DATA.read_text(encoding="utf-8"))
            legacy_ids = {"N01", "N02", "N11", "N12", "N13", "N16"}
            for node in legacy_doc["nodes"]:
                node["is_poi"] = node["id"] in legacy_ids
                if node["id"] == "N17":
                    node["is_poi"] = False
            data_path.write_text(json.dumps(legacy_doc, ensure_ascii=False), encoding="utf-8")

            first = json.loads(bridge.list_pois(str(data_path), str(config_path), "surveyed"))
            self.assertEqual([poi["id"] for poi in first["pois"]], sorted(legacy_ids))
            first_sha = first["data_sha256"]

            # Overwrite the same file path with finalized 7-POI surveyed data without clear_cache().
            data_path.write_bytes(SURVEYED_DATA.read_bytes())
            second = json.loads(bridge.list_pois(str(data_path), str(config_path), "surveyed"))
            self.assertNotEqual(first_sha, second["data_sha256"])
            self.assertEqual(
                second["data_sha256"],
                hashlib.sha256(SURVEYED_DATA.read_bytes()).hexdigest(),
            )
            self.assertEqual(
                [poi["id"] for poi in second["pois"]],
                ["N01", "N02", "N10", "N11", "N12", "N13", "N18"],
            )
            n18 = next(poi for poi in second["pois"] if poi["id"] == "N18")
            self.assertEqual(n18["name_vi"], "Giảng đường 1")

    def test_reachable_destinations_matches_visible_endpoint_routes_and_stays_isolated(self) -> None:
        # Warm synthetic engine alongside surveyed engine to confirm isolation.
        syn_pois = json.loads(bridge.list_pois(str(SYNTHETIC_DATA), str(SYNTHETIC_CONFIG), "synthetic"))
        self.assertEqual(syn_pois["provenance"], "synthetic")
        self.assertEqual(len(syn_pois["pois"]), 10)
        self.assertEqual(syn_pois["cost_policy"], "distance_only_zero_coefficient_invariant")

        surveyed_pois = json.loads(bridge.list_pois(str(SURVEYED_DATA), str(SURVEYED_CONFIG), "surveyed"))
        self.assertEqual(surveyed_pois["provenance"], "surveyed")
        self.assertEqual(surveyed_pois["cost_policy"], "topological_unit_step_count")
        poi_ids = [poi["id"] for poi in surveyed_pois["pois"]]
        self.assertEqual(len(poi_ids), 7)
        self.assertNotIn("N17", poi_ids)

        ok_pairs: set[tuple[str, str]] = set()
        no_route_pairs: set[tuple[str, str]] = set()
        n02_n18_entry: dict[str, object] | None = None

        for origin_id in poi_ids:
            payload = json.loads(
                bridge.reachable_destinations(
                    str(SURVEYED_DATA),
                    str(SURVEYED_CONFIG),
                    origin_id,
                    "surveyed",
                )
            )
            destinations = payload["destinations"]
            self.assertEqual(len(destinations), 6)
            dest_ids = [item["id"] for item in destinations]
            self.assertNotIn(origin_id, dest_ids)
            self.assertNotIn("N17", dest_ids)
            for item in destinations:
                pair = (origin_id, item["id"])
                if item["reachable"]:
                    self.assertEqual(item["status"], "OK")
                    self.assertGreater(item["step_count"], 0)
                    ok_pairs.add(pair)
                else:
                    self.assertEqual(item["status"], "NO_ROUTE")
                    self.assertEqual(item["step_count"], 0)
                    no_route_pairs.add(pair)
                if pair == ("N02", "N18"):
                    n02_n18_entry = item

        self.assertEqual(
            ok_pairs,
            {(origin, dest) for origin in poi_ids for dest in poi_ids if origin != dest},
        )
        self.assertEqual(len(no_route_pairs), 0)
        self.assertIsNotNone(n02_n18_entry)
        self.assertTrue(n02_n18_entry["reachable"])  # type: ignore[index]


if __name__ == "__main__":
    unittest.main()
